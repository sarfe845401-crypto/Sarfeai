const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sarfe";
const ADMIN_EMAIL = "sarfealam.mmm77@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const KEY_HASH = "a".repeat(64);
const DEVICE_HASH_1 = "1".repeat(64);
const DEVICE_HASH_2 = "2".repeat(64);
const DEVICE_HASH_3 = "3".repeat(64);

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any Sarfe AI collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertFails(db.collection("license_registry").doc(KEY_HASH).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      language: "hinglish",
      speechRate: 1.0,
      continuousMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile isolation, valid create/partial update, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      language: "hinglish",
      speechRate: 1.0,
      continuousMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "hi",
      speechRate: 1.15,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: now }));

  // Ghost / shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Messages and activity_logs enforce ownership and block updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Hello Sarfe AI",
      language: "hinglish",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").update({ text: "Tampered" })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").set({
      userId: ALICE_UID,
      actionType: "OPEN_APP",
      target: "YouTube",
      status: "LAUNCHED",
      details: "Opened YouTube app via user command.",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").update({ status: "CONFIRMED" })
  );
});

test("License registry: only verified admin can issue/list; spoofed email denied; users bind up to maxDevices", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);
  const futureExpiry = new Date(Date.now() + 86400000 * 30);

  // Unverified spoof admin cannot create or list licenses
  await assertFails(spoofDb.collection("license_registry").get());
  await assertFails(
    spoofDb.collection("license_registry").doc(KEY_HASH).set({
      planName: "Pro",
      status: "ACTIVE",
      maxDevices: 2,
      boundDevices: [],
      expiresAt: futureExpiry,
      issuedBy: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified admin creates license
  await assertSucceeds(
    adminDb.collection("license_registry").doc(KEY_HASH).set({
      planName: "Sarfe AI Pro",
      status: "ACTIVE",
      maxDevices: 2,
      boundDevices: [],
      expiresAt: futureExpiry,
      issuedBy: ADMIN_UID,
      label: "First customer",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("license_registry").get());

  // Regular user cannot list all keys (prevents enumeration)
  await assertFails(aliceDb.collection("license_registry").get());
  // Regular user can fetch exact key hash
  await assertSucceeds(aliceDb.collection("license_registry").doc(KEY_HASH).get());

  // User cannot forge a license binding before binding device in registry
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("license_bindings").doc("active").set({
      userId: ALICE_UID,
      licenseKeyHash: KEY_HASH,
      planName: "Sarfe AI Pro",
      status: "ACTIVE",
      deviceHash: DEVICE_HASH_1,
      maxDevices: 2,
      expiresAt: futureExpiry,
      activatedAt: now,
      updatedAt: now,
    })
  );

  // Alice binds device 1
  await assertSucceeds(
    aliceDb.collection("license_registry").doc(KEY_HASH).update({
      boundDevices: [DEVICE_HASH_1],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Alice's matching license_binding snapshot succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("license_bindings").doc("active").set({
      userId: ALICE_UID,
      licenseKeyHash: KEY_HASH,
      planName: "Sarfe AI Pro",
      status: "ACTIVE",
      deviceHash: DEVICE_HASH_1,
      maxDevices: 2,
      expiresAt: futureExpiry,
      activatedAt: now,
      updatedAt: now,
    })
  );

  // User cannot tamper with license status or expiration in registry
  await assertFails(
    aliceDb.collection("license_registry").doc(KEY_HASH).update({
      status: "REVOKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob binds device 2 (reaches maxDevices = 2)
  await assertSucceeds(
    bobDb.collection("license_registry").doc(KEY_HASH).update({
      boundDevices: [DEVICE_HASH_1, DEVICE_HASH_2],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Removing existing device denied for non-admin
  await assertFails(
    bobDb.collection("license_registry").doc(KEY_HASH).update({
      boundDevices: [DEVICE_HASH_2],
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Exceeding maxDevices denied
  await assertFails(
    bobDb.collection("license_registry").doc(KEY_HASH).update({
      boundDevices: [DEVICE_HASH_1, DEVICE_HASH_2, DEVICE_HASH_3],
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

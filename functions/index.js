/**
 * SARFE AI — Optional Production Cloud Function (Node.js 20, Firebase Functions v2)
 * Deploy separately via `firebase deploy --only functions` on Blaze plan if you
 * prefer HTTPS Callable server verification over direct Firestore registry rules.
 */
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const crypto = require("crypto");

initializeApp();
const DATABASE_ID = "ai-studio-android-sarfeai-65a15013-b675-41ee-ab42-69e303c80d68";
const db = getFirestore(DATABASE_ID);

function sha256(value) {
  return crypto.createHash("sha256").update(value, "utf8").digest("hex");
}

exports.verifySarfeLicense = onCall({ enforceAppCheck: true }, async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Google Sign-In required.");
  }
  const rawKey = (request.data?.licenseKey || "").toString().trim().toUpperCase();
  const deviceHash = (request.data?.deviceHash || "").toString().trim().toLowerCase();
  if (!rawKey || !/^[a-f0-9]{64}$/.test(deviceHash)) {
    throw new HttpsError("invalid-argument", "Invalid license key or device fingerprint.");
  }

  const keyHash = sha256(rawKey);
  const licenseRef = db.collection("license_registry").doc(keyHash);
  const userBindingRef = db
    .collection("users")
    .doc(request.auth.uid)
    .collection("license_bindings")
    .doc("active");

  return db.runTransaction(async (tx) => {
    const snap = await tx.get(licenseRef);
    if (!snap.exists) {
      throw new HttpsError("not-found", "License key not found.");
    }
    const data = snap.data();
    const now = Date.now();
    const expiresMs = data.expiresAt?.toMillis?.() || 0;

    if (data.status === "REVOKED") {
      throw new HttpsError("permission-denied", "This license has been revoked.");
    }
    if (expiresMs <= now || data.status === "EXPIRED") {
      throw new HttpsError("failed-precondition", "This license has expired.");
    }

    const boundDevices = Array.isArray(data.boundDevices) ? [...data.boundDevices] : [];
    if (!boundDevices.includes(deviceHash)) {
      if (boundDevices.length >= (data.maxDevices || 1)) {
        throw new HttpsError("resource-exhausted", "Activation limit reached for this license.");
      }
      boundDevices.push(deviceHash);
      tx.update(licenseRef, {
        boundDevices,
        updatedAt: FieldValue.serverTimestamp(),
      });
    }

    tx.set(userBindingRef, {
      userId: request.auth.uid,
      licenseKeyHash: keyHash,
      planName: data.planName,
      status: data.status,
      deviceHash,
      maxDevices: data.maxDevices,
      expiresAt: data.expiresAt,
      activatedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    return {
      status: data.status,
      planName: data.planName,
      maxDevices: data.maxDevices,
      expiresAtMs: expiresMs,
    };
  });
});

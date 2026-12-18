// Kirim pesan DATA uji {"type":"azan"} lewat FCM HTTP v1 ke satu HP (prototipe push azan).
// Tanpa library tambahan: hanya Node.js bawaan.
//
// Pemakaian:
//   node push/send-test.js <FCM_TOKEN> [SUBUH|DZUHUR|ASHAR|MAGHRIB|ISYA]
//
// Butuh kunci server (service account) di push/service-account.json
// (Firebase Console → Project settings → Service accounts → Generate new private key).
// JANGAN bagikan / upload file kunci itu (sudah masuk .gitignore).
const crypto = require("crypto");
const fs = require("fs");
const path = require("path");
const https = require("https");

const token = process.argv[2];
const prayer = (process.argv[3] || "").toUpperCase();
if (!token) {
  console.error("Pemakaian: node push/send-test.js <FCM_TOKEN> [NAMA_SHOLAT]");
  process.exit(1);
}
const keyFile = path.join(__dirname, "service-account.json");
if (!fs.existsSync(keyFile)) {
  console.error("File kunci tidak ada: " + keyFile);
  process.exit(1);
}
const key = JSON.parse(fs.readFileSync(keyFile, "utf8"));

function post(host, pathName, headers, body) {
  return new Promise((resolve, reject) => {
    const req = https.request({ host, path: pathName, method: "POST", headers }, res => {
      let data = "";
      res.on("data", c => (data += c));
      res.on("end", () => resolve({ status: res.statusCode, body: data }));
    });
    req.on("error", reject);
    req.end(body);
  });
}

// Token akses OAuth dari service account (JWT RS256)
async function accessToken() {
  const b64 = o => Buffer.from(JSON.stringify(o)).toString("base64url");
  const now = Math.floor(Date.now() / 1000);
  const unsigned = b64({ alg: "RS256", typ: "JWT" }) + "." + b64({
    iss: key.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  });
  const signature = crypto.createSign("RSA-SHA256").update(unsigned).sign(key.private_key, "base64url");
  const body = new URLSearchParams({
    grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
    assertion: unsigned + "." + signature,
  }).toString();
  const res = await post("oauth2.googleapis.com", "/token",
    { "Content-Type": "application/x-www-form-urlencoded", "Content-Length": Buffer.byteLength(body) }, body);
  if (res.status !== 200) throw new Error("Gagal mendapat token akses: " + res.body);
  return JSON.parse(res.body).access_token;
}

(async () => {
  const message = {
    message: {
      token,
      data: { type: "azan", prayer, time: String(Date.now()) },
      android: { priority: "HIGH", ttl: "300s" }, // HIGH: membangunkan HP; kedaluwarsa 5 menit
    },
  };
  const body = JSON.stringify(message);
  const res = await post("fcm.googleapis.com", `/v1/projects/${key.project_id}/messages:send`, {
    Authorization: "Bearer " + (await accessToken()),
    "Content-Type": "application/json",
    "Content-Length": Buffer.byteLength(body),
  }, body);
  console.log(res.status === 200 ? "✓ Terkirim: " + res.body : "✗ Gagal (" + res.status + "): " + res.body);
})().catch(e => {
  console.error("✗ " + e.message);
  process.exit(1);
});

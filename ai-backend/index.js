// OneMate AI explanation service (Firebase Cloud Function, 2nd gen).
// The app sends a cropped picture; this function checks the user, checks premium and the daily limit, and asks the AI.
const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");

admin.initializeApp();
const AI_KEY = defineSecret("ANTHROPIC_API_KEY");
const DAILY_LIMIT = 20; // questions per premium user per day

exports.explain = onRequest({ secrets: [AI_KEY], region: "us-central1", maxInstances: 5, timeoutSeconds: 60 }, async (req, res) => {
  try {
    if (req.method !== "POST") return res.status(405).json({ error: "POST only" });
    const token = (req.get("Authorization") || "").replace("Bearer ", "");
    const user = await admin.auth().verifyIdToken(token).catch(() => null);
    if (!user) return res.status(401).json({ error: "sign in" });
    if (user.premium !== true) return res.status(403).json({ error: "premium only" });

    // Daily limit per user
    const day = new Date().toISOString().slice(0, 10);
    const ref = admin.firestore().doc(`aiUsage/${user.uid}_${day}`);
    const used = await admin.firestore().runTransaction(async (t) => {
      const n = ((await t.get(ref)).data() || {}).count || 0;
      if (n < DAILY_LIMIT) t.set(ref, { count: n + 1 });
      return n;
    });
    if (used >= DAILY_LIMIT) return res.status(429).json({ error: "limit" });

    const { image, lang } = req.body || {};
    if (!image || image.length > 6000000) return res.status(400).json({ error: "bad image" });
    const ask = lang === "bn"
      ? "এই ছবিতে ক্যালকুলেটরের যা আছে তা সহজ বাংলায় ব্যাখ্যা করুন এবং ধাপে ধাপে সমাধান দিন।"
      : "Explain what this calculator screen shows and solve it step by step in simple words.";
    const reply = await fetch("https://api.anthropic.com/v1/messages", {
      method: "POST",
      headers: { "content-type": "application/json", "x-api-key": AI_KEY.value(), "anthropic-version": "2023-06-01" },
      body: JSON.stringify({
        model: "claude-sonnet-5-5", max_tokens: 900,
        messages: [{ role: "user", content: [
          { type: "image", source: { type: "base64", media_type: "image/jpeg", data: image } },
          { type: "text", text: ask },
        ] }],
      }),
    });
    const data = await reply.json();
    const text = (data.content || []).filter((c) => c.type === "text").map((c) => c.text).join("\n");
    return res.json({ text });
  } catch (e) {
    return res.status(500).json({ error: "failed" });
  }
});

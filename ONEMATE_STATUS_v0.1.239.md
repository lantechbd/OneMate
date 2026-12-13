# OneMate STATUS v0.1.239 (13 Dec 2026)

## এই ভার্সনে
- **৯১** `gradle.properties`: `onemate.measure=true` ও `onemate.draw=true` (মাপ ও ফ্রি হ্যান্ড/Draw চালু)। `onemate.fonts=false` অপরিবর্তিত। কোড বদল নেই; `measureOn/` ও `drawOn/` এখন কম্পাইল হয়, ARCore (1.50.0) ও ML Kit digital-ink ফেরে।
- যাচাই: `ArMeasure(onUse, onUnsupported)`, `arUnsupported(context)`, `DrawPart(choice, onFound, onStatus)`-এর সই ডাকার জায়গার সাথে মেলে।

## সৎ নোট
- APK বড় হবে (ARCore + ML Kit ink)। Play Data safety-তে ক্যামেরা/ARCore ঘোষণা লাগবে। ম্যানিফেস্টে CAMERA পারমিশন ও `com.google.ar.core optional` আগে থেকেই আছে।
- এই কোড v0.1.196-এর পর কম্পাইল হয়নি; Android Studio-তে এরর এলে লগ দিন, চতুর্থ সংখ্যায় ঠিক করব (0.1.239.1)।
- v0.1.237–238 (নতুন Convert পেজ, ধূসর শব্দ) ফোনে যাচাই বাকি।

## খোলা কাজ
⏳ ৩০, ৩, ৫৩, ৫৬, ৭১ · ❓ ৩৩, ২৪, ৬০ · ⏸ ৯, ৪৪, ৮০ · 🏪 Data safety: ক্যামেরা/ARCore

# OneMate STATUS v0.1.245 (13 Dec 2026)

## এই বিল্ডে
- ভার্সন: 0.1.245, versionCode 370।
- স্ট্যান্ডার্ড পেজ স্টাইল (প্যানেলওয়ালা পেজ: Ohm, LED R, Capacitor, Inductor, Transformer): মান-ঘর উপরে; কীবোর্ড ঘরে চাপলে ওঠে; শেষ ঘরে Next বা "কীবোর্ড বন্ধ" চাপলে নামে; ফলাফল না থাকলে কীবোর্ড খোলা থাকে (GenericToolScreen: keyOpen, panelTool, inputBoxes)।
- নতুন টাইল (Electronics > Parts and codes, Basic): EL97 Capacitor (eng@244), EL98 Inductor (eng@245), EL99 Transformer (eng@246)। Electronics Basic ১৮ → ২১, মোট ৯৬ → ৯৯ (Version0133Test হালনাগাদ)।
- Transformer পেজ (নতুন): TransformerTools.basic (আদর্শ ট্রান্সফরমার: অনুপাত, দুই দিকের কারেন্ট), XfPanel (অন/অফ, ধরন ও VA রেটিং ড্রপডাউন, লাইভ সার্কিট, রিডআউট, সতর্কতা), ৪৯ ধরন (৮ বহুল / ১৪ কম / ২৭ বিরল), ঝুঁকিপূর্ণ ধরন বাদ।
- Capacitor ও Inductor টাইল আগের RC/RL প্যানেল (v0.1.244) ব্যবহার করে।

## এই বিল্ডে নেই (সৎভাবে)
- Diodes, Transistors, ICs, Relays, Switches, Connectors, Timing/Protection, Sensors: স্যাম্পল এখনও দেখানো হয়নি, তাই বানানো হয়নি (১০৮–১১৫)।
- স্ট্যান্ডার্ড স্টাইলের "কোড পড়া" ও "জানা দরকার" আলাদা ভাগ সব পেজে নেই; আছে শুধু যেখানে আগে ছিল।
- Compose এখানে কম্পাইল হয়নি; v0.1.236–245 ফোনে যাচাই হয়নি। এরর এলে লগ দিন → 0.1.245.1।

## খোলা কাজ (নম্বর স্থির)
- ⏳ ছোট: ৩০, ৩, ৫৩
- ⏳ মাঝারি-বড়: ৭১, ৫৬, ১০৮–১১৫
- ⏸ ৯, ৪৪, ৮০ · ✖ ৫৮, ৭৩
- ❓ ফোন-টেস্ট ৩৩, ১০২, ১০৪, ১০৫, ১০৬, ১০৭, ১১৬–১১৮
- 🏪 Data safety-তে ক্যামেরা/ARCore

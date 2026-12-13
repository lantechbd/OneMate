# OneMate STATUS v0.1.236 (13 Dec 2026)

## এই ভার্সনে
- **৮৬/৮২** বড় কিবোর্ডে (সংখ্যার জায়গা) টানলে পেজ চক্রে: Basic → Scientific → Convert → Basic। বামে = পরের, ডানে = আগের। Basic–Scientific ও Convert–Scientific পাতা-উল্টানো অ্যানিমেশনে, Basic–Convert ছোট পেজারে। Scientific থেকে বামে টানলে সরাসরি Convert খোলে (`ConvUi.wantConvert`, FnGrid সেই পেজে শুরু হয়)।
- **৮৭** ১২টা ছোট বাটন ও Convert-এর উপরের অংশে টানা বন্ধ (`userScrollEnabled = false`)। Scientific-এর নিজের পাতা অপরিবর্তিত।
- **৮১** `ConvUi.active` এখন `snapshotFlow` দিয়ে পেজ থামলেই বদলায় (আগে `SideEffect`-এ, তাই বড় কিবোর্ড দেরিতে আসত)।
- **৮৩** পাতা উল্টাতে ডিসপ্লের ৫০% টানলেই হয় (`PageTurn.progress` ভাজক 0.51; আগে ৭০%)। টেস্ট হালনাগাদ।
- **৮৪** শব্দের ক্রম Basic · Scientific · Convert।
- **৮৫** Convert কিবোর্ড: উপরের সারি `in mm ft cm m abc` (৯dp গোল কোণা, 40dp); ডান কলাম ⌫ · CE · / · =; `=` এক ঘর; নিচের বামে AC; × আগের জায়গায়। CE = শেষ অংশ (সংখ্যা/একক/চিহ্ন) মোছে; AC = পুরো লাইন ও ফলাফল সাফ।

## সৎ নোট
- Compose এখানে কম্পাইল/ফোনে পরীক্ষা হয়নি। বদলানো ফাইল: KeyPages.kt, PageFlip.kt, PageTurn.kt, Version0123Test.kt।
- Convert থেকে বামে টানলে Basic-এ (ছোট পেজার, অ্যানিমেশনে পাতা উল্টায় না)।

## খোলা কাজ
⏳ ৩০, ৩, ৫৩, ৫৬, ৭১ · ❓ ৩৩, ২৪, ৬০ · ⏸ ৯, ৪৪, ৮০

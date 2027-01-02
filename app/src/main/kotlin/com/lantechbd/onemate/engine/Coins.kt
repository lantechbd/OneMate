package com.lantechbd.onemate.engine

/** v0.1.454 (samples E1 to E7): one currency. [word] is its short Bangla name (ডলার), [flag] the country code of its flag, [parts] how many small coins make one (0 = none is named). */
class Coin(val code: String, val en: String, val bn: String, val word: String, val flag: String, val landEn: String, val landBn: String, val parts: Int, val partEn: String, val partBn: String)

/** The currencies of the rate list with their names. The first ones are those Bangladeshis need most. */
object Coins {
    // code | English | Bangla | short Bangla | flag | countries | countries in Bangla | parts of one | small coin | small coin in Bangla
    private const val TEXT = """
USD|US Dollar|মার্কিন ডলার|ডলার|us|United States, America|যুক্তরাষ্ট্র, আমেরিকা|100|cents|সেন্ট
BDT|Bangladeshi Taka|বাংলাদেশি টাকা|টাকা|bd|Bangladesh|বাংলাদেশ|100|paisa|পয়সা
SAR|Saudi Riyal|সৌদি রিয়াল|রিয়াল|sa|Saudi Arabia|সৌদি আরব|100|halala|হালালা
AED|UAE Dirham|আমিরাতি দিরহাম|দিরহাম|ae|United Arab Emirates, Dubai|সংযুক্ত আরব আমিরাত, দুবাই|100|fils|ফিলস
MYR|Malaysian Ringgit|মালয়েশীয় রিঙ্গিত|রিঙ্গিত|my|Malaysia|মালয়েশিয়া|100|sen|সেন
QAR|Qatari Riyal|কাতারি রিয়াল|রিয়াল|qa|Qatar|কাতার|100|dirham|দিরহাম
KWD|Kuwaiti Dinar|কুয়েতি দিনার|দিনার|kw|Kuwait|কুয়েত|1000|fils|ফিলস
OMR|Omani Rial|ওমানি রিয়াল|রিয়াল|om|Oman|ওমান|1000|baisa|বাইসা
BHD|Bahraini Dinar|বাহরাইনি দিনার|দিনার|bh|Bahrain|বাহরাইন|1000|fils|ফিলস
SGD|Singapore Dollar|সিঙ্গাপুর ডলার|ডলার|sg|Singapore|সিঙ্গাপুর|100|cents|সেন্ট
EUR|Euro|ইউরো|ইউরো|eu|Europe, Italy, Germany, France, Spain|ইউরোপ, ইতালি, জার্মানি, ফ্রান্স, স্পেন|100|cents|সেন্ট
GBP|British Pound|ব্রিটিশ পাউন্ড|পাউন্ড|gb|United Kingdom, London|যুক্তরাজ্য, লন্ডন|100|pence|পেনি
INR|Indian Rupee|ভারতীয় রুপি|রুপি|in|India|ভারত|100|paise|পয়সা
AUD|Australian Dollar|অস্ট্রেলীয় ডলার|ডলার|au|Australia|অস্ট্রেলিয়া|100|cents|সেন্ট
CAD|Canadian Dollar|কানাডীয় ডলার|ডলার|ca|Canada|কানাডা|100|cents|সেন্ট
JPY|Japanese Yen|জাপানি ইয়েন|ইয়েন|jp|Japan|জাপান|0||
CNY|Chinese Yuan|চীনা ইউয়ান|ইউয়ান|cn|China|চীন|0||
KRW|South Korean Won|দক্ষিণ কোরীয় ওন|ওন|kr|South Korea|দক্ষিণ কোরিয়া|0||
MVR|Maldivian Rufiyaa|মালদ্বীপীয় রুফিয়া|রুফিয়া|mv|Maldives|মালদ্বীপ|0||
MUR|Mauritian Rupee|মরিশীয় রুপি|রুপি|mu|Mauritius|মরিশাস|100|cents|সেন্ট
BND|Brunei Dollar|ব্রুনাই ডলার|ডলার|bn|Brunei|ব্রুনাই|100|cents|সেন্ট
JOD|Jordanian Dinar|জর্ডানি দিনার|দিনার|jo|Jordan|জর্ডান|0||
LBP|Lebanese Pound|লেবাননি পাউন্ড|পাউন্ড|lb|Lebanon|লেবানন|0||
IQD|Iraqi Dinar|ইরাকি দিনার|দিনার|iq|Iraq|ইরাক|0||
LYD|Libyan Dinar|লিবীয় দিনার|দিনার|ly|Libya|লিবিয়া|0||
PKR|Pakistani Rupee|পাকিস্তানি রুপি|রুপি|pk|Pakistan|পাকিস্তান|100|paisa|পয়সা
NPR|Nepalese Rupee|নেপালি রুপি|রুপি|np|Nepal|নেপাল|100|paisa|পয়সা
LKR|Sri Lankan Rupee|শ্রীলঙ্কান রুপি|রুপি|lk|Sri Lanka|শ্রীলঙ্কা|100|cents|সেন্ট
BTN|Bhutanese Ngultrum|ভুটানি গুলট্রাম|গুলট্রাম|bt|Bhutan|ভুটান|0||
MMK|Myanmar Kyat|মিয়ানমারের কিয়াত|কিয়াত|mm|Myanmar|মিয়ানমার|0||
THB|Thai Baht|থাই বাত|বাত|th|Thailand|থাইল্যান্ড|0||
IDR|Indonesian Rupiah|ইন্দোনেশীয় রুপিয়া|রুপিয়া|id|Indonesia|ইন্দোনেশিয়া|0||
PHP|Philippine Peso|ফিলিপাইনের পেসো|পেসো|ph|Philippines|ফিলিপাইন|0||
VND|Vietnamese Dong|ভিয়েতনামি ডং|ডং|vn|Vietnam|ভিয়েতনাম|0||
KHR|Cambodian Riel|কম্বোডীয় রিয়েল|রিয়েল|kh|Cambodia|কম্বোডিয়া|0||
LAK|Lao Kip|লাওসের কিপ|কিপ|la|Laos|লাওস|0||
HKD|Hong Kong Dollar|হংকং ডলার|ডলার|hk|Hong Kong|হংকং|100|cents|সেন্ট
TWD|New Taiwan Dollar|নতুন তাইওয়ান ডলার|ডলার|tw|Taiwan|তাইওয়ান|0||
MOP|Macanese Pataca|ম্যাকাও পাতাকা|পাতাকা|mo|Macau|ম্যাকাও|0||
MNT|Mongolian Tögrög|মঙ্গোলীয় তুগরিক|তুগরিক|mn|Mongolia|মঙ্গোলিয়া|0||
AFN|Afghan Afghani|আফগান আফগানি|আফগানি|af|Afghanistan|আফগানিস্তান|0||
IRR|Iranian Rial|ইরানি রিয়াল|রিয়াল|ir|Iran|ইরান|0||
TRY|Turkish Lira|তুর্কি লিরা|লিরা|tr|Türkiye, Turkey|তুরস্ক|100|kuruş|কুরুশ
ILS|Israeli Shekel|ইসরায়েলি শেকেল|শেকেল|il|Israel, Palestine|ইসরায়েল, ফিলিস্তিন|0||
SYP|Syrian Pound|সিরীয় পাউন্ড|পাউন্ড|sy|Syria|সিরিয়া|0||
YER|Yemeni Rial|ইয়েমেনি রিয়াল|রিয়াল|ye|Yemen|ইয়েমেন|0||
EGP|Egyptian Pound|মিসরীয় পাউন্ড|পাউন্ড|eg|Egypt|মিসর|100|piastres|পিয়াস্ত্র
SDG|Sudanese Pound|সুদানি পাউন্ড|পাউন্ড|sd|Sudan|সুদান|0||
SSP|South Sudanese Pound|দক্ষিণ সুদানি পাউন্ড|পাউন্ড|ss|South Sudan|দক্ষিণ সুদান|0||
TND|Tunisian Dinar|তিউনিসীয় দিনার|দিনার|tn|Tunisia|তিউনিসিয়া|0||
DZD|Algerian Dinar|আলজেরীয় দিনার|দিনার|dz|Algeria|আলজেরিয়া|0||
MAD|Moroccan Dirham|মরোক্কোর দিরহাম|দিরহাম|ma|Morocco|মরক্কো|0||
MRU|Mauritanian Ouguiya|মৌরিতানীয় উগুইয়া|উগুইয়া|mr|Mauritania|মৌরিতানিয়া|0||
CHF|Swiss Franc|সুইস ফ্রাঁ|ফ্রাঁ|ch|Switzerland|সুইজারল্যান্ড|0||
SEK|Swedish Krona|সুইডিশ ক্রোনা|ক্রোনা|se|Sweden|সুইডেন|0||
NOK|Norwegian Krone|নরওয়েজীয় ক্রোন|ক্রোন|no|Norway|নরওয়ে|0||
DKK|Danish Krone|ডেনিশ ক্রোন|ক্রোন|dk|Denmark|ডেনমার্ক|0||
ISK|Icelandic Króna|আইসল্যান্ডীয় ক্রোনা|ক্রোনা|is|Iceland|আইসল্যান্ড|0||
PLN|Polish Zloty|পোলিশ জ্লোটি|জ্লোটি|pl|Poland|পোল্যান্ড|0||
CZK|Czech Koruna|চেক কোরুনা|কোরুনা|cz|Czechia|চেক প্রজাতন্ত্র|0||
HUF|Hungarian Forint|হাঙ্গেরীয় ফোরিন্ট|ফোরিন্ট|hu|Hungary|হাঙ্গেরি|0||
RON|Romanian Leu|রোমানীয় লেউ|লেউ|ro|Romania|রোমানিয়া|0||
BGN|Bulgarian Lev|বুলগেরীয় লেভ|লেভ|bg|Bulgaria|বুলগেরিয়া|0||
RSD|Serbian Dinar|সার্বীয় দিনার|দিনার|rs|Serbia|সার্বিয়া|0||
BAM|Bosnia Mark|বসনিয়ার মার্ক|মার্ক|ba|Bosnia and Herzegovina|বসনিয়া ও হার্জেগোভিনা|0||
MKD|Macedonian Denar|মেসিডোনীয় দিনার|দিনার|mk|North Macedonia|উত্তর মেসিডোনিয়া|0||
ALL|Albanian Lek|আলবেনীয় লেক|লেক|al|Albania|আলবেনিয়া|0||
MDL|Moldovan Leu|মলদোভীয় লেউ|লেউ|md|Moldova|মলদোভা|0||
UAH|Ukrainian Hryvnia|ইউক্রেনীয় রিভনিয়া|রিভনিয়া|ua|Ukraine|ইউক্রেন|0||
RUB|Russian Ruble|রুশ রুবল|রুবল|ru|Russia|রাশিয়া|0||
BYN|Belarusian Ruble|বেলারুশীয় রুবল|রুবল|by|Belarus|বেলারুশ|0||
GEL|Georgian Lari|জর্জীয় লারি|লারি|ge|Georgia|জর্জিয়া|0||
AMD|Armenian Dram|আর্মেনীয় ড্রাম|ড্রাম|am|Armenia|আর্মেনিয়া|0||
AZN|Azerbaijani Manat|আজারবাইজানি মানাত|মানাত|az|Azerbaijan|আজারবাইজান|0||
KZT|Kazakhstani Tenge|কাজাখ টেঙ্গে|টেঙ্গে|kz|Kazakhstan|কাজাখস্তান|0||
KGS|Kyrgyzstani Som|কিরগিজ সোম|সোম|kg|Kyrgyzstan|কিরগিজস্তান|0||
UZS|Uzbekistani Som|উজবেক সোম|সোম|uz|Uzbekistan|উজবেকিস্তান|0||
TJS|Tajikistani Somoni|তাজিক সোমোনি|সোমোনি|tj|Tajikistan|তাজিকিস্তান|0||
TMT|Turkmenistani Manat|তুর্কমেন মানাত|মানাত|tm|Turkmenistan|তুর্কমেনিস্তান|0||
GIP|Gibraltar Pound|জিব্রাল্টার পাউন্ড|পাউন্ড|gi|Gibraltar|জিব্রাল্টার|0||
GGP|Guernsey Pound|গার্নসি পাউন্ড|পাউন্ড|gg|Guernsey|গার্নসি|0||
JEP|Jersey Pound|জার্সি পাউন্ড|পাউন্ড|je|Jersey|জার্সি|0||
IMP|Isle of Man Pound|আইল অব ম্যান পাউন্ড|পাউন্ড|im|Isle of Man|আইল অব ম্যান|0||
FOK|Faroese Króna|ফারো ক্রোনা|ক্রোনা|fo|Faroe Islands|ফারো দ্বীপপুঞ্জ|0||
NZD|New Zealand Dollar|নিউজিল্যান্ড ডলার|ডলার|nz|New Zealand|নিউজিল্যান্ড|100|cents|সেন্ট
FJD|Fijian Dollar|ফিজি ডলার|ডলার|fj|Fiji|ফিজি|0||
PGK|Papua New Guinean Kina|পাপুয়া নিউগিনির কিনা|কিনা|pg|Papua New Guinea|পাপুয়া নিউগিনি|0||
SBD|Solomon Islands Dollar|সলোমন দ্বীপপুঞ্জের ডলার|ডলার|sb|Solomon Islands|সলোমন দ্বীপপুঞ্জ|0||
TOP|Tongan Paʻanga|টোঙ্গার পাআঙ্গা|পাআঙ্গা|to|Tonga|টোঙ্গা|0||
VUV|Vanuatu Vatu|ভানুয়াতুর ভাতু|ভাতু|vu|Vanuatu|ভানুয়াতু|0||
WST|Samoan Tala|সামোয়ার তালা|তালা|ws|Samoa|সামোয়া|0||
KID|Kiribati Dollar|কিরিবাতি ডলার|ডলার|ki|Kiribati|কিরিবাতি|0||
TVD|Tuvaluan Dollar|টুভালু ডলার|ডলার|tv|Tuvalu|টুভালু|0||
XPF|CFP Franc|প্রশান্ত মহাসাগরীয় ফ্রাঁ|ফ্রাঁ|pf|French Polynesia, New Caledonia|ফরাসি পলিনেশিয়া, নিউ ক্যালেডোনিয়া|0||
ZAR|South African Rand|দক্ষিণ আফ্রিকার র‍্যান্ড|র‍্যান্ড|za|South Africa|দক্ষিণ আফ্রিকা|100|cents|সেন্ট
NGN|Nigerian Naira|নাইজেরীয় নায়রা|নায়রা|ng|Nigeria|নাইজেরিয়া|0||
GHS|Ghanaian Cedi|ঘানার সেডি|সেডি|gh|Ghana|ঘানা|0||
KES|Kenyan Shilling|কেনীয় শিলিং|শিলিং|ke|Kenya|কেনিয়া|0||
UGX|Ugandan Shilling|উগান্ডার শিলিং|শিলিং|ug|Uganda|উগান্ডা|0||
TZS|Tanzanian Shilling|তানজানীয় শিলিং|শিলিং|tz|Tanzania|তানজানিয়া|0||
ETB|Ethiopian Birr|ইথিওপীয় বির|বির|et|Ethiopia|ইথিওপিয়া|0||
SOS|Somali Shilling|সোমালি শিলিং|শিলিং|so|Somalia|সোমালিয়া|0||
DJF|Djiboutian Franc|জিবুতির ফ্রাঁ|ফ্রাঁ|dj|Djibouti|জিবুতি|0||
ERN|Eritrean Nakfa|ইরিত্রীয় নাকফা|নাকফা|er|Eritrea|ইরিত্রিয়া|0||
RWF|Rwandan Franc|রুয়ান্ডার ফ্রাঁ|ফ্রাঁ|rw|Rwanda|রুয়ান্ডা|0||
BIF|Burundian Franc|বুরুন্ডির ফ্রাঁ|ফ্রাঁ|bi|Burundi|বুরুন্ডি|0||
CDF|Congolese Franc|কঙ্গোর ফ্রাঁ|ফ্রাঁ|cd|DR Congo|কঙ্গো|0||
AOA|Angolan Kwanza|অ্যাঙ্গোলার কোয়ানজা|কোয়ানজা|ao|Angola|অ্যাঙ্গোলা|0||
ZMW|Zambian Kwacha|জাম্বিয়ার কোয়াচা|কোয়াচা|zm|Zambia|জাম্বিয়া|0||
MWK|Malawian Kwacha|মালাউইয়ের কোয়াচা|কোয়াচা|mw|Malawi|মালাউই|0||
MZN|Mozambican Metical|মোজাম্বিকের মেটিক্যাল|মেটিক্যাল|mz|Mozambique|মোজাম্বিক|0||
MGA|Malagasy Ariary|মাদাগাস্কারের আরিয়ারি|আরিয়ারি|mg|Madagascar|মাদাগাস্কার|0||
BWP|Botswana Pula|বতসোয়ানার পুলা|পুলা|bw|Botswana|বতসোয়ানা|0||
NAD|Namibian Dollar|নামিবীয় ডলার|ডলার|na|Namibia|নামিবিয়া|0||
LSL|Lesotho Loti|লেসোথোর লোটি|লোটি|ls|Lesotho|লেসোথো|0||
SZL|Swazi Lilangeni|এসোয়াতিনির লিলাঙ্গেনি|লিলাঙ্গেনি|sz|Eswatini|এসোয়াতিনি|0||
SCR|Seychellois Rupee|সেশেলসের রুপি|রুপি|sc|Seychelles|সেশেলস|0||
KMF|Comorian Franc|কমোরোসের ফ্রাঁ|ফ্রাঁ|km|Comoros|কমোরোস|0||
GMD|Gambian Dalasi|গাম্বিয়ার ডালাসি|ডালাসি|gm|Gambia|গাম্বিয়া|0||
GNF|Guinean Franc|গিনির ফ্রাঁ|ফ্রাঁ|gn|Guinea|গিনি|0||
SLE|Sierra Leonean Leone|সিয়েরা লিওনের লিওন|লিওন|sl|Sierra Leone|সিয়েরা লিওন|0||
LRD|Liberian Dollar|লাইবেরীয় ডলার|ডলার|lr|Liberia|লাইবেরিয়া|0||
CVE|Cape Verdean Escudo|কেপ ভার্দের এসকুডো|এসকুডো|cv|Cape Verde|কেপ ভার্দে|0||
STN|São Tomé Dobra|সাঁউ তুমির ডোবরা|ডোবরা|st|São Tomé and Príncipe|সাঁউ তুমি ও প্রিঁসিপি|0||
XOF|West African CFA Franc|পশ্চিম আফ্রিকার ফ্রাঁ|ফ্রাঁ|sn|Senegal, Ivory Coast, Mali|সেনেগাল, আইভরি কোস্ট, মালি|0||
XAF|Central African CFA Franc|মধ্য আফ্রিকার ফ্রাঁ|ফ্রাঁ|cm|Cameroon, Gabon, Chad|ক্যামেরুন, গ্যাবন, চাদ|0||
SHP|Saint Helena Pound|সেন্ট হেলেনা পাউন্ড|পাউন্ড|sh|Saint Helena|সেন্ট হেলেনা|0||
ZWG|Zimbabwe Gold|জিম্বাবুয়ের জিগ|জিগ|zw|Zimbabwe|জিম্বাবুয়ে|0||
MXN|Mexican Peso|মেক্সিকান পেসো|পেসো|mx|Mexico|মেক্সিকো|0||
BRL|Brazilian Real|ব্রাজিলীয় রিয়াল|রিয়াল|br|Brazil|ব্রাজিল|0||
ARS|Argentine Peso|আর্জেন্টাইন পেসো|পেসো|ar|Argentina|আর্জেন্টিনা|0||
CLP|Chilean Peso|চিলির পেসো|পেসো|cl|Chile|চিলি|0||
COP|Colombian Peso|কলম্বীয় পেসো|পেসো|co|Colombia|কলম্বিয়া|0||
PEN|Peruvian Sol|পেরুর সোল|সোল|pe|Peru|পেরু|0||
UYU|Uruguayan Peso|উরুগুয়ের পেসো|পেসো|uy|Uruguay|উরুগুয়ে|0||
PYG|Paraguayan Guaraní|প্যারাগুয়ের গুয়ারানি|গুয়ারানি|py|Paraguay|প্যারাগুয়ে|0||
BOB|Bolivian Boliviano|বলিভিয়ার বলিভিয়ানো|বলিভিয়ানো|bo|Bolivia|বলিভিয়া|0||
VES|Venezuelan Bolívar|ভেনেজুয়েলার বলিভার|বলিভার|ve|Venezuela|ভেনেজুয়েলা|0||
GYD|Guyanese Dollar|গায়ানার ডলার|ডলার|gy|Guyana|গায়ানা|0||
SRD|Surinamese Dollar|সুরিনামের ডলার|ডলার|sr|Suriname|সুরিনাম|0||
CRC|Costa Rican Colón|কোস্টারিকার কোলন|কোলন|cr|Costa Rica|কোস্টারিকা|0||
GTQ|Guatemalan Quetzal|গুয়াতেমালার কেটসাল|কেটসাল|gt|Guatemala|গুয়াতেমালা|0||
HNL|Honduran Lempira|হন্ডুরাসের লেম্পিরা|লেম্পিরা|hn|Honduras|হন্ডুরাস|0||
NIO|Nicaraguan Córdoba|নিকারাগুয়ার কর্ডোবা|কর্ডোবা|ni|Nicaragua|নিকারাগুয়া|0||
PAB|Panamanian Balboa|পানামার বালবোয়া|বালবোয়া|pa|Panama|পানামা|0||
BZD|Belize Dollar|বেলিজ ডলার|ডলার|bz|Belize|বেলিজ|0||
CUP|Cuban Peso|কিউবান পেসো|পেসো|cu|Cuba|কিউবা|0||
DOP|Dominican Peso|ডোমিনিকান পেসো|পেসো|do|Dominican Republic|ডোমিনিকান প্রজাতন্ত্র|0||
HTG|Haitian Gourde|হাইতির গুর্দ|গুর্দ|ht|Haiti|হাইতি|0||
JMD|Jamaican Dollar|জ্যামাইকান ডলার|ডলার|jm|Jamaica|জ্যামাইকা|0||
TTD|Trinidad and Tobago Dollar|ত্রিনিদাদ ও টোবাগো ডলার|ডলার|tt|Trinidad and Tobago|ত্রিনিদাদ ও টোবাগো|0||
BBD|Barbadian Dollar|বার্বাডোজ ডলার|ডলার|bb|Barbados|বার্বাডোজ|0||
BSD|Bahamian Dollar|বাহামা ডলার|ডলার|bs|Bahamas|বাহামা|0||
BMD|Bermudian Dollar|বারমুডা ডলার|ডলার|bm|Bermuda|বারমুডা|0||
KYD|Cayman Islands Dollar|কেইম্যান দ্বীপপুঞ্জের ডলার|ডলার|ky|Cayman Islands|কেইম্যান দ্বীপপুঞ্জ|0||
XCD|East Caribbean Dollar|পূর্ব ক্যারিবীয় ডলার|ডলার|ag|Antigua, Saint Lucia, Grenada|অ্যান্টিগা, সেন্ট লুসিয়া, গ্রেনাডা|0||
AWG|Aruban Florin|আরুবার ফ্লোরিন|ফ্লোরিন|aw|Aruba|আরুবা|0||
XCG|Caribbean Guilder|ক্যারিবীয় গিল্ডার|গিল্ডার|cw|Curaçao, Sint Maarten|কুরাসাও, সিন্ট মার্টেন|0||
FKP|Falkland Islands Pound|ফকল্যান্ড দ্বীপপুঞ্জের পাউন্ড|পাউন্ড|fk|Falkland Islands|ফকল্যান্ড দ্বীপপুঞ্জ|0||
"""
    val all: List<Coin> = TEXT.trim().lines().map { l -> l.split('|').let { Coin(it[0], it[1], it[2], it[3], it[4], it[5], it[6], it[7].toInt(), it[8], it[9]) } }
    private val byCode = all.associateBy { it.code }

    /** A currency the table does not know keeps its code as its name. */
    fun of(code: String): Coin = byCode[code] ?: Coin(code, code, code, code, "", "", "", 0, "", "")
    fun has(code: String): Boolean = code in byCode
}

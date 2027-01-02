package com.lantechbd.onemate.ui

/** Short "how to use" texts of the tools (shown by the ? button in the tool header), in English and Bengali. */
internal fun toolHelp(id: String): String = when (id) {
    "equation" -> t(
        "Pick the kind (a quadratic, a cubic, or two, three or four unknowns), type the numbers a, b, c … and the answers show at once. For ax²+bx+c = 0 type a, b and c. Tap an answer to use it in the calculator.",
        "ধরন বেছে নিন (দ্বিঘাত, ত্রিঘাত, বা দুই-তিন-চার অজানা), তারপর a, b, c … সংখ্যাগুলো লিখুন। উত্তর সাথে সাথে দেখাবে। ax²+bx+c = 0 হলে a, b, c লিখুন। উত্তরে ট্যাপ করলে ক্যালকুলেটরে বসবে।",
    )
    "stats" -> t(
        "Type your numbers in the Data tab (a frequency column is optional). The Result tab shows the mean, standard deviation, median and more. The curve kinds need x and y pairs and can estimate a y for an x.",
        "ডেটা ট্যাবে সংখ্যাগুলো লিখুন (ঘনত্ব দেওয়া ঐচ্ছিক)। ফল ট্যাবে গড়, স্ট্যান্ডার্ড ডেভিয়েশন, মধ্যমা ইত্যাদি পাবেন। কার্ভের ধরনগুলোতে x ও y জোড়া লাগে, আর x দিলে y অনুমান করা যায়।",
    )
    "matrix" -> t(
        "Set the size of matrices A, B, C with the + and − buttons and fill the boxes. Pick an operation (add, multiply, determinant, inverse …) and read the answer in the Result tab. \"Save as\" keeps an answer as a new matrix. Sizes go up to 8 × 8; eig gives eigenvalues and eigenvectors, and L/U of LU, Q/R of QR and U/V of SVD split a matrix; σ (SVD) gives singular values, norms and cond X measure the matrix, and X·v = Y solves a system (Y first column).",
        "+ ও − বাটনে A, B, C ম্যাট্রিক্সের আকার ঠিক করে ঘরগুলো পূরণ করুন। তারপর কাজ বেছে নিন (যোগ, গুণ, ডিটারমিন্যান্ট, ইনভার্স …) এবং ফল ট্যাবে উত্তর দেখুন। \"Save as\" দিয়ে উত্তরকে নতুন ম্যাট্রিক্স হিসেবে রাখা যায়। আকার ৮×৮ পর্যন্ত; eig আইগেনমান ও আইগেনভেক্টর দেয়, আর L/U of LU, Q/R of QR ও U/V of SVD ম্যাট্রিক্স ভাঙে; σ (SVD) বিশেষ মান দেয়, norms ও cond X ম্যাট্রিক্স মাপে, আর X·v = Y সমীকরণ-জোট সমাধান করে (Y এর প্রথম কলাম)।",
    )
    "vector" -> t(
        "Type the parts of vectors A and B (2 or 3 numbers each). Pick an operation: dot product, cross product, length, angle, projection and more.",
        "A ও B ভেক্টরের অংশগুলো লিখুন (প্রতিটিতে ২ বা ৩টি সংখ্যা)। তারপর কাজ বেছে নিন: ডট গুণ, ক্রস গুণ, দৈর্ঘ্য, কোণ, প্রজেকশন ইত্যাদি।",
    )
    "complex" -> t(
        "A complex number is a + bi. Type the real part a and the imaginary part b. i is the number whose square is −1. You can add, multiply, raise to a power, find roots, and turn polar r∠θ into a + bi.",
        "জটিল সংখ্যা মানে a + bi। a হলো বাস্তব অংশ, b কাল্পনিক অংশ। i এমন সংখ্যা যার বর্গ −১। যোগ, গুণ, ঘাত, মূল বের করা এবং পোলার r∠θ থেকে a + bi করা যায়।",
    )
    "function" -> t(
        "Type an expression using X with the keys (for example X²+3X). Σ and Π add or multiply it over a range, ∫ finds the area under it, d/dx the slope, SOLVE finds X for an equation, CALC puts values in, TABLE lists values, VERIFY says if a statement is true. Press = to see the Result tab.",
        "কিপ্যাড দিয়ে X সহ একটা রাশি লিখুন (যেমন X²+3X)। Σ ও Π একটা সীমার মধ্যে যোগ বা গুণ করে, ∫ ক্ষেত্রফল, d/dx ঢাল বের করে, SOLVE সমীকরণের X খোঁজে, CALC মান বসিয়ে হিসাব করে, TABLE মানের তালিকা দেয়, VERIFY কথাটা সত্য কিনা বলে। = চাপলে ফল ট্যাবে যাবে।",
    )
    "basen" -> t(
        "Type a number in the chosen base (DEC, HEX, BIN or OCT) and see it in all four at once. Pick an operation like AND, OR, XOR, NOT or shift to work on bits. Numbers are 32 bits.",
        "বেছে নেওয়া বেসে (DEC, HEX, BIN, OCT) সংখ্যা লিখুন, চারটাতেই একসাথে দেখাবে। AND, OR, XOR, NOT বা শিফট বেছে বিটের কাজ করুন। সংখ্যা ৩২ বিটের।",
    )
    "distribution" -> t(
        "Normal: σ is the spread and μ the middle. PD gives the height of the curve at one point, CD gives the chance between two limits, Inv Normal gives the x for a chance. Binomial and Poisson count how often something happens.",
        "নরমাল: σ ছড়ানো আর μ মাঝখান। PD একটা বিন্দুতে রেখার উচ্চতা দেয়, CD দুই সীমার মধ্যে সম্ভাবনা দেয়, Inv Normal সম্ভাবনা থেকে x দেয়। Binomial ও Poisson কোনো কিছু কতবার ঘটে তা গোনে।",
    )
    "number" -> t(
        "Handy number helpers: prime factors, ratio (a:b = c:x), quotient and remainder, fractions and percentages. Pick one and type the numbers.",
        "কাজের সংখ্যা-টুল: মৌলিক উৎপাদক, অনুপাত (a:b = c:x), ভাগফল ও ভাগশেষ, ভগ্নাংশ ও শতকরা। একটা বেছে সংখ্যা লিখুন।",
    )
    "inequality" -> t(
        "Type the numbers of the expression (degree 2, 3 or 4, for example ax²+bx+c) and pick > < ≥ ≤. The answer tells which x make it true, written as ranges such as x < −1 or x > 3.",
        "রাশির সংখ্যাগুলো লিখুন (ঘাত ২, ৩ বা ৪, যেমন ax²+bx+c) এবং > < ≥ ≤ বেছে নিন। উত্তরে বলে দেবে কোন x এর জন্য কথাটা সত্য, রেঞ্জ আকারে, যেমন x < −১ বা x > ৩।",
    )
    "convert" -> t(
        "Choose the topic and the measure from the two menus, pick a unit in each row and type the number; the answer comes at once. The round arrow turns the two units round, and the last choices are remembered. All units shows one number in every unit of the measure, and a tap on a line copies it. Add · subtract and Multiply · divide at the end of the topics work with two measures. Bigha and katha differ from area to area; the size used is written on the page.",
        "দুটি তালিকা থেকে বিষয় ও মাপ বেছে নিন, প্রতি সারিতে একক ঠিক করে সংখ্যা লিখুন; উত্তর সঙ্গে সঙ্গে আসে। গোল তীরে দুই একক অদলবদল হয়, আর শেষবারের বাছাই মনে থাকে। \"সব এককে\" একই মান সব এককে দেখায়; লাইনে চাপলে কপি হয়। বিষয়ের তালিকার শেষে আছে যোগ-বিয়োগ ও গুণ-ভাগ। বিঘা ও কাঠার মাপ এলাকাভেদে আলাদা; কোন মাপ ধরা হয়েছে তা পেজে লেখা থাকে।",
    )
    "quartic" -> t(
        "Solves ax⁴+bx³+cx²+dx+e = 0. Type the five numbers; all four roots are shown (i marks an imaginary root).",
        "ax⁴+bx³+cx²+dx+e = 0 সমাধান করে। পাঁচটা সংখ্যা লিখুন; চারটা মূলই দেখাবে (i মানে কাল্পনিক মূল)।",
    )
    "sheet" -> t(
        "Tap a cell, then type a number or a formula such as A1+B2 or SUM(A1:A5). The letter keys A–E name the columns. SUM, AVG, MIN, MAX and CNT work on a range. \"Use\" sends the chosen cell to the calculator.",
        "একটা ঘরে ট্যাপ করে সংখ্যা বা সূত্র লিখুন, যেমন A1+B2 বা SUM(A1:A5)। A–E কী কলামের নাম। SUM, AVG, MIN, MAX, CNT একটা রেঞ্জে কাজ করে। \"নিন\" চাপলে নির্বাচিত ঘরের মান ক্যালকুলেটরে যায়।",
    )
    "qr" -> t(
        "Make: choose what the code is for from the menu and fill the boxes; the picture changes while you type. Design: dots, eyes, colours, the picture in the middle, frame, size and how much damage the code can bear. Print: many stickers on one A4 page, or a different code for every line of a list. My QR: the codes and designs you saved. The app reads its own picture and says whether a phone can read it. Codes are made on this phone and never expire.",
        "তৈরি: তালিকা থেকে বেছে নিন কিসের QR, তারপর ঘরগুলো পূরণ করুন; লেখার সঙ্গে সঙ্গে ছবি বদলায়। ডিজাইন: বিন্দু, চোখ, রং, মাঝের ছবি, ফ্রেম, মাপ ও কতটা নষ্ট হলেও পড়া যাবে। ছাপা: এক A4 পাতায় অনেক স্টিকার, বা তালিকার প্রতি লাইনে আলাদা QR। আমার QR: সেভ করা কোড ও ডিজাইন। অ্যাপ নিজে ছবিটা পড়ে দেখে, ফোনে পড়া যাবে কি না বলে দেয়। কোড এই ফোনেই তৈরি হয়, মেয়াদ শেষ হয় না।",
    )
    "graph" -> t(
        "Type up to three functions of X in the Functions tab and press Graph. Drag to move, pinch (or + and −) to zoom, tap to read values. Root, Min and Max search the chosen function (Y1, Y2 or Y3) in the window; Y1∩Y2 finds where two graphs cross. Tap a found number to use it. The chips above the boxes switch to polar r(θ), parametric x(t), y(t), implicit f(x, y) = 0 and a 3D surface z = f(x, y) (drag to turn). A − / A + change the letter A inside the functions; Area measures between Y1 and Y2; The θ/t key changes how far the polar angle or the parameter t runs. Shade colours it (for an implicit f(x, y) it colours where f < 0).",
        "ফাংশন ট্যাবে X এর তিনটা পর্যন্ত ফাংশন লিখে Graph চাপুন। আঙুলে টেনে সরান, দুই আঙুলে (বা + ও −) জুম করুন, ট্যাপ করে মান দেখুন। Root, Min, Max উইন্ডোতে বেছে নেওয়া ফাংশনে (Y1, Y2, Y3) খোঁজে; Y1∩Y2 দুই গ্রাফ যেখানে কাটে সেটা দেয়। পাওয়া সংখ্যায় ট্যাপ করলে ক্যালকুলেটরে বসবে। বাক্সের উপরের চিপে পোলার r(θ), প্যারামেট্রিক x(t), y(t), ইমপ্লিসিট f(x, y) = 0 ও ৩D পৃষ্ঠ z = f(x, y) (টেনে ঘোরান) বেছে নেওয়া যায়। A − / A + ফাংশনের ভেতরের A বদলায়; Area Y1 ও Y2 এর মাঝের মাপ দেয়; θ/t কী পোলার কোণ বা প্যারামিটার t কতদূর যাবে তা বদলায়। Shade রং করে (ইমপ্লিসিটে f < 0 অংশ)।",
    )
    "cas" -> t(
        "Type an expression of X and pick a chip. Simplify expands and tidies, Factor splits a polynomial, d/dx and ∫dx give exact derivatives and integrals, Solve finds the roots, Laplace transforms to s, Taylor needs a (the centre) and n (the order), Limit needs the number X goes to (or +∞ / −∞). ODE solves Y′ = f(X, Y) numerically from a start point; Sequence builds terms from X = n and Y = the previous term. Press = to compute. More chips: ∫ a→b (definite integral), Partial fr., Arc length, Volume, Between (area between two curves), System (two nonlinear equations), Gradient, Double ∫, GCD·LCM of polynomials, System 3 (three equations in X, Y and A), Sym matrix (2×2 or 3×3 with letters A B C D), Σ and Π (end n gives a formula), ODE y′ and y″ (exact solutions), Fourier (series coefficients) and Z-trans. With the letter keys A B C D, Solve gives a formula for a·X²+b·X+c.",
        "X এর একটা রাশি লিখে চিপ বেছে নিন। Simplify রাশি খুলে সরল করে, Factor বহুপদীকে উৎপাদকে ভাঙে, d/dx ও ∫dx সঠিক অন্তরজ ও যোজন দেয়, Solve মূল বের করে, Laplace এটাকে s এ রূপান্তর করে, Taylor এ a (কেন্দ্র) ও n (ঘাত) লাগে, Limit এ X যে সংখ্যার দিকে যায় (বা +∞ / −∞) লাগে। ODE শুরুর বিন্দু থেকে Y′ = f(X, Y) সংখ্যায় সমাধান করে; Sequence এ X = n ও Y = আগের পদ থেকে পদ তৈরি হয়। = চাপলে হিসাব হয়। আরও চিপ: ∫ a→b (নির্দিষ্ট যোজন), Partial fr. (আংশিক ভগ্নাংশ), Arc length (চাপের দৈর্ঘ্য), Volume (আয়তন), Between (দুই রেখার মাঝের ক্ষেত্র), System (দুই অরৈখিক সমীকরণ), Gradient, Double ∫ (দ্বি-যোজন), বহুপদীর GCD·LCM, System 3 (X, Y ও A-তে তিনটি সমীকরণ), Sym matrix (A B C D অক্ষরসহ ২×২/৩×৩), Σ ও Π (শেষ সীমায় n দিলে সূত্র), ODE y′ ও y″ (সঠিক সমাধান), Fourier (শ্রেণির সহগ) ও Z-trans.। A B C D অক্ষর-কী দিয়ে Solve-এ a·X²+b·X+c এর সূত্র পাওয়া যায়।",
    )
    "program" -> t(
        "Write a short program, one statement per line: A=3+2, Disp A, For I=1 To 10 … Next, While A<100 … End, If A>5 Then … Else … End. Disp \"text\" prints words. Variables are the letters A–Z except C, E, G, P, R. Press Run. More: Input A (values typed in the Inputs box), lists L[I]=…, own functions Def F(X,Y)=…, procedures Proc NAME … EndProc with Call NAME, jumps Lbl NAME and Goto NAME, and three save slots.",
        "ছোট প্রোগ্রাম লিখুন, প্রতি লাইনে একটা নির্দেশ: A=3+2, Disp A, For I=1 To 10 … Next, While A<100 … End, If A>5 Then … Else … End। Disp \"লেখা\" কথা ছাপে। ভ্যারিয়েবল হলো A–Z, তবে C, E, G, P, R বাদে। Run চাপুন। আরও: Input A (Inputs ঘরে লেখা মান), তালিকা L[I]=…, নিজের ফাংশন Def F(X,Y)=…, প্রসিডিউর Proc NAME … EndProc ও Call NAME, লাফ Lbl NAME ও Goto NAME, এবং তিনটি সেভ স্লট।",
    )
    "finance" -> t(
        "FV, PV, PMT, N and I% are the time-value-of-money set: fill in what you know and the tool finds the one in its name (payments at the end of each period, money you pay is negative). Simple and Compound give interest, Loan gives the payment and the balance after k payments, NPV and IRR work on a list of cash flows, and the last chips give depreciation and selling price.",
        "FV, PV, PMT, N, I% হলো টাকার সময়মূল্যের সেট: যা জানেন তা দিন, নামের জিনিসটা বের হবে (কিস্তি প্রতি সময়ের শেষে, যা দেন তা ঋণাত্মক)। Simple ও Compound সুদ দেয়, Loan কিস্তি ও k কিস্তির পর বাকি দেয়, NPV ও IRR নগদ প্রবাহের তালিকায় কাজ করে, শেষের চিপগুলো ক্ষয় ও বিক্রয়মূল্য দেয়।",
    )
    "statsplus" -> t(
        "More statistics: t, χ² and F distributions with their inverses, geometric, negative binomial and hypergeometric chances, z and t tests of a mean, a two-sample t test, a χ² test and confidence intervals. A small p (below 0.05) means the result is unlikely by chance.",
        "আরও পরিসংখ্যান: t, χ², F বন্টন ও তাদের বিপরীত, জ্যামিতিক, ঋণাত্মক দ্বিপদী ও অতিজ্যামিতিক সম্ভাবনা, গড়ের z ও t পরীক্ষা, দুই নমুনার t পরীক্ষা, χ² পরীক্ষা এবং আস্থার ব্যবধি। p ছোট (০.০৫ এর কম) হলে ফলটা দৈবভাবে হওয়ার সম্ভাবনা কম।",
    )
    "geometry" -> t(
        "Triangles from three sides, two sides and an angle, or two angles and a side (angles in degrees), circle, sector, regular polygon, two or three points on a plane, and sphere, cylinder, cone and box.",
        "তিন বাহু, দুই বাহু ও কোণ, বা দুই কোণ ও বাহু থেকে ত্রিভুজ (কোণ ডিগ্রিতে), বৃত্ত, বৃত্তকলা, সুষম বহুভুজ, সমতলে দুই বা তিন বিন্দু এবং গোলক, চোঙ, শঙ্কু ও আয়তঘন।",
    )
    "date" -> t(
        "Type each date as day, month and year in separate boxes. Gives the days between two dates, a date after adding days, the weekday of a date, and an age in years, months and days.",
        "প্রতিটি তারিখ আলাদা ঘরে দিন, মাস ও বছর হিসেবে লিখুন। দুই তারিখের মধ্যে কত দিন, দিন যোগ করলে কোন তারিখ, তারিখটা কোন বার এবং বছর-মাস-দিনে বয়স দেয়।",
    )
    "poly" -> t(
        "Roots of an equation of degree 2 to 8: type the numbers from the highest power down. Real and complex roots are both shown. Eigen 2×2 gives the eigenvalues and eigenvectors of a 2×2 matrix.",
        "২ থেকে ৮ ঘাতের সমীকরণের মূল: সবচেয়ে বড় ঘাত থেকে সংখ্যাগুলো লিখুন। বাস্তব ও জটিল দুই ধরনের মূলই দেখায়। Eigen 2×2 একটা ২×২ ম্যাট্রিক্সের আইগেনমান ও আইগেনভেক্টর দেয়।",
    )
    "funcs" -> t(
        "Save your own formula of X as ƒ1 to ƒ7 (for example X^2+1). Afterwards write ƒ1(3) in the calculator like any other function; the keys are on the Variables page.",
        "X এর নিজের সূত্র (যেমন X^2+1) ƒ1 থেকে ƒ7 হিসেবে সেভ করুন। পরে ক্যালকুলেটরে অন্য ফাংশনের মতো ƒ1(3) লিখুন; কী-গুলো Variables পাতায়।",
    )
    "numth" -> t(
        "Modular power and inverse, Euler's φ with the prime factors, nPr and nCr with a row of Pascal's triangle, and GCD / LCM of whole numbers.",
        "মডুলার ঘাত ও বিপরীত, মৌলিক উৎপাদকসহ অয়লারের φ, nPr ও nCr (সাথে পাস্কাল ত্রিভুজের সারি), এবং পূর্ণসংখ্যার গ.সা.গু / ল.সা.গু।",
    )
    "eng" -> t(
        "Formulas for electrical work (Ohm, AC power, resistors, RC, reactance, colour code), mechanical work (beam, shaft power, gears, stress) and civil work (concrete, rebar, slope, Manning flow), and everyday electrical sizing (current from kW, cable size, voltage drop, MCB, house load, bill, IPS/UPS backup, solar, motor, PF capacitor, generator, AWG), and electronics (SMD, capacitor and inductor codes, E-series values, 555 timer, op-amp gain, LM317, Zener resistor, AWG and SWG sizes, connector pinouts), mechanical shop work (metal weight, belt and chain drives, spring, bolt torque, thread, speed and feed, bolt circle, fits, cylinders, pipe flow, AC size) and building quantities (irregular land, feet and inches, bricks, plaster, concrete members, tiles, paint, cut and fill, water tank, stairs, bar cutting, shuttering, house cost). Quantities use common site rules of thumb that each note states. Cable answers come from the voltage drop only, so check the cable maker's current rating as well. Fill every box and press the answer.",
        "বৈদ্যুতিক (ওম, এসি ক্ষমতা, রোধ, RC, রি-অ্যাকট্যান্স, রঙ কোড), যান্ত্রিক (বিম, শ্যাফট ক্ষমতা, গিয়ার, পীড়ন) ও পূর্ত (কংক্রিট, রড, ঢাল, ম্যানিং প্রবাহ) কাজের সূত্র, আর রোজকার বৈদ্যুতিক হিসাব (kW থেকে কারেন্ট, তারের সাইজ, ভোল্টেজ ড্রপ, MCB, বাড়ির লোড, বিল, IPS/UPS ব্যাকআপ, সোলার, মোটর, PF ক্যাপাসিটর, জেনারেটর, AWG), আর ইলেকট্রনিক্স (SMD, ক্যাপাসিটর ও ইন্ডাক্টর কোড, E-সিরিজ মান, 555 টাইমার, Op-amp গেইন, LM317, জেনার রোধ, AWG ও SWG সাইজ, কানেক্টর পিনআউট), ওয়ার্কশপের হিসাব (ধাতুর ওজন, বেল্ট ও চেইন ড্রাইভ, স্প্রিং, বোল্ট টর্ক, থ্রেড, স্পিড ও ফিড, বোল্ট সার্কেল, ফিট, সিলিন্ডার, পাইপ প্রবাহ, এসির সাইজ) ও নির্মাণের পরিমাণ (অনিয়মিত জমি, ফুট-ইঞ্চি, ইট, প্লাস্টার, কংক্রিটের সদস্য, টাইলস, রঙ, কাটা-ভরাট, পানির ট্যাংক, সিঁড়ি, রড কাটা, শাটারিং, বাড়ির খরচ)। পরিমাণের হিসাব সাইটের প্রচলিত মোটামুটি নিয়মে, প্রতিটির নোটে লেখা আছে। তারের উত্তর শুধু ভোল্টেজ ড্রপ থেকে আসে, তাই তার-প্রস্তুতকারকের কারেন্ট রেটিংও মিলিয়ে নিন। সব ঘর পূরণ করে উত্তর চাপুন।",
    )
    "agri" -> t(
        "Farm calculators: land units, seed, plants, fertiliser, irrigation, spraying, animals, poultry, fish, machines, storage, costs, garden, timber and greenhouse. Pick a chip, fill every box and the answer shows; type 0 in a box you do not need. Where a box says unit, 1 is decimal, 2 bigha (33 decimal), 3 acre and 4 hectare. Many answers use field rules of thumb, which the note under the answer names; put in your own local figure when you have one, and follow the label of any pesticide.",
        "খামারের হিসাব: জমির একক, বীজ, গাছ, সার, সেচ, স্প্রে, গবাদিপশু, পোল্ট্রি, মাছ, যন্ত্র, সংরক্ষণ, খরচ, বাগান, কাঠ ও গ্রিনহাউস। চিপ বাছুন, সব ঘর পূরণ করলেই উত্তর আসবে; যে ঘর লাগবে না সেখানে 0 লিখুন। যেখানে unit লেখা, ১ শতাংশ, ২ বিঘা (৩৩ শতাংশ), ৩ একর, ৪ হেক্টর। অনেক উত্তর মাঠের প্রচলিত মোটামুটি নিয়মে, উত্তরের নিচের নোটে তা লেখা থাকে; নিজের এলাকার মান জানা থাকলে সেটা বসান, আর যেকোনো কীটনাশকে লেবেলের নির্দেশ মানুন।",
    )
    "elec" -> t(
        "Advanced electrical calculators: circuit theorems, RLC and transients, harmonics, motors and starters, drives, transformer tests and rewinding, fault current, earthing, protection, lighting, solar strings, batteries, EV charging, per unit, load flow and more. Pick a chip and fill every box; type 0 in a box you do not need. Protection, earthing, fault and arc-flash answers are first estimates for study and early sizing. The local wiring regulations, the maker's tables and a qualified engineer decide the final values.",
        "ইলেকট্রিক্যালের অ্যাডভান্সড হিসাব: সার্কিট থিওরেম, RLC ও ট্রানজিয়েন্ট, হারমোনিক, মোটর ও স্টার্টার, ড্রাইভ, ট্রান্সফরমার টেস্ট ও রিওয়াইন্ডিং, ফল্ট কারেন্ট, আর্থিং, প্রোটেকশন, আলোর নকশা, সোলার স্ট্রিং, ব্যাটারি, ইভি চার্জিং, পার ইউনিট, লোড ফ্লো ইত্যাদি। চিপ বাছুন, সব ঘর পূরণ করুন; যে ঘর লাগবে না সেখানে 0 লিখুন। প্রোটেকশন, আর্থিং, ফল্ট ও আর্ক-ফ্ল্যাশের উত্তর শেখা ও প্রাথমিক সাইজিংয়ের জন্য অনুমান মাত্র। চূড়ান্ত মান ঠিক করবে স্থানীয় ওয়্যারিং বিধি, প্রস্তুতকারকের টেবিল ও যোগ্য প্রকৌশলী।",
    )
    "oled" -> t(
        "Choose a picture and get the C array for a small monochrome display. Pick the display size, the light limit (pixels brighter than it are lit), invert, and the byte order: Pages for SSD1306 and SH1106 chips, Rows for Adafruit drawBitmap or XBM. The picture is fitted inside the display and kept in shape. Tap Copy and paste it into your sketch. The picture never leaves this phone.",
        "একটি ছবি বেছে ছোট সাদা-কালো ডিসপ্লের C অ্যারে পান। ডিসপ্লের মাপ, আলোর সীমা (এর চেয়ে উজ্জ্বল পিক্সেল জ্বলে), উল্টো, ও বাইটের ক্রম বাছুন: SSD1306/SH1106 চিপের জন্য পেজ, Adafruit drawBitmap বা XBM-এর জন্য সারি। ছবি ডিসপ্লের ভেতরে আকার ঠিক রেখে বসে। কপি চেপে স্কেচে পেস্ট করুন। ছবি এই ফোনের বাইরে যায় না।",
    )
    "algoanim" -> t(
        "Watch a sorting method work. Choose bubble, selection, insertion, quick or merge sort and the number of bars, then press play, or step one move at a time. Amber bars are the two being compared or swapped. The counters show how many comparisons and moves it needed, so the methods can be compared on the same bars.",
        "সাজানোর পদ্ধতি চলতে দেখুন। বাবল, সিলেকশন, ইনসারশন, কুইক বা মার্জ এবং বারের সংখ্যা বেছে প্লে চাপুন, বা এক ধাপ করে এগোন। অ্যাম্বার বার দুটি তুলনা বা বদল হচ্ছে। কাউন্টারে কত তুলনা ও বদল লাগল দেখা যায়, তাই একই বারে পদ্ধতিগুলোর তুলনা চলে।",
    )
    "netlab" -> t(
        "Three checks you start by hand. API test sends one request (GET, HEAD, POST, PUT or DELETE) to the address you type and shows the status, time, headers and the start of the answer; redirects are shown, not followed. DNS finds the IP addresses of a name. SSL shows the certificate a server presents and whether this phone trusts it and the name matches. Only what you type goes to the address you type, and nothing is kept.",
        "তিনটি পরীক্ষা, আপনি নিজে চালান। API টেস্ট আপনার লেখা ঠিকানায় একটি অনুরোধ (GET, HEAD, POST, PUT বা DELETE) পাঠিয়ে স্ট্যাটাস, সময়, হেডার ও উত্তরের শুরু দেখায়; রিডাইরেক্ট দেখানো হয়, অনুসরণ করা হয় না। DNS নামের IP ঠিকানা খোঁজে। SSL সার্ভারের সার্টিফিকেট দেখায়, এবং ফোন সেটি বিশ্বাস করে ও নাম মেলে কি না জানায়। শুধু আপনার লেখা জিনিস আপনার লেখা ঠিকানায় যায়, কিছু রাখা হয় না।",
    )
    "devinfo" -> t(
        "The facts this phone gives to any app without a permission: model, Android version and patch, processor type, memory, storage, screen size and density, refresh rate, language and battery. No serial number, IMEI or advertising ID is read, and nothing is sent anywhere. Tap a line to copy it.",
        "যেসব তথ্য ফোন যেকোনো অ্যাপকে অনুমতি ছাড়াই দেয়: মডেল, অ্যান্ড্রয়েড সংস্করণ ও প্যাচ, প্রসেসরের ধরন, মেমোরি, স্টোরেজ, স্ক্রিনের মাপ ও ঘনত্ব, রিফ্রেশ রেট, ভাষা ও ব্যাটারি। সিরিয়াল নম্বর, IMEI বা বিজ্ঞাপন আইডি পড়া হয় না, কিছু কোথাও পাঠানোও হয় না। কপি করতে লাইনে ট্যাপ করুন।",
    )
    "flashquiz" -> t(
        "Revision cards for medical formulas, score parts and usual adult reference ranges. Flashcards: tap a card to turn it over, then Next. Quiz: pick one of four answers and your score shows at the top. Ranges differ between laboratories; this is for revision only, not for decisions about a patient.",
        "মেডিকেল সূত্র, স্কোরের অংশ ও প্রাপ্তবয়স্কের সাধারণ রেফারেন্স মানের রিভিশন কার্ড। ফ্ল্যাশকার্ড: কার্ডে চাপ দিলে উল্টে উত্তর দেখাবে, তারপর পরেরটা। কুইজ: চারটির একটি উত্তর বাছুন, স্কোর ওপরে দেখাবে। ল্যাবভেদে মান আলাদা হতে পারে; এটি শুধু রিভিশনের জন্য, রোগীর সিদ্ধান্তের জন্য নয়।",
    )
    "tapcount" -> t(
        "Tap the round button once for every heartbeat (or every breath). The rate a minute shows from the second tap and gets steadier the longer you tap. A pause of more than ten seconds starts a new count. This is a counting aid only, not a medical device and not a diagnosis.",
        "প্রতিটি হৃদস্পন্দনে (বা প্রতিটি শ্বাসে) গোল বোতামটা একবার চাপুন। দ্বিতীয় চাপ থেকেই প্রতি মিনিটের হার দেখাবে, যত বেশি চাপবেন তত স্থির হবে। দশ সেকেন্ডের বেশি থামলে নতুন গণনা শুরু হয়। এটা শুধু গোনার সহায়ক, মেডিকেল যন্ত্র নয়, রোগ নির্ণয়ও নয়।",
    )
    "elcn" -> t(
        "Advanced electronics calculators: transistor and MOSFET switches, comparators and op-amps, filters, oscillators, power supplies and converters, heatsinks, PCB traces, vias, impedance and spacing, radio (dB, antennas, matching, link budget), logic minimising, ADC, timers, buses, sensors, motors, audio, noise, tolerance, reliability, signal integrity and more. Pick a chip and fill every box; type 0 in a box you do not need. These are first design estimates from textbook formulas and rules of thumb; the datasheet of the real part and a measurement decide. Mains circuits can kill: never build the capacitor-dropper supply unless you know how to work safely on live circuits.",
        "ইলেকট্রনিক্সের অ্যাডভান্সড হিসাব: ট্রানজিস্টর ও MOSFET সুইচ, কম্পারেটর ও Op-amp, ফিল্টার, অসিলেটর, পাওয়ার সাপ্লাই ও কনভার্টার, হিটসিংক, PCB ট্রেস, ভায়া, ইম্পিড্যান্স ও দূরত্ব, রেডিও (dB, অ্যান্টেনা, ম্যাচিং, লিংক বাজেট), লজিক সরলীকরণ, ADC, টাইমার, বাস, সেন্সর, মোটর, অডিও, নয়েজ, টলারেন্স, নির্ভরযোগ্যতা, সিগন্যাল ইন্টেগ্রিটি ইত্যাদি। চিপ বাছুন, সব ঘর পূরণ করুন; যে ঘর লাগবে না সেখানে 0 লিখুন। এগুলো পাঠ্যবইয়ের সূত্র ও প্রচলিত নিয়মে প্রাথমিক ডিজাইন-অনুমান; আসল পার্টের ডেটাশিট ও মাপই চূড়ান্ত। মেইন লাইনের সার্কিট প্রাণঘাতী: লাইভ সার্কিটে নিরাপদে কাজ করতে না জানলে ক্যাপাসিটর-ড্রপার সাপ্লাই বানাবেন না।",
    )
    "med" -> t(
        "Medical formulas and scores for students and health workers: BMI, calories, normal values, MAP and QTc, eGFR, HbA1c and LDL, lab units, GCS, qSOFA, NEWS2, SOFA, due date, Bishop, APGAR, child growth, dengue warning signs and MUAC. This is a reference and a learning aid only. It does not diagnose, treat or replace a doctor; check every result against the patient and local guidelines. In an emergency go to a hospital. To keep a result, open its picture panel and save it as PDF or an image; no name or personal detail of a patient is asked for or added.",
        "ছাত্র ও স্বাস্থ্যকর্মীদের জন্য মেডিকেল সূত্র ও স্কোর: BMI, ক্যালরি, স্বাভাবিক মান, MAP ও QTc, eGFR, HbA1c ও LDL, ল্যাব একক, GCS, qSOFA, NEWS2, SOFA, প্রসবের তারিখ, Bishop, APGAR, শিশুর বৃদ্ধি, ডেঙ্গুর বিপদচিহ্ন ও MUAC। এটা শুধু রেফারেন্স ও শেখার সহায়ক। এটা রোগ নির্ণয় বা চিকিৎসা করে না, ডাক্তারের বিকল্পও নয়; প্রতিটি ফল রোগী ও স্থানীয় নির্দেশিকার সাথে মিলিয়ে নিন। জরুরি অবস্থায় হাসপাতালে যান। ফলাফল রাখতে ছবির প্যানেল খুলে PDF বা ছবি হিসেবে সেভ করুন; রোগীর নাম বা ব্যক্তিগত তথ্য চাওয়া বা যোগ করা হয় না।",
    )
    "prog" -> t(
        "Number tools for programmers: the bits of a number, shifts and rotations, masks, IPv4 subnets, Unix time both ways, and RGB or HSL colours. Type whole numbers; bits is 8, 16, 32 or 64. Text tools (UTF-8, Base64, hashes, hex colours) are on their own page in the Programmer list.",
        "প্রোগ্রামারদের সংখ্যার টুল: সংখ্যার বিট, শিফট ও রোটেট, মাস্ক, IPv4 সাবনেট, Unix সময় দুই দিকেই, আর RGB বা HSL রং। পূর্ণসংখ্যা লিখুন; bits হবে ৮, ১৬, ৩২ বা ৬৪। লেখার টুল (UTF-8, Base64, হ্যাশ, হেক্স রং) প্রোগ্রামার তালিকায় আলাদা পাতায়।",
    )
    "progtext" -> t(
        "Type or paste text with the phone's keyboard and the answer shows under it; tap an answer to copy it. Text to codes and back, Base64, hex and URL encoding and decoding, hashes (CRC-32, MD5, SHA-1, SHA-256, SHA-512) and hex colours. Everything is worked out on this phone; the text is not sent anywhere and is not kept in the history.",
        "ফোনের কিবোর্ড দিয়ে লিখুন বা পেস্ট করুন, নিচে উত্তর আসবে; উত্তরে ট্যাপ করলে কপি হবে। লেখা থেকে কোড ও উল্টো, Base64, হেক্স ও URL এনকোড-ডিকোড, হ্যাশ (CRC-32, MD5, SHA-1, SHA-256, SHA-512) ও হেক্স রং। সব হিসাব এই ফোনেই হয়; লেখা কোথাও পাঠানো হয় না, হিস্ট্রিতেও থাকে না।",
    )
    "calc" -> t(
        "CALC works the expression you typed with letters (A B D F X Y), for example A×X+B. Type a value for each letter and the answer shows at once; change a value to try again. Tap the answer to keep the values in the letters.",
        "CALC আপনার লেখা রাশিটা (যেমন A×X+B) অক্ষর (A B D F X Y) সহ হিসাব করে। প্রতিটি অক্ষরের মান লিখলেই উত্তর দেখাবে; মান বদলে আবার দেখতে পারবেন। উত্তরে ট্যাপ করলে মানগুলো অক্ষরে জমা হবে।",
    )
    "solvex" -> t(
        "SOLVE finds the value of a letter that makes your equation true, for example X²−4=0 (use the = key). The first box is a start value for the unknown; the answer is the root nearest to it, and other roots are listed too. Without an equals sign the expression is solved for zero. Tap an answer to keep it in the letter.",
        "SOLVE এমন একটা মান বের করে যাতে আপনার সমীকরণ (যেমন X²−4=0; = কী ব্যবহার করুন) ঠিক হয়। প্রথম ঘরে অজানার শুরুর মান দিন; উত্তর হবে তার সবচেয়ে কাছের মূল, আর অন্য মূলগুলোও দেখাবে। সমান চিহ্ন না থাকলে রাশিটার মান শূন্য ধরে সমাধান হয়। উত্তরে ট্যাপ করলে মানটি অক্ষরে জমা হবে।",
    )
    "periodic" -> t(
        "Tap an element to see its number, mass, family and electron configuration. Search by name, symbol or number. In the card, use the mass in the calculator with one tap. A star (*) after a mass means the element has no stable isotope.",
        "যেকোনো মৌলে ট্যাপ করলে তার নম্বর, ভর, পরিবার ও ইলেকট্রন বিন্যাস দেখা যায়। নাম, প্রতীক বা নম্বর দিয়ে খোঁজা যায়। কার্ডে এক ট্যাপে ভর ক্যালকুলেটরে বসানো যায়। ভরের পাশে তারা (*) মানে মৌলটির স্থিতিশীল আইসোটোপ নেই।",
    )
    "formulas" -> t(
        "Tap a heading to open it, or search every formula. A tap on a formula copies it. In Physics, the Constants tab holds the physical constants; a tap on a constant sends its value to the calculator.",
        "শিরোনামে ট্যাপ করলে সেটা খোলে, অথবা সব সূত্রে খোঁজা যায়। সূত্রে ট্যাপ করলে কপি হয়। পদার্থবিজ্ঞানে ধ্রুবক ট্যাবে ভৌত ধ্রুবকগুলো আছে; ধ্রুবকে ট্যাপ করলে তার মান ক্যালকুলেটরে বসে।",
    )
    "chem" -> t(
        "Balance: type an equation such as Fe + O2 -> Fe2O3 and the coefficients appear (typed numbers are ignored). Molar mass: type a formula such as Ca(OH)2 or CuSO4·5H2O. Substance: looks a name up in PubChem and needs the internet. The first two work offline.",
        "সমীকরণ মেলান: Fe + O2 -> Fe2O3-এর মতো সমীকরণ লিখলে সহগ বসে যায় (নিজে লেখা সংখ্যা ধরা হয় না)। মোলার ভর: Ca(OH)2 বা CuSO4·5H2O-এর মতো ফর্মুলা লিখুন। পদার্থ: PubChem-এ নাম খোঁজে, ইন্টারনেট লাগে। প্রথম দুটি ইন্টারনেট ছাড়া চলে।",
    )
    "currency" -> t(
        "Convert: type the amount, choose the two currencies, and read the answer in figures and in words. Today: the rate of every currency you follow. You get: what reaches your hand from money sent home or from freelance work, after the fees. Chart: how a rate moved, and a rate alert that looks once a day. Rates come from the internet and the last ones stay on the phone with their date. They are middle rates: a bank or a money shop gives its own.",
        "রূপান্তর: টাকার অঙ্ক লিখে দুই মুদ্রা বাছুন; উত্তর অঙ্কে ও কথায় দেখায়। আজকের রেট: আপনার বাছাই করা সব মুদ্রার রেট। হাতে কত: রেমিট্যান্স বা ফ্রিল্যান্সের টাকা থেকে ফি বাদে হাতে কত আসবে। গ্রাফ: রেট কীভাবে বদলেছে, আর রেট অ্যালার্ট (দিনে একবার দেখে)। রেট আসে ইন্টারনেট থেকে; নেট না থাকলে শেষ রেট ও তার তারিখ দেখায়। এগুলো গড় বাজারদর, ব্যাংক বা মানি এক্সচেঞ্জের রেট আলাদা হয়।",
    )
    "notebook" -> t(
        "The round plus starts a note in six ways or from a template. In a calculation note the answer stands at the right of each line, with the total, the discount and the sum in words below. In a checklist you tick, drag to put in order, and can start afresh every week. The menu of a note holds reminder, folder, lock, calendar, PDF or picture, and older texts. Notes save by themselves and stay on this phone; deleted ones wait in the Recycle Bin.",
        "গোল যোগ চিহ্নে ছয়ভাবে বা টেমপ্লেট থেকে নোট শুরু করা যায়। হিসাবের নোটে প্রতি লাইনের ডানে উত্তর বসে, নিচে যোগফল, ছাড় ও কথায় টাকা। কাজের তালিকায় টিক দিন, টেনে সাজান, চাইলে প্রতি সপ্তাহে নতুন করে শুরু করুন। নোটের মেনুতে আছে রিমাইন্ডার, ফোল্ডার, তালা, ক্যালেন্ডার, PDF বা ছবি, আর আগের লেখা। নোট নিজে সেভ হয়, এই ফোনেই থাকে; মুছে ফেলা নোট রিসাইকেল বিনে থাকে।",
    )
    "measure" -> t(
        "Camera: aim the ring at a surface, tap the round button to pin the start, move and pin again; every pin starts the next side. Length gives the total, Area (3 or more corners) gives area and perimeter, Height pins the bottom then the top. Walk (GPS): long distances outdoors. Photo: a picture with a known object (a bank card is 8.56 cm wide) beside the thing. Tilt: height or distance from the phone's tilt. Results are usually within a few percent, never exact. The default unit is set in Settings.",
        "ক্যামেরা: রিংটা কোনো তলে তাক করে গোল বাটনে চেপে শুরু বসান, সরে আবার বসান; প্রতিটি পিন পরের বাহু শুরু করে। দৈর্ঘ্যে মোট, ক্ষেত্রফলে (৩+ কোণ) ক্ষেত্রফল ও পরিসীমা, উচ্চতায় আগে গোড়া তারপর মাথা বসান। হাঁটা (জিপিএস): খোলা জায়গায় লম্বা দূরত্ব। ছবি: পাশে জানা মাপের জিনিস (ব্যাংক কার্ড ৮.৫৬ সেমি) রেখে তোলা ছবি। টিল্ট: ফোনের কোণ থেকে উচ্চতা বা দূরত্ব। ফল সাধারণত কয়েক শতাংশের মধ্যে ঠিক, হুবহু নয়। ডিফল্ট একক সেটিংসে ঠিক করা যায়।",
    )
    "saved" -> t(
        "Everything made or exported from the tools is listed here, newest first, with the time and what was done. Search by name or format. Tap an item to open it and export, share or copy it again.",
        "টুল থেকে বানানো বা এক্সপোর্ট করা সবকিছু এখানে থাকে, নতুনটা আগে, সময় ও কী করা হয়েছিল সহ। নাম বা ফরম্যাট দিয়ে খোঁজা যায়। কোনোটায় চাপলে খুলে আবার এক্সপোর্ট, শেয়ার বা কপি করা যায়।",
    )
    "khata" -> t(
        "Add a customer, then open the name to record money given or received. The two boxes on top show the total you will get and give. Adding, editing and deleting ask for the PIN. Select marks several customers to delete or export; the bin icon brings deleted ones back.",
        "কাস্টমার যোগ করে নামে চাপ দিন, তারপর দেওয়া বা পাওয়া টাকা লিখুন। উপরের দুই ঘরে মোট পাওনা ও দেনা দেখায়। যোগ, বদল ও মোছায় পিন লাগে। বাছাই দিয়ে কয়েকজনকে বেছে মোছা বা এক্সপোর্ট করা যায়; বিন আইকন থেকে মোছা জিনিস ফেরত আনা যায়।",
    )
    "resultpic" -> t(
        "This is the result as a picture. Choose a white or black board and switch the stamp line on or off. Pinch to zoom. Use the buttons below to export, share or copy it.",
        "এটা ফলাফলের ছবি। সাদা বা কালো বোর্ড বেছে নিন, স্ট্যাম্প লাইন চালু বা বন্ধ করুন। দুই আঙুলে ছোট-বড় করা যায়। নিচের বাটন দিয়ে এক্সপোর্ট, শেয়ার বা কপি করুন।",
    )
    "scan" -> t(
        "Choose the job in the row on top. Paper: many pages into one PDF. Math: sums in a photo, with steps, and whether a written answer is right. QR: any code. Text: words from a photo, in Bangla or English. Receipt: shop, items and total, ready for the Cashbook. ID copy: both sides on one A4 page in real size. Reading is done on the phone; a mistake can happen, so check before you use it. Google's scanning screen is fetched once, the first time, and needs the internet then. The three dots beside a scan change its name, share it or delete it; hold a scan to choose several. What you delete waits 30 days under Deleted scans and can be brought back.",
        "ওপরের সারিতে কাজ বেছে নিন। কাগজ: অনেক পাতা মিলিয়ে এক PDF। অঙ্ক: ছবির হিসাব, ধাপসহ উত্তর, আর লেখা উত্তর ঠিক কি না। QR: যেকোনো কোড। লেখা: ছবি থেকে বাংলা বা ইংরেজি লেখা। রসিদ: দোকান, জিনিস ও মোট, ক্যাশবুকে তোলার জন্য তৈরি। আইডি: দুই পিঠ এক A4 পাতায় আসল মাপে। পড়ার কাজ ফোনেই হয়; ভুল হতে পারে, তাই মিলিয়ে নিন। স্ক্যানের পর্দাটা Google-এর, প্রথমবার ইন্টারনেট থেকে নামে। স্ক্যানের পাশের তিন ডটে নাম বদলানো, শেয়ার ও মোছা যায়; চেপে ধরলে একসাথে কয়েকটা বাছা যায়। মোছা স্ক্যান ৩০ দিন \"মুছে ফেলা স্ক্যান\" পেজে থাকে, সেখান থেকে ফিরিয়ে আনা যায়।",
    )
    "clock" -> t(
        "Clock: the time here, sunrise and sunset, and the cities you add; Compare times finds a good hour to call. Alarm: your own alarms, and prayer alarms that move with the prayer times of your district. Timer: several at once, each with a name. Stopwatch: laps, with the fastest and the slowest marked. Alarms ring when the app is closed too; the phone asks for the permission once. Some phones stop apps to save battery: allow OneMate to run in the background.",
        "ঘড়ি: এখানকার সময়, সূর্যোদয়-সূর্যাস্ত আর আপনার যোগ করা শহর; \"সময় মেলান\" কল করার ভালো সময় বলে দেয়। অ্যালার্ম: নিজের অ্যালার্ম, আর নামাজের অ্যালার্ম, যা আপনার জেলার ওয়াক্তের সাথে বদলায়। টাইমার: একসাথে কয়েকটি, প্রতিটির নাম দেওয়া যায়। স্টপওয়াচ: ল্যাপ, সবচেয়ে দ্রুত ও ধীর চিহ্ন দেওয়া। অ্যাপ বন্ধ থাকলেও অ্যালার্ম বাজে; অনুমতি একবার লাগে। কিছু ফোন ব্যাটারি বাঁচাতে অ্যাপ থামিয়ে দেয়: OneMate-কে ব্যাকগ্রাউন্ডে চলতে দিন।",
    )
    "weather" -> t(
        "Today: the temperature now, the next hours and what to take along. Hourly: the line of the temperature and a list. 9 days: every day, with news of a cold wave. On a rainy day the page tells when the rain starts and how much will fall. Places holds the districts you follow and the notifications. The forecast comes from MET Norway; the last one stays on the phone. For this place rain is given in millimetres, not as a chance. Notifications use the last forecast that was fetched, so open the page now and then.",
        "আজ: এখনকার তাপমাত্রা, পরের কয়েক ঘণ্টা আর আজকের পরামর্শ। ঘণ্টায়: তাপমাত্রার রেখা ও তালিকা। ৯ দিন: প্রতিদিনের আবহাওয়া, শৈত্যপ্রবাহের খবর। বৃষ্টির দিনে কখন শুরু হবে আর কত মিমি হবে তাও দেখায়। \"জায়গা\" থেকে জেলা যোগ ও নোটিফিকেশন চালু করা যায়। পূর্বাভাস আসে MET Norway থেকে; শেষটা ফোনে জমা থাকে। এখানে বৃষ্টি মিলিমিটারে দেওয়া হয়, সম্ভাবনার শতাংশে নয়। নোটিফিকেশন শেষ আনা পূর্বাভাস থেকে আসে, তাই মাঝে মাঝে পেজটা খুলুন।",
    )
    "torch" -> t(
        "Tap the torch to switch the light on and off. Choose the kind (steady, SOS, flash, Morse), the brightness when the phone allows it, and when it goes off by itself. Screen light uses the screen in five colours. Flashing is never faster than three times a second.",
        "টর্চে চাপলে আলো জ্বলে, আবার চাপলে নেভে। ধরন (স্থির, SOS, ঝলক, মোর্স), ফোনে সুবিধা থাকলে উজ্জ্বলতা, আর কতক্ষণ পরে নিজে নিভবে তা বেছে নিন। \"স্ক্রিনের আলো\" পর্দাকেই আলো বানায়, পাঁচ রঙে। ঝলক সেকেন্ডে তিনবারের বেশি হয় না।",
    )
    "qrscan" -> t(
        "Choose what to scan and what happens after it, then press Scan. Before a link opens, its address is taken apart and looked over; that is a warning, not a promise that the site is safe. A product code keeps the price you write and shows how it changed. Many at once counts the goods of a shop and gives a list. A code in a saved photo can be read too. The three dots beside a code change its name, share it or delete it; what you delete waits 30 days and can be brought back. Everything stays on this phone.",
        "কী স্ক্যান করবেন আর স্ক্যানের পর কী হবে তা বেছে নিয়ে স্ক্যান চাপুন। লিংক খোলার আগে ঠিকানাটা ভেঙে দেখানো হয় ও যাচাই হয়; এটা সতর্কতা, সাইট নিরাপদ হওয়ার নিশ্চয়তা নয়। পণ্যের কোডে আপনার লেখা দাম জমা থাকে, কত বদলেছে তাও দেখায়। \"একটানা\" দিয়ে দোকানের মাল গোনা যায়, শেষে তালিকা পাওয়া যায়। গ্যালারির ছবির কোডও পড়া যায়। কোডের পাশের তিন ডটে নাম বদলানো, শেয়ার ও মোছা যায়; মোছা কোড ৩০ দিন ফিরিয়ে আনা যায়। সব তথ্য এই ফোনেই থাকে।",
    )
    else -> ""
}

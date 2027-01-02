package com.lantechbd.onemate

import com.lantechbd.onemate.engine.AllahNames
import com.lantechbd.onemate.engine.BanglaFind
import com.lantechbd.onemate.engine.IslamLessons
import com.lantechbd.onemate.engine.IslamTexts
import com.lantechbd.onemate.engine.QuranInfo
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.1.455: Arabic in Bangla letters, by the rules of tajweed and makhraj (see SignsPage). v0.1.456: by the three books the owner gave. */
class SayTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private val say = File(assets, "quran_say_bn.txt").readText().trimEnd('\n').split('\n')
    private val arabic = File(assets, "quran_ar.txt").readText().trimEnd('\n').split('\n')
    private fun plain(s: String) = s.replace("\u200C", "")

    /** Every text in Bangla letters that stands for Arabic. */
    private fun all(): List<String> = say + (IslamTexts.duas + IslamTexts.zikr).map { it.sayBn } + AllahNames.all.flatMap { listOf(it.bn, it.exact, it.sayBn) } +
        IslamLessons.parts.values.flatten().flatMap { l -> l.steps.map { it.sayBn } } + QuranInfo.surahs.map { it.bn } + QuranInfo.paras.map { it.bn }

    @Test fun everyAyahHasItsPronunciation() {
        assertEquals(6236, say.size)
        assertEquals(6236, arabic.size)
        assertTrue(say.all { it.isNotBlank() && it == it.trim() })
    }

    @Test fun onlyTheSignsOfThePageOfSignsAreUsed() {
        // Bangla letters and signs, the dot below, the marks of hamza and ain, the line of length, and the comma of a stop
        val known = Regex("[\\u0981-\\u09CD\\u09DC-\\u09DF\\u200C\\u2018\\u2019\\- ,()]*")
        val wrong = all().filterNot { known.matches(it) }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test fun heavyLettersHaveNoLongSignAtTheBeginning() {
        assertEquals("আর-রহমান", AllahNames.all.first { it.en == "Ar-Rahman" }.bn)
        assertEquals("আর-রহমান", QuranInfo.surahs[54].bn)
        assertTrue(plain(say[0]).endsWith("আর রহ়্মা-নির রহ়ীম") || plain(say[0]).endsWith("রহ়্মা-নির রহ়ীম"))
        // A word never begins with a heavy letter and a short a written as a long one: ra, qa, kha, ga, sa, ta, da
        val start = Regex("^(ক্ব|খ|গ|স\u09BC|ত্ব|য্ব|জ্ব|র)া(?![-])")
        val long = say.flatMap { line -> line.split(' ').filter { start.containsMatchIn(it) } }.distinct()
        assertEquals(emptyList<String>(), long)
    }

    private fun at(surah: Int, ayah: Int) = plain(say[QuranInfo.surahs.take(surah - 1).sumOf { it.ayahs } + ayah - 1])

    @Test fun someAyahsByTheRules() {
        assertEquals("ইন্না--- আ‘ত্বইনা-কাল কাওছার", at(108, 1))
        assertEquals("ক্বুল হুওয়াল্ল-হু আহ়াদ্", at(112, 1))
        assertEquals("ইয়্যা-কা না‘বুদু ওয়া ইয়্যা-কা নাস্তা‘ঈন", at(1, 5))
        assertEquals("ইহ্দিনাস় স়ির-ত্বল মুস্তাক্বীম", at(1, 6))
        assertTrue(at(1, 7).endsWith("ওয়ালায য্ব----ল্লীন"))
        assertEquals("আর রহ়্মা-ন", at(55, 1))
        assertTrue(at(110, 3).endsWith("তাওওয়া-বা-"))
    }

    /** The lam of Allah: thick after zabar or pesh and at the start, thin after zer. */
    @Test fun theLamOfAllahFollowsTheVowelBeforeIt() {
        assertTrue(at(1, 1).startsWith("বিস্মিল্লা-হির"))
        assertTrue(at(1, 2).startsWith("আলহ়াম্দু লিল্লা-হি"))
        assertEquals("আল্ল-হুস় স়মাদ্", at(112, 2))
        assertTrue(at(3, 26).startsWith("ক্বুলিল্লা-হুম্মা"))
        assertTrue(at(8, 32).contains("ক্ব-লুল্ল-হুম্মা"))
        assertTrue(at(110, 1).contains("নাস়্রুল্ল-হি"))
        assertEquals("আল্লাহ", AllahNames.all.first().bn)
        assertEquals("আল্ল-হ", plain(AllahNames.all.first().exact))
        // "to them" with a doubled lam is another word: its vowel is short
        assertTrue(at(2, 79).contains("ফাওয়াইলুল লাহুম"))
        assertTrue(at(5, 51).contains("ইয়াতাওয়াল্লাহুম"))
        assertEquals(1992, say.sumOf { Regex("ল্ল-").findAll(it).count() })
    }

    /** One dash for one alif: three before a hamza of the next word, four before one of the same word or a letter without a vowel. */
    @Test fun theDashesCountTheAlifs() {
        assertTrue(at(2, 255).startsWith("আল্ল-হু লা--- ইলা-হা ইল্লা- হুওয়া"))
        assertTrue(at(110, 1).startsWith("ইযা- জা----আ"))
        assertTrue(at(49, 13).startsWith("ইয়া---আইয়্যুহান না-সু"))
        assertTrue(at(2, 31).contains("হা---উলা----ই"))
        assertEquals("আলিফ লা----ম মী----ম", at(2, 1))
        assertEquals("কা----ফ হা- ইয়া- ‘আঈঁ----ন স়----দ্", at(19, 1))
        assertEquals("হ়া- মী----ম", at(41, 1))
        assertFalse(say.any { Regex("(?<!-)--(?!-)|-{5,}").containsMatchIn(it) })
    }

    /** Ikhfa is said in the nose, never with the sign of ng; the letter Dad is never d. */
    @Test fun noNgAndNoD() {
        assertTrue(all().none { '\u0982' in it })
        assertTrue(all().none { "\u09A6\u09CD\u09AC" in it })
        assertEquals("মিঁন শার্রি মা- খলাক্ব্", at(113, 2))
        assertTrue(at(94, 8).contains("ফার্গব্"))
        assertTrue(at(1, 7).contains("মাগ্য্বূবি"))
        assertTrue(at(105, 4).contains("মিঁন সিজ্জীল"))
        assertTrue(at(106, 4).endsWith("মিন খওফ"))
    }

    /** The places that the books name one by one. */
    @Test fun theSpecialPlaces() {
        assertTrue(at(18, 1).endsWith("‘ইওয়াজা- (সাকতা)"))
        assertTrue(at(36, 52).contains("মার্ক্বদিনা- (সাকতা) হা-যা-"))
        assertEquals("ওয়া ক্বীলা মান (সাকতা) র-ক্ব্", at(75, 27))
        assertTrue(at(83, 14).contains("বাল (সাকতা) র-না"))
        assertEquals(4, say.count { "সাকতা" in it })
        assertTrue(at(12, 11).contains("তা’মান্না- (ইশমাম)"))
        assertTrue(at(11, 41).contains("মাজ্রে-হা-"))
        assertTrue(at(27, 28).contains("ফাআল্ক্বিহ ইলাইহিম"))
        assertTrue(at(39, 7).contains("ইয়ার্য্বহু লাকুম"))
        assertTrue(at(25, 69).contains("ফীহী মুহা-না-"))
        assertTrue(at(22, 11).contains("খইরুনিত্ব্মাআন্না"))
        assertTrue(at(2, 245).contains("ইয়াব্সুত্বু"))
        assertTrue(at(109, 4).startsWith("ওয়ালা--- আনা ‘আ-বিদুম"))
    }

    /**
     * v0.1.456.1: the sign of aa on a thick letter with a short zabar, as the books print it in the surahs they give in Bangla letters: none at the
     * beginning of a word, after a letter without a vowel and after a dash; inside a word it stays, and with tanween.
     */
    @Test fun aThickLetterInsideAWordKeepsItsVowel() {
        assertTrue(at(99, 2).contains("আখ্রজাতিল"))
        assertTrue(at(99, 4).contains("আখ্বা-রহা-"))
        assertTrue(at(99, 6).contains("লিয়ুরাও"))
        assertTrue(at(99, 7).contains("খইরাইঁ ইয়ারাহ"))
        assertTrue(at(103, 3).contains("তাওয়া-স়ও"))
        assertTrue(at(106, 1).contains("ক্বুরাইশ"))
        assertTrue(at(107, 1).contains("আরাআইতাল্লাযী"))
        assertTrue(at(107, 4).contains("মুস়ল্লীন"))
        assertTrue(at(108, 1).contains("আ‘ত্বইনা-কাল"))
        assertTrue(at(111, 3).contains("না-রাঁন"))
        assertTrue(at(111, 4).contains("ওয়াম্রাআতুহূ"))
        assertTrue(at(113, 3).contains("ওয়াক্বাব্"))
        assertTrue(at(113, 4).contains("‘উক্বাদ্"))
        assertTrue(at(2, 285).contains("আত্বা‘না-"))
        assertTrue(at(10, 94).contains("ইয়াক্ব্রাঊনাল"))
        assertFalse(say.any { Regex("(?<=[^ ,(])(ক্ব|ত্ব|য্ব|স\u09BC|জ্ব|খ|গ|র)(?=[আঈউঊএ‘’])").containsMatchIn(plain(it)) })
    }

    /** "And" is a word of its own, also where its letter is doubled because of the word before it. */
    @Test fun andStandsApartAfterAJoinedWaw() {
        assertTrue(plain(at(5, 93)).contains("মাত্তাক্বাও ওয়া আ-মানূ"))
        assertTrue(plain(at(2, 137)).contains("ওয়া ইঁন তাওয়াল্লাও"))
        assertTrue(say.none { plain(it).contains("ওয়া’ই") })
    }

    @Test fun namesAreFoundInBothSpellings() {
        fun surah(text: String) = QuranInfo.surahs.filter { BanglaFind.name(text) in BanglaFind.name(it.bn) }.map { it.number }
        assertTrue(55 in surah("রাহমান"))
        assertTrue(55 in surah("রহমান"))
        assertTrue(2 in surah("বাকারা"))
        assertTrue(1 in surah("ফাতিহা"))
        assertTrue(97 in surah("কদর"))
        assertTrue(112 in surah("ইখলাছ") || 112 in surah("ইখলাস"))
        assertTrue(93 in surah("যুহা"))
        // the letter Dad is found with d as well
        val fadl = (IslamTexts.duas + IslamTexts.zikr).first { it.arabic.endsWith("مِنْ فَضْلِكَ") }
        assertTrue(BanglaFind.said(fadl.sayBn).any { BanglaFind.name("ফাদলিক") in it })
        assertTrue(BanglaFind.said(fadl.sayBn).any { BanglaFind.name("মিন ফাযলিক") in it })
        assertFalse(55 in surah("বাকারা"))
    }
}

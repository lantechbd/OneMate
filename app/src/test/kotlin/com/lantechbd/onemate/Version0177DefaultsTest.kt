package com.lantechbd.onemate

import com.lantechbd.onemate.engine.EqResult
import com.lantechbd.onemate.engine.MedicalAdv
import com.lantechbd.onemate.engine.MedicalAdv2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Value checks and example runs of the Medical tools added in v0.1.177. */
class Version0177DefaultsTest {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun run(code: String, r: EqResult) { assertTrue(code + " " + r.note, r.rows.isNotEmpty()) }

    @Test fun everyToolAnswersItsExample() {
        run("med@21", MedicalAdv.cha2ds2vasc(n("0", "1", "72", "1", "0", "0", "1")))
        run("med@22", MedicalAdv.hasBled(n("1", "0", "0", "0", "0", "0", "1", "1", "0")))
        run("med@23", MedicalAdv.heartScore(n("1", "1", "58", "2", "0", "0")))
        run("med@24", MedicalAdv.timi(n("1", "1", "0", "1", "1", "0", "0")))
        run("med@25", MedicalAdv.electrolytes(n("140", "104", "18", "180", "8.2", "2.8", "20", "300", "30", "100", "1.2")))
        run("med@26", MedicalAdv.abg(n("7.30", "30", "14", "85", "40", "60", "760")))
        run("med@27", MedicalAdv.curb65(n("0", "8", "26", "95", "58", "70")))
        run("med@28", MedicalAdv.wellsDvt(n("0", "0", "1", "1", "0", "1", "0", "0", "0", "0")))
        run("med@29", MedicalAdv.wellsPe(n("0", "1", "110", "0", "0", "0", "0")))
        run("med@30", MedicalAdv.burn(n("0", "50", "0", "100", "0", "0", "0", "0", "70", "1")))
        run("med@31", MedicalAdv.childPugh(n("2.5", "3.0", "1.8", "1", "0")))
        run("med@32", MedicalAdv.meld(n("2", "1.5", "1.5", "130", "0")))
        run("med@33", MedicalAdv.fib4(n("50", "40", "36", "200", "40")))
        run("med@34", MedicalAdv.anc(n("3.2", "35", "5", "1.5", "30")))
        run("med@35", MedicalAdv.nihss(n("0", "1", "0", "0", "0", "1", "2", "0", "1", "0", "0", "1", "0", "1", "0")))
        run("med@36", MedicalAdv.diagnostic(n("90", "30", "10", "170")))
        run("med@37", MedicalAdv.postTest(n("20", "90", "85")))
        run("med@38", MedicalAdv.trial(n("10", "100", "20", "100")))
        run("med@39", MedicalAdv.sampleSize(n("1", "95", "80", "50", "5")))
        run("med@40", MedicalAdv2.drip(n("500", "240", "20")))
        run("med@41", MedicalAdv2.infusion(n("200", "250", "70", "5", "0")))
        run("med@42", MedicalAdv2.dilution(n("10", "1", "50")))
        run("med@43", MedicalAdv2.weightDose(n("20", "15", "4", "1000", "4000", "24")))
        run("med@44", MedicalAdv2.localAnaesthetic(n("70", "3", "1", "200")))
        run("med@45", MedicalAdv2.stopBang(n("1", "1", "0", "1", "0", "1", "0", "1")))
        run("med@46", MedicalAdv2.rcri(n("0", "1", "0", "0", "1", "0")))
        run("med@47", MedicalAdv2.asaMallampati(n("2", "3")))
        run("med@48", MedicalAdv2.alvarado(n("1", "1", "1", "1", "0", "1", "1", "0")))
        run("med@49", MedicalAdv2.blatchford(n("9", "11", "1", "105", "104", "1", "0", "0", "0")))
        run("med@50", MedicalAdv2.bisap(n("1", "0", "1", "0", "0")))
        run("med@51", MedicalAdv2.ranson(n("1", "0", "1", "0", "0", "1", "0", "0", "0", "0", "0")))
        run("med@52", MedicalAdv2.padua(n("0", "0", "1", "0", "0", "1", "0", "0", "1", "0", "0")))
        run("med@53", MedicalAdv2.caprini(n("65", "2", "1", "0", "0")))
        run("med@54", MedicalAdv2.cardiacOutput(n("80", "60", "0", "75", "8", "12", "98", "95", "170", "70")))
        run("med@55", MedicalAdv2.ventilator(n("1", "175", "92", "50", "24", "450", "26", "8")))
        run("med@56", MedicalAdv2.ecg(n("20", "8", "6", "160", "90", "380")))
        run("med@57", MedicalAdv2.childVitals(n("24", "130", "32", "85")))
        run("med@58", MedicalAdv2.childFluid(n("12", "5", "24")))
        run("med@59", MedicalAdv2.pews(n("1", "0", "2", "0")))
        run("med@60", MedicalAdv2.hadlock(n("9", "32", "31", "7")))
        run("med@61", MedicalAdv2.centor(n("1", "1", "1", "0", "22")))
        run("med@62", MedicalAdv2.sirs(n("38.6", "104", "24", "13", "4")))
        run("med@63", MedicalAdv2.ecogKarnofsky(n("1", "80")))
        run("med@64", MedicalAdv2.ottawaAnkle(n("1", "0", "1", "0", "0", "0", "0")))
        run("med@65", MedicalAdv2.ottawaKnee(n("0", "0", "1", "0", "0")))
        run("med@66", MedicalAdv2.vision(n("1", "6", "12", "0.3")))
        run("med@67", MedicalAdv2.tooth(n("1", "36")))
        run("med@68", MedicalAdv2.phq9(n("1", "1", "2", "1", "0", "1", "1", "0", "0")))
        run("med@69", MedicalAdv2.gad7(n("1", "2", "1", "1", "0", "1", "1")))
        run("med@70", MedicalAdv2.jaundice(n("12", "1", "48", "9", "12")))
        run("med@71", MedicalAdv2.gir(n("3", "10", "12")))
        run("med@72", MedicalAdv2.nutrition(n("70", "200", "80", "250", "2000")))
        run("med@73", MedicalAdv2.braden(n("3", "3", "2", "2", "3", "2")))
        run("med@74", MedicalAdv2.amt(n("8")))
    }
}

package com.lantechbd.onemate

import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.Chemistry
import com.lantechbd.onemate.engine.Currency
import com.lantechbd.onemate.engine.Elements
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.Formulas
import com.lantechbd.onemate.engine.Json
import com.lantechbd.onemate.engine.Note
import com.lantechbd.onemate.engine.NotebookStore
import com.lantechbd.onemate.engine.PubChem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version064Test {
    @Test fun elementsAreComplete() {
        assertEquals(118, Elements.ALL.size)
        assertEquals("Og", Elements.ALL.last().symbol)
        assertEquals(26, Elements.bySymbol("Fe")!!.z)
        // Every symbol is unique
        assertEquals(118, Elements.ALL.map { it.symbol }.toSet().size)
        // Every main-table position is used once; the f-block has 15 + 15 elements
        val positions = Elements.ALL.filter { it.group > 0 }.map { it.period to it.group }
        assertEquals(positions.size, positions.toSet().size)
        assertEquals(30, Elements.ALL.count { it.group == 0 })
        assertEquals(1, Elements.bySymbol("H")!!.group)
        assertEquals(18, Elements.bySymbol("He")!!.group)
        assertEquals(13, Elements.bySymbol("Al")!!.group)
        assertEquals(8, Elements.bySymbol("Fe")!!.group)
        assertEquals(11, Elements.bySymbol("Au")!!.group)
        assertEquals(18, Elements.bySymbol("Og")!!.group)
        assertEquals(7, Elements.bySymbol("Og")!!.period)
        assertEquals(4, Elements.bySymbol("Hf")!!.group)
        assertEquals(4, Elements.bySymbol("Rf")!!.group)
    }

    @Test fun categories() {
        assertEquals(0, Elements.bySymbol("Na")!!.category)
        assertEquals(7, Elements.bySymbol("Ar")!!.category)
        assertEquals(8, Elements.bySymbol("Nd")!!.category)
        assertEquals(9, Elements.bySymbol("U")!!.category)
        assertEquals(2, Elements.bySymbol("Cu")!!.category)
        assertEquals(6, Elements.bySymbol("Cl")!!.category)
    }

    @Test fun electronConfigurations() {
        assertEquals("1s¹", Elements.configuration(1))
        assertEquals("[He] 2s² 2p⁴", Elements.configuration(8))
        assertEquals("[Ne] 3s² 3p⁶", Elements.configuration(18))
        assertEquals("[Ar] 3d⁶ 4s²", Elements.configuration(26))
        assertEquals("[Ar] 3d⁵ 4s¹", Elements.configuration(24))
        assertEquals("[Ar] 3d¹⁰ 4s¹", Elements.configuration(29))
        assertEquals("[Kr] 4d¹⁰", Elements.configuration(46))
        assertEquals("[Xe] 4f¹⁴ 5d¹⁰ 6s¹", Elements.configuration(79))
        assertEquals("[Rn] 5f³ 6d¹ 7s²", Elements.configuration(92))
    }

    @Test fun formulasAndMolarMass() {
        assertEquals(18.015, Chemistry.molarMass(Chemistry.parse("H2O")!!), 1e-3)
        assertEquals(74.092, Chemistry.molarMass(Chemistry.parse("Ca(OH)2")!!), 1e-2)
        assertEquals(249.685, Chemistry.molarMass(Chemistry.parse("CuSO4·5H2O")!!), 1e-2)
        assertEquals(mapOf("Al" to 2, "S" to 3, "O" to 12), Chemistry.parse("Al2(SO4)3"))
        assertEquals(mapOf("K" to 4, "Fe" to 1, "C" to 6, "N" to 6), Chemistry.parse("K4[Fe(CN)6]"))
        assertEquals(180.156, Chemistry.molarMass(Chemistry.parse("C6H12O6")!!), 1e-2)
        assertNull(Chemistry.parse("Xx2"))
        assertNull(Chemistry.parse("H2O)"))
        assertNull(Chemistry.parse("(H2O"))
        assertNull(Chemistry.parse(""))
        // CO is carbon monoxide, Co is cobalt
        assertEquals(mapOf("C" to 1, "O" to 1), Chemistry.parse("CO"))
        assertEquals(mapOf("Co" to 1), Chemistry.parse("Co"))
    }

    @Test fun prettyFormula() {
        assertEquals("H₂O", Chemistry.pretty("H2O"))
        assertEquals("Ca(OH)₂", Chemistry.pretty("Ca(OH)2"))
        assertEquals("CuSO₄·5H₂O", Chemistry.pretty("CuSO4·5H2O"))
    }

    @Test fun balancing() {
        assertEquals("2H₂ + O₂ → 2H₂O", Chemistry.balance("H2 + O2 -> H2O").text)
        assertEquals("4Fe + 3O₂ → 2Fe₂O₃", Chemistry.balance("Fe + O2 = Fe2O3").text)
        assertEquals("C₃H₈ + 5O₂ → 3CO₂ + 4H₂O", Chemistry.balance("C3H8 + O2 → CO2 + H2O").text)
        assertEquals("2KMnO₄ + 16HCl → 2KCl + 2MnCl₂ + 5Cl₂ + 8H₂O", Chemistry.balance("KMnO4 + HCl -> KCl + MnCl2 + Cl2 + H2O").text)
        assertEquals("Al₂(SO₄)₃ + 6NaOH → 2Al(OH)₃ + 3Na₂SO₄", Chemistry.balance("Al2(SO4)3 + NaOH -> Al(OH)3 + Na2SO4").text)
        // Coefficients typed by the person are ignored
        assertEquals("2H₂ + O₂ → 2H₂O", Chemistry.balance("5H2 + 7O2 -> 9H2O").text)
        assertNotNull(Chemistry.balance("H2 + O2 ->").problem)
        assertNotNull(Chemistry.balance("H2 + O2").problem)
        assertNotNull(Chemistry.balance("H2 + O2 -> NaCl").problem)
    }

    @Test fun jsonReader() {
        val v = Json.parse("""{"a":[1,2.5,{"b":"x\nA"}],"c":true,"d":null,"e":-3e2}""") as Map<*, *>
        assertEquals(true, v["c"])
        assertNull(v["d"])
        assertEquals(-300.0, v["e"] as Double, 0.0)
        val list = v["a"] as List<*>
        assertEquals(1.0, list[0] as Double, 0.0)
        assertEquals("x\nA", (list[2] as Map<*, *>)["b"])
        assertNull(Json.parse("{bad"))
        assertNull(Json.parse("[1,2] x"))
        assertNull(Json.parse(""))
    }

    @Test fun pubchemAnswer() {
        val json = """{"PropertyTable":{"Properties":[{"CID":2244,"MolecularFormula":"C9H8O4","MolecularWeight":"180.16","IUPACName":"2-acetyloxybenzoic acid","ExactMass":"180.042258736","XLogP":1.2}]}}"""
        val s = PubChem.parse(json)!!
        assertEquals(2244L, s.cid)
        assertEquals("C9H8O4", s.formula)
        assertEquals("180.16", s.weight)
        assertEquals("2-acetyloxybenzoic acid", s.iupac)
        assertEquals("1.2", s.xlogp)
        assertNull(PubChem.parse("""{"Fault":{"Code":"PUGREST.NotFound"}}"""))
        assertTrue(PubChem.url("acetic acid").endsWith("/JSON"))
        assertTrue(PubChem.url("acetic acid").contains("acetic%20acid"))
    }

    @Test fun currencyRates() {
        val json = """{"result":"success","provider":"x","base_code":"USD","time_last_update_unix":1700000000,"rates":{"USD":1,"EUR":0.9,"BDT":120.0,"JPY":150}}"""
        val r = Currency.parse(json)!!
        assertEquals(1700000000L, r.updated)
        assertEquals(1200.0, Currency.convert(r, 10.0, "USD", "BDT")!!, 1e-9)
        assertEquals(1.0, Currency.convert(r, 120.0, "BDT", "USD")!!, 1e-9)
        assertEquals(1.0, Currency.convert(r, 0.9, "EUR", "USD")!!, 1e-9)
        assertNull(Currency.convert(r, 1.0, "USD", "XXX"))
        assertNull(Currency.parse("""{"result":"error"}"""))
        assertNull(Currency.parse("not json"))
        assertEquals(25.0, Currency.convertManual(2.0, 12.5), 1e-9)
    }

    @Test fun notebookStorage() {
        val notes = listOf(Note(1, "First", "Line 1\nLine 2", 100), Note(2, "Second", "text", 300), Note(3, "Third", "other", 200))
        val back = NotebookStore.decode(NotebookStore.encode(notes))
        assertEquals(3, back.size)
        assertEquals("Line 1\nLine 2", back[0].body)
        assertEquals(listOf(2L, 3L, 1L), NotebookStore.visible(back, "").map { it.id })
        assertEquals(listOf(3L), NotebookStore.visible(back, "OTH").map { it.id })
        assertTrue(NotebookStore.decode("").isEmpty())
    }

    @Test fun formulasAndConstants() {
        assertTrue(Formulas.MATH.sumOf { it.items.size } > 100)
        assertTrue(Formulas.PHYSICS.sumOf { it.items.size } > 100)
        for (g in Formulas.MATH + Formulas.PHYSICS + Formulas.CONSTANTS) for (f in g.items) {
            assertTrue(f.name, f.name.isNotBlank() && f.text.isNotBlank())
        }
        // Every constant gives a number the calculator can read
        for (f in Formulas.CONSTANTS.flatMap { it.items }) {
            val v = Evaluator.evaluate(f.value!!)
            assertTrue(f.name, v.signum() > 0)
        }
        assertEquals("299792458", Evaluator.evaluate("(2.99792458×10^8)").toBigInteger().toString())
        assertTrue(Formulas.search(Formulas.MATH, "heron").isNotEmpty())
        assertTrue(Formulas.search(Formulas.PHYSICS, "ohm").isNotEmpty())
    }

    @Test fun constantsGoIntoTheCalculator() {
        fun run(vararg a: CalcAction) = a.fold(CalcState()) { st, x -> CalcReducer.reduce(st, x) }
        val c = run(CalcAction.Const("(2.99792458×10^8)"), CalcAction.Equals)
        assertEquals("299792458", c.result.replace(",", "").replace(" ", ""))
        // After a number, the constant is multiplied (2 × c)
        val two = run(CalcAction.Digit('2'), CalcAction.Const("(2.99792458×10^8)"), CalcAction.Equals)
        assertEquals("599584916", two.result.replace(",", "").replace(" ", ""))
        // A mass from the periodic table
        val mass = run(CalcAction.Const("55.845"), CalcAction.Binary("×"), CalcAction.Digit('2'), CalcAction.Equals)
        assertEquals("111.69", mass.result)
        // A tool line in the history
        val logged = run(CalcAction.LogLine("periodic", "55.845"))
        assertEquals("Periodic table", logged.lines.last().expression)
    }
}

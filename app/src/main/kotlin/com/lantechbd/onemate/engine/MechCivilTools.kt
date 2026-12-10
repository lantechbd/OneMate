package com.lantechbd.onemate.engine

import java.util.GregorianCalendar
import java.math.BigDecimal

/** Shared small helpers of the mode calculators. */
internal object ModeFmt {
    fun fail(note: String) = EqResult(emptyList(), note)
    fun r(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d, 10))
    fun text(label: String, value: String) = ToolFmt.note(label, value)
    fun num(d: Double, digits: Int = 6) = ToolFmt.text(ToolFmt.fromDouble(d, digits))

    /** A real calendar date, or null for a day that does not exist. */
    fun date(day: Int, month: Int, year: Int): GregorianCalendar? {
        if (year < 1900 || year > 2200 || month < 1 || month > 12 || day < 1) return null
        val c = GregorianCalendar(year, month - 1, 1)
        if (day > c.getActualMaximum(GregorianCalendar.DAY_OF_MONTH)) return null
        c.set(GregorianCalendar.DAY_OF_MONTH, day)
        return c
    }

    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** The date [days] after [c], written like "5 Mar 2026". */
    fun dayText(c: GregorianCalendar, days: Int): String {
        val x = c.clone() as GregorianCalendar
        x.add(GregorianCalendar.DAY_OF_MONTH, days)
        return "${x.get(GregorianCalendar.DAY_OF_MONTH)} ${MONTHS[x.get(GregorianCalendar.MONTH)]} ${x.get(GregorianCalendar.YEAR)}"
    }

    /** The first standard size of [list] that covers [need], or "> largest" when none does. */
    fun nextSize(list: List<Double>, need: Double, unit: String, digits: Int = 6, slack: Double = 1e-9): String =
        list.firstOrNull { it >= need - slack }?.let { num(it, digits) + " " + unit } ?: ("> " + num(list.last(), digits) + " " + unit)
}

/**
 * Everyday calculators of the Mechanical mode (catalog MC4 to MC18). Plain textbook formulas; where a value depends on a
 * material or a standard, it is a typed input or a stated typical value.
 */
object Mechanical {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ModeFmt.r(l, d)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun num(d: Double) = ModeFmt.num(d)

    /** Typical densities in kg/m³: steel, stainless, aluminium, copper, brass, cast iron. */
    val DENSITY = listOf(7850.0, 8000.0, 2700.0, 8960.0, 8500.0, 7200.0)

    /** MC6: weight of a metal bar, plate or tube (v = material 1-6, shape 1-5, A mm, B mm, length mm, quantity). */
    fun metalWeight(v: List<BigDecimal>): EqResult {
        val mat = v[0].toInt(); val shape = v[1].toInt(); val a = v[2].toDouble(); val b = v[3].toDouble(); val len = v[4].toDouble(); val qty = v[5].toDouble()
        if (mat < 1 || mat > DENSITY.size) return fail("Material is 1 steel, 2 stainless, 3 aluminium, 4 copper, 5 brass, 6 cast iron")
        if (shape < 1 || shape > 5) return fail("Shape is 1 round, 2 square, 3 flat or plate, 4 pipe, 5 hexagon")
        if (a <= 0.0 || len <= 0.0 || qty <= 0.0) return fail("A, length and quantity must be above zero")
        val area = when (shape) {
            1 -> Math.PI / 4.0 * a * a
            2 -> a * a
            3 -> { if (b <= 0.0) return fail("Type the thickness in B"); a * b }
            4 -> { if (b <= 0.0 || 2 * b >= a) return fail("B is the wall; it must be above zero and under half of A"); Math.PI / 4.0 * (a * a - (a - 2 * b) * (a - 2 * b)) }
            else -> Math.sqrt(3.0) / 2.0 * a * a
        }
        val perMetre = area * 1e-6 * DENSITY[mat - 1]
        val each = perMetre * len / 1000.0
        return EqResult(listOf(r("area (mm²)", area), r("kg per metre", perMetre), r("kg each", each), r("kg total", each * qty)), "Typical densities: steel 7850, stainless 8000, aluminium 2700, copper 8960, brass 8500, cast iron 7200 kg/m³. A = diameter, side, width, outer diameter or across flats; B = thickness or wall")
    }

    /** MC4: belt drive (v = motor rpm, driver D mm, driven D mm, centre mm). */
    fun beltDrive(v: List<BigDecimal>): EqResult {
        val rpm = v[0].toDouble(); val d1 = v[1].toDouble(); val d2 = v[2].toDouble(); val c = v[3].toDouble()
        if (rpm <= 0.0 || d1 <= 0.0 || d2 <= 0.0 || c <= 0.0) return fail("All values must be above zero")
        if (c <= Math.abs(d2 - d1) / 2.0) return fail("The centre distance is too short for these pulleys")
        val small = Math.min(d1, d2); val big = Math.max(d1, d2)
        val wrap = 180.0 - 2.0 * Math.toDegrees(Math.asin((big - small) / (2.0 * c)))
        val len = 2 * c + Math.PI * (d1 + d2) / 2.0 + (d2 - d1) * (d2 - d1) / (4.0 * c)
        return EqResult(listOf(r("driven rpm", rpm * d1 / d2), r("ratio", d2 / d1), r("belt length (mm)", len), r("wrap on small pulley (°)", wrap), r("belt speed (m/s)", Math.PI * d1 * rpm / 60000.0)), "Slip is ignored; real speed is 1 to 3 % lower")
    }

    /** MC5: chain drive (v = driver teeth, driven teeth, pitch mm, centre mm, driver rpm). */
    fun chainDrive(v: List<BigDecimal>): EqResult {
        val n1 = v[0].toDouble(); val n2 = v[1].toDouble(); val p = v[2].toDouble(); val c = v[3].toDouble(); val rpm = v[4].toDouble()
        if (n1 < 6.0 || n2 < 6.0) return fail("A sprocket needs at least 6 teeth")
        if (p <= 0.0 || c <= 0.0 || rpm <= 0.0) return fail("Pitch, centre and rpm must be above zero")
        val k = (n2 - n1) / (2 * Math.PI)
        val links = 2 * c / p + (n1 + n2) / 2.0 + k * k * p / c
        val even = 2.0 * Math.ceil(links / 2.0)
        return EqResult(
            listOf(
                r("ratio", n2 / n1), r("driven rpm", rpm * n1 / n2), r("chain links (exact)", links), r("chain links to use (even)", even),
                r("driver pitch dia (mm)", p / Math.sin(Math.PI / n1)), r("driven pitch dia (mm)", p / Math.sin(Math.PI / n2)), r("chain speed (m/s)", n1 * p * rpm / 60000.0),
            ),
            "Use an even number of links to avoid an offset link",
        )
    }

    /** MC9: round-wire compression spring (v = wire d mm, mean coil D mm, active coils, G GPa, deflection mm). */
    fun spring(v: List<BigDecimal>): EqResult {
        val d = v[0].toDouble(); val dm = v[1].toDouble(); val n = v[2].toDouble(); val g = v[3].toDouble() * 1000.0; val x = v[4].toDouble()
        if (d <= 0.0 || dm <= d || n <= 0.0 || g <= 0.0) return fail("Wire, coil, coils and G must be above zero, and the coil above the wire")
        if (x < 0.0) return fail("Deflection cannot be below zero")
        val k = g * Math.pow(d, 4.0) / (8.0 * Math.pow(dm, 3.0) * n)
        val c = dm / d
        val wahl = (4 * c - 1) / (4 * c - 4) + 0.615 / c
        val f = k * x
        return EqResult(listOf(r("spring index C", c), r("rate k (N/mm)", k), r("force at deflection (N)", f), r("shear stress, Wahl (MPa)", wahl * 8.0 * f * dm / (Math.PI * d * d * d))), "Steel G is about 79 GPa; compare the stress with the wire's allowed shear stress")
    }

    /** MC10: bolt tightening torque (v = bolt dia mm, pitch mm, proof MPa, preload %, K). */
    fun boltTorque(v: List<BigDecimal>): EqResult {
        val d = v[0].toDouble(); val p = v[1].toDouble(); val proof = v[2].toDouble(); val pct = v[3].toDouble() / 100.0; val k = v[4].toDouble()
        if (d <= 0.0 || p <= 0.0 || p >= d || proof <= 0.0) return fail("Diameter, pitch and proof strength must be above zero, and the pitch under the diameter")
        if (pct <= 0.0 || pct > 1.0 || k <= 0.0) return fail("Preload must be 1 to 100 % and K above zero")
        val dt = d - 0.9382 * p
        val area = Math.PI / 4.0 * dt * dt
        val force = proof * area * pct
        return EqResult(listOf(r("stress area (mm²)", area), r("preload (kN)", force / 1000.0), r("torque (N·m)", k * d * force / 1000.0)), "T = K × d × F. K about 0.2 for plain dry steel, 0.15 oiled; 8.8 bolts have a proof strength of about 600 MPa")
    }

    /** MC11: metric thread data (v = nominal dia mm, pitch mm). */
    fun thread(v: List<BigDecimal>): EqResult {
        val d = v[0].toDouble(); val p = v[1].toDouble()
        if (d <= 0.0 || p <= 0.0 || p >= d) return fail("Diameter and pitch must be above zero, and the pitch under the diameter")
        return EqResult(
            listOf(r("tap drill (mm)", d - p), r("pitch diameter (mm)", d - 0.6495 * p), r("minor dia, bolt (mm)", d - 1.2269 * p), r("minor dia, nut (mm)", d - 1.0825 * p), r("thread depth, bolt (mm)", 0.6134 * p)),
            "ISO metric 60° thread. Tap drill = d − p gives about 75 % thread",
        )
    }

    /** MC12: milling speed and feed (v = cutter dia mm, cutting speed m/min, teeth, feed per tooth mm, depth mm, width mm). */
    fun speedFeed(v: List<BigDecimal>): EqResult {
        val d = v[0].toDouble(); val vc = v[1].toDouble(); val z = v[2].toDouble(); val fz = v[3].toDouble(); val ap = v[4].toDouble(); val ae = v[5].toDouble()
        if (d <= 0.0 || vc <= 0.0 || z <= 0.0 || fz <= 0.0) return fail("Diameter, speed, teeth and feed per tooth must be above zero")
        if (ap < 0.0 || ae < 0.0) return fail("Depth and width cannot be below zero")
        val rpm = 1000.0 * vc / (Math.PI * d)
        val feed = rpm * z * fz
        return EqResult(listOf(r("spindle rpm", rpm), r("feed (mm/min)", feed), r("removal rate (cm³/min)", ap * ae * feed / 1000.0)), "Cutting speed and feed per tooth come from the tool maker's chart; this only turns them into rpm and feed")
    }

    /** MC13: holes on a circle (v = circle dia mm, holes, start angle °). */
    fun boltCircle(v: List<BigDecimal>): EqResult {
        val dia = v[0].toDouble(); val n = v[1].toInt(); val start = v[2].toDouble()
        if (dia <= 0.0) return fail("The circle diameter must be above zero")
        if (n < 2 || n > 24) return fail("Holes must be from 2 to 24")
        val rows = ArrayList<EqRow>()
        rows += r("angle step (°)", 360.0 / n)
        rows += r("chord between holes (mm)", dia * Math.sin(Math.PI / n))
        for (i in 0 until n) {
            val a = Math.toRadians(start + 360.0 * i / n)
            val x = dia / 2.0 * Math.cos(a); val y = dia / 2.0 * Math.sin(a)
            rows += text("hole ${i + 1} (x, y)", ModeFmt.num(if (Math.abs(x) < 1e-9) 0.0 else x) + ", " + ModeFmt.num(if (Math.abs(y) < 1e-9) 0.0 else y))
        }
        return EqResult(rows, "The centre of the circle is (0, 0); the start angle is measured from the +X axis")
    }

    /** MC14: clearance or interference of a hole and a shaft from their limits (v = hole size, +dev, −dev, shaft size, +dev, −dev). */
    fun fit(v: List<BigDecimal>): EqResult {
        val hs = v[0].toDouble(); val hu = v[1].toDouble(); val hl = v[2].toDouble(); val ss = v[3].toDouble(); val su = v[4].toDouble(); val sl = v[5].toDouble()
        if (hs <= 0.0 || ss <= 0.0) return fail("Sizes must be above zero")
        if (hu < hl || su < sl) return fail("The upper deviation cannot be below the lower one")
        val holeMax = hs + hu; val holeMin = hs + hl; val shaftMax = ss + su; val shaftMin = ss + sl
        val maxC = holeMax - shaftMin; val minC = holeMin - shaftMax
        val kind = when { minC >= 0.0 -> "clearance fit"; maxC <= 0.0 -> "interference fit"; else -> "transition fit" }
        return EqResult(listOf(r("hole max", holeMax), r("hole min", holeMin), r("shaft max", shaftMax), r("shaft min", shaftMin), r("max clearance", maxC), r("min clearance (− = interference)", minC), text("fit", kind)), "Type the deviations with their signs; the ISO fit tables (H7/g6 and so on) are not built in")
    }

    /** MC15: hydraulic or pneumatic cylinder (v = bore mm, rod mm, pressure bar, stroke mm, flow L/min). */
    fun cylinder(v: List<BigDecimal>): EqResult {
        val bore = v[0].toDouble(); val rod = v[1].toDouble(); val bar = v[2].toDouble(); val stroke = v[3].toDouble(); val q = v[4].toDouble()
        if (bore <= 0.0 || rod < 0.0 || rod >= bore) return fail("Bore must be above zero and the rod smaller than the bore")
        if (bar <= 0.0 || stroke < 0.0 || q < 0.0) return fail("Pressure must be above zero; stroke and flow cannot be below zero")
        val aPush = Math.PI / 4.0 * bore * bore
        val aPull = aPush - Math.PI / 4.0 * rod * rod
        val qMm3 = q * 1e6 / 60.0
        val rows = arrayListOf(
            r("push force (kN)", bar * 0.1 * aPush / 1000.0), r("pull force (kN)", bar * 0.1 * aPull / 1000.0),
            r("piston area (cm²)", aPush / 100.0), r("annulus area (cm²)", aPull / 100.0),
            r("oil to extend (L)", aPush * stroke / 1e6), r("oil to retract (L)", aPull * stroke / 1e6),
        )
        if (q > 0.0) { rows += r("extend speed (mm/s)", qMm3 / aPush); rows += r("retract speed (mm/s)", qMm3 / aPull) }
        return EqResult(rows, "Force is pressure × area, with no friction loss; 1 bar = 0.1 N/mm²")
    }

    /** MC16: water in a full pipe (v = flow L/s, inner dia mm, length m, roughness mm). Swamee-Jain friction, water at 20 °C. */
    fun pipeFlow(v: List<BigDecimal>): EqResult {
        val q = v[0].toDouble() / 1000.0; val d = v[1].toDouble() / 1000.0; val len = v[2].toDouble(); val eps = v[3].toDouble() / 1000.0
        if (q <= 0.0 || d <= 0.0) return fail("Flow and diameter must be above zero")
        if (len < 0.0 || eps < 0.0) return fail("Length and roughness cannot be below zero")
        val area = Math.PI / 4.0 * d * d
        val vel = q / area
        val re = vel * d / 1.004e-6
        val f = if (re < 2000.0) 64.0 / re else {
            val x = Math.log10(eps / (3.7 * d) + 5.74 / Math.pow(re, 0.9))
            0.25 / (x * x)
        }
        val hf = f * len / d * vel * vel / (2 * 9.81)
        return EqResult(listOf(r("velocity (m/s)", vel), r("Reynolds number", re), r("friction factor", f), r("head loss (m)", hf), r("pressure drop (kPa)", hf * 9.81)), "Darcy-Weisbach with the Swamee-Jain friction factor, water at 20 °C; fittings are not counted. Steel roughness is about 0.045 mm")
    }

    /** MC18: air conditioner size from a rule-of-thumb load (v = room m², people, equipment W, lights W, W per m²). */
    fun acTonnage(v: List<BigDecimal>): EqResult {
        val area = v[0].toDouble(); val people = v[1].toDouble(); val equip = v[2].toDouble(); val lights = v[3].toDouble(); val per = v[4].toDouble()
        if (area <= 0.0 || per <= 0.0) return fail("Area and W per m² must be above zero")
        if (people < 0.0 || equip < 0.0 || lights < 0.0) return fail("Values cannot be below zero")
        val w = area * per + people * 100.0 + equip + lights
        val tr = w / 3517.0
        val sizes = listOf(0.75, 1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0)
        return EqResult(listOf(r("load (W)", w), r("load (BTU/h)", w * 3.412), r("tonnage (TR)", tr), text("size to use (ton)", sizes.firstOrNull { it >= tr - 1e-9 }?.let { num(it) } ?: "> 5, use several units")), "A rough rule: about 140 W per m² for a room in a hot, humid place with some sun; 100 W per person. A proper load calculation is needed for big jobs")
    }
}

/**
 * Everyday calculators of the Civil mode (catalog CV2 to CV17). Quantities use common site rules of thumb that are
 * stated in each note.
 */
object Civil {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ModeFmt.r(l, d)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)

    private const val SQFT_PER_M2 = 10.7639104167
    /** A bag of cement is 50 kg; at 1440 kg/m³ it is 0.0347 m³. */
    private const val BAG_M3 = 0.0347

    /** CV2: area of a field from its corner points (v = corners 3-6, unit 1 m / 2 ft, then x1 y1 ... x6 y6 in order round the field). */
    fun irregularLand(v: List<BigDecimal>): EqResult {
        val n = v[0].toInt(); val unit = v[1].toInt()
        if (n < 3 || n > 6) return fail("Corners must be from 3 to 6")
        if (unit != 1 && unit != 2) return fail("Unit is 1 for metres or 2 for feet")
        val xs = (0 until n).map { v[2 + 2 * it].toDouble() }; val ys = (0 until n).map { v[3 + 2 * it].toDouble() }
        var twice = 0.0; var peri = 0.0
        for (i in 0 until n) {
            val j = (i + 1) % n
            twice += xs[i] * ys[j] - xs[j] * ys[i]
            peri += Math.hypot(xs[j] - xs[i], ys[j] - ys[i])
        }
        val area = Math.abs(twice) / 2.0
        if (area <= 0.0) return fail("The corners enclose no area; check the order round the field")
        val sqft = if (unit == 1) area * SQFT_PER_M2 else area
        return EqResult(
            listOf(r("area (m²)", sqft / SQFT_PER_M2), r("area (ft²)", sqft), r("perimeter", peri), r("decimal / শতাংশ", sqft / 435.6), r("katha (720 ft²)", sqft / 720.0)),
            "Type the corners in order round the field (all x y pairs from your tape and a baseline); a decimal is 435.6 ft² and a katha 720 ft² here, but local katha differs",
        )
    }

    /** CV3: add two lengths written in feet and inches (v = ft1, in1, ft2, in2). */
    fun feetInches(v: List<BigDecimal>): EqResult {
        val inches = (v[0].toDouble() + v[2].toDouble()) * 12.0 + v[1].toDouble() + v[3].toDouble()
        val neg = inches < 0.0
        val a = Math.abs(inches)
        val ft = Math.floor(a / 12.0)
        val rest = a - ft * 12.0
        val txt = (if (neg) "−" else "") + ModeFmt.num(ft) + " ft " + ModeFmt.num(Math.round(rest * 100.0) / 100.0) + " in"
        return EqResult(listOf(text("feet and inches", txt), r("total inches", inches), r("cm", inches * 2.54), r("m", inches * 0.0254), r("mm", inches * 25.4)), null)
    }

    /** CV5: bricks of a wall (v = length m, height m, brick L mm, W mm, H mm, mortar mm, openings m², waste %). */
    fun bricks(v: List<BigDecimal>): EqResult {
        val l = v[0].toDouble(); val h = v[1].toDouble(); val bl = v[2].toDouble(); val bw = v[3].toDouble(); val bh = v[4].toDouble(); val m = v[5].toDouble(); val open = v[6].toDouble(); val waste = v[7].toDouble() / 100.0
        if (l <= 0.0 || h <= 0.0 || bl <= 0.0 || bw <= 0.0 || bh <= 0.0) return fail("Wall and brick sizes must be above zero")
        if (m < 0.0 || open < 0.0 || waste < 0.0) return fail("Mortar, openings and waste cannot be below zero")
        val net = l * h - open
        if (net <= 0.0) return fail("The openings are bigger than the wall")
        val faceM2 = (bl + m) / 1000.0 * (bh + m) / 1000.0
        val count = net / faceM2
        val brickVol = count * bl * bw * bh / 1e9
        val wallVol = net * bw / 1000.0
        return EqResult(listOf(r("net wall area (m²)", net), r("bricks", count), r("bricks with waste", count * (1 + waste)), r("bricks per m²", 1.0 / faceM2), r("mortar (m³)", Math.max(0.0, wallVol - brickVol))), "A wall one brick wide (thickness = the brick width W, bricks laid lengthwise); for a thicker wall multiply by the layers across")
    }

    /** CV6: plaster materials (v = area m², thickness mm, sand parts for 1 part cement, waste %). */
    fun plaster(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val t = v[1].toDouble(); val sand = v[2].toDouble(); val waste = v[3].toDouble() / 100.0
        if (a <= 0.0 || t <= 0.0 || sand <= 0.0) return fail("Area, thickness and sand parts must be above zero")
        if (waste < 0.0) return fail("Waste cannot be below zero")
        val wet = a * t / 1000.0 * (1 + waste)
        val dry = wet * 1.27
        val cement = dry / (1 + sand)
        return EqResult(listOf(r("wet mortar (m³)", wet), r("dry volume (m³)", dry), r("cement (m³)", cement), r("cement (50 kg bags)", cement / BAG_M3), r("sand (m³)", dry * sand / (1 + sand))), "Dry volume is 1.27 times the wet volume; one bag is 0.0347 m³. Sand is dry loose sand")
    }

    /** CV8: concrete members and their materials (v = number, L m, W m, D m, cement, sand, stone parts). */
    fun members(v: List<BigDecimal>): EqResult {
        val n = v[0].toDouble(); val l = v[1].toDouble(); val w = v[2].toDouble(); val d = v[3].toDouble()
        val c = v[4].toDouble(); val s = v[5].toDouble(); val g = v[6].toDouble()
        if (n <= 0.0 || l <= 0.0 || w <= 0.0 || d <= 0.0) return fail("Number and sizes must be above zero")
        if (c <= 0.0 || s < 0.0 || g < 0.0) return fail("The mix parts cannot be zero or below")
        val vol = n * l * w * d
        val dry = vol * 1.54
        val sum = c + s + g
        return EqResult(
            listOf(r("concrete each (m³)", l * w * d), r("concrete total (m³)", vol), r("cement (50 kg bags)", dry * c / sum / BAG_M3), r("sand (m³)", dry * s / sum), r("stone (m³)", dry * g / sum), r("side forms (m²)", n * 2 * (l + w) * d)),
            "For slabs, beams, columns and footings: L × W × D of each member. Dry volume = 1.54 × wet; side forms are the four sides only, not the bottom",
        )
    }

    /** CV9: floor tiles (v = room L m, W m, tile L mm, tile W mm, joint mm, waste %, tiles per box). */
    fun tiles(v: List<BigDecimal>): EqResult {
        val l = v[0].toDouble(); val w = v[1].toDouble(); val tl = v[2].toDouble(); val tw = v[3].toDouble(); val gap = v[4].toDouble(); val waste = v[5].toDouble() / 100.0; val box = v[6].toDouble()
        if (l <= 0.0 || w <= 0.0 || tl <= 0.0 || tw <= 0.0) return fail("Room and tile sizes must be above zero")
        if (gap < 0.0 || waste < 0.0 || box < 0.0) return fail("Joint, waste and box cannot be below zero")
        val per = (tl + gap) / 1000.0 * (tw + gap) / 1000.0
        val raw = l * w / per
        val withWaste = Math.ceil(raw * (1 + waste))
        val rows = arrayListOf(r("room area (m²)", l * w), r("tiles (no waste)", Math.ceil(raw)), r("tiles with waste", withWaste), r("room area (ft²)", l * w * SQFT_PER_M2))
        if (box > 0.0) rows += r("boxes", Math.ceil(withWaste / box))
        return EqResult(rows, "Tiles per box 0 skips the box count; 5 to 10 % waste is usual, more for diagonal laying")
    }

    /** CV10: paint (v = area m², coats, coverage m² per litre, openings m², waste %). */
    fun paint(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val coats = v[1].toDouble(); val cov = v[2].toDouble(); val open = v[3].toDouble(); val waste = v[4].toDouble() / 100.0
        if (a <= 0.0 || coats <= 0.0 || cov <= 0.0) return fail("Area, coats and coverage must be above zero")
        if (open < 0.0 || waste < 0.0 || open >= a) return fail("Openings must be under the area and waste cannot be below zero")
        val net = a - open
        val litres = net * coats / cov * (1 + waste)
        return EqResult(listOf(r("paint area (m²)", net), r("paint (litres)", litres), r("paint (US gal)", litres / 3.785411784)), "Coverage is on the tin (about 10 to 14 m² per litre for emulsion on a smooth wall); a rough wall takes more")
    }

    /** CV11: cut and fill (v = L m, W m, average depth m, swell %, truck m³). */
    fun cutFill(v: List<BigDecimal>): EqResult {
        val l = v[0].toDouble(); val w = v[1].toDouble(); val d = v[2].toDouble(); val swell = v[3].toDouble() / 100.0; val truck = v[4].toDouble()
        if (l <= 0.0 || w <= 0.0 || d <= 0.0) return fail("Length, width and depth must be above zero")
        if (swell < 0.0 || truck < 0.0) return fail("Swell and truck size cannot be below zero")
        val bank = l * w * d
        val loose = bank * (1 + swell)
        val rows = arrayListOf(r("in place (m³)", bank), r("loose, after digging (m³)", loose), r("in place (ft³)", bank * 35.3146667))
        if (truck > 0.0) rows += r("truck loads", Math.ceil(loose / truck))
        return EqResult(rows, "Soil swells when dug (about 15 to 30 %); the truck size 0 skips the loads")
    }

    /** CV12: water tank (v = shape 1 box 2 cylinder, A m, B m, H m, fill %, people, litres per person a day). */
    fun waterTank(v: List<BigDecimal>): EqResult {
        val shape = v[0].toInt(); val a = v[1].toDouble(); val b = v[2].toDouble(); val h = v[3].toDouble(); val fill = v[4].toDouble() / 100.0; val people = v[5].toDouble(); val per = v[6].toDouble()
        if (shape != 1 && shape != 2) return fail("Shape is 1 for a box or 2 for a cylinder")
        if (a <= 0.0 || h <= 0.0 || (shape == 1 && b <= 0.0)) return fail("Sizes must be above zero (a box needs L in A and W in B; a cylinder needs the diameter in A)")
        if (fill <= 0.0 || fill > 1.0 || people < 0.0 || per < 0.0) return fail("Fill is 1 to 100 %; people and use cannot be below zero")
        val m3 = (if (shape == 1) a * b * h else Math.PI / 4.0 * a * a * h) * fill
        val rows = arrayListOf(r("water (m³)", m3), r("water (litres)", m3 * 1000.0), r("water (US gal)", m3 * 264.172052), r("water (imperial gal)", m3 * 219.969157))
        if (people > 0.0 && per > 0.0) rows += r("days of supply", m3 * 1000.0 / (people * per))
        return EqResult(rows, "People 0 skips the days; about 135 litres per person a day is a common city figure")
    }

    /** CV13: stairs (v = total rise mm, wanted riser mm, tread mm (0 = automatic)). */
    fun stairs(v: List<BigDecimal>): EqResult {
        val rise = v[0].toDouble(); val wanted = v[1].toDouble(); val tread0 = v[2].toDouble()
        if (rise <= 0.0 || wanted <= 0.0) return fail("Total rise and riser must be above zero")
        if (tread0 < 0.0) return fail("Tread cannot be below zero")
        val steps = Math.max(1.0, Math.round(rise / wanted).toDouble())
        val riser = rise / steps
        val tread = if (tread0 > 0.0) tread0 else Math.max(150.0, 630.0 - 2.0 * riser)
        val run = (steps - 1.0) * tread
        val comfort = 2.0 * riser + tread
        return EqResult(
            listOf(r("risers", steps), r("treads", steps - 1.0), r("riser (mm)", riser), r("tread (mm)", tread), r("going, total (mm)", run), r("slope (°)", Math.toDegrees(Math.atan(riser / tread))), r("2 × riser + tread (mm)", comfort), text("comfort", if (comfort in 550.0..700.0) "comfortable" else "check: 550 to 700 is the usual range")),
            "Automatic tread follows 2 × riser + tread = 630 mm; check your local building code for limits",
        )
    }

    /** CV16: cutting length of a bent bar (v = outer length mm, bar dia mm, 45° bends, 90° bends, 135° bends, 9d hooks). */
    fun barCutting(v: List<BigDecimal>): EqResult {
        val outer = v[0].toDouble(); val d = v[1].toDouble(); val b45 = v[2].toDouble(); val b90 = v[3].toDouble(); val b135 = v[4].toDouble(); val hooks = v[5].toDouble()
        if (outer <= 0.0 || d <= 0.0) return fail("Outer length and bar diameter must be above zero")
        if (b45 < 0.0 || b90 < 0.0 || b135 < 0.0 || hooks < 0.0) return fail("Counts cannot be below zero")
        val cut = outer - (b45 * 1.0 + b90 * 2.0 + b135 * 3.0) * d + hooks * 9.0 * d
        if (cut <= 0.0) return fail("The deductions are bigger than the length")
        return EqResult(listOf(r("cutting length (mm)", cut), r("weight (kg)", d * d / 162.0 * cut / 1000.0)), "Outer length is the sum of the outside lengths of the bar as drawn. Deductions: 45° bend 1d, 90° bend 2d, 135° bend 3d; a standard hook adds 9d. Weight = d²/162 kg per metre")
    }

    /** CV17: shuttering area (v = member 1 slab, 2 beam, 3 column, 4 wall; L m, W m, D m, count). */
    fun shuttering(v: List<BigDecimal>): EqResult {
        val kind = v[0].toInt(); val l = v[1].toDouble(); val w = v[2].toDouble(); val d = v[3].toDouble(); val n = v[4].toDouble()
        if (kind < 1 || kind > 4) return fail("Member is 1 slab, 2 beam, 3 column, 4 wall")
        if (l <= 0.0 || n <= 0.0 || d <= 0.0 || (kind != 4 && w <= 0.0)) return fail("Sizes and count must be above zero")
        val each = when (kind) {
            1 -> l * w + 2.0 * (l + w) * d       // soffit and the four edges
            2 -> (w + 2.0 * d) * l               // bottom and two sides
            3 -> 2.0 * (l + w) * d               // four sides, D is the height
            else -> 2.0 * l * d                  // both faces, D is the height
        }
        return EqResult(listOf(r("each (m²)", each), r("total (m²)", each * n), r("total (ft²)", each * n * SQFT_PER_M2)), "Slab: L × W (soffit) + edges, D = thickness. Beam: L length, W width, D depth. Column: L × W section, D = height. Wall: L length, D = height, both faces")
    }

    /** CV15: rough house cost (v = floor area ft², floors, rate per ft², extra %, contingency %). */
    fun houseCost(v: List<BigDecimal>): EqResult {
        val area = v[0].toDouble(); val floors = v[1].toDouble(); val rate = v[2].toDouble(); val extra = v[3].toDouble() / 100.0; val cont = v[4].toDouble() / 100.0
        if (area <= 0.0 || floors <= 0.0 || rate <= 0.0) return fail("Area, floors and rate must be above zero")
        if (extra < 0.0 || cont < 0.0) return fail("Extra and contingency cannot be below zero")
        val build = area * floors * rate
        val withExtra = build * (1 + extra)
        return EqResult(listOf(r("built area (ft²)", area * floors), r("building cost", build), r("with extra work", withExtra), r("with contingency", withExtra * (1 + cont)), r("cost per floor", withExtra * (1 + cont) / floors)), "The rate per ft² is your local builder's rate; extra work = site work, sanitary, electrical and the like")
    }
}

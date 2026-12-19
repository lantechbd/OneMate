package com.lantechbd.onemate.engine

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// v0.1.315: Gerber (RS-274X, millimetres, 4.6 format) and Excellon drill files of the PCB (K-11). Layers: copper (top, bottom,
// two inner planes with four layers), solder mask, top silk (the outline of every part, no text), board outline, drill.
// The files come from the same pads, traces and vias that the rule check reads. Always run the check of the board maker.

object PcbGerber {
    private const val MASK_GROW = 0.1       // mm, the mask opening is this much wider than the pad on every side
    private const val PLANE_CLEAR = 0.3     // mm, copper-free ring round a hole that does not belong to the plane
    private const val OUTLINE_W = 0.1
    private const val SILK_W = 0.15

    /** Gerber number for 4.6 format: millimetres times 1 000 000, no decimal point. */
    private fun n(v: Double): String = Math.round(v * 1_000_000.0).toString()

    private class Sheet(val width: Double, val height: Double, function: String, polarityNote: String = "") {
        val sb = StringBuilder()
        val apertures = LinkedHashMap<String, Int>()
        init {
            sb.append("G04 OneMate PCB ").append(polarityNote).append("*\n")
            sb.append("%TF.GenerationSoftware,OneMate,PCB*%\n")
            sb.append("%TF.FileFunction,").append(function).append("*%\n")
            sb.append("%FSLAX46Y46*%\n%MOMM*%\n%LPD*%\n")
        }
        // The aperture list is written first, so the body is kept apart and joined at the end
        val body = StringBuilder()
        fun aperture(diameter: Double): Int {
            val key = "C," + n(diameter)
            return apertures.getOrPut(key) { 10 + apertures.size }
        }
        fun use(d: Int) { body.append("D").append(d).append("*\n") }
        fun x(v: Double) = n(v)
        fun y(v: Double) = n(height - v)   // Gerber y runs up, the board y runs down
        fun flash(ap: Int, px: Double, py: Double) { use(ap); body.append("X").append(x(px)).append("Y").append(y(py)).append("D03*\n") }
        fun line(ap: Int, x1: Double, y1: Double, x2: Double, y2: Double) {
            use(ap)
            body.append("X").append(x(x1)).append("Y").append(y(y1)).append("D02*\n")
            body.append("X").append(x(x2)).append("Y").append(y(y2)).append("D01*\n")
        }
        fun rectLines(ap: Int, x1: Double, y1: Double, x2: Double, y2: Double) {
            line(ap, x1, y1, x2, y1); line(ap, x2, y1, x2, y2); line(ap, x2, y2, x1, y2); line(ap, x1, y2, x1, y1)
        }
        fun finish(): String {
            val out = StringBuilder(sb)
            for ((key, d) in apertures) out.append("%ADD").append(d).append(key.substring(0, 1)).append(',').append(trim(key.substring(2))).append("*%\n")
            out.append("G01*\n").append(body).append("M02*\n")
            return out.toString()
        }
        private fun trim(micro: String): String = String.format(java.util.Locale.US, "%.6f", micro.toLong() / 1_000_000.0)
    }

    private fun copper(layout: PcbLayout, pads: List<PcbPad>, layer: Int, function: String): String {
        val s = Sheet(layout.width, layout.height, function)
        val padAp = s.aperture(Pcb.PAD_DIAMETER)
        val viaAp = s.aperture(PcbRules.VIA_DIAMETER)
        val traceAp = s.aperture(PcbRoute.TRACE_WIDTH)
        for (p in pads) s.flash(padAp, p.x, p.y)
        for (v in layout.vias) s.flash(viaAp, v.x, v.y)
        for (g in layout.segs) if (g.layer == layer) s.line(traceAp, g.x1, g.y1, g.x2, g.y2)
        return s.finish()
    }

    /** An inner plane: the whole board is copper, with a clear ring round every hole that is not on this plane's net. */
    private fun plane(layout: PcbLayout, pads: List<PcbPad>, net: Int, function: String): String {
        val s = Sheet(layout.width, layout.height, function, "plane")
        val clearPad = s.aperture(Pcb.PAD_DIAMETER + 2 * PLANE_CLEAR)
        val clearVia = s.aperture(PcbRules.VIA_DIAMETER + 2 * PLANE_CLEAR)
        val edge = 0.3   // the copper stays this far from the board edge
        s.body.append("G36*\n")
        s.body.append("X").append(s.x(edge)).append("Y").append(s.y(edge)).append("D02*\n")
        s.body.append("G01*\nX").append(s.x(layout.width - edge)).append("Y").append(s.y(edge)).append("D01*\n")
        s.body.append("X").append(s.x(layout.width - edge)).append("Y").append(s.y(layout.height - edge)).append("D01*\n")
        s.body.append("X").append(s.x(edge)).append("Y").append(s.y(layout.height - edge)).append("D01*\n")
        s.body.append("X").append(s.x(edge)).append("Y").append(s.y(edge)).append("D01*\nG37*\n")
        s.body.append("%LPC*%\n")
        for (p in pads) if (p.net != net) s.flash(clearPad, p.x, p.y)
        for (v in layout.vias) if (v.net != net) s.flash(clearVia, v.x, v.y)
        s.body.append("%LPD*%\n")
        return s.finish()
    }

    private fun mask(layout: PcbLayout, pads: List<PcbPad>, function: String): String {
        val s = Sheet(layout.width, layout.height, function)
        val ap = s.aperture(Pcb.PAD_DIAMETER + 2 * MASK_GROW)
        for (p in pads) s.flash(ap, p.x, p.y)   // vias stay covered (tented)
        return s.finish()
    }

    private fun silk(layout: PcbLayout, pads: List<PcbPad>): String {
        val s = Sheet(layout.width, layout.height, "Legend,Top")
        val ap = s.aperture(SILK_W)
        for (group in pads.groupBy { it.partId }.values) {
            val x1 = group.minOf { it.x } - 1.4
            val y1 = group.minOf { it.y } - 1.4
            val x2 = group.maxOf { it.x } + 1.4
            val y2 = group.maxOf { it.y } + 1.4
            s.rectLines(ap, x1, y1, x2, y2)
        }
        return s.finish()
    }

    private fun outline(layout: PcbLayout): String {
        val s = Sheet(layout.width, layout.height, "Profile,NP")
        val ap = s.aperture(OUTLINE_W)
        s.rectLines(ap, 0.0, 0.0, layout.width, layout.height)
        return s.finish()
    }

    /** Excellon drill file: pads (plated) and vias (plated), metric, decimal coordinates. */
    private fun drill(layout: PcbLayout, pads: List<PcbPad>): String {
        val sb = StringBuilder()
        sb.append("M48\n; OneMate PCB drill file\n; #@! TF.FileFunction,Plated,1,${if (layout.layers >= 2) layout.layers else 1},PTH\nMETRIC,TZ\n")
        sb.append("T1C").append(String.format(java.util.Locale.US, "%.3f", Pcb.DRILL)).append("\n")
        if (layout.vias.isNotEmpty()) sb.append("T2C").append(String.format(java.util.Locale.US, "%.3f", PcbRules.VIA_DRILL)).append("\n")
        sb.append("%\nT1\n")
        fun hole(x: Double, y: Double) = sb.append("X").append(String.format(java.util.Locale.US, "%.3f", x)).append("Y").append(String.format(java.util.Locale.US, "%.3f", layout.height - y)).append("\n")
        for (p in pads) hole(p.x, p.y)
        if (layout.vias.isNotEmpty()) { sb.append("T2\n"); for (v in layout.vias) hole(v.x, v.y) }
        sb.append("T0\nM30\n")
        return sb.toString()
    }

    /** All files by name. One layer: bottom copper only (the copper side), with its mask. */
    fun files(layout: PcbLayout, pads: List<PcbPad>, nets: PcbNets): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val layers = layout.layers
        // Six layer boards have no Gerber set yet (SVG only); say so instead of giving wrong files
        if (layers >= 6) { out["README.txt"] = "OneMate PCB, 6 layer: Gerber files are not made yet. Use the SVG export.\n"; return out }
        if (layers >= 2) out["OneMate-PCB.GTL"] = copper(layout, pads, 0, "Copper,L1,Top")
        if (layers >= 4) {
            val gnd = nets.names.indexOf("GND")
            val pwr = nets.names.indexOf("+V")
            out["OneMate-PCB.G2"] = plane(layout, pads, gnd, "Copper,L2,Inr")
            out["OneMate-PCB.G3"] = plane(layout, pads, pwr, "Copper,L3,Inr")
        }
        out["OneMate-PCB.GBL"] = copper(layout, pads, 1, if (layers >= 4) "Copper,L4,Bot" else if (layers >= 2) "Copper,L2,Bot" else "Copper,L1,Bot")
        if (layers >= 2) out["OneMate-PCB.GTS"] = mask(layout, pads, "Soldermask,Top")
        out["OneMate-PCB.GBS"] = mask(layout, pads, "Soldermask,Bot")
        out["OneMate-PCB.GTO"] = silk(layout, pads)
        out["OneMate-PCB.GKO"] = outline(layout)
        out["OneMate-PCB.DRL"] = drill(layout, pads)
        out["README.txt"] = "OneMate PCB, ${layout.layers} layer, ${layout.width} x ${layout.height} mm.\n" +
            "GTL top copper, GBL bottom copper" + (if (layers >= 4) ", G2 inner plane GND, G3 inner plane +V" else "") +
            ", GTS/GBS solder mask, GTO top silk (part outlines only, no text), GKO board outline, DRL drill (Excellon, plated, metric).\n" +
            "Copper gap used 0.15 mm, trace 0.4 mm, pad 1.8 mm with 0.9 mm hole, via 1.0 mm with 0.4 mm hole.\n" +
            "Made from a simple tool: check the files in a Gerber viewer and with the board maker's own check before ordering.\n"
        return out
    }

    fun zip(files: Map<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { z ->
            for ((name, text) in files) {
                z.putNextEntry(ZipEntry(name))
                z.write(text.toByteArray(Charsets.UTF_8))
                z.closeEntry()
            }
        }
        return bytes.toByteArray()
    }
}

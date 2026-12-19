package com.lantechbd.onemate.engine

import java.util.Locale

// v0.1.313: the PCB as one SVG file, 1 unit = 1 mm (the file opens at real size). Layers are groups: outline, bottom copper,
// top copper, vias, pads with holes, names (silk), so a viewer or a CAD program can switch them.

object PcbSvg {
    /** Section ids of the export sheet (v0.1.330). FULL draws everything; the others draw the board plus one kind of item. */
    const val OUTLINE = 1
    const val TOP_COPPER = 2
    const val BOTTOM_COPPER = 3
    const val SILK = 4
    const val DRILL = 5
    const val FULL = 6
    const val INNER1 = 7   // six layer boards: inner signal layer 1 (L3)
    const val INNER2 = 8   // six layer boards: inner signal layer 2 (L4)

    private fun n(v: Double): String = String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')

    fun build(layout: PcbLayout, pads: List<PcbPad>, names: Map<Int, String>, nets: PcbNets, section: Int = FULL): String {
        fun has(vararg ids: Int) = section == FULL || section in ids
        val w = layout.width
        val h = layout.height
        val sb = StringBuilder()
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${n(w)}mm\" height=\"${n(h)}mm\" viewBox=\"0 0 ${n(w)} ${n(h)}\">\n")
        sb.append("<title>OneMate PCB ${layout.layers} layer</title>\n")
        sb.append("<g id=\"board-outline\"><rect x=\"0\" y=\"0\" width=\"${n(w)}\" height=\"${n(h)}\" rx=\"2\" fill=\"#1F6B4A\" stroke=\"#F2F2E8\" stroke-width=\"0.2\"/></g>\n")
        fun traces(layer: Int, id: String, color: String) {
            sb.append("<g id=\"$id\" stroke=\"$color\" stroke-width=\"${n(PcbRoute.TRACE_WIDTH)}\" stroke-linecap=\"round\" fill=\"none\">\n")
            for (s in layout.segs) if (s.layer == layer) sb.append("<line x1=\"${n(s.x1)}\" y1=\"${n(s.y1)}\" x2=\"${n(s.x2)}\" y2=\"${n(s.y2)}\" data-net=\"${nets.names.getOrElse(s.net) { "N" }}\"/>\n")
            sb.append("</g>\n")
        }
        if (layout.layers >= 6 && has(INNER2)) traces(3, "copper-inner2", "#5BC27A")
        if (layout.layers >= 6 && has(INNER1)) traces(2, "copper-inner1", "#9B6BE0")
        if (has(BOTTOM_COPPER)) traces(1, "copper-bottom", "#4B8FE0")
        if (has(TOP_COPPER)) traces(0, "copper-top", "#E0584B")
        val copper = has(TOP_COPPER, BOTTOM_COPPER, INNER1, INNER2)
        val holes = has(DRILL)
        // Rings only on copper sections; holes are board coloured on copper sections and dark on the drill section
        val holeColor = if (section == DRILL) "#101010" else "#1F6B4A"
        sb.append("<g id=\"vias\">\n")
        if (copper || holes) for (v in layout.vias) {
            if (copper) sb.append("<circle cx=\"${n(v.x)}\" cy=\"${n(v.y)}\" r=\"${n(PcbRules.VIA_DIAMETER / 2)}\" fill=\"#E0A93B\"/>\n")
            sb.append("<circle cx=\"${n(v.x)}\" cy=\"${n(v.y)}\" r=\"${n(PcbRules.VIA_DRILL / 2)}\" fill=\"$holeColor\"/>\n")
        }
        sb.append("</g>\n<g id=\"pads\">\n")
        if (copper || holes) for (p in pads) {
            if (copper) sb.append("<circle cx=\"${n(p.x)}\" cy=\"${n(p.y)}\" r=\"${n(Pcb.PAD_DIAMETER / 2)}\" fill=\"#E0A93B\"/>\n")
            sb.append("<circle cx=\"${n(p.x)}\" cy=\"${n(p.y)}\" r=\"${n(Pcb.DRILL / 2)}\" fill=\"$holeColor\"/>\n")
        }
        sb.append("</g>\n<g id=\"silk-names\" fill=\"#FFFFFF\" font-family=\"Arial, Helvetica, sans-serif\" font-size=\"1.4\" text-anchor=\"middle\">\n")
        if (has(SILK)) for ((id, name) in names) {
            val mine = pads.filter { it.partId == id }
            if (mine.isEmpty()) continue
            val cx = mine.map { it.x }.average()
            val cy = mine.minOf { it.y } - 1.8
            sb.append("<text x=\"${n(cx)}\" y=\"${n(cy)}\">$name</text>\n")
        }
        sb.append("</g>\n</svg>\n")
        return sb.toString()
    }
}

package com.lantechbd.onemate.engine

/** v0.1.454: one saved line: fields with a tab between them. A tab, a new line and the escape sign inside a field are written as \t, \n and \\. */
object SavedRow {
    fun row(vararg fields: Any?): String = fields.joinToString("\t") { f ->
        val s = when (f) { null -> ""; true -> "1"; false -> "0"; else -> f.toString() }
        s.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "").replace("\n", "\\n")
    }

    fun cells(line: String): List<String> = line.split('\t').map { c ->
        if ('\\' !in c) return@map c
        val out = StringBuilder()
        var i = 0
        while (i < c.length) {
            if (c[i] == '\\' && i + 1 < c.length) { out.append(when (c[i + 1]) { 't' -> '\t'; 'n' -> '\n'; else -> c[i + 1] }); i += 2 } else { out.append(c[i]); i++ }
        }
        out.toString()
    }
}

/** The fields of a saved line by their place; what is missing gets the value of a new one, so a line of an older version can still be read. */
class SavedCells(line: String) {
    private val c = SavedRow.cells(line)
    fun text(i: Int, or: String = ""): String = c.getOrNull(i) ?: or
    fun int(i: Int, or: Int = 0): Int = c.getOrNull(i)?.toIntOrNull() ?: or
    fun long(i: Int, or: Long = 0L): Long = c.getOrNull(i)?.toLongOrNull() ?: or
    fun num(i: Int, or: Double = 0.0): Double = c.getOrNull(i)?.toDoubleOrNull() ?: or
    fun on(i: Int, or: Boolean = false): Boolean = when (c.getOrNull(i)) { "1" -> true; "0" -> false; else -> or }
}

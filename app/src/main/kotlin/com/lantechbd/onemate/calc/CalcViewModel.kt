package com.lantechbd.onemate.calc

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lantechbd.onemate.OneMateApp
import com.lantechbd.onemate.data.NAME_MAX
import com.lantechbd.onemate.engine.DisplayFmt
import com.lantechbd.onemate.engine.Sci
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Holds the calculator state, forwards actions to the pure reducer and saves finished calculations. */
class CalcViewModel(app: Application) : AndroidViewModel(app) {
    private val history = (app as OneMateApp).history
    private val prefs = app.getSharedPreferences("ui_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        CalcState(
            // Angle unit (0 degrees, 1 radians, 2 gradians); older versions saved only a degrees flag
            angle = prefs.getInt("angle", if (prefs.getBoolean("degrees", true)) 0 else 1),
            vars = loadVars(),
            // Result style (Norm / Fix / Sci, SI letters) and repeating decimals, as left last time
            fmt = DisplayFmt(prefs.getInt("fmt_mode", 0).coerceIn(0, 2), prefs.getInt("fmt_digits", 0).coerceIn(0, 10), prefs.getBoolean("fmt_si", false)),
            recur = prefs.getBoolean("recur", false),
        ),
    )
    init {
        // The last expression and cursor come back after the app was closed by the system
        val saved = prefs.getString("lastExpr", "") ?: ""
        if (saved.isNotEmpty()) {
            val base = _state.value.copy(expression = saved, cursor = prefs.getInt("lastCursor", saved.length).coerceIn(0, saved.length))
            _state.value = try { CalcReducer.reduce(base, CalcAction.SetAngle(base.angle)) } catch (e: Exception) { _state.value }
        }
    }
    val state: StateFlow<CalcState> = _state.asStateFlow()
    /** Calculator line id -> history entry id, so a line can be named right on the calculator screen. */
    private val historyIds = HashMap<Long, String>()

    private val _labels = MutableStateFlow<Map<String, String>>(emptyMap())
    /** Labels the user gave to single numbers of the running calculation (number text -> label). */
    val labels: StateFlow<Map<String, String>> = _labels.asStateFlow()

    /** Sets (or, with empty text, removes) the label of a number. */
    fun setLabel(token: String, text: String) {
        val clean = text.trim().take(60)
        _labels.value = if (clean.isEmpty()) _labels.value - token else _labels.value + (token to clean)
    }

    private val _hint = MutableStateFlow<NumberHint?>(null)
    /** The number that blinks after an operator, a function or "=" (tap it to add a note). */
    val hint: StateFlow<NumberHint?> = _hint.asStateFlow()
    private var hintSerial = 0

    private val _lineNames = MutableStateFlow<Map<Long, String>>(emptyMap())
    /** Names given to finished lines on the calculator (line id -> name). */
    val lineNames: StateFlow<Map<Long, String>> = _lineNames.asStateFlow()

    private val _lineLabels = MutableStateFlow<Map<Long, Map<String, String>>>(emptyMap())
    /** Number labels of the finished lines on the calculator (line id -> number text -> label). */
    val lineLabels: StateFlow<Map<Long, Map<String, String>>> = _lineLabels.asStateFlow()

    /** The result of a finished line starts to blink: it asks to be saved (nothing when the line is gone or named). */
    private fun blinkResult(lineId: Long, key: String) {
        if (_state.value.lines.none { it.id == lineId } || !_lineNames.value[lineId].isNullOrEmpty()) return
        hintSerial += 1
        _hint.value = NumberHint(hintSerial, android.os.SystemClock.uptimeMillis(), lineId, key, result = true)
    }

    /** Sets (or removes) the label of one number of a finished line and saves it in the history. */
    fun setLineLabel(lineId: Long, token: String, text: String) {
        val clean = text.trim().take(60)
        val current = _lineLabels.value[lineId].orEmpty()
        val updated = if (clean.isEmpty()) current - token else current + (token to clean)
        _lineLabels.value = _lineLabels.value + (lineId to updated)
        historyIds[lineId]?.let { id -> history.setNotes(id, updated.entries.joinToString("\n") { it.key + "\t" + it.value }) }
        // The last number of the newest line was just saved: now its result asks to be saved
        val newest = _state.value.lines.lastOrNull()
        if (clean.isNotEmpty() && newest?.id == lineId && numberSpans(newest.expression).lastOrNull()?.key == token) blinkResult(lineId, token)
    }

    /** Saves a name for a calculator line (the line is already in the history). */
    fun nameLine(lineId: Long, name: String) {
        val clean = name.trim().take(NAME_MAX)
        _lineNames.value = if (clean.isEmpty()) _lineNames.value - lineId else _lineNames.value + (lineId to clean)
        historyIds[lineId]?.let { history.rename(it, clean) }
    }

    /** The values of the STO variables saved last time. */
    private fun loadVars(): Map<String, BigDecimal> {
        val map = HashMap<String, BigDecimal>()
        for (name in Sci.VARIABLES) {
            val text = prefs.getString("var_$name", null) ?: continue
            try { map[name] = BigDecimal(text) } catch (e: NumberFormatException) { /* ignore a damaged value */ }
        }
        return map
    }

    /**
     * Keeps a result that is only shown live (no equals pressed) in the history, when the user clears the screen or leaves for another mode.
     * A lone number, a line that was just finished and an expression that is already the last line are left out.
     */
    fun saveLive() {
        // v0.1.429: by default only "=" saves; the Settings switch "Keep calculations without =" turns this on
        if (!com.lantechbd.onemate.ui.UiSettings.keepLive) return
        val now = _state.value
        if (now.expression == liveExpression) return
        // An unfinished calculation (ending in an operator, like "231 +") or a lone number is never kept
        val trimmed = now.expression.trimEnd()
        if (trimmed.isEmpty() || trimmed.last() in "+\u2212\u00D7\u00F7^(-*/") return
        if (numberSpans(now.expression).size < 2 && now.expression.none { it.isLetter() || it == '!' || it == '%' }) return
        val worked = now.expression.any { it in "+\u2212\u00D7\u00F7%^(!" || it.isLetter() }
        if (now.seeded || !worked || now.resultValue == null || now.result == "Error") return
        if (now.lines.lastOrNull()?.expression == now.expression) return
        val numbers = numberSpans(now.expression).map { it.key }.toSet()
        val notes = _labels.value.filterKeys { it in numbers }.entries.joinToString("\n") { it.key + "\t" + it.value }
        liveId = history.add(now.expression, now.result, notes)
        liveExpression = now.expression
    }

    // v0.1.280: chained calculations. After "=" the result starts the next calculation; when the user continues it with an
    // operator and presses "=" again, the history card of the first calculation grows by one step instead of a new card.
    /** Calculator line id of the card that a continuation would extend. */
    private var chainCandidate: Long? = null
    /** The seed (the earlier result as the new expression starts with it) of the continuation. */
    private var chainSeedRaw: String = ""
    /** True while the user asked for a new card for the next "=". */
    private var chainBlocked = false

    private fun publishChain(s: CalcState) {
        // v0.1.318: the "New card" chip is gone, the mode stays hidden
        com.lantechbd.onemate.ui.HistoryChainUi.mode = if (true) 0 else when {
            chainBlocked && s.expression.isNotEmpty() -> 2
            chainCandidate != null && (s.seeded || s.expression.startsWith(chainSeedRaw)) && s.expression.isNotEmpty() -> 1
            else -> 0
        }
    }

    init {
        com.lantechbd.onemate.ui.HistoryChainUi.toggle = {
            if (chainCandidate != null) { chainBlocked = !chainBlocked; publishChain(_state.value) }
        }
    }

    /**
     * Tries to add the finished [line] as one more step of the history card [entryId]. Returns false when the continuation
     * cannot be recognised (then the line gets a card of its own).
     */
    private fun extendCard(entryId: String, before: CalcState, line: HistoryLine, seedRaw: String): Boolean {
        val prev = history.entries.value.firstOrNull { it.id == entryId && it.deletedAt == 0L } ?: return false
        if (prev.locked) return false
        if (seedRaw.isEmpty() || before.expression.length <= seedRaw.length || !before.expression.startsWith(seedRaw)) return false
        val seedDisplay = CalcReducer.displayFormat(seedRaw)
        if (!line.expression.startsWith(seedDisplay)) return false
        val tail = line.expression.removePrefix(seedDisplay).trim()
        if (tail.isEmpty()) return false
        val steps = com.lantechbd.onemate.data.HistoryChain.steps(prev) + com.lantechbd.onemate.data.HistoryChain.Step(tail, line.result)
        history.updateChain(entryId, com.lantechbd.onemate.data.HistoryChain.expression(steps), line.result, com.lantechbd.onemate.data.HistoryChain.encode(steps))
        return true
    }

    // The last live result that was kept, so pressing equals on it later does not make a second history line
    private var liveExpression: String? = null
    private var liveId: String? = null

    private val edits = EditHistory(
        prefs.getInt("undoLimit", 200).coerceIn(0, 1000), prefs.getInt("redoLimit", 200).coerceIn(0, 1000),
    )

    /** Undo / Redo step limits changed in the settings (0 to 1000 each). */
    fun setEditLimits(undo: Int, redo: Int) = edits.setLimits(undo.coerceIn(0, 1000), redo.coerceIn(0, 1000))
    // History entries of finished lines that Undo took off the screen (expression and result -> entry id)
    private val undoneLines = HashMap<String, String>()

    private fun lineKey(line: HistoryLine) = line.expression + "\n" + line.result

    private fun timeTravel(back: Boolean) {
        val now = EditStep(_state.value, _labels.value)
        val step = (if (back) edits.undo(now) else edits.redo(now)) ?: return
        // A line that leaves the screen keeps its History entry, so pressing equals again does not add it twice
        val staying = step.state.lines.map { it.id }.toSet()
        for (line in now.state.lines) if (line.id !in staying) historyIds[line.id]?.let { undoneLines[lineKey(line)] = it }
        _state.value = step.state
        // After an undo or redo the chain is not followed any more
        chainCandidate = null; chainBlocked = false; publishChain(step.state)
        prefs.edit().putString("lastExpr", step.state.expression).putInt("lastCursor", step.state.cursor).apply()
        _labels.value = step.labels
        _hint.value = null
    }

    fun onAction(action: CalcAction) {
        if (action == CalcAction.Undo || action == CalcAction.Redo) {
            timeTravel(action == CalcAction.Undo)
            return
        }
        if (action == CalcAction.AllClear) saveLive()
        val old = _state.value
        val new = CalcReducer.reduce(old, action)
        // The limits of the settings are read here, so a change takes effect at once
        edits.setLimits(com.lantechbd.onemate.ui.UiSettings.undoLimit, com.lantechbd.onemate.ui.UiSettings.redoLimit)
        edits.record(EditStep(old, _labels.value), new)
        _state.value = new
        val target = NumberHints.target(action, old, new)
        if (target != null) {
            hintSerial += 1
            val lineId = target.first
            val result = lineId != null && NumberHints.resultFirst(target.second, _labels.value.keys)
            val shown = NumberHint(hintSerial, android.os.SystemClock.uptimeMillis(), lineId, target.second, result)
            _hint.value = shown
            // A number that was left unsaved hands the blinking over to the result
            if (lineId != null && !result) viewModelScope.launch {
                delay(NumberHints.SHOW_MS)
                if (_hint.value?.serial == shown.serial) blinkResult(lineId, shown.key)
            }
        } else if (action == CalcAction.AllClear) _hint.value = null
        if (new.expression != old.expression || new.cursor != old.cursor) {
            prefs.edit().putString("lastExpr", new.expression).putInt("lastCursor", new.cursor).apply()
        }
        // The angle unit of the Scientific mode is remembered
        if (new.angle != old.angle) prefs.edit().putInt("angle", new.angle).apply()
        if (new.fmt != old.fmt || new.recur != old.recur) {
            prefs.edit().putInt("fmt_mode", new.fmt.mode).putInt("fmt_digits", new.fmt.digits).putBoolean("fmt_si", new.fmt.si)
                .putBoolean("recur", new.recur).apply()
        }
        if (new.vars != old.vars) {
            val editor = prefs.edit()
            for (name in Sci.VARIABLES) {
                val v = new.vars[name]
                if (v == null) editor.remove("var_$name") else editor.putString("var_$name", v.toPlainString())
            }
            editor.apply()
        }
        if (action == CalcAction.AllClear) _labels.value = emptyMap()
        // Every new history line is saved, whichever key made it (equals, a key sequence or a tool answer)
        val fresh = new.lines.filter { it.id !in historyIds }
        // v0.1.280: the card that this "=" may extend (taken before the chain state moves on)
        // v0.1.318: a continued calculation is always a history entry of its own; the chain extension is switched off
        val extendLine: Long? = null
        val extendSeed = chainSeedRaw
        for (line in fresh) {
            val isCalculation = action == CalcAction.Equals && line.id == new.lines.lastOrNull()?.id
            val extendId = if (isCalculation && extendLine != null) historyIds[extendLine] else null
            if (extendId != null && extendCard(extendId, old, line, extendSeed)) {
                historyIds[line.id] = extendId
                val kept = _labels.value.filterKeys { it in numberSpans(line.expression).map { s -> s.key }.toSet() }
                if (kept.isNotEmpty()) {
                    val prevNotes = history.entries.value.firstOrNull { it.id == extendId }?.notes.orEmpty()
                    val extra = kept.entries.joinToString("\n") { it.key + "\t" + it.value }
                    history.setNotes(extendId, if (prevNotes.isEmpty()) extra else prevNotes + "\n" + extra)
                    _lineLabels.value = _lineLabels.value + (line.id to kept)
                }
                _labels.value = emptyMap()
                liveExpression = null; liveId = null
                continue
            }
            val numbers = if (isCalculation) numberSpans(line.expression).map { it.key }.toSet() else emptySet()
            val notes = if (isCalculation) _labels.value.filterKeys { it in numbers }.entries.joinToString("\n") { it.key + "\t" + it.value } else ""
            val reused = (if (liveExpression == line.expression) liveId else null) ?: undoneLines.remove(lineKey(line))
            if (reused != null) { historyIds[line.id] = reused; if (notes.isNotEmpty()) history.setNotes(reused, notes) }
            else historyIds[line.id] = history.add(line.expression, line.result, notes)
            liveExpression = null; liveId = null
            if (isCalculation) {
                val kept = _labels.value.filterKeys { it in numbers }
                if (kept.isNotEmpty()) _lineLabels.value = _lineLabels.value + (line.id to kept)
                _labels.value = emptyMap()
            }
        }
        // v0.1.280: where the chain stands now
        if (action == CalcAction.Equals && new.seeded && new.lines.isNotEmpty() && fresh.isNotEmpty()) {
            chainCandidate = new.lines.last().id; chainSeedRaw = new.expression; chainBlocked = false
        } else if (old.seeded && !new.seeded && !(new.expression.length > old.expression.length && new.expression.startsWith(old.expression))) {
            // A new number or a clear started a fresh calculation
            chainCandidate = null; chainBlocked = false
        } else if (new.expression.isEmpty()) {
            chainCandidate = null; chainBlocked = false
        }
        publishChain(new)
    }
}

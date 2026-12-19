package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

@Composable
fun CalculatorApp() {
    val tokens = LocalWinDeckTokens.current
    var display by remember { mutableStateOf("0") }
    var expression by remember { mutableStateOf("") }
    var accumulator by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }
    var scientificMode by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }

    fun formatNum(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e12) {
            value.toLong().toString()
        } else {
            "%.8f".format(value).trimEnd('0').trimEnd('.')
        }
    }

    fun applyBinary(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "−" -> a - b
        "×" -> a * b
        "÷" -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    fun inputDigit(d: String) {
        if (resetOnNextDigit || display == "0" || display == "Error") {
            display = if (d == ".") "0." else d
            resetOnNextDigit = false
        } else {
            if (d == "." && display.contains('.')) return
            if (display.length < 15) display += d
        }
    }

    fun inputOp(op: String) {
        val current = display.toDoubleOrNull() ?: return
        if (accumulator != null && pendingOp != null && !resetOnNextDigit) {
            val res = applyBinary(accumulator!!, current, pendingOp!!)
            accumulator = res
            display = formatNum(res)
        } else {
            accumulator = current
        }
        pendingOp = op
        expression = "${formatNum(accumulator!!)} $op"
        resetOnNextDigit = true
    }

    fun evaluate() {
        val a = accumulator ?: return
        val op = pendingOp ?: return
        val b = display.toDoubleOrNull() ?: return
        val res = applyBinary(a, b, op)
        val formatted = formatNum(res)
        val record = "${formatNum(a)} $op ${formatNum(b)} = $formatted"
        history.add(0, record)
        expression = "${formatNum(a)} $op ${formatNum(b)} ="
        display = formatted
        accumulator = null
        pendingOp = null
        resetOnNextDigit = true
    }

    fun applyUnary(label: String, fn: (Double) -> Double) {
        val v = display.toDoubleOrNull() ?: return
        val res = fn(v)
        val formatted = formatNum(res)
        expression = "$label(${formatNum(v)})"
        history.add(0, "$expression = $formatted")
        display = formatted
        resetOnNextDigit = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
            .testTag("calculator_app")
    ) {
        // Mode & History header
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (scientificMode) "Scientific" else "Standard",
                color = tokens.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row {
                IconButton(onClick = { scientificMode = !scientificMode }) {
                    Icon(
                        Icons.Default.Science,
                        contentDescription = "Toggle scientific keypad",
                        tint = if (scientificMode) tokens.accent else tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { showHistory = !showHistory }) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = "Toggle history",
                        tint = if (showHistory) tokens.accent else tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Expression & Display Readout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x44000000))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = expression.ifBlank { " " },
                color = tokens.textSecondary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = display,
                color = tokens.textPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("calculator_display")
            )
        }

        Spacer(Modifier.height(8.dp))

        if (showHistory) {
            if (history.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No calculations yet", color = tokens.textMuted, fontSize = 12.sp)
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(history) { item ->
                        Text(
                            text = item,
                            color = tokens.textSecondary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(tokens.micaCard)
                                .padding(10.dp)
                        )
                    }
                }
            }
        } else {
            if (scientificMode) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CalcKey("sin", secondary = true, modifier = Modifier.weight(1f).height(38.dp)) { applyUnary("sin") { sin(Math.toRadians(it)) } }
                    CalcKey("cos", secondary = true, modifier = Modifier.weight(1f).height(38.dp)) { applyUnary("cos") { cos(Math.toRadians(it)) } }
                    CalcKey("tan", secondary = true, modifier = Modifier.weight(1f).height(38.dp)) { applyUnary("tan") { tan(Math.toRadians(it)) } }
                    CalcKey("√", secondary = true, modifier = Modifier.weight(1f).height(38.dp)) { applyUnary("√") { sqrt(it) } }
                }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CalcKey("x²", secondary = true, modifier = Modifier.weight(1f).height(38.dp)) { applyUnary("sqr") { it * it } }
                    CalcKey("log", secondary = true, modifier = Modifier.weight(1f).height(38.dp)) { applyUnary("log") { log10(it) } }
                    CalcKey("ln", secondary = true, modifier = Modifier.weight(1f).height(38.dp)) { applyUnary("ln") { ln(it) } }
                    CalcKey("π", secondary = true, modifier = Modifier.weight(1f).height(38.dp)) { display = formatNum(PI); resetOnNextDigit = false }
                }
            }

            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("±", "0", ".", "=")
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        row.forEach { key ->
                            val isAccent = key == "="
                            val isOp = key in listOf("C", "⌫", "%", "÷", "×", "−", "+")
                            CalcKey(
                                label = key,
                                accent = isAccent,
                                secondary = isOp,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            ) {
                                when (key) {
                                    "C" -> {
                                        display = "0"
                                        expression = ""
                                        accumulator = null
                                        pendingOp = null
                                    }
                                    "⌫" -> {
                                        display = if (display.length > 1) display.dropLast(1) else "0"
                                    }
                                    "%" -> applyUnary("%") { it / 100.0 }
                                    "±" -> {
                                        val v = display.toDoubleOrNull()
                                        if (v != null && v != 0.0) display = formatNum(-v)
                                    }
                                    "+", "−", "×", "÷" -> inputOp(key)
                                    "=" -> evaluate()
                                    else -> inputDigit(key)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    accent: Boolean = false,
    secondary: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    val shape = RoundedCornerShape(tokens.controlCornerRadius)
    val bg = when {
        accent -> tokens.accent
        secondary -> tokens.micaElevated
        else -> tokens.micaCard
    }
    val fg = if (accent) tokens.onAccent else tokens.textPrimary
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(0.8.dp, tokens.borderSubtle, shape)
            .clickable(onClick = onClick)
            .testTag("calc_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 16.sp,
            fontWeight = if (accent) FontWeight.Bold else FontWeight.Medium
        )
    }
}

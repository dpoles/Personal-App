package com.dpoles.patrimonio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dpoles.patrimonio.data.Close

/** Uno strumento in portafoglio di cui mostrare lo storico. */
data class HistItem(val key: String, val name: String, val symbol: String, val color: Color, val avgCost: Double)

private val RANGE_LABELS = listOf("1M", "3M", "1A", "5A")
private val RANGE_CODES = listOf("1mo", "3mo", "1y", "5y")

@Composable
fun HistoryScreen(
    items: List<HistItem>, history: Map<String, List<Close>>, loading: Boolean, error: String?,
    onLoad: (key: String, symbol: String, range: String) -> Unit,
    missing: List<String> = emptyList(), status: String? = null, onRetry: () -> Unit = {},
) {
    if (items.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Text("📅", fontSize = 44.sp)
            Spacer(Modifier.height(16.dp))
            Text("Storico non ancora disponibile", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                if (missing.isEmpty()) "Servono acquisti di azioni o monetari: lo storico si basa sul simbolo di quotazione (es. VWCE.DE)."
                else "Gli strumenti in portafoglio non hanno ancora un simbolo di quotazione:\n" + missing.joinToString("\n") { "• $it" },
                color = Pal.Muted, textAlign = TextAlign.Center, fontSize = 14.sp,
            )
            status?.let { Spacer(Modifier.height(10.dp)); Text(it, color = if (it.startsWith("Cerco")) Pal.Emerald else Pal.Amber, textAlign = TextAlign.Center, fontSize = 13.sp) }
            Spacer(Modifier.height(22.dp))
            androidx.compose.material3.Button(
                onClick = onRetry, shape = RoundedCornerShape(50),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Pal.Emerald, contentColor = Pal.Bg),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
            ) { Text("Cerca i simboli ora", fontWeight = FontWeight.Bold) }
        }
        return
    }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var rng by rememberSaveable { mutableIntStateOf(2) }
    var sel by remember { mutableStateOf<Int?>(null) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val it = items[idx.coerceIn(0, items.lastIndex)]
    LaunchedEffect(it.key, rng) { sel = null; onLoad(it.key, it.symbol, RANGE_CODES[rng]) }
    val data = history["${it.key}|${RANGE_CODES[rng]}"].orEmpty()

    Page {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEachIndexed { i, x ->
                val on = i == idx
                Box(
                    Modifier.background(if (on) x.color else Pal.Surface2, RoundedCornerShape(50))
                        .clickableNoRipple { idx = i; showAll = false }.padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Text(x.symbol, color = if (on) Pal.Bg else Pal.Muted, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(it.name, color = Pal.Muted, fontSize = 12.sp, maxLines = 2, modifier = Modifier.weight(1f).padding(end = 10.dp))
            Segmented(RANGE_LABELS, rng) { r -> rng = r; showAll = false }
        }

        if (data.size < 2) {
            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                if (loading) CircularProgressIndicator(color = it.color)
                else Text(error ?: "Nessun dato disponibile", color = if (error != null) Pal.Rose else Pal.Muted, textAlign = TextAlign.Center)
            }
            return@Page
        }

        val last = data.last(); val first = data.first()
        val today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Berlin"))
        val inProgress = last.date == today && marketOpen()
        val shown = sel?.let { data.getOrNull(it) } ?: last
        val prevOfShown = data.getOrNull(data.indexOf(shown) - 1)
        val minC = data.minBy { c -> c.close }; val maxC = data.maxBy { c -> c.close }
        val periodChange = last.close / first.close - 1

        GlassCard {
            Label(
                (if (sel != null) "Chiusura del " + dayMonth(shown.date) else if (inProgress) "Prezzo in corso · oggi" else "Ultima chiusura · " + dayMonth(last.date)),
                info = "Chiusura = ultimo prezzo di ogni giornata di borsa. Per oggi, a mercato aperto, è il prezzo in corso.\n\n" +
                    "Variazione del periodo = ultima chiusura (${eur(last.close, 2)}) ÷ prima chiusura dell'intervallo (${eur(first.close, 2)}) − 1 = ${pct(periodChange, 2)}.\n" +
                    "Minimo e massimo sono le chiusure più basse e più alte dell'intervallo scelto.\n" +
                    (if (it.avgCost > 0) "\"Rispetto al tuo carico\" = prezzo ÷ carico medio (${eur(it.avgCost, 2)}) − 1: quanto sei sopra o sotto il prezzo medio che hai pagato." else ""),
            )
            Spacer(Modifier.height(6.dp))
            Text(eur(shown.close, 2), style = BigNumber, maxLines = 1)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                prevOfShown?.let { p -> val d = shown.close / p.close - 1; DeltaChip((if (d >= 0) "▲ " else "▼ ") + pct(kotlin.math.abs(d), 2) + " giorno", d >= 0) }
                DeltaChip((if (periodChange >= 0) "▲ " else "▼ ") + pct(kotlin.math.abs(periodChange), 2) + " " + RANGE_LABELS[rng], periodChange >= 0)
            }
            Spacer(Modifier.height(14.dp))
            AreaChart(data.map { c -> c.close }, Modifier.fillMaxWidth().height(170.dp), it.color, onSelect = { s -> sel = s })
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(dayMonth(first.date), color = Pal.Muted, fontSize = 11.sp)
                Text("trascina per i dettagli", color = Pal.Muted, fontSize = 11.sp)
                Text(dayMonth(last.date), color = Pal.Muted, fontSize = 11.sp)
            }
        }

        GlassCard {
            Row(Modifier.fillMaxWidth()) {
                Stat("Minimo", eur(minC.close, 2), Modifier.weight(1f), Pal.Rose, sub = dayMonth(minC.date))
                Stat("Massimo", eur(maxC.close, 2), Modifier.weight(1f), Pal.Emerald, sub = dayMonth(maxC.date))
            }
            if (it.avgCost > 0) {
                val d = last.close / it.avgCost - 1
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    Stat("Il tuo carico medio", eur(it.avgCost, 2), Modifier.weight(1f))
                    Stat("Rispetto al carico", (if (d >= 0) "▲ " else "▼ ") + pct(kotlin.math.abs(d), 2), Modifier.weight(1f), if (d >= 0) Pal.Emerald else Pal.Rose)
                }
            }
        }

        Label("Chiusure giornaliere (${data.size})", Modifier.padding(start = 4.dp))
        GlassCard {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text("DATA", color = Pal.Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text("CHIUSURA", color = Pal.Muted, fontSize = 11.sp, modifier = Modifier.width(96.dp), textAlign = TextAlign.End)
                Text("VAR.", color = Pal.Muted, fontSize = 11.sp, modifier = Modifier.width(76.dp), textAlign = TextAlign.End)
            }
            val rows = data.indices.reversed().let { r -> if (showAll) r.toList() else r.take(120) }
            rows.forEach { i ->
                val c = data[i]; val p = data.getOrNull(i - 1)
                val d = p?.let { x -> c.close / x.close - 1 }
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dayMonth(c.date) + if (c.date == today && inProgress) " ●" else "", modifier = Modifier.weight(1f), fontSize = 14.sp)
                    Text(eur(c.close, 2), modifier = Modifier.width(96.dp), textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                        d?.let { x -> (if (x >= 0) "+" else "−") + pct(kotlin.math.abs(x), 2) } ?: "–",
                        modifier = Modifier.width(76.dp), textAlign = TextAlign.End, fontSize = 13.sp,
                        color = if (d == null) Pal.Muted else if (d >= 0) Pal.Emerald else Pal.Rose,
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Pal.Line.copy(alpha = 0.5f)))
            }
            if (!showAll && data.size > 120) {
                Text(
                    "Mostra tutte le ${data.size} chiusure", color = Pal.Emerald, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().clickableNoRipple { showAll = true }.padding(top = 12.dp), textAlign = TextAlign.Center,
                )
            }
        }
        Text("Fonte: Yahoo Finance. Prezzi in euro; possono avere qualche minuto di ritardo.", color = Pal.Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
    }
}

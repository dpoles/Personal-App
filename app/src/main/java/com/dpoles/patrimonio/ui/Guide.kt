package com.dpoles.patrimonio.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Piccola "i" accanto a un numero: al tocco spiega come è calcolato. */
@Composable
fun InfoIcon(title: String, text: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Text("ⓘ", color = Pal.Muted, fontSize = 15.sp, modifier = modifier.clickableNoRipple { open = true }.padding(horizontal = 8.dp, vertical = 2.dp))
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = { Text(text, modifier = Modifier.verticalScroll(rememberScrollState()), fontSize = 14.sp, lineHeight = 20.sp) },
        confirmButton = { TextButton({ open = false }) { Text("Chiudi", color = Pal.Emerald) } },
        containerColor = Pal.Surface, titleContentColor = Pal.Text, textContentColor = Pal.Text,
    )
}

/** Guida generale: formule di tutti i numeri della sezione aperta (senza cifre). */
fun guideSections(tab: Int): List<Pair<String, String>> = when (tab) {
    0 -> listOf(
        "Patrimonio totale" to "Liquidità + conto deposito + valore azioni + valore monetari. Liquidità e deposito sono quelli dell'ultimo mese registrato; azioni e monetari sono rivalutati ai prezzi più recenti (quote × prezzo).",
        "Variazione \"mese\" e \"12 mesi\"" to "Patrimonio di oggi meno il totale registrato nel mese precedente, oppure dodici mesi fa.",
        "Al netto delle tasse" to "Patrimonio di oggi meno le imposte stimate sulle plusvalenze di azioni e monetari (vedi Azioni).",
        "Composizione" to "Ogni voce diviso il patrimonio totale. Le quattro voci sommano al totale.",
        "Entrate, uscite, risparmio" to "Medie dei mesi registrati (fino a 12). Risparmio = (entrate − uscite) ÷ entrate.",
        "Proiezione a fine anno" to "Patrimonio di oggi + crescita prevista degli investimenti + risparmio medio mensile × mesi che mancano. È una stima, non una previsione di mercato.",
    )
    1, 2 -> listOf(
        "Valore netto (in alto)" to "Valore lordo − tasse stimate: è quanto resterebbe vendendo oggi.",
        "Valore lordo" to "Somma, per ogni acquisto, di quote × prezzo attuale dello strumento, prima delle tasse.",
        "Interessi lordi %" to "Plusvalenza lorda ÷ capitale versato.",
        "Interessi netti %" to "(Plusvalenza lorda − tasse stimate) ÷ capitale versato.",
        "Capitale versato" to "Ciò che hai pagato davvero = capitale investito (quote × prezzo di acquisto) + commissioni.",
        "Plusvalenza lorda" to "Valore attuale − capitale versato (commissioni comprese). La % è plusvalenza ÷ capitale versato.",
        "Tasse stimate" to "Aliquota dello strumento × plusvalenza complessiva dello strumento, solo se positiva (le perdite non generano imposta). L'aliquota si modifica toccando il prezzo dello strumento.",
        "Valore netto e guadagno netto" to "Valore (o plusvalenza) meno le tasse stimate. È quanto resterebbe vendendo oggi.",
        "Quotazione rilevata" to "Ultimo prezzo letto da Yahoo Finance per il simbolo dello strumento, con ora della rilevazione. Fuori orario di mercato (Xetra lun–ven 9:00–17:30) è l'ultima chiusura.",
        "Carico medio" to "(Σ quote × prezzo di acquisto + commissioni) ÷ quote totali: il prezzo medio che hai pagato per quota, commissioni incluse.",
        "Proiezione a fine anno" to "Ogni acquisto detenuto da almeno 30 giorni prosegue al suo rendimento giornaliero storico fino al 31 dicembre; gli acquisti più recenti restano fermi (stima prudente). Non include il bollo.",
    )
    3 -> listOf(
        "Chiusura giornaliera" to "Ultimo prezzo di ogni giornata di borsa (per oggi, se il mercato è aperto, è il prezzo in corso).",
        "Variazione" to "Chiusura ÷ chiusura della seduta precedente − 1.",
        "Variazione del periodo" to "Ultima chiusura ÷ prima chiusura dell'intervallo scelto − 1. Minimo e massimo sono le chiusure più basse e più alte dell'intervallo.",
        "Rispetto al tuo carico" to "Ultimo prezzo ÷ carico medio − 1: quanto sei sopra o sotto il prezzo medio che hai pagato.",
    )
    else -> listOf(
        "Speso in carburante" to "Somma degli importi dei rifornimenti del veicolo.",
        "Prezzo medio" to "Totale speso ÷ litri totali (solo rifornimenti con i litri indicati).",
        "Consumo (km/L)" to "Chilometri tra il primo e l'ultimo rifornimento ÷ litri riforniti dopo il primo. Con i km a inizio periodo impostati contano tutti i rifornimenti.",
        "Costo al km" to "Spesa dei rifornimenti considerati ÷ chilometri percorsi.",
        "Km a chiusura" to "Contachilometri a inizio periodo + ritmo attuale (km al giorno dall'inizio del periodo) × giorni del periodo. Il limite, se impostato, è il contachilometri massimo che vuoi alla chiusura.",
    )
}

@Composable
fun GuideDialog(tab: Int, title: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guida · $title") },
        text = {
            androidx.compose.foundation.layout.Column(Modifier.verticalScroll(rememberScrollState())) {
                guideSections(tab).forEach { (h, t) ->
                    Text(h, color = Pal.Emerald, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                    Text(t, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Chiudi", color = Pal.Emerald) } },
        containerColor = Pal.Surface, titleContentColor = Pal.Text, textContentColor = Pal.Text,
    )
}

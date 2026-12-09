package com.dpoles.patrimonio.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.net.URL

data class Quote(val price: Double, val prevClose: Double?, val currency: String, val timeMs: Long) {
    /** Variazione rispetto alla chiusura precedente. */
    val changePct: Double? get() = prevClose?.takeIf { it > 0 }?.let { price / it - 1 }
}

/** Quotazioni da Yahoo Finance (endpoint pubblico, senza chiavi). Simboli es. VWCE.DE, XEON.DE (Xetra, in euro). */
object QuoteApi {
    /** Prova prima query1 e, se fallisce per la rete, query2 (stesso servizio). */
    fun fetch(symbol: String): Quote =
        runCatching { fetchFrom("query1", symbol) }.getOrElse { first ->
            if ("non trovato" in (first.message ?: "")) throw first
            runCatching { fetchFrom("query2", symbol) }.getOrElse { throw first }
        }

    private fun fetchFrom(host: String, symbol: String): Quote {
        val url = "https://$host.finance.yahoo.com/v8/finance/chart/${java.net.URLEncoder.encode(symbol, "UTF-8")}?range=1d&interval=1d"
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "Mozilla/5.0")
        c.connectTimeout = 10000; c.readTimeout = 15000
        try {
            if (c.responseCode != 200) error("simbolo $symbol non trovato (${c.responseCode})")
            val meta = JSONObject(c.inputStream.bufferedReader().readText())
                .getJSONObject("chart").getJSONArray("result").getJSONObject(0).getJSONObject("meta")
            return Quote(
                price = meta.getDouble("regularMarketPrice"),
                prevClose = if (meta.has("chartPreviousClose")) meta.getDouble("chartPreviousClose") else null,
                currency = meta.optString("currency", "EUR"),
                timeMs = meta.optLong("regularMarketTime", 0L) * 1000,
            )
        } finally {
            c.disconnect()
        }
    }
}

data class Close(val date: LocalDate, val close: Double)

/** Chiusure giornaliere dalla risposta del grafico (le giornate senza prezzo vengono saltate). */
fun parseHistory(json: String): List<Close> {
    val res = JSONObject(json).getJSONObject("chart").getJSONArray("result").getJSONObject(0)
    val ts = res.optJSONArray("timestamp") ?: return emptyList()
    val closes = res.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close")
    val off = res.getJSONObject("meta").optLong("gmtoffset", 0L)
    return (0 until ts.length()).mapNotNull { i ->
        if (i >= closes.length() || closes.isNull(i)) null
        else Close(Instant.ofEpochSecond(ts.getLong(i) + off).atZone(ZoneOffset.UTC).toLocalDate(), closes.getDouble(i))
    }
}

/** range: 1mo, 3mo, 1y, 5y. */
fun QuoteApi.history(symbol: String, range: String): List<Close> {
    val url = "https://query1.finance.yahoo.com/v8/finance/chart/${java.net.URLEncoder.encode(symbol, "UTF-8")}?range=$range&interval=1d"
    val c = URL(url).openConnection() as HttpURLConnection
    c.setRequestProperty("User-Agent", "Mozilla/5.0")
    c.connectTimeout = 10000; c.readTimeout = 20000
    try {
        if (c.responseCode != 200) error("storico di $symbol non disponibile (${c.responseCode})")
        return parseHistory(c.inputStream.bufferedReader().readText())
    } finally {
        c.disconnect()
    }
}

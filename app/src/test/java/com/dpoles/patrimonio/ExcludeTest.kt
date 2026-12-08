package com.dpoles.patrimonio

import com.dpoles.patrimonio.data.*
import org.junit.Assert.*
import org.junit.Test

/** Regressioni emerse dal confronto con il foglio reale (dati inventati). */
class ExcludeTest {
    private fun row(vararg cells: Pair<Int, Any>): List<Any?> {
        val out = MutableList<Any?>(24) { null }; cells.forEach { (i, v) -> out[i] = v }; return out
    }

    private fun grids(monRows: List<List<Any?>>, azRows: List<List<Any?>>): Map<String, List<List<Any?>>> {
        val hdr = listOf("Y", "M", "T", "IN", "OUT", "BAL. TOT. ", "C/C", "SANTANDER", "AZIONI", "MONETARI", "TOT")
        val bal = listOf(hdr, listOf(2026.0, 12.0, "C", 2600.0, 1000.0, 6000.0, 0.0, 50000.0, 100000.0, 10000.0, 166000.0))
        val rif = listOf(listOf("Data"), listOf(46000.0, 50.0, 0.0, "Si", 1.8, 10000.0, 10.0, 27.0))
        val lotHdr = List(2) { listOf<Any?>(null) } 
        return mapOf("Bal" to bal, "Rif" to rif, "Azioni" to (lotHdr + azRows), "Monetari" to (lotHdr + monRows))
    }

    @Test
    fun acquistoNonConteggiatoDalTotaleVieneEscluso() {
        val url = "https://www.teleborsa.it/fondi/xtrackers-ii-eur-overnight-rate-swap-ucits-etf-1c-etxeon-lu0290358497-RkMuRVRYRU9O"
        // due acquisti; il TOTALE del foglio (col. K) conta solo il secondo => il primo è stato venduto
        val mon = listOf(
            row(0 to "XEON", 2 to url, 3 to 46255.0, 4 to 150.0, 5 to 89.0, 6 to 0.0, 9 to 151.0, 10 to 13439.0),
            row(0 to "XEON", 2 to url, 3 to 46364.0, 4 to 151.0, 5 to 73.0, 6 to 0.0, 9 to 151.0, 10 to 11023.0),
            row(0 to "TOTALE INVESTITO", 5 to 162.0, 10 to 11023.0),
        )
        val az = listOf(row(0 to "ETF", 3 to 45679.0, 4 to 100.0, 5 to 10.0, 6 to 0.0, 9 to 110.0, 10 to 1100.0), row(0 to "TOTALE INVESTITO", 10 to 1100.0))
        val r = ExcelImport.build(grids(mon, az))
        assertEquals(1, r.excluded.size)
        assertEquals("un solo acquisto resta nei monetari", 1, r.db.portfolio(MONETARI).lots.size)
        assertEquals(73.0, r.db.portfolio(MONETARI).instruments.single().qty, 0.001)
        assertEquals("nessuna esclusione se i totali tornano", 0, ExcelImport.build(grids(listOf(mon[1], mon[2]), az)).excluded.size)
    }

    @Test
    fun indiziSimboloDalLinkTeleborsa() {
        val urlV = "https://www.teleborsa.it/etf/vanguard-ftse-all-world-ucits-etf-a-vwce-etfp-ie00bk5bqt80-MzcuVldDRS1FVEZQ"
        val urlX = "https://www.teleborsa.it/fondi/xtrackers-ii-eur-overnight-rate-swap-ucits-etf-1c-etxeon-lu0290358497-RkMuRVRYRU9O"
        val az = listOf(row(0 to "VWCE ETF", 2 to urlV, 3 to 45679.0, 4 to 100.0, 5 to 10.0, 6 to 0.0, 9 to 110.0, 10 to 1100.0), row(0 to "TOTALE INVESTITO", 10 to 1100.0))
        val mon = listOf(row(0 to "XEON FUND", 2 to urlX, 3 to 46364.0, 4 to 151.0, 5 to 73.0, 6 to 0.0, 9 to 151.0, 10 to 11023.0), row(0 to "TOTALE INVESTITO", 10 to 11023.0))
        val h = ExcelImport.build(grids(mon, az)).db.symbolHints
        assertEquals(listOf("ETFP", "VWCE"), h["azioni|VWCE ETF"]!!.take(2))   // poi VWCE.DE passa il controllo sul prezzo
        assertEquals(listOf("ETXEON"), h["monetari|XEON FUND"])                // ET+XEON -> XEON.DE
    }
}

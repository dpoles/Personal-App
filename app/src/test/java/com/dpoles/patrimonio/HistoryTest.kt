package com.dpoles.patrimonio

import com.dpoles.patrimonio.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class HistoryTest {
    @Test
    fun parseHistorySaltaLeGiornateSenzaPrezzo() {
        // 3 giornate (la seconda senza prezzo), fuso +1h
        val json = """{"chart":{"result":[{"meta":{"gmtoffset":3600},"timestamp":[1796716800,1796803200,1796889600],
            "indicators":{"quote":[{"close":[165.5,null,167.34]}]}}]}}"""
        val h = parseHistory(json)
        assertEquals(2, h.size)
        assertEquals(165.5, h[0].close, 0.0001)
        assertEquals(167.34, h[1].close, 0.0001)
        assertTrue(h[0].date.isBefore(h[1].date))
        assertEquals(LocalDate.of(2026, 12, 8), LocalDate.ofEpochDay((1796716800L + 3600) / 86400))
    }

    @Test
    fun capitaleVersatoDistingueInvestitoECommissioni() {
        val d = LocalDate.now()
        val db = Db(
            lots = listOf(
                LotE(1, AZIONI, "ETF", d.minusDays(100), 10.0, 100.0, 5.0),    // 1000 + 5
                LotE(2, AZIONI, "ETF", d.minusDays(50), 20.0, 110.0, 7.0),     // 2200 + 7
            ),
            prices = mapOf("azioni|ETF" to 120.0),
        )
        val p = db.portfolio(AZIONI)
        assertEquals(3200.0, p.principal, 0.001)       // solo quote x prezzo
        assertEquals(12.0, p.fees, 0.001)              // commissioni
        assertEquals(3212.0, p.invested, 0.001)        // versato = investito + commissioni
        assertEquals(p.principal + p.fees, p.invested, 0.001)
        assertEquals(3600.0, p.value, 0.001)           // 30 quote x 120
        assertEquals(3600.0 - 3212.0, p.gain, 0.001)   // plusvalenza sul versato
        assertEquals(3212.0 / 30, p.instruments.single().avgCost, 0.001)   // carico medio con commissioni
        assertEquals(5.0, p.lots.first { it.id == 1L }.fee, 0.001)
    }
}

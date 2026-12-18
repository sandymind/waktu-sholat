package id.waktusholat.palu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime

class ZikirLogTest {
    private val palu = Cities.DEFAULT
    private val day = LocalDate.of(2026, 9, 27)
    private fun at(h: Int, m: Int) = ZonedDateTime.of(day.atTime(h, m), palu.zone)

    @Test fun afterAsharIsAshar() {
        assertEquals(day to Prayer.ASHAR, ZikirLog.period(palu, at(15, 20)))
    }

    @Test fun beforeSubuhIsYesterdayIsya() {
        assertEquals(day.minusDays(1) to Prayer.ISYA, ZikirLog.period(palu, at(2, 0)))
    }

    @Test fun afterTerbitStillSubuh() {
        assertEquals(day to Prayer.SUBUH, ZikirLog.period(palu, at(7, 0)))
    }

    @Test fun roundTripSortedAndOnlyToday() {
        val raw = ZikirLog.format(day, mapOf(Prayer.DZUHUR to "12:10", Prayer.SUBUH to "04:50"))
        assertEquals("2026-09-27|SUBUH@04:50,DZUHUR@12:10", raw)
        assertEquals(listOf(Prayer.SUBUH, Prayer.DZUHUR), ZikirLog.parse(raw, day).keys.toList())
        assertTrue(ZikirLog.parse(raw, day.plusDays(1)).isEmpty())
        assertTrue(ZikirLog.parse("rusak", day).isEmpty())
    }
}

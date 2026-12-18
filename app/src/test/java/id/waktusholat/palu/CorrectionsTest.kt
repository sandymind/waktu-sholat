package id.waktusholat.palu

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CorrectionsTest {
    private val palu = Cities.DEFAULT
    private val day = LocalDate.of(2026, 10, 30)

    @After fun clear() {
        PrayerTimes.corrections = emptyMap()
    }

    @Test fun subuhCorrectionMovesImsakButNotTerbit() {
        val base = PrayerTimes.forDate(day, palu)
        PrayerTimes.corrections = mapOf(Prayer.SUBUH to 2, Prayer.MAGHRIB to -1)
        val fixed = PrayerTimes.forDate(day, palu)
        assertEquals(base[Prayer.SUBUH]!!.plusMinutes(2), fixed[Prayer.SUBUH])
        assertEquals(base[Prayer.IMSAK]!!.plusMinutes(2), fixed[Prayer.IMSAK])
        assertEquals(base[Prayer.TERBIT], fixed[Prayer.TERBIT])
        assertEquals(base[Prayer.MAGHRIB]!!.minusMinutes(1), fixed[Prayer.MAGHRIB])
        assertEquals(base[Prayer.ISYA], fixed[Prayer.ISYA])
    }

    @Test fun hijriStartOfRamadan1447() {
        // Umm al-Qura: 1 Ramadan 1447 H = 18 Februari 2026
        assertEquals(Hijri.Parts(1, 9, 1447), Hijri.parts(LocalDate.of(2026, 2, 18)))
    }

    @Test fun hijriAdjustShiftsByDays() {
        assertEquals(Hijri.parts(LocalDate.of(2026, 2, 18)), Hijri.parts(LocalDate.of(2026, 2, 19), adjustDays = -1))
    }
}

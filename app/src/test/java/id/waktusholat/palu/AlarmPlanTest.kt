package id.waktusholat.palu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class AlarmPlanTest {
    private val palu = Cities.DEFAULT
    private val date = LocalDate.of(2026, 9, 27)
    private val times = PrayerTimes.forDate(date, palu)
    private fun at(h: Int, m: Int) = ZonedDateTime.of(date, LocalTime.of(h, m), palu.zone)
    private val onlyOnTime: (Prayer, Int) -> Boolean = { _, off -> off == 0 }

    @Test
    fun bawaanHanyaAzanTepatWaktu() {
        val e = AlarmPlan.next(palu, at(13, 0), azanEnabled = true, refreshAtPrayer = false, isOn = onlyOnTime)!!
        assertEquals(Prayer.ASHAR, e.prayer)
        assertEquals(0, e.offsetMin)
        assertEquals(times.getValue(Prayer.ASHAR), e.at)
    }

    @Test
    fun pengingatSepuluhMenitSebelumAshar() {
        val isOn: (Prayer, Int) -> Boolean = { p, off -> off == 0 || (p == Prayer.ASHAR && off == 10) }
        val e = AlarmPlan.next(palu, at(13, 0), true, false, isOn)!!
        assertEquals(Prayer.ASHAR, e.prayer)
        assertEquals(10, e.offsetMin)
        assertEquals(times.getValue(Prayer.ASHAR).minusMinutes(10), e.at)
        // Setelah pengingat lewat, berikutnya adalah azan Ashar tepat waktu
        val e2 = AlarmPlan.next(palu, e.at.plusSeconds(1), true, false, isOn)!!
        assertEquals(0, e2.offsetMin)
        assertEquals(Prayer.ASHAR, e2.prayer)
    }

    @Test
    fun azanDimatikanUntukAsharLangsungKeMaghrib() {
        val isOn: (Prayer, Int) -> Boolean = { p, off -> off == 0 && p != Prayer.ASHAR }
        assertEquals(Prayer.MAGHRIB, AlarmPlan.next(palu, at(13, 0), true, false, isOn)!!.prayer)
    }

    @Test
    fun widgetTetapDiperbaruiWalauAzanMati() {
        // Sakelar utama mati: tanpa widget/hitung mundur tidak ada alarm; dengan widget tetap tiap waktu sholat
        assertNull(AlarmPlan.next(palu, at(13, 0), false, false, onlyOnTime))
        val e = AlarmPlan.next(palu, at(13, 0), false, true, onlyOnTime)!!
        assertEquals(Prayer.ASHAR, e.prayer)
        assertEquals(0, e.offsetMin)
    }

    @Test
    fun setelahIsyaLanjutPengingatSubuhBesok() {
        val isOn: (Prayer, Int) -> Boolean = { p, off -> off == 0 || (p == Prayer.SUBUH && off == 15) }
        val e = AlarmPlan.next(palu, at(22, 0), true, false, isOn)!!
        assertEquals(Prayer.SUBUH, e.prayer)
        assertEquals(15, e.offsetMin)
        assertEquals(date.plusDays(1), e.prayerTime.toLocalDate())
    }
}

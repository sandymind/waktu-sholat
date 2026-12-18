package id.waktusholat.palu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PrayerTimesTest {
    private val hhmm = DateTimeFormatter.ofPattern("HH:mm")

    @Test
    fun dataWilayahLengkap() {
        assertEquals(514, Cities.ALL.size)
        assertEquals("ID wilayah harus unik", 514, Cities.ALL.map { it.id }.toSet().size)
        assertEquals("Kota Palu", Cities.DEFAULT.name)
        for (c in Cities.ALL) {
            assertTrue("${c.name} di luar Indonesia", c.lat in -11.5..6.5 && c.lng in 94.5..141.5)
            // Zona waktu mengikuti provinsi (kode 2 digit pertama)
            val prov = c.id.take(2).toInt()
            val expected = when (prov) {
                in 51..53, in 63..65, in 71..76 -> "WITA"
                in 81..96 -> "WIT"
                else -> "WIB"
            }
            assertEquals("Zona ${c.name}", expected, c.zoneLabel)
        }
    }

    @Test
    fun jadwalSemuaWilayahMasukAkal() {
        for (date in listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 21), LocalDate.of(2026, 9, 23))) {
            for (city in Cities.ALL) {
                val times = PrayerTimes.forDate(date, city)
                assertTrue("${city.name} $date urutan", times.values.zipWithNext().all { (a, b) -> a.isBefore(b) })
                // Dzuhur di seluruh Indonesia jatuh antara 11:00 dan 13:00 waktu setempat
                val dzuhur = times.getValue(Prayer.DZUHUR).toLocalTime()
                assertTrue("${city.name} dzuhur $dzuhur", dzuhur.hour in 11..12)
            }
        }
    }

    @Test
    fun pencarianDanKotaLama() {
        // Cikarang = ibu kota Kab. Bekasi
        assertTrue(Cities.ALL.any { it.name == "Kab. Bekasi" && it.matches("cikarang") })
        assertTrue(Cities.ALL.any { it.name == "Kab. Karawang" })
        // Pilihan kota dari versi ≤ 1.2 tetap terbawa
        assertEquals("Kota Palu", Cities.byId("palu")?.name)
        assertEquals("Jakarta Pusat", Cities.byId("jakarta")?.name)
        for (old in listOf("sigi", "makassar", "surabaya", "jayapura", "merauke")) assertNotNull(old, Cities.byId(old))
    }

    @Test
    fun cetakContoh() {
        val date = LocalDate.of(2026, 9, 25)
        for (name in listOf("Kota Palu", "Kab. Karawang", "Kab. Bekasi", "Kab. Semarang", "Jakarta Pusat")) {
            val city = Cities.ALL.first { it.name == name }
            println(name.padEnd(14) + PrayerTimes.forDate(date, city).values.joinToString(" ") { it.format(hhmm) })
        }
    }
}

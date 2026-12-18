package id.waktusholat.palu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaTest {
    @Test
    fun arahKiblatJakarta() {
        // Nilai rujukan umum untuk Jakarta ≈ 295° 09′ dari utara
        assertEquals(295.15, Qibla.bearing(-6.1754, 106.8272), 0.3)
    }

    @Test
    fun arahKiblatSemuaWilayahIndonesia() {
        // Dari seluruh Indonesia, kiblat mengarah ke barat laut (sekitar 290°–297°)
        for (c in Cities.ALL) {
            val b = Qibla.bearing(c.lat, c.lng)
            assertTrue("${c.name} $b", b in 290.0..297.0)
            val km = Qibla.distanceKm(c.lat, c.lng)
            assertTrue("${c.name} $km km", km in 5_500.0..12_500.0)
        }
        println("Kiblat Palu: %.1f°".format(Qibla.bearing(Cities.DEFAULT.lat, Cities.DEFAULT.lng)))
    }

    @Test
    fun wilayahTerdekatUntukLokasiOtomatis() {
        // Titik di Cikarang → Kab. Bekasi; titik di Palu → Kota Palu
        assertEquals("Kab. Bekasi", Cities.nearest(-6.29, 107.15).name)
        assertEquals("Kota Palu", Cities.nearest(-0.90, 119.87).name)
        // Sydney jauh dari semua wilayah Indonesia (> 250 km) → dianggap di luar Indonesia
        assertTrue(Cities.nearest(-33.87, 151.21).distanceKm(-33.87, 151.21) > 250)
    }
}

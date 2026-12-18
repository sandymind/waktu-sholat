package id.waktusholat.palu

class Zikir(
    val title: Int, // string resource
    val arab: String,
    val latin: String,
    val arti: Int, // string resource
    val target: Int,
    val info: Int? = null, // string resource: dalil & derajat hadis (dialog ikon ⓘ)
)

/** Zikir ringkas setelah sholat fardhu. Teks Arab & latin tetap, judul & arti ikut bahasa aplikasi. */
val ZIKIR_SETELAH_SHOLAT = listOf(
    Zikir(
        R.string.z_istighfar_t,
        "أَسْتَغْفِرُ اللّٰهَ",
        "Astaghfirullāh",
        R.string.z_istighfar_a,
        3,
        info = R.string.z_istighfar_info,
    ),
    Zikir(
        R.string.z_salam_t,
        "اَللّٰهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
        "Allāhumma antas-salām wa minkas-salām, tabārakta yā dzal-jalāli wal-ikrām",
        R.string.z_salam_a,
        1,
        info = R.string.z_salam_info,
    ),
    Zikir(
        R.string.z_kursi_t,
        "اللّٰهُ لَا إِلٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمٰوٰتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمٰوٰتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
        "Allāhu lā ilāha illā huwal-ḥayyul-qayyūm, lā ta'khudzuhū sinatuw wa lā naum, lahū mā fis-samāwāti wa mā fil-arḍ, man dzal-ladzī yasyfa'u 'indahū illā bi'idznih, ya'lamu mā baina aidīhim wa mā khalfahum, wa lā yuḥīṭūna bisyai'im min 'ilmihī illā bimā syā', wasi'a kursiyyuhus-samāwāti wal-arḍ, wa lā ya'ūduhū ḥifẓuhumā, wa huwal-'aliyyul-'aẓīm",
        R.string.z_kursi_a,
        1,
        info = R.string.z_kursi_info,
    ),
    Zikir(R.string.z_tasbih_t, "سُبْحَانَ اللّٰهِ", "Subḥānallāh", R.string.z_tasbih_a, 33, info = R.string.z_tsbh_info),
    Zikir(R.string.z_tahmid_t, "اَلْحَمْدُ لِلّٰهِ", "Alḥamdulillāh", R.string.z_tahmid_a, 33, info = R.string.z_tsbh_info),
    Zikir(R.string.z_takbir_t, "اَللّٰهُ أَكْبَرُ", "Allāhu akbar", R.string.z_takbir_a, 33, info = R.string.z_tsbh_info),
    Zikir(
        R.string.z_tahlil_t,
        "لَا إِلٰهَ إِلَّا اللّٰهُ وَحْدَهُ لَا شَرِيْكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَدِيْرٌ",
        "Lā ilāha illallāhu waḥdahū lā syarīka lah, lahul-mulku wa lahul-ḥamdu wa huwa 'alā kulli syai'in qadīr",
        R.string.z_tahlil_a,
        1,
        info = R.string.z_tsbh_info,
    ),
)

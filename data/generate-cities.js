// Membuat CitiesData.kt dari data Wikidata (CC0) semua kabupaten/kota Indonesia.
// Jalankan ulang setelah memperbarui wikidata-kabkota.json:
//   node data/generate-cities.js
const fs = require("fs");
const path = require("path");

const rows = require("./wikidata-kabkota.json").results.bindings;

// Kode provinsi Kemendagri → [nama provinsi, zona waktu]
const PROV = {
  "11": ["Aceh", "WIB"], "12": ["Sumatera Utara", "WIB"], "13": ["Sumatera Barat", "WIB"], "14": ["Riau", "WIB"],
  "15": ["Jambi", "WIB"], "16": ["Sumatera Selatan", "WIB"], "17": ["Bengkulu", "WIB"], "18": ["Lampung", "WIB"],
  "19": ["Kepulauan Bangka Belitung", "WIB"], "21": ["Kepulauan Riau", "WIB"], "31": ["DKI Jakarta", "WIB"],
  "32": ["Jawa Barat", "WIB"], "33": ["Jawa Tengah", "WIB"], "34": ["DI Yogyakarta", "WIB"], "35": ["Jawa Timur", "WIB"],
  "36": ["Banten", "WIB"], "51": ["Bali", "WITA"], "52": ["Nusa Tenggara Barat", "WITA"], "53": ["Nusa Tenggara Timur", "WITA"],
  "61": ["Kalimantan Barat", "WIB"], "62": ["Kalimantan Tengah", "WIB"], "63": ["Kalimantan Selatan", "WITA"],
  "64": ["Kalimantan Timur", "WITA"], "65": ["Kalimantan Utara", "WITA"], "71": ["Sulawesi Utara", "WITA"],
  "72": ["Sulawesi Tengah", "WITA"], "73": ["Sulawesi Selatan", "WITA"], "74": ["Sulawesi Tenggara", "WITA"],
  "75": ["Gorontalo", "WITA"], "76": ["Sulawesi Barat", "WITA"], "81": ["Maluku", "WIT"], "82": ["Maluku Utara", "WIT"],
  "91": ["Papua", "WIT"], "92": ["Papua Barat", "WIT"], "93": ["Papua Selatan", "WIT"], "94": ["Papua Tengah", "WIT"],
  "95": ["Papua Pegunungan", "WIT"], "96": ["Papua Barat Daya", "WIT"],
};
const ZONE_ID = { WIB: "Asia/Jakarta", WITA: "Asia/Makassar", WIT: "Asia/Jayapura" };

const point = s => { const m = /Point\(([-\d.]+) ([-\d.]+)\)/.exec(s); return m && { lng: +m[1], lat: +m[2] }; };
const km = (a, b) => {
  const r = Math.PI / 180, dLat = (b.lat - a.lat) * r, dLng = (b.lng - a.lng) * r;
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(a.lat * r) * Math.cos(b.lat * r) * Math.sin(dLng / 2) ** 2;
  return 12742 * Math.asin(Math.sqrt(h));
};

// Gabungkan baris per kode wilayah
const byCode = {};
for (const b of rows) {
  const code = b.code.value;
  const e = byCode[code] ||= { code, label: b.itemLabel.value, coords: [], caps: {} };
  const c = b.coord && point(b.coord.value);
  if (c && !e.coords.some(x => x.lat === c.lat && x.lng === c.lng)) e.coords.push(c);
  if (b.capitalLabel) {
    const cc = b.capCoord && point(b.capCoord.value);
    const cap = e.caps[b.capitalLabel.value] ||= [];
    if (cc) cap.push(cc);
  }
}

const report = [];
const cities = Object.values(byCode).map(e => {
  const prov = e.code.slice(0, 2);
  const [region, zone] = PROV[prov];
  const isKota = Number(e.code.slice(3)) >= 71; // kode 71+ = kota
  const base = e.label.replace(/^(Kota|Kabupaten|Kab\.)\s+/i, "").trim();
  // Kota administrasi Jakarta cukup "Jakarta Timur", dst.
  const name = prov === "31" && isKota ? base : (isKota ? "Kota " : "Kab. ") + base;

  const center = e.coords[0];
  // Ibu kota paling dekat ke pusat wilayah (menghindari ibu kota lama yang masih tercatat)
  let best = null;
  for (const [capName, pts] of Object.entries(e.caps)) {
    for (const p of pts) {
      const d = km(center, p);
      if (!best || d < best.d) best = { capName, p, d };
    }
  }
  let coord = center, alias = "";
  if (!isKota && best && best.d <= 150) {
    coord = best.p;
    alias = best.capName.replace(/^Kota\s+/i, "");
  } else if (!isKota && best) {
    report.push(`ibu kota jauh (${Math.round(best.d)} km), pakai pusat wilayah: ${name} (${best.capName})`);
  }
  if (alias.toLowerCase() === base.toLowerCase()) alias = "";
  if (coord.lat < -11.5 || coord.lat > 6.5 || coord.lng < 94.5 || coord.lng > 141.5) report.push(`DI LUAR INDONESIA: ${name}`);
  return { id: e.code, name, base, alias, region, lat: +coord.lat.toFixed(4), lng: +coord.lng.toFixed(4), zone, isKota };
});

// Urutan: WITA, WIB, WIT; lalu A–Z (Kab./Kota dengan nama sama: Kota dulu)
const ZONE_ORDER = { WITA: 0, WIB: 1, WIT: 2 };
cities.sort((a, b) => ZONE_ORDER[a.zone] - ZONE_ORDER[b.zone] ||
  a.base.localeCompare(b.base, "id") || (b.isKota - a.isKota));

// Pemetaan ID kota lama (versi ≤ 1.2) ke kode wilayah baru
const LEGACY = {
  palu: "Palu", donggala: "Donggala", sigi: "Sigi", parigi: "Parigi Moutong", poso: "Poso", ampana: "Tojo Una-Una",
  luwuk: "Banggai", tolitoli: "Tolitoli", buol: "Buol", bungku: "Morowali", makassar: "Makassar", manado: "Manado",
  gorontalo: "Gorontalo", kendari: "Kendari", mamuju: "Mamuju", balikpapan: "Balikpapan", samarinda: "Samarinda",
  tanjungselor: "Bulungan", banjarmasin: "Banjarmasin", palangkaraya: "Palangka Raya", pontianak: "Pontianak",
  denpasar: "Denpasar", mataram: "Mataram", kupang: "Kupang", jakarta: "Jakarta Pusat", serang: "Serang",
  bandung: "Bandung", semarang: "Semarang", yogyakarta: "Yogyakarta", surabaya: "Surabaya", bandaaceh: "Banda Aceh",
  medan: "Medan", padang: "Padang", pekanbaru: "Pekanbaru", batam: "Batam", tanjungpinang: "Tanjungpinang",
  jambi: "Jambi", bengkulu: "Bengkulu", palembang: "Palembang", pangkalpinang: "Pangkal Pinang",
  bandarlampung: "Bandar Lampung", ambon: "Ambon", ternate: "Ternate", sorong: "Sorong", manokwari: "Manokwari",
  nabire: "Nabire", jayapura: "Jayapura", merauke: "Merauke",
};
const legacy = {};
for (const [id, base] of Object.entries(LEGACY)) {
  const norm = s => s.toLowerCase().replace(/[^a-z]/g, "");
  const matches = cities.filter(c => norm(c.base) === norm(base));
  const pick = matches.find(c => c.isKota) || matches[0];
  if (!pick) report.push(`LEGACY TIDAK DITEMUKAN: ${id} (${base})`);
  else legacy[id] = pick.id;
}

const esc = s => s.replace(/\\/g, "\\\\").replace(/"/g, '\\"');
const dbl = n => Number.isInteger(n) ? n.toFixed(1) : String(n); // Kotlin Double butuh desimal
const kt = `package id.waktusholat.palu

// FILE HASIL GENERATE – jangan diedit manual. Sumber: Wikidata (CC0), lihat data/generate-cities.js
// ${cities.length} kabupaten/kota, urut zona (WITA, WIB, WIT) lalu A–Z.

internal object CitiesData {
    private const val WIB = "Asia/Jakarta"
    private const val WITA = "Asia/Makassar"
    private const val WIT = "Asia/Jayapura"

    val ALL = listOf(
${cities.map(c => `        City("${c.id}", "${esc(c.name)}", "${esc(c.region)}", ${dbl(c.lat)}, ${dbl(c.lng)}, ${c.zone}, "${esc(c.alias)}"),`).join("\n")}
    )

    /** ID kota versi lama (≤ 1.2) → kode wilayah Kemendagri. */
    val LEGACY = mapOf(
${Object.entries(legacy).map(([k, v]) => `        "${k}" to "${v}",`).join("\n")}
    )
}
`;
const out = path.join(__dirname, "..", "app", "src", "main", "java", "id", "waktusholat", "palu", "CitiesData.kt");
fs.writeFileSync(out, kt);

console.log(`Ditulis ${cities.length} wilayah ke ${path.relative(process.cwd(), out)}`);
console.log(`Per zona: ` + ["WITA", "WIB", "WIT"].map(z => `${z} ${cities.filter(c => c.zone === z).length}`).join(", "));
console.log(`Legacy dipetakan: ${Object.keys(legacy).length}/${Object.keys(LEGACY).length}`);
report.forEach(r => console.log("! " + r));
module.exports = { cities, legacy };

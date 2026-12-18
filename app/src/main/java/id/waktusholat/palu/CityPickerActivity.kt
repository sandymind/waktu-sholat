package id.waktusholat.palu

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView

/** Pilih kabupaten/kota: 514 wilayah dikelompokkan per zona (WITA, WIB, WIT) dan urut A–Z, dengan pencarian. */
class CityPickerActivity : LocationActivity() {

    /** Baris daftar: judul zona atau kabupaten/kota. */
    private sealed class Row {
        class Header(val zone: String) : Row()
        class Item(val city: City) : Row()
    }

    private val adapter = Adapter()
    private lateinit var selectedId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_city_picker)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        selectedId = Cities.current(this).id

        findViewById<android.widget.Button>(R.id.btnMyLocation).apply {
            if (selectedId == Cities.GPS_ID) text = getString(R.string.location_use_mine_active, Cities.current(this@CityPickerActivity).name)
            setOnClickListener { useMyLocation { ok -> if (ok) finish() } }
        }

        val list = findViewById<ListView>(R.id.cityList)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            val row = adapter.getItem(position)
            if (row is Row.Item) {
                Cities.set(this, row.city)
                finish()
            }
        }

        findViewById<EditText>(R.id.etSearch).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = filter(s?.toString().orEmpty().trim())
        })
        filter("")
        // Langsung tampilkan lokasi yang sedang dipilih
        adapter.rows.indexOfFirst { it is Row.Item && it.city.id == selectedId }
            .takeIf { it > 0 }?.let { list.setSelection(it - 1) }
    }

    private fun filter(query: String) {
        val rows = mutableListOf<Row>()
        var lastZone: String? = null
        for (city in Cities.ALL) { // sudah urut zona lalu A–Z
            if (!city.matches(query)) continue
            if (city.zoneLabel != lastZone) {
                rows += Row.Header(city.zoneLabel)
                lastZone = city.zoneLabel
            }
            rows += Row.Item(city)
        }
        adapter.rows = rows
        findViewById<View>(R.id.tvEmpty).visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private inner class Adapter : BaseAdapter() {
        var rows: List<Row> = emptyList()
            set(value) {
                field = value
                notifyDataSetChanged()
            }

        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getViewTypeCount() = 2
        override fun getItemViewType(position: Int) = if (rows[position] is Row.Header) 0 else 1
        override fun isEnabled(position: Int) = rows[position] is Row.Item

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val inflater = LayoutInflater.from(parent.context)
            return when (val row = rows[position]) {
                is Row.Header -> {
                    val v = convertView ?: inflater.inflate(R.layout.item_zone_header, parent, false)
                    (v as TextView).text = row.zone
                    v
                }
                is Row.Item -> {
                    val v = convertView ?: inflater.inflate(R.layout.item_city, parent, false)
                    val c = row.city
                    v.findViewById<TextView>(R.id.tvCityName).text = c.name
                    v.findViewById<TextView>(R.id.tvCityRegion).text =
                        if (c.alias.isEmpty()) c.region else "${c.alias} • ${c.region}"
                    v.findViewById<View>(R.id.ivCheck).visibility =
                        if (c.id == selectedId) View.VISIBLE else View.INVISIBLE
                    v
                }
            }
        }
    }
}

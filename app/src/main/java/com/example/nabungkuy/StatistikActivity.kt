package com.example.nabungkuy

import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.formatter.ValueFormatter
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import com.github.mikephil.charting.data.*
import com.google.firebase.database.*
import java.util.*

class StatistikActivity : AppCompatActivity() {

    private lateinit var pieChart: PieChart
    private lateinit var lineChart: LineChart
    private lateinit var db: DatabaseReference

    private fun parseUang(value: String?): Float {
        return value
            ?.replace(".", "") // hapus titik ribuan
            ?.toFloatOrNull()
            ?: 0f
    }

    private fun getDay(timestamp: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistik)

        pieChart = findViewById(R.id.pieChart)
        lineChart = findViewById(R.id.lineChart)

        val username = intent.getStringExtra("username") ?: ""

        db = FirebaseDatabase.getInstance("https://nabung-kuy-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .getReference("users")
            .child(username)
            .child("laporan")

        db.keepSynced(true)

        loadData()
    }

    private fun loadData() {

        db.addValueEventListener(object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                // =========================
                // TOTAL KATEGORI (PIE)
                // =========================
                var pagi = 0f
                var siang = 0f
                var sore = 0f
                var malem = 0f
                var bensin = 0f
                var lain = 0f

                // =========================
                // WEEKLY MAP (BAR)
                // =========================
                val weeklyMap = mutableMapOf<Int, Float>()

                for (snap in snapshot.children) {

                    val pagiVal = parseUang(snap.child("pagi").getValue(String::class.java))
                    val siangVal = parseUang(snap.child("siang").getValue(String::class.java))
                    val soreVal = parseUang(snap.child("sore").getValue(String::class.java))
                    val malemVal = parseUang(snap.child("malem").getValue(String::class.java))
                    val bensinVal = parseUang(snap.child("bensin").getValue(String::class.java))
                    val lainVal = parseUang(snap.child("lain").getValue(String::class.java))

                    val totalHarian = pagiVal + siangVal + soreVal + malemVal + bensinVal + lainVal

                    // ===== PIE (kategori) =====
                    pagi += pagiVal
                    siang += siangVal
                    sore += soreVal
                    malem += malemVal
                    bensin += bensinVal
                    lain += lainVal

                    // ===== BAR (mingguan) =====
                    val timestamp = snap.child("timestamp").getValue(Long::class.java) ?: 0L
                    val day = getDay(timestamp)
                    weeklyMap[day] = (weeklyMap[day] ?: 0f) + totalHarian
                }

                setPieChart(pagi, siang, sore, malem, bensin, lain)
                setLineChart(weeklyMap)
            }

            override fun onCancelled(error: DatabaseError) {
                android.util.Log.e("FIREBASE_ERROR", error.message)
            }
        })
    }

    // =========================
    // PIE CHART (KATEGORI)
    // =========================
    private fun setPieChart(
        pagi: Float,
        siang: Float,
        sore: Float,
        malem: Float,
        bensin: Float,
        lain: Float
    ) {

        val entries = arrayListOf(
            PieEntry(pagi, "Pagi"),
            PieEntry(siang, "Siang"),
            PieEntry(sore, "Sore"),
            PieEntry(malem, "Malam"),
            PieEntry(bensin, "Bensin"),
            PieEntry(lain, "Lain")
        )

        val dataSet = PieDataSet(entries, "Kategori Pengeluaran")
        dataSet.colors = listOf(
            Color.parseColor("#F44336"),
            Color.parseColor("#2196F3"),
            Color.parseColor("#4CAF50"),
            Color.parseColor("#9C27B0"),
            Color.parseColor("#00BCD4"),
            Color.parseColor("#FFC107")
        )

        val data = PieData(dataSet)

        pieChart.data = data
        pieChart.description.isEnabled = false
        pieChart.centerText = "Kategori"
        pieChart.setUsePercentValues(true)

        pieChart.animateY(1200, Easing.EaseInOutQuad)
        pieChart.invalidate()
    }

    // =========================
    // BAR CHART (MINGGUAN)
    // =========================
    private fun setLineChart(weeklyMap: Map<Int, Float>) {

        val entries = mutableListOf<Entry>()

        // ambil data dari weeklyMap
        for ((day, total) in weeklyMap) {
            entries.add(Entry(day.toFloat(), total))
        }

        // urutin berdasarkan x (tanggal)
        entries.sortBy { it.x }

        // kalau kosong, stop
        if (entries.isEmpty()) return

        val dataSet = LineDataSet(entries, "Pengeluaran Mingguan")

        // 🎨 style garis
        dataSet.color = Color.parseColor("#4CAF50")
        dataSet.lineWidth = 3f

        // 🎯 titik bulat
        dataSet.setCircleColor(Color.parseColor("#4CAF50"))
        dataSet.circleRadius = 5f

        // 🔥 smooth kayak saham
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER

        // gradient bawah
        dataSet.setDrawFilled(true)
        dataSet.fillColor = Color.parseColor("#804CAF50")

        // biar clean (tanpa angka di atas titik)
        dataSet.setDrawValues(false)

        val data = LineData(dataSet)
        lineChart.data = data

        // basic config
        lineChart.legend.isEnabled = false
        lineChart.description.isEnabled = false

        lineChart.axisRight.isEnabled = false
        lineChart.axisLeft.setDrawGridLines(false)
        lineChart.xAxis.setDrawGridLines(false)

        // posisi & label axis
        lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        lineChart.xAxis.setDrawLabels(true)
        lineChart.axisLeft.setDrawLabels(true)
        lineChart.axisRight.setDrawLabels(false)

        val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
            groupingSeparator = '.'
        }
        val formatter = DecimalFormat("#,###", symbols)

        lineChart.axisLeft.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return formatter.format(value)
            }
        }

        // zoom & gesture
        lineChart.setPinchZoom(true)
        lineChart.isDoubleTapToZoomEnabled = true
        lineChart.setTouchEnabled(true)
        lineChart.isDragEnabled = true
        lineChart.setScaleEnabled(true)

        // marker (tooltip)
        val marker = CustomMarkerView(this, R.layout.marker_view)
        marker.chartView = lineChart
        lineChart.marker = marker

        // animasi
        lineChart.animateX(1200)

        lineChart.invalidate()
    }

    // =========================
    // HELPER
    // =========================
    private fun getWeekOfMonth(timestamp: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        return cal.get(Calendar.WEEK_OF_MONTH)
    }
}
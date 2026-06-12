package com.example.nabungkuy

import android.content.Context
import android.widget.TextView
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.utils.MPPointF
import java.text.SimpleDateFormat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.*

class CustomMarkerView(
    context: Context,
    layoutResource: Int
) : MarkerView(context, layoutResource) {

    private val tvValue: TextView = findViewById(R.id.tvValue)

    override fun refreshContent(e: Entry?, highlight: Highlight?) {

        val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
            groupingSeparator = '.'
        }
        val formatter = DecimalFormat("#,###", symbols)

        val value = e?.y ?: 0f
        val day = e?.x?.toInt() ?: 0

        // ambil bulan & tahun SEKARANG
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, day)

        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
        val tanggal = sdf.format(cal.time)

        tvValue.text = "$tanggal\nRp ${formatter.format(value)}"

        super.refreshContent(e, highlight)
    }

    override fun getOffset(): MPPointF {
        return MPPointF(-(width / 2).toFloat(), -height.toFloat())
    }
}
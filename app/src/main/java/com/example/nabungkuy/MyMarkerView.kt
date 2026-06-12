package com.example.nabungkuy

import android.content.Context
import android.widget.TextView
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight

class MyMarkerView(context: Context) :
    MarkerView(context, android.R.layout.simple_list_item_1) {

    private val tvContent: TextView = findViewById(android.R.id.text1)

    override fun refreshContent(e: Entry?, highlight: Highlight?) {
        tvContent.text = "Rp ${e?.y?.toInt()}"
        super.refreshContent(e, highlight)
    }
}
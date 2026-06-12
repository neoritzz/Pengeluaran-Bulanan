package com.example.nabungkuy

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class LaporanAdapter(
    private val listLaporan: List<LaporanItem>,
    private val onItemClick: (LaporanModel) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        const val TYPE_HEADER = 0
        const val TYPE_ITEM = 1
    }

    // ================= VIEW HOLDER =================

    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvHeader: TextView = itemView.findViewById(R.id.tvHeaderBulan)
    }

    class LaporanViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTgl: TextView = itemView.findViewById(R.id.tvRowTgl)
        val tvPagi: TextView = itemView.findViewById(R.id.tvRowPagi)
        val tvSiang: TextView = itemView.findViewById(R.id.tvRowSiang)
        val tvSore: TextView = itemView.findViewById(R.id.tvRowSore)
        val tvMalem: TextView = itemView.findViewById(R.id.tvRowMalem)
        val tvBensin: TextView = itemView.findViewById(R.id.tvRowBensin)
        val tvLain: TextView = itemView.findViewById(R.id.tvRowLain)
        val tvTotal: TextView = itemView.findViewById(R.id.tvRowTotal)
        val tvKet: TextView = itemView.findViewById(R.id.tvRowKet)
        val tvBrgPagi: TextView = itemView.findViewById(R.id.tvRowBarangPagi)
        val tvBrgSiang: TextView = itemView.findViewById(R.id.tvRowBarangSiang)
        val tvBrgSore: TextView = itemView.findViewById(R.id.tvRowBarangSore)
        val tvBrgMalem: TextView = itemView.findViewById(R.id.tvRowBarangMalem)
        val tvBrgBensin: TextView = itemView.findViewById(R.id.tvRowBarangBensin)
        val tvBrgLain: TextView = itemView.findViewById(R.id.tvRowBarangLain)
    }

    // ================= VIEW TYPE =================

    override fun getItemViewType(position: Int): Int {
        return when (listLaporan[position]) {
            is LaporanItem.Header -> TYPE_HEADER
            is LaporanItem.Data -> TYPE_ITEM
        }
    }

    // ================= CREATE VIEW =================

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_HEADER) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_header_bulan, parent, false)
            HeaderViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_laporan, parent, false)
            LaporanViewHolder(view)
        }
    }

    // ================= BIND VIEW =================

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {

        when (val item = listLaporan[position]) {

            is LaporanItem.Header -> {
                val h = holder as HeaderViewHolder
                h.tvHeader.text = item.title
            }

            is LaporanItem.Data -> {
                val data = item.laporan
                val h = holder as LaporanViewHolder

                h.tvTgl.text = extractDateNumber(data.tanggal)

                h.tvPagi.text = data.pagi
                h.tvSiang.text = data.siang
                h.tvSore.text = data.sore
                h.tvMalem.text = data.malem
                h.tvBensin.text = data.bensin
                h.tvLain.text = data.lain
                h.tvTotal.text = data.total
                h.tvKet.text = data.ket

                h.tvBrgPagi.text = if (data.barangPagi.isNullOrEmpty()) "-" else data.barangPagi
                h.tvBrgSiang.text = if (data.barangSiang.isNullOrEmpty()) "-" else data.barangSiang
                h.tvBrgSore.text = if (data.barangSore.isNullOrEmpty()) "-" else data.barangSore
                h.tvBrgMalem.text = if (data.barangMalem.isNullOrEmpty()) "-" else data.barangMalem
                h.tvBrgBensin.text = if (data.barangBensin.isNullOrEmpty()) "-" else data.barangBensin
                h.tvBrgLain.text = if (data.barangLain.isNullOrEmpty()) "-" else data.barangLain

                h.itemView.setOnClickListener { onItemClick(data) }
            }
        }
    }

    override fun getItemCount(): Int = listLaporan.size

    // ================= HELPER =================

    private fun extractDateNumber(fullDate: String?): String {
        if (fullDate == null) return "-"
        return try {
            val pattern = Regex("\\d+")
            val match = pattern.find(fullDate)
            match?.value ?: "-"
        } catch (e: Exception) {
            "-"
        }
    }
}
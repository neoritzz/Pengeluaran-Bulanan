package com.example.nabungkuy

data class LaporanModel(
    val id: String? = null,
    val tanggal: String? = null,
    val pagi: String? = "0",
    val siang: String? = "0",
    val sore: String? = "0",
    val malem: String? = "0",
    val bensin: String? = "0",
    val lain: String? = "0",
    // Field Tambahan untuk Nama Barang
    val barangPagi: String? = "",
    val barangSiang: String? = "",
    val barangSore: String? = "",
    val barangMalem: String? = "",
    val barangBensin: String? = "",
    val barangLain: String? = "",
    val total: String? = "0",
    val ket: String? = "",
    val timestamp: Long? = null
)
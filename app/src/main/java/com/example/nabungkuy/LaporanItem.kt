package com.example.nabungkuy

sealed class LaporanItem {
    data class Header(val title: String) : LaporanItem()
    data class Data(val laporan: LaporanModel) : LaporanItem()
}
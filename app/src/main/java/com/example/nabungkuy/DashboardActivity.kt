package com.example.nabungkuy

import android.content.Intent
import android.app.DatePickerDialog
import android.os.Bundle
import android.os.Environment
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.database.*
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.property.UnitValue
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.*

class DashboardActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView
    private lateinit var toggle: ActionBarDrawerToggle

    // Input Views
    private lateinit var etPagi: EditText; private lateinit var etSiang: EditText
    private lateinit var etSore: EditText; private lateinit var etMalem: EditText
    private lateinit var etBensin: EditText; private lateinit var etLain: EditText

    // Barang Views
    private lateinit var etBarangPagi: EditText; private lateinit var etBarangSiang: EditText
    private lateinit var etBarangSore: EditText; private lateinit var etBarangMalem: EditText
    private lateinit var etBarangBensin: EditText
    private lateinit var etBarangLain: EditText
    private lateinit var etKet: EditText

    // Action Buttons
    private lateinit var btnTambahNominal: ImageButton
    private lateinit var btnKurangNominal: ImageButton
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var usernameSession: String

    private lateinit var tvTotal: TextView
    private lateinit var tvDateRealtime: TextView
    private lateinit var tvTotalKeseluruhan: TextView
    private lateinit var btnSimpan: Button
    private lateinit var etSearch: EditText
    private lateinit var tvEventLog: TextView

    private val filteredList = ArrayList<LaporanItem>()
    private lateinit var dbLaporan: DatabaseReference
    private lateinit var rvLaporan: RecyclerView
    private lateinit var adapter: LaporanAdapter
    private val laporanList = ArrayList<LaporanModel>()

    private var laporanListener: ValueEventListener? = null

    private var selectedId: String? = null
    private var currentEditingDate: String? = null
    private var lastTouchedEditText: EditText? = null

    private var currentMonth: Calendar = Calendar.getInstance()

    private val sdfMonth = SimpleDateFormat("MMMM yyyy", Locale("id", "ID"))

    private var selectedDate: Calendar = Calendar.getInstance()

    private val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        initViews()

        // SET AWAL BULAN
        tvMonthYear.text = sdfMonth.format(currentMonth.time)

        // Tombol bulan sebelumnya
        btnPrevMonth.setOnClickListener {
            currentMonth.add(Calendar.MONTH, -1)
            tvMonthYear.text = sdfMonth.format(currentMonth.time)
            loadDataRealtime()
        }

        // Tombol bulan berikutnya
        btnNextMonth.setOnClickListener {
            currentMonth.add(Calendar.MONTH, 1)
            tvMonthYear.text = sdfMonth.format(currentMonth.time)
            loadDataRealtime()
        }

        usernameSession =
            intent.getStringExtra("SESSION_USERNAME")
                ?: getSharedPreferences("NabungKuy", MODE_PRIVATE)
                    .getString("SESSION_USERNAME", null)
                        ?: run {
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                    return
                }

        dbLaporan = FirebaseDatabase.getInstance("https://nabung-kuy-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .getReference("users").child(usernameSession).child("laporan")
        dbLaporan.keepSynced(true)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        toggle = ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.open, R.string.close)
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        navView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_profile -> startActivity(android.content.Intent(this, ProfileActivity::class.java))
                R.id.nav_statistik -> {
                    val intent = Intent(this, StatistikActivity::class.java)
                    intent.putExtra("username", usernameSession)
                    startActivity(intent)
                }
                R.id.nav_event_log -> {
                    val intent = Intent(this, EventLogActivity::class.java)
                    intent.putExtra("username", usernameSession)
                    startActivity(intent)
                }
                R.id.nav_link_account -> {
                    val intent = Intent(this, LinkAccountActivity::class.java)
                    intent.putExtra("SESSION_USERNAME", usernameSession)
                    startActivity(intent)
                }
                R.id.nav_dashboard -> drawerLayout.closeDrawers()
                R.id.nav_logout -> showLogoutDialog()
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        rvLaporan.layoutManager = LinearLayoutManager(this)
        adapter = LaporanAdapter(filteredList) { data -> showActionDialog(data) }
        rvLaporan.adapter = adapter

        rvLaporan.isNestedScrollingEnabled = false
        rvLaporan.setHasFixedSize(false)

        selectedDate = Calendar.getInstance()
        tvDateRealtime.text = sdf.format(selectedDate.time)

        val nominals = listOf(etPagi, etSiang, etSore, etMalem, etBensin, etLain)
        nominals.forEach { setupAmountWatcher(it) }

        btnSimpan.setOnClickListener { simpanDataKeFirebase() }

        // --- LOGIKA TOMBOL AKSI KALKULATOR ---
        btnTambahNominal.setOnClickListener {
            if (lastTouchedEditText != null) {
                showCalculatorDialog(lastTouchedEditText!!)
            } else {
                Toast.makeText(this, "Klik dulu kolom angka yang mau ditambah", Toast.LENGTH_SHORT).show()
            }
        }

        btnKurangNominal.setOnClickListener {
            if (lastTouchedEditText != null) {
                showKurangDialog(lastTouchedEditText!!)
            } else {
                Toast.makeText(this, "Klik dulu kolom angka yang mau dikurangi", Toast.LENGTH_SHORT).show()
            }
        }

        loadDataRealtime()
        setupSearchFeature()
    }

    private fun showDatePicker() {
        val cal = selectedDate

        val datePicker = DatePickerDialog(
            this,
            { _, year: Int, month: Int, day: Int ->
                cal.set(year, month, day)

                tvDateRealtime.text = sdf.format(cal.time)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )

        datePicker.show()
    }

    private fun showCalculatorDialog(targetEditText: EditText) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Tambah Nominal")

        val container = FrameLayout(this)
        val params = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.leftMargin = 50; params.rightMargin = 50; params.topMargin = 20; params.bottomMargin = 10

        val input = EditText(this)
        input.layoutParams = params
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        input.hint = "Masukkan angka"
        container.addView(input)
        builder.setView(container)

        input.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                input.removeTextChangedListener(this)
                try {
                    val clean = s.toString().replace(".", "")
                    if (clean.isNotEmpty()) {
                        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '.' }
                        val formatted = DecimalFormat("#,###", symbols).format(clean.toLong())
                        input.setText(formatted)
                        input.setSelection(input.text.length)
                    }
                } catch (e: Exception) { }
                input.addTextChangedListener(this)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        builder.setPositiveButton("Tambah") { _, _ ->
            val angkaLama = targetEditText.text.toString().replace(".", "").toLongOrNull() ?: 0L
            val angkaBaru = input.text.toString().replace(".", "").toLongOrNull() ?: 0L
            targetEditText.setText((angkaLama + angkaBaru).toString())
            hitungTotal()
            targetEditText.requestFocus()
        }.setNegativeButton("Batal", null).show()
    }

    private fun showKurangDialog(targetEditText: EditText) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Kurang Nominal")

        val container = FrameLayout(this)
        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        params.leftMargin = 50
        params.rightMargin = 50
        params.topMargin = 20
        params.bottomMargin = 10

        val input = EditText(this)
        input.layoutParams = params
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        input.hint = "Masukkan angka"

        container.addView(input)
        builder.setView(container)

        input.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                input.removeTextChangedListener(this)

                try {
                    val clean = s.toString().replace(".", "")

                    if (clean.isNotEmpty()) {
                        val symbols = DecimalFormatSymbols(Locale.US).apply {
                            groupingSeparator = '.'
                        }

                        val formatted = DecimalFormat("#,###", symbols)
                            .format(clean.toLong())

                        input.setText(formatted)
                        input.setSelection(input.text.length)
                    }
                } catch (e: Exception) {
                }

                input.addTextChangedListener(this)
            }

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {}
        })

        builder.setPositiveButton("Kurangi") { _, _ ->

            val angkaLama = targetEditText.text.toString()
                .replace(".", "")
                .toLongOrNull() ?: 0L

            val angkaKurang = input.text.toString()
                .replace(".", "")
                .toLongOrNull() ?: 0L

            val hasil = (angkaLama - angkaKurang)
                .coerceAtLeast(0)

            targetEditText.setText(hasil.toString())

            hitungTotal()
            targetEditText.requestFocus()
        }

        builder.setNegativeButton("Batal", null)
        builder.show()
    }

    private fun showMerekDialog() {
        val merek = arrayOf("PERTAMINA", "SHELL", "VIVO", "BP")

        AlertDialog.Builder(this)
            .setTitle("Pilih Merek BBM")
            .setItems(merek) { _, which ->
                val merekTerpilih = merek[which]
                showProdukDialog(merekTerpilih)
            }
            .show()
    }

    private fun showProdukDialog(merek: String) {
        // Tentukan produk berdasarkan merek
        val produk = when (merek) {
            "PERTAMINA" -> arrayOf("Pertalite", "Pertamax 90", "Pertamax Turbo", "Dexlite", "Pertamina Dex")
            "SHELL" -> arrayOf("Shell Super", "Shell V-Power", "V-Power Diesel")
            "VIVO" -> arrayOf("Revvo 90", "Revvo 92", "Revvo 95")
            "BP" -> arrayOf("BP 92", "BP Ultimate")
            else -> arrayOf()
        }

        AlertDialog.Builder(this)
            .setTitle("Produk $merek")
            .setItems(produk) { _, which ->
                val produkTerpilih = produk[which]
                // Set hasil akhir ke EditText (Format: Merek > Produk)
                etBarangBensin.setText("$merek > $produkTerpilih")
            }
            .setNegativeButton("Kembali") { _, _ -> showMerekDialog() }
            .show()
    }

    private lateinit var btnPrevMonth: ImageButton
    private lateinit var btnNextMonth: ImageButton
    private lateinit var tvMonthYear: TextView

    private fun initViews() {
        drawerLayout = findViewById(R.id.drawer_layout)
        navView = findViewById(R.id.navView)

        // Inisialisasi Nominal
        etPagi = findViewById(R.id.etPagi); etSiang = findViewById(R.id.etSiang)
        etSore = findViewById(R.id.etSore); etMalem = findViewById(R.id.etMalem)
        etBensin = findViewById(R.id.etBensin); etLain = findViewById(R.id.etLain)

        val allNominals = listOf(etPagi, etSiang, etSore, etMalem, etBensin, etLain)
        allNominals.forEach { et ->
            et.setSelectAllOnFocus(true)
            et.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) lastTouchedEditText = v as EditText
            }
        }

        // REVISI: Ganti Spinner menjadi EditText Clickable untuk alur Merek > Produk
        etBarangBensin = findViewById(R.id.etBarangBensin)
        etBarangBensin.setOnClickListener {
            showMerekDialog()
        }

        // Inisialisasi Barang Lainnya
        etBarangPagi = findViewById(R.id.etBarangPagi); etBarangSiang = findViewById(R.id.etBarangSiang)
        etBarangSore = findViewById(R.id.etBarangSore); etBarangMalem = findViewById(R.id.etBarangMalem)
        etBarangLain = findViewById(R.id.etBarangLain)

        btnTambahNominal = findViewById(R.id.btnTambahNominal)
        btnKurangNominal = findViewById(R.id.btnKurangNominal)
        etKet = findViewById(R.id.etKet); tvTotal = findViewById(R.id.tvTotal)
        tvDateRealtime = findViewById(R.id.tvDateRealtime); rvLaporan = findViewById(R.id.rvLaporan)
        tvTotalKeseluruhan = findViewById(R.id.tvTotalKeseluruhan); btnSimpan = findViewById(R.id.btnSimpan)
        etSearch = findViewById(R.id.etSearch)

        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        tvMonthYear = findViewById(R.id.tvMonthYear)
        tvEventLog = findViewById(R.id.tvEventLog)
    }

    private fun setupSearchFeature() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val keyword = s.toString().lowercase().trim()

                filteredList.clear()

                val hasilFilter = if (keyword.isEmpty()) {
                    laporanList
                } else {
                    laporanList.filter { item ->
                        item.ket?.lowercase()?.contains(keyword) == true ||
                                item.tanggal?.lowercase()?.contains(keyword) == true ||
                                item.barangPagi?.lowercase()?.contains(keyword) == true ||
                                item.barangSiang?.lowercase()?.contains(keyword) == true ||
                                item.barangSore?.lowercase()?.contains(keyword) == true ||
                                item.barangMalem?.lowercase()?.contains(keyword) == true ||
                                item.barangBensin?.lowercase()?.contains(keyword) == true ||
                                item.barangLain?.lowercase()?.contains(keyword) == true
                    }
                }

                // 🔥 GROUPING LAGI BIAR HEADER MUNCUL
                val grouped = hasilFilter
                    .filter { it.timestamp != null && it.timestamp > 0 }
                    .groupBy {
                        val cal = Calendar.getInstance()
                        cal.timeInMillis = it.timestamp!!
                        SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(cal.time)
                    }

                for ((bulan, list) in grouped) {
                    filteredList.add(LaporanItem.Header(bulan.uppercase()))

                    list.sortedBy {
                        Regex("\\d+").find(it.tanggal ?: "")?.value?.toIntOrNull() ?: 0
                    }.forEach {
                        filteredList.add(LaporanItem.Data(it))
                    }
                }

                adapter.notifyDataSetChanged()
                hitungTotalKeseluruhan()
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun updateLastUpdate(snapshot: DataSnapshot) {
        var latestTime: Long = 0

        for (snap in snapshot.children) {
            val item = snap.getValue(LaporanModel::class.java)
            val ts = item?.timestamp ?: 0L
            if (ts > latestTime) {
                latestTime = ts
            }
        }

        if (latestTime > 0) {
            val sdf = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID"))
            tvEventLog.text = "Terakhir update: ${sdf.format(Date(latestTime))}"
        } else {
            tvEventLog.text = "Terakhir update: -"
        }
    }

    private fun loadDataRealtime() {

        // 🔥 HAPUS LISTENER LAMA
        laporanListener?.let {
            dbLaporan.removeEventListener(it)
        }

        // 🔥 LISTENER BARU
        laporanListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                laporanList.clear()

                val currentMonthVal = currentMonth.get(Calendar.MONTH)
                val currentYearVal = currentMonth.get(Calendar.YEAR)

                for (snap in snapshot.children) {
                    val item = snap.getValue(LaporanModel::class.java)

                    if (item != null && item.timestamp != null) {

                        val calItem = Calendar.getInstance()
                        calItem.timeInMillis = item.timestamp

                        val itemMonth = calItem.get(Calendar.MONTH)
                        val itemYear = calItem.get(Calendar.YEAR)

                        // 🔥 FILTER BULAN TANPA PARSING STRING
                        if (itemMonth == currentMonthVal && itemYear == currentYearVal) {
                            laporanList.add(item)
                        }
                    }
                }

                filteredList.clear()

                updateLastUpdate(snapshot)

                // 🔥 GROUPING BERDASARKAN BULAN
                val grouped = laporanList.groupBy {
                    val cal = Calendar.getInstance()
                    cal.timeInMillis = it.timestamp ?: 0L
                    SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(cal.time)
                }

                for ((bulan, list) in grouped) {
                    filteredList.add(LaporanItem.Header(bulan.uppercase()))

                    list.sortedBy {
                        it.id
                    }.forEach {
                        filteredList.add(LaporanItem.Data(it))
                    }
                }

                adapter.notifyDataSetChanged()
                hitungTotalKeseluruhan()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        // 🔥 PASANG LISTENER
        dbLaporan.addValueEventListener(laporanListener!!)
    }

    private fun hitungTotalKeseluruhan() {
        var totalSemua = 0L

        for (item in filteredList) {
            if (item is LaporanItem.Data) {
                val cleanTotal = item.laporan.total
                    ?.replace(".", "")
                    ?.replace(",", "")
                    ?.toLongOrNull() ?: 0L

                totalSemua += cleanTotal
            }
        }

        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '.' }
        val formatter = DecimalFormat("#,###", symbols)

        tvTotalKeseluruhan.text = "Rp ${formatter.format(totalSemua)}"
    }
    private fun setupAmountWatcher(editText: EditText) {
        editText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                editText.removeTextChangedListener(this)
                try {
                    val start = editText.selectionStart
                    val oldLen = editText.text.length
                    val clean = s.toString().replace(".", "").replace(",", "")

                    if (clean.isNotEmpty()) {
                        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '.' }
                        val formatted = DecimalFormat("#,###", symbols).format(clean.toLong())
                        editText.setText(formatted)

                        val newLen = editText.text.length
                        var selection = start + (newLen - oldLen)
                        if (selection < 0) selection = 0
                        if (selection > newLen) selection = newLen
                        editText.setSelection(selection)
                    }
                    hitungTotal()
                } catch (e: Exception) { hitungTotal() }
                editText.addTextChangedListener(this)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun hitungTotal() {
        val total = listOf(etPagi, etSiang, etSore, etMalem, etBensin, etLain)
            .sumOf { it.text.toString().replace(".", "").replace(",", "").toLongOrNull() ?: 0L }
        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '.' }
        tvTotal.text = DecimalFormat("#,###", symbols).format(total)
    }

    private fun simpanDataKeFirebase() {
        val id = selectedId ?: SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(selectedDate.time)
        val tgl = if (selectedId != null && currentEditingDate != null) {
            currentEditingDate!!
        } else {
            sdf.format(selectedDate.time)
        }

        val selectedTimestamp = selectedDate.timeInMillis

        val data = LaporanModel(
            id, tgl,
            etPagi.text.toString().ifEmpty { "0" },
            etSiang.text.toString().ifEmpty { "0" },
            etSore.text.toString().ifEmpty { "0" },
            etMalem.text.toString().ifEmpty { "0" },
            etBensin.text.toString().ifEmpty { "0" },
            etLain.text.toString().ifEmpty { "0" },
            etBarangPagi.text.toString(),
            etBarangSiang.text.toString(),
            etBarangSore.text.toString(),
            etBarangMalem.text.toString(),
            etBarangBensin.text.toString(),
            etBarangLain.text.toString(),
            tvTotal.text.toString(),
            etKet.text.toString(),
            selectedTimestamp // 🔥 INI KUNCI UTAMA
        )

        dbLaporan.child(id).setValue(data)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(
                        this,
                        "Data tersimpan (akan sync otomatis jika offline)",
                        Toast.LENGTH_SHORT
                    ).show()

                    selectedId = null
                    currentEditingDate = null
                    btnSimpan.text = "SIMPAN DATA KE TABEL"
                    resetInputs()
                } else {
                    Toast.makeText(
                        this,
                        "Gagal simpan: ${task.exception?.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun resetInputs() {
        // 1. Masukkan etBarangBensin ke dalam list biar ikut dikosongkan secara otomatis
        val listInputs = listOf(etPagi, etSiang, etSore, etMalem, etBensin, etLain,
            etBarangPagi, etBarangSiang, etBarangSore, etBarangMalem, etBarangBensin, etBarangLain, etKet)

        // 2. Kosongkan semua teks
        listInputs.forEach { it.setText("") }

        // 3. Reset total visual dan memory kalkulator
        tvTotal.text = "0"
        lastTouchedEditText = null

        selectedDate = Calendar.getInstance()
        tvDateRealtime.text = sdf.format(selectedDate.time)
    }

    private fun showActionDialog(data: LaporanModel) {
        val options = arrayOf("Edit Data", "Hapus Data")
        AlertDialog.Builder(this).setTitle("Opsi Tgl ${data.tanggal}")
            .setItems(options) { _, which -> if (which == 0) prepareEdit(data) else confirmDelete(data) }.show()
    }

    private fun prepareEdit(data: LaporanModel) {
        selectedId = data.id
        currentEditingDate = data.tanggal
        lastTouchedEditText = null

        data.timestamp?.let {
            selectedDate.timeInMillis = it
        }

        // Set Nominal
        etPagi.setText(data.pagi); etSiang.setText(data.siang); etSore.setText(data.sore)
        etMalem.setText(data.malem); etBensin.setText(data.bensin); etLain.setText(data.lain)

        // Set Nama Barang
        etBarangPagi.setText(data.barangPagi); etBarangSiang.setText(data.barangSiang)
        etBarangSore.setText(data.barangSore); etBarangMalem.setText(data.barangMalem)
        etBarangLain.setText(data.barangLain)

        // REVISI: Cukup pakai setText karena etBarangBensin sudah jadi EditText
        etBarangBensin.setText(data.barangBensin ?: "")

        etKet.setText(data.ket)
        tvTotal.text = data.total
        btnSimpan.text = "UPDATE DATA"
    }

    private fun confirmDelete(data: LaporanModel) {
        AlertDialog.Builder(this).setTitle("Hapus").setMessage("Hapus data tgl ${data.tanggal}?")
            .setPositiveButton("Hapus") { _, _ -> data.id?.let { dbLaporan.child(it).removeValue() } }
            .setNegativeButton("Batal", null).show()
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this).setTitle("Logout").setMessage("Apakah kamu yakin ingin keluar?")
            .setPositiveButton("Ya") { _, _ ->
                val intent = android.content.Intent(this, LoginActivity::class.java)
                intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }.setNegativeButton("Batal", null).show()
    }

    private fun exportToExcel() {
        try {
            val workbook = XSSFWorkbook()
            val grouped = laporanList.groupBy {
                val p = it.tanggal?.split(" ")
                if (p != null && p.size >= 4) "${p[2]} ${p[3]}" else "Lainnya"
            }
            for ((bulan, list) in grouped) {
                val sheet = workbook.createSheet(bulan)
                val header = sheet.createRow(0)
                arrayOf("Tgl", "Pagi", "Siang", "Sore", "Malem", "Bensin", "Lain", "Total", "Ket").forEachIndexed { i, h -> header.createCell(i).setCellValue(h) }
                var rIdx = 1
                val pattern = Regex("\\d+")
                list.forEach { d ->
                    val r1 = sheet.createRow(rIdx++)
                    val tglStr = d.tanggal?.let { pattern.find(it)?.value } ?: ""
                    r1.createCell(0).setCellValue(tglStr)
                    r1.createCell(1).setCellValue(d.pagi); r1.createCell(2).setCellValue(d.siang)
                    r1.createCell(3).setCellValue(d.sore); r1.createCell(4).setCellValue(d.malem)
                    r1.createCell(5).setCellValue(d.bensin); r1.createCell(6).setCellValue(d.lain)
                    r1.createCell(7).setCellValue(d.total); r1.createCell(8).setCellValue(d.ket)
                    val r2 = sheet.createRow(rIdx++)
                    r2.createCell(1).setCellValue(d.barangPagi); r2.createCell(2).setCellValue(d.barangSiang)
                    r2.createCell(3).setCellValue(d.barangSore); r2.createCell(4).setCellValue(d.barangMalem)
                    r2.createCell(5).setCellValue(d.barangBensin); r2.createCell(6).setCellValue(d.barangLain)
                }
            }
            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "NabungKuy_${System.currentTimeMillis()}.xlsx")
            val fos = FileOutputStream(file); workbook.write(fos); fos.close(); workbook.close()
            Toast.makeText(this, "Excel tersimpan di Download!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(this, "Gagal Excel: ${e.message}", Toast.LENGTH_SHORT).show() }
    }

    private fun exportToPdf() {
        try {
            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Laporan_${System.currentTimeMillis()}.pdf")
            val writer = PdfWriter(FileOutputStream(file))
            val document = Document(PdfDocument(writer))
            val table = Table(UnitValue.createPointArray(floatArrayOf(30f, 50f, 50f, 50f, 50f, 50f, 50f, 60f)))
            arrayOf("Tgl", "Pagi", "Siang", "Sore", "Mlm", "Bsn", "Lain", "Total").forEach { table.addHeaderCell(it) }
            val pattern = Regex("\\d+")
            laporanList.forEach { d ->
                val tglOnly = d.tanggal?.let { pattern.find(it)?.value } ?: "-"
                table.addCell(tglOnly); table.addCell(d.pagi); table.addCell(d.siang); table.addCell(d.sore)
                table.addCell(d.malem); table.addCell(d.bensin); table.addCell(d.lain); table.addCell(d.total)
            }
            document.add(table); document.close()
            Toast.makeText(this, "PDF tersimpan!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(this, e.message, Toast.LENGTH_SHORT).show() }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_dashboard, menu); return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.download_excel -> { exportToExcel(); true }
            R.id.download_pdf -> { exportToPdf(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
    override fun onDestroy() {
        super.onDestroy()
        laporanListener?.let {
            dbLaporan.removeEventListener(it)
        }
    }
}
package com.example.nabungkuy

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class EventLogActivity : AppCompatActivity() {

    private lateinit var tvLog: TextView
    private lateinit var db: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_log)

        tvLog = findViewById(R.id.tvLog)

        tvLog.movementMethod = android.text.method.ScrollingMovementMethod()

        val btnBack = findViewById<ImageView>(R.id.btnBack)

        btnBack.setOnClickListener {
            finish() // balik ke halaman sebelumnya
        }

        val username = intent.getStringExtra("username") ?: return

        db = FirebaseDatabase
            .getInstance("https://nabung-kuy-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .getReference("users")
            .child(username)
            .child("laporan")

        loadLog()
    }

    private fun loadLog() {
        db.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {

                val listText = StringBuilder()

                val dataList = mutableListOf<DataSnapshot>()

                // 🔥 KUMPULIN DULU
                for (snap in snapshot.children) {
                    dataList.add(snap)
                }

                // 🔥 SORT BERDASARKAN TIMESTAMP TERBARU
                dataList.sortByDescending {
                    it.child("timestamp").getValue(Long::class.java) ?: 0L
                }

                // 🔥 LOOP DATA
                for (snap in dataList) {

                    val tanggal = snap.child("tanggal").getValue(String::class.java) ?: "-"
                    val pagi = snap.child("pagi").getValue(String::class.java) ?: "0"
                    val siang = snap.child("siang").getValue(String::class.java) ?: "0"
                    val sore = snap.child("sore").getValue(String::class.java) ?: "0"
                    val malem = snap.child("malem").getValue(String::class.java) ?: "0"

                    val timestamp = snap.child("timestamp").getValue(Long::class.java) ?: 0L

                    val sdf = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id","ID"))
                    val lastUpdate = if (timestamp > 0) sdf.format(Date(timestamp)) else "-"

                    listText.append(
                        """
                    📅 $tanggal
                    Pagi: $pagi | Siang: $siang | Sore: $sore | Malem: $malem
                    ⏱ Last Update: $lastUpdate
                    
                    -------------------------
                    
                    """.trimIndent()
                    )
                }

                tvLog.text = listText.toString()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }
}
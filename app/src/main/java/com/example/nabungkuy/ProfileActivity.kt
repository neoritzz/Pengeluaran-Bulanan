package com.example.nabungkuy

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var dbLaporan: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val tvCount = findViewById<TextView>(R.id.tvCountLaporan)

        btnBack.setOnClickListener { finish() }

        // Hitung total log yang sudah diinput user
        dbLaporan = FirebaseDatabase.getInstance("https://nabung-kuy-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("laporan")

        dbLaporan.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    tvCount.text = snapshot.childrenCount.toString()
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}
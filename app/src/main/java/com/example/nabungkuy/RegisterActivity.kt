package com.example.nabungkuy

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    // Gunakan nama variabel yang jelas
    lateinit var etUsername: EditText
    lateinit var etPassword: EditText
    lateinit var btnRegister: Button
    lateinit var tvBackToLogin: TextView // Sesuai dengan XML kamu

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Hubungkan variabel dengan ID yang ada di XML
        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        btnRegister = findViewById(R.id.btnRegister)
        tvBackToLogin = findViewById(R.id.tvBackToLogin) // ID harus tvBackToLogin

        // Klik teks "Sudah punya akun? Login"
        tvBackToLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish() // Menutup halaman register agar saat back tidak kembali ke sini lagi
        }

        btnRegister.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Isi semua data", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            registerUser(username, password)
        }
    }

    private fun registerUser(username: String, password: String) {
        val database = FirebaseDatabase
            .getInstance("https://nabung-kuy-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .getReference("users")

        val user = HashMap<String, String>()
        user["username"] = username
        user["password"] = password
        user["role"] = "admin"

        database.child(username).setValue(user)
            .addOnSuccessListener {
                Toast.makeText(this, "Register Berhasil!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal simpan data", Toast.LENGTH_SHORT).show()
            }
    }
}
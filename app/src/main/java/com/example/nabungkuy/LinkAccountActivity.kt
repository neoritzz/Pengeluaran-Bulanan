package com.example.nabungkuy

import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class LinkAccountActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    private lateinit var googleSignInClient: GoogleSignInClient

    companion object {
        private const val RC_GOOGLE_LINK = 1001
    }

    private var username: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_link_account)

        username = intent.getStringExtra("SESSION_USERNAME") ?: ""

        if (username.isEmpty()) {
            Toast.makeText(
                this,
                "Session username tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        auth = FirebaseAuth.getInstance()

        val gso = GoogleSignInOptions.Builder(
            GoogleSignInOptions.DEFAULT_SIGN_IN
        )
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        database = FirebaseDatabase
            .getInstance("https://nabung-kuy-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .getReference("users")

        val btnLinkGoogle = findViewById<Button>(R.id.btnLinkGoogle)

        btnLinkGoogle.setOnClickListener {

            googleSignInClient.signOut().addOnCompleteListener {

                val signInIntent = googleSignInClient.signInIntent
                startActivityForResult(
                    signInIntent,
                    RC_GOOGLE_LINK
                )
            }
        }
    }

    private fun linkGoogleAccount(email: String) {

        database.child(username)
            .child("googleEmail")
            .setValue(email)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Akun Google berhasil dihubungkan",
                    Toast.LENGTH_SHORT
                ).show()

            }
            .addOnFailureListener { e ->

                Toast.makeText(
                    this,
                    "Gagal menghubungkan akun: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

            }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (requestCode == RC_GOOGLE_LINK) {

            val task =
                GoogleSignIn.getSignedInAccountFromIntent(data)

            try {

                val account =
                    task.getResult(Exception::class.java)

                val email = account?.email

                if (!email.isNullOrEmpty()) {

                    linkGoogleAccount(email)

                } else {

                    Toast.makeText(
                        this,
                        "Email Google tidak ditemukan",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this,
                    "Gagal memilih akun Google: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
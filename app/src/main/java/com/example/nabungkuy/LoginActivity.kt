package com.example.nabungkuy

import android.widget.ImageView
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.firebase.auth.FirebaseAuth
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.FacebookSdk
import com.facebook.appevents.AppEventsLogger
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class LoginActivity : AppCompatActivity() {

    lateinit var etUsername: EditText
    lateinit var etPassword: EditText
    lateinit var btnLogin: Button
    lateinit var btnGoogle: ImageView
    lateinit var btnFacebook: ImageView
    lateinit var btnApple: ImageView
    lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var callbackManager: CallbackManager
    lateinit var auth: FirebaseAuth
    lateinit var database: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnGoogle = findViewById(R.id.btnGoogle)
        btnFacebook = findViewById(R.id.btnFacebook)
        btnApple = findViewById(R.id.btnApple)
        val tvRegister = findViewById<TextView>(R.id.tvRegister)

        database = FirebaseDatabase
            .getInstance("https://nabung-kuy-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .getReference("users")
        auth = FirebaseAuth.getInstance()

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)
        callbackManager = CallbackManager.Factory.create()

        FacebookSdk.sdkInitialize(applicationContext)
        AppEventsLogger.activateApp(application)

        try {
            val info = packageManager.getPackageInfo(
                packageName,
                android.content.pm.PackageManager.GET_SIGNATURES
            )

            info.signatures?.forEach { signature ->

                val md = java.security.MessageDigest.getInstance("SHA")
                md.update(signature.toByteArray())

                val keyHash = android.util.Base64.encodeToString(
                    md.digest(),
                    android.util.Base64.DEFAULT
                )

                android.util.Log.d("FACEBOOK_KEYHASH", keyHash)
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Isi username dan password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            loginUser(username, password)
        }

        btnGoogle.setOnClickListener {

            googleSignInClient.signOut().addOnCompleteListener {

                val signInIntent = googleSignInClient.signInIntent
                startActivityForResult(signInIntent, 100)
            }
        }

        btnFacebook.setOnClickListener {

            LoginManager.getInstance().logInWithReadPermissions(
                this,
                listOf("public_profile")
            )

            LoginManager.getInstance().registerCallback(
                callbackManager,
                object : FacebookCallback<LoginResult> {

                    override fun onSuccess(result: LoginResult) {
                        handleFacebookAccessToken(result.accessToken)
                    }

                    override fun onCancel() {
                        Toast.makeText(this@LoginActivity, "Login Facebook dibatalkan", Toast.LENGTH_SHORT).show()
                    }

                    override fun onError(error: FacebookException) {
                        Toast.makeText(this@LoginActivity, error.message, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        btnApple.setOnClickListener {
            Toast.makeText(this, "Login Apple (belum aktif)", Toast.LENGTH_SHORT).show()
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun sanitizeEmail(email: String): String {
        return email.replace(".", "_")
            .replace("@", "_at_")
    }
    private fun handleFacebookAccessToken(token: com.facebook.AccessToken) {

        val credential = FacebookAuthProvider.getCredential(token.token)

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {

                    val user = auth.currentUser
                    val email = user?.email ?: "facebook_user"
                    val username = sanitizeEmail(email)

                    val userRef = database.child(username)

                    userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {

                            if (!snapshot.exists()) {
                                val newUser = mapOf(
                                    "username" to username,
                                    "email" to email,
                                    "role" to "user",
                                    "loginType" to "facebook"
                                )
                                userRef.setValue(newUser)
                            }

                            val intent = Intent(this@LoginActivity, DashboardActivity::class.java)
                            intent.putExtra("SESSION_USERNAME", username)
                            startActivity(intent)
                            finish()
                        }

                        override fun onCancelled(error: DatabaseError) {}
                    })

                } else {
                    Toast.makeText(
                        this,
                        task.exception?.message.toString(),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        // FACEBOOK
        callbackManager.onActivityResult(requestCode, resultCode, data)

        // GOOGLE
        if (requestCode == 100) {

            val task = GoogleSignIn.getSignedInAccountFromIntent(data)

            try {
                val account = task.getResult(Exception::class.java)

                if (account != null && account.idToken != null) {
                    firebaseAuthWithGoogle(account.idToken!!)
                } else {
                    Toast.makeText(this, "Google account null", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Google Sign-In gagal: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {

                    val user = auth.currentUser
                    val email = user?.email ?: "google_user"

                    // 🔥 convert email biar aman untuk Firebase key
                    val username = sanitizeEmail(email)

                    val userRef = database.child(username)

                    // 🔥 AUTO REGISTER KE DATABASE (kalau belum ada)
                    userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {

                            if (!snapshot.exists()) {
                                val newUser = mapOf(
                                    "username" to username,
                                    "email" to email,
                                    "password" to "",
                                    "role" to "user",
                                    "loginType" to "google"
                                )

                                userRef.setValue(newUser)
                            }

                            // 🔥 LANJUT KE DASHBOARD
                            val intent = Intent(this@LoginActivity, DashboardActivity::class.java)
                            intent.putExtra("SESSION_USERNAME", username)
                            startActivity(intent)
                            finish()
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Toast.makeText(this@LoginActivity, error.message, Toast.LENGTH_SHORT).show()
                        }
                    })

                } else {
                    Toast.makeText(this, "Login Google gagal", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun loginUser(username: String, password: String) {
        database.child(username).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val dbPassword = snapshot.child("password").getValue(String::class.java)
                    val role = snapshot.child("role").getValue(String::class.java) ?: "user"

                    if (password == dbPassword) {
                        Toast.makeText(this@LoginActivity, "Login Berhasil sebagai $role", Toast.LENGTH_SHORT).show()

                        // --- FIX UTAMA DI SINI ---
                        val intent = Intent(this@LoginActivity, DashboardActivity::class.java)
                        // Kita kirimkan username sebagai identitas sesi manual
                        intent.putExtra("SESSION_USERNAME", username)
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this@LoginActivity, "Password salah", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@LoginActivity, "User tidak ditemukan", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@LoginActivity, "Database Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
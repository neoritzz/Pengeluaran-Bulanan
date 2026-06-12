package com.example.nabungkuy

class MyApp : android.app.Application() {
    override fun onCreate() {
        super.onCreate()

        try {
            com.google.firebase.database.FirebaseDatabase
                .getInstance()
                .setPersistenceEnabled(true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
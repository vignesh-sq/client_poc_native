package com.example.client_poc_native

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val TAG = "MainActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        Log.d(TAG, "MainActivity onCreate called")
        
        // Store the default handler before replacing it
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        
        // Set up default uncaught exception handler for better error logging
        Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
            Log.e(TAG, "Uncaught exception in thread: ${thread.name}", exception)
            // Call the default handler to maintain default behavior
            defaultHandler?.uncaughtException(thread, exception)
        }
        
        // Set up button click listener
        val btnSendToken = findViewById<Button>(R.id.btnSendToken)
        btnSendToken.setOnClickListener {
            Log.d(TAG, "Send token button clicked - navigating to Flutter screen")
            val intent = Intent(this, FlutterScreenActivity::class.java).apply {
                putExtra("token", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6Ikd1c3Rhdm8iLCJpYXQiOjE1MTYyMzkwMjIsImV4cCI6NDczNDYxNTg1OH0.hh-TTBPS8z-UxdmfXWn7AwW2y_Lq3aPnlIQdqV2KEC4")
            }
            startActivity(intent)
        }
    }
}

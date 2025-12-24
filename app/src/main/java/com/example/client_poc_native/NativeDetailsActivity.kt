package com.example.client_poc_native

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class NativeDetailsActivity : AppCompatActivity() {
    private val TAG = "NativeDetailsActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_native_details)

        Log.d(TAG, "NativeDetailsActivity onCreate called")

        // Set up Toolbar as ActionBar
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        // Enable back button in AppBar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        // Retrieve arguments from intent
        val screenName = intent.getStringExtra("screenName")
        val userId = intent.getStringExtra("userId")
        val userName = intent.getStringExtra("userName")
        val dataKey1 = intent.getStringExtra("data_key1")
        val dataKey2 = intent.getStringExtra("data_key2")

        Log.d(
            TAG,
            "Received arguments - screenName: $screenName, userId: $userId, userName: $userName"
        )
        Log.d(TAG, "Data - key1: $dataKey1, key2: $dataKey2")

        // Display the arguments in the UI
        findViewById<TextView>(R.id.tvScreenName).text = "Screen: ${screenName ?: "N/A"}"
        findViewById<TextView>(R.id.tvUserId).text = "User ID: ${userId ?: "N/A"}"
        findViewById<TextView>(R.id.tvUserName).text = "User Name: ${userName ?: "N/A"}"
        findViewById<TextView>(R.id.tvDataKey1).text = "Data Key1: ${dataKey1 ?: "N/A"}"
        findViewById<TextView>(R.id.tvDataKey2).text = "Data Key2: ${dataKey2 ?: "N/A"}"


    }

    /**
     * Handle toolbar back button click
     */
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                // Handle back button click
                Log.d(TAG, "Toolbar back button clicked")
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    /**
     * Handle system back button press
     */
//    override fun onBackPressed() {
//        Log.d(TAG, "System back button pressed")
//        super.onBackPressed()
//    }

}


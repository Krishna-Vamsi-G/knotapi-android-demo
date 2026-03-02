package com.knotapi.demo

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText

class ConfigActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CLIENT_ID = "client_id"
        const val EXTRA_SECRET = "secret"
        const val EXTRA_ENVIRONMENT = "environment"
    }

    private val environments = arrayOf("Production", "Development")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_config)

        val etClientId = findViewById<TextInputEditText>(R.id.etClientId)
        val etSecret = findViewById<TextInputEditText>(R.id.etSecret)
        val actvEnvironment = findViewById<AutoCompleteTextView>(R.id.actvEnvironment)
        val btnContinue = findViewById<Button>(R.id.btnContinue)
        val tvError = findViewById<TextView>(R.id.tvError)

        // Environment dropdown
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, environments)
        actvEnvironment.setAdapter(adapter)
        actvEnvironment.setText("Production", false)

        btnContinue.setOnClickListener {
            val clientId = etClientId.text?.toString()?.trim() ?: ""
            val secret = etSecret.text?.toString()?.trim() ?: ""
            val env = actvEnvironment.text?.toString()?.trim() ?: ""

            if (clientId.isEmpty()) {
                tvError.text = "Client ID is required"
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            if (secret.isEmpty()) {
                tvError.text = "Secret is required"
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            tvError.visibility = View.GONE

            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_CLIENT_ID, clientId)
                putExtra(EXTRA_SECRET, secret)
                putExtra(EXTRA_ENVIRONMENT, env.lowercase())
            }
            startActivity(intent)
        }
    }
}

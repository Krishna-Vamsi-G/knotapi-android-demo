package com.knotapi.demo

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.knotapi.knot.Knot
import com.knotapi.knot.interfaces.KnotEventDelegate
import com.knotapi.knot.models.Environment
import com.knotapi.knot.models.KnotConfiguration
import com.knotapi.knot.models.KnotError
import com.knotapi.knot.models.KnotEvent
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    companion object {
        private const val EXTERNAL_USER_ID = "demo-user-001"
        private const val TAG = "KnotSDKDemo"
    }

    private lateinit var clientId: String
    private lateinit var secret: String
    private lateinit var environment: Environment
    private lateinit var envName: String
    private lateinit var apiUrl: String

    private lateinit var btnOpenKnot: Button
    private lateinit var btnClearLog: Button
    private lateinit var btnRefreshSession: Button
    private lateinit var btnDoordash: Button
    private lateinit var btnUber: Button
    private lateinit var btnInstacart: Button
    private lateinit var btnLyft: Button
    private lateinit var etMerchantId: TextInputEditText
    private lateinit var tvStatus: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvEventLog: TextView
    private lateinit var scrollView: ScrollView

    private var currentSessionId: String? = null

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        clientId = intent.getStringExtra(ConfigActivity.EXTRA_CLIENT_ID) ?: ""
        secret = intent.getStringExtra(ConfigActivity.EXTRA_SECRET) ?: ""
        envName = intent.getStringExtra(ConfigActivity.EXTRA_ENVIRONMENT) ?: "production"

        environment = if (envName == "development") Environment.development else Environment.production
        apiUrl = if (envName == "development") {
            "https://development.knotapi.com/session/create"
        } else {
            "https://production.knotapi.com/session/create"
        }

        btnOpenKnot = findViewById(R.id.btnOpenKnot)
        btnClearLog = findViewById(R.id.btnClearLog)
        btnRefreshSession = findViewById(R.id.btnRefreshSession)
        btnDoordash = findViewById(R.id.btnDoordash)
        btnUber = findViewById(R.id.btnUber)
        btnInstacart = findViewById(R.id.btnInstacart)
        btnLyft = findViewById(R.id.btnLyft)
        etMerchantId = findViewById(R.id.etMerchantId)
        tvStatus = findViewById(R.id.tvStatus)
        tvSubtitle = findViewById(R.id.tvSubtitle)
        tvEventLog = findViewById(R.id.tvEventLog)
        scrollView = findViewById(R.id.scrollEventLog)

        tvSubtitle.text = "Product: Vault  |  Environment: ${envName.replaceFirstChar { it.uppercase() }}"

        btnOpenKnot.isEnabled = false

        btnOpenKnot.setOnClickListener {
            appendLog("--- BUTTON CLICKED: Open Knot SDK (custom) ---")
            openSDK()
        }

        btnClearLog.setOnClickListener {
            tvEventLog.text = ""
            appendLog("Log cleared.")
        }

        btnRefreshSession.setOnClickListener {
            appendLog("--- MANUAL SESSION REFRESH ---")
            currentSessionId = null
            btnOpenKnot.isEnabled = false
            fetchSession()
        }

        btnDoordash.setOnClickListener { openWithMerchant("DoorDash", 19) }
        btnUber.setOnClickListener { openWithMerchant("Uber", 10) }
        btnInstacart.setOnClickListener { openWithMerchant("Instacart", 40) }
        btnLyft.setOnClickListener { openWithMerchant("Lyft", 42) }

        appendLog("=== APP INITIALIZED ===")
        appendLog("SDK version: ${Knot.getSdkVersion()}")
        appendLog("Environment: $envName")
        appendLog("Client ID: $clientId")
        appendLog("API URL: $apiUrl")
        appendLog("External User ID: $EXTERNAL_USER_ID")
        appendLog("")

        fetchSession()
    }

    private fun fetchSession() {
        updateStatus("Creating session...")
        appendLog(">> Requesting new session...")
        appendLog("   POST $apiUrl")
        appendLog("   body: {type: vault, external_user_id: $EXTERNAL_USER_ID}")

        scope.launch {
            try {
                val startTime = System.currentTimeMillis()
                val sessionId = withContext(Dispatchers.IO) { createSession() }
                val elapsed = System.currentTimeMillis() - startTime

                currentSessionId = sessionId
                updateStatus("Session ready")
                appendLog("<< Session created in ${elapsed}ms")
                appendLog("   session: $sessionId")
                appendLog("")
                btnOpenKnot.isEnabled = true
            } catch (e: Exception) {
                updateStatus("Session failed")
                appendLog("<< SESSION ERROR: ${e.message}")
                appendLog("")
            }
        }
    }

    private fun openWithMerchant(name: String, id: Int) {
        if (currentSessionId == null) {
            appendLog("!! No session available. Tap 'New Session' first.")
            return
        }
        appendLog("--- QUICK LINK: $name (id=$id) ---")
        openSDK(intArrayOf(id))
    }

    private fun openSDK(overrideMerchantIds: IntArray? = null) {
        val sessionId = currentSessionId ?: return

        val merchantIds: IntArray? = overrideMerchantIds ?: run {
            val merchantIdText = etMerchantId.text?.toString()?.trim()
            if (!merchantIdText.isNullOrEmpty()) {
                try {
                    intArrayOf(merchantIdText.toInt())
                } catch (e: NumberFormatException) {
                    updateStatus("Invalid merchant ID")
                    appendLog("!! ERROR: '$merchantIdText' is not a valid integer merchant ID")
                    return
                }
            } else {
                null
            }
        }

        appendLog(">> Building KnotConfiguration...")
        appendLog("   sessionId: $sessionId")
        appendLog("   clientId: $clientId")
        appendLog("   environment: $envName")
        if (merchantIds != null) {
            appendLog("   merchantIds: [${merchantIds[0]}]")
        } else {
            appendLog("   merchantIds: null (show all)")
        }
        appendLog("   useCategories: true")
        appendLog("   useSearch: true")

        val config = KnotConfiguration(
            sessionId,
            clientId,
            environment,
            merchantIds,
            true,
            true,
            null,
            null,
            null
        )

        val eventDelegate = object : KnotEventDelegate {
            override fun onSuccess(merchant: String?) {
                runOnUiThread {
                    updateStatus("Success: $merchant")
                    appendLog("<< ON_SUCCESS")
                    appendLog("   merchant: $merchant")
                    appendLog("")
                }
            }

            override fun onError(error: KnotError?) {
                runOnUiThread {
                    updateStatus("Error: ${error?.errorCode}")
                    appendLog("<< ON_ERROR")
                    appendLog("   code: ${error?.errorCode}")
                    appendLog("   description: ${error?.errorDescription}")
                    appendLog("")
                }
            }

            override fun onExit() {
                runOnUiThread {
                    appendLog("<< ON_EXIT: SDK session ended")
                    appendLog("")
                    updateStatus("SDK closed. Ready to open again.")
                    btnOpenKnot.isEnabled = true
                }
            }

            override fun onEvent(event: KnotEvent?) {
                runOnUiThread {
                    appendLog("<< ON_EVENT")
                    appendLog("   event: ${event?.event ?: "null"}")
                    appendLog("   merchantName: ${event?.merchantName ?: "null"}")
                    appendLog("   merchantId: ${event?.merchantId ?: "null"}")
                    appendLog("   taskId: ${event?.taskId ?: "null"}")
                    appendLog("   product: ${event?.product ?: "null"}")
                    appendLog("   environment: ${event?.environment ?: "null"}")
                    event?.metaData?.let { meta ->
                        if (meta.isNotEmpty()) {
                            meta.forEach { (k, v) ->
                                appendLog("   meta.$k: $v")
                            }
                        }
                    }
                    appendLog("")
                }
            }
        }

        appendLog(">> Calling Knot.open()...")
        Knot.open(this, config, eventDelegate)
        appendLog(">> Knot.open() returned — KnotActivity should be launching...")
        appendLog("")
    }

    override fun onResume() {
        super.onResume()
        appendLog(">> Activity onResume (app is visible)")
    }

    override fun onPause() {
        super.onPause()
        appendLog(">> Activity onPause (app going to background)")
    }

    private fun createSession(): String {
        val credentials = "$clientId:$secret"
        val basicAuth = "Basic " + Base64.encodeToString(
            credentials.toByteArray(), Base64.NO_WRAP
        )

        val json = JSONObject().apply {
            put("type", "vault")
            put("external_user_id", EXTERNAL_USER_ID)
        }

        val body = json.toString().toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(apiUrl)
            .post(body)
            .header("Authorization", basicAuth)
            .header("Content-Type", "application/json")
            .build()

        val response = httpClient.newCall(request).execute()
        val responseBody = response.body?.string() ?: throw IOException("Empty response body")

        if (!response.isSuccessful) {
            val errorJson = JSONObject(responseBody)
            val errorType = errorJson.optString("error_type", "UNKNOWN")
            val errorMsg = errorJson.optString("error_message", responseBody)
            throw IOException("$errorType: $errorMsg (HTTP ${response.code})")
        }

        return JSONObject(responseBody).getString("session")
    }

    private fun updateStatus(text: String) {
        tvStatus.text = text
        Log.d(TAG, "Status: $text")
    }

    private fun appendLog(message: String) {
        val timestamp = timeFormat.format(Date())
        val line = "[$timestamp] $message\n"
        tvEventLog.append(line)
        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
        Log.d(TAG, message)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}

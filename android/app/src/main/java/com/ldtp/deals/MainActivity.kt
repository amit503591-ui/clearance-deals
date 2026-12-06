package com.ldtp.deals

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.ldtp.deals.data.AppUpdater
import com.ldtp.deals.data.DealsRepository
import com.ldtp.deals.ui.DealsApp
import com.ldtp.deals.worker.DealAlertWorker

class MainActivity : ComponentActivity() {

    private lateinit var repository: DealsRepository
    private var pendingNotifCallback: ((Boolean) -> Unit)? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingNotifCallback?.invoke(granted)
        pendingNotifCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        AppUpdater.cleanupOldUpdates(applicationContext)
        repository = DealsRepository(applicationContext)
        DealAlertWorker.ensureNotificationChannel(applicationContext)
        DealAlertWorker.syncSchedule(applicationContext, repository.isDealAlertsEnabled())

        val incomingUrl = intent?.data?.toString()?.takeIf { it.startsWith("https://deals.ldtp.com") }

        setContent {
            var isDeviceOnline by remember { mutableStateOf(checkNetworkAvailable()) }

            DisposableEffect(Unit) {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        runOnUiThread { isDeviceOnline = true }
                    }

                    override fun onLost(network: Network) {
                        runOnUiThread { isDeviceOnline = checkNetworkAvailable() }
                    }
                }
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                runCatching { cm.registerNetworkCallback(request, callback) }

                onDispose {
                    runCatching { cm.unregisterNetworkCallback(callback) }
                }
            }

            DealsApp(
                repository = repository,
                deviceOnline = isDeviceOnline,
                initialUrl = incomingUrl,
                onOpenExternalUrl = { url -> openSecureExternalUrl(url) },
                onShareDeal = { title, text -> shareText(title, text) },
                onRequestNotificationPermission = { onResult -> requestNotifPermission(onResult) }
            )
        }
    }

    private fun requestNotifPermission(onResult: (Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onResult(true)
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onResult(true)
        } else {
            pendingNotifCallback = onResult
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun checkNetworkAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun openSecureExternalUrl(rawUrl: String) {
        val uri = Uri.parse(rawUrl)
        if (!uri.scheme.equals("https", ignoreCase = true)) return
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    }

    private fun shareText(title: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { startActivity(Intent.createChooser(sendIntent, "Share Deal")) }
    }
}

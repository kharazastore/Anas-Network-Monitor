package com.anas.networkmonitor

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.TrafficStats
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.text.DateFormat
import java.util.Date

class MainActivity : Activity() {
    private lateinit var network: TextView
    private lateinit var signal: TextView
    private lateinit var download: TextView
    private lateinit var upload: TextView
    private lateinit var total: TextView
    private lateinit var mobile: TextView
    private lateinit var history: TextView
    private val prefs by lazy { getSharedPreferences("usage", Context.MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private var lastRx = -1L
    private var lastTx = -1L
    private var lastMobileRx = -1L
    private var lastMobileTx = -1L
    private var savedRx = 0L
    private var savedTx = 0L
    private var savedMobile = 0L

    private val refresh = object : Runnable {
        override fun run() {
            sample()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedRx = prefs.getLong("rx", 0L)
        savedTx = prefs.getLong("tx", 0L)
        savedMobile = prefs.getLong("mobile", 0L)
        lastRx = prefs.getLong("last_rx", -1L)
        lastTx = prefs.getLong("last_tx", -1L)
        lastMobileRx = prefs.getLong("last_mobile_rx", -1L)
        lastMobileTx = prefs.getLong("last_mobile_tx", -1L)
        buildUi()
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 41)
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(0xFF081426.toInt())
        }
        fun label(text: String, size: Float = 17f): TextView =
            TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(0xFFEAF2FF.toInt())
                setPadding(0, 10, 0, 10)
            }
        root.addView(label("ANAS NETWORK MONITOR", 23f))
        root.addView(label("By : Eng Anas Helmy", 13f))
        network = label("Network: Checking…")
        signal = label("Signal: —")
        download = label("Download: 0 B")
        upload = label("Upload: 0 B")
        total = label("Total saved: 0 B")
        mobile = label("Mobile data saved: 0 B")
        history = label("History: collecting usage")
        listOf(network, signal, download, upload, total, mobile, history).forEach { root.addView(it) }
        setContentView(root)
    }

    private fun sample() {
        val rx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val tx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        val mrx = TrafficStats.getMobileRxBytes().coerceAtLeast(0L)
        val mtx = TrafficStats.getMobileTxBytes().coerceAtLeast(0L)
        if (lastRx >= 0 && rx >= lastRx && tx >= lastTx && mrx >= lastMobileRx && mtx >= lastMobileTx) {
            val drx = rx - lastRx
            val dtx = tx - lastTx
            val dm = (mrx - lastMobileRx) + (mtx - lastMobileTx)
            savedRx += drx
            savedTx += dtx
            savedMobile += dm
            prefs.edit().putLong("rx", savedRx).putLong("tx", savedTx)
                .putLong("mobile", savedMobile).apply()
            val day = DateFormat.getDateInstance(DateFormat.SHORT).format(Date())
            val dayKey = "day_$day"
            prefs.edit().putLong(dayKey, prefs.getLong(dayKey, 0L) + drx + dtx).apply()
        }
        lastRx = rx; lastTx = tx; lastMobileRx = mrx; lastMobileTx = mtx
        prefs.edit().putLong("last_rx", rx).putLong("last_tx", tx)
            .putLong("last_mobile_rx", mrx).putLong("last_mobile_tx", mtx).apply()

        download.text = "Download saved: ${format(savedRx)}"
        upload.text = "Upload saved: ${format(savedTx)}"
        total.text = "Total saved: ${format(savedRx + savedTx)}"
        mobile.text = "Mobile data saved: ${format(savedMobile)}"
        history.text = "Today: ${format(todayUsage())}"

        val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val info = wm.connectionInfo
        val ssid = if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
            Settings.Secure.getInt(contentResolver, Settings.Secure.LOCATION_MODE, 0) != 0) {
            info.ssid?.replace("\"", "")?.takeIf { it != "<unknown ssid>" } ?: "Unavailable"
        } else "Grant Location permission / enable Location"
        network.text = "Network: $ssid"
        signal.text = if (info.rssi > -100 && info.rssi < 0)
            "Wi-Fi signal: ${info.rssi} dBm (${WifiManager.calculateSignalLevel(info.rssi, 5) + 1}/5)"
        else "Wi-Fi signal: unavailable"
    }

    private fun todayUsage(): Long {
        val day = DateFormat.getDateInstance(DateFormat.SHORT).format(Date())
        return prefs.getLong("day_$day", 0L)
    }

    private fun format(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var index = -1
        do { value /= 1024.0; index++ } while (value >= 1024 && index < units.lastIndex)
        return String.format("%.2f %s", value, units[index])
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }
}

package com.example.fastwifi

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.widget.EditText
import android.view.LayoutInflater
import android.widget.Toast

class MainActivity : AppCompatActivity() {

    private lateinit var wifiManager: WifiManager
    private lateinit var rvWifi: RecyclerView
    private lateinit var adapter: WifiAdapter
    private lateinit var tvStatus: TextView
    private val wifiList = mutableListOf<WifiItem>()

    private val permissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms -> }

    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val success = intent?.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false) ?: false
            if (success) {
                gotScanResults()
            } else {
                Toast.makeText(this@MainActivity, "Quét thất bại", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        tvStatus = findViewById(R.id.tvStatus)
        rvWifi = findViewById(R.id.rvWifi)
        val btnScan: Button = findViewById(R.id.btnScan)

        adapter = WifiAdapter(wifiList) { wifiItem ->
            onClickConnect(wifiItem)
        }
        rvWifi.layoutManager = LinearLayoutManager(this)
        rvWifi.adapter = adapter

        btnScan.setOnClickListener {
            if (checkAndRequestPermissions()) {
                startScan()
            } else {
                Toast.makeText(this, "Cần cấp quyền location để quét Wi‑Fi", Toast.LENGTH_SHORT).show()
            }
        }

        registerReceiver(scanReceiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION))
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(scanReceiver)
    }

    private fun checkAndRequestPermissions(): Boolean {
        val missing = permissions.filter {
            ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        return if (missing.isEmpty()) true
        else {
            requestPermissionLauncher.launch(missing.toTypedArray())
            false
        }
    }

    private fun startScan() {
        if (!wifiManager.isWifiEnabled) {
            Toast.makeText(this, "Bật Wi‑Fi trước khi quét", Toast.LENGTH_SHORT).show()
            wifiManager.isWifiEnabled = true
        }
        val ok = wifiManager.startScan()
        if (!ok) {
            Toast.makeText(this, "Không thể bắt đầu quét", Toast.LENGTH_SHORT).show()
        } else {
            tvStatus.text = "Đang quét..."
        }
    }

    private fun gotScanResults() {
        val results: List<ScanResult> = wifiManager.scanResults
        val items = WifiHelper.scanResultsToWifiItems(results)
        wifiList.clear()
        wifiList.addAll(items.sortedByDescending { it.level })
        adapter.update(wifiList)
        tvStatus.text = "Tìm được ${wifiList.size} mạng"
    }

    private fun onClickConnect(wifi: WifiItem) {
        if (wifi.isOpen) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiHelper.connectApi29Plus(this, wifi.ssid, null,
                    onSuccess = {
                        runOnUiThread { Toast.makeText(this, "Đã kết nối (app-bound)", Toast.LENGTH_SHORT).show() }
                    },
                    onFail = {
                        runOnUiThread { Toast.makeText(this, "Kết nối thất bại: $it", Toast.LENGTH_SHORT).show() }
                    }
                )
            } else {
                val ok = WifiHelper.connectLegacy(this, wifi.ssid, null)
                Toast.makeText(this, if (ok) "Đã kết nối" else "Kết nối thất bại", Toast.LENGTH_SHORT).show()
            }
        } else {
            val builder = AlertDialog.Builder(this)
            builder.setTitle("Nhập mật khẩu cho ${wifi.ssid}")
            val et = EditText(this)
            et.hint = "Mật khẩu"
            builder.setView(et)
            builder.setPositiveButton("Kết nối") { d, _ ->
                val pwd = et.text.toString()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiHelper.connectApi29Plus(this, wifi.ssid, pwd,
                        onSuccess = { runOnUiThread { Toast.makeText(this, "Đã kết nối", Toast.LENGTH_SHORT).show() } },
                        onFail = { runOnUiThread { Toast.makeText(this, "Kết nối thất bại: $it", Toast.LENGTH_SHORT).show() } }
                    )
                } else {
                    val ok = WifiHelper.connectLegacy(this, wifi.ssid, pwd)
                    Toast.makeText(this, if (ok) "Đã kết nối" else "Kết nối thất bại", Toast.LENGTH_SHORT).show()
                }
                d.dismiss()
            }
            builder.setNegativeButton("Hủy", null)
            builder.show()
        }
    }
}

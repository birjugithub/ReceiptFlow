package com.receiptflow

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.*
import com.receiptflow.databinding.ActivityMainBinding
import com.receiptflow.utils.Resource
import com.receiptflow.workmanager.AutoPrintWorker
import com.receiptflow.workmanager.BluetoothPrinterManager
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var logsAdapter: LogsAdapter
    private val logsList = mutableListOf<PrintLog>()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            checkBatteryOptimization()
            setupWorkManager()
        } else {
            Toast.makeText(this, "Permissions required for auto-printing.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        checkAndRequestPermissions()
    }

    private fun setupUI() {
        // 1. Setup RecyclerView for Logs
        logsAdapter = LogsAdapter(logsList)
        binding.logsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.logsRecyclerView.adapter = logsAdapter // Ensure 'adapter' is called on 'binding.logsRecyclerView'

        loadSavedPrinter()
        startStatusPulse()

        // 4. Master Switch Logic
        binding.switchService.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                setupWorkManager()
                binding.tvStatusTitle.text = "Active & Monitoring"
                binding.statusIndicator.alpha = 1.0f
            } else {
                WorkManager.getInstance(this).cancelUniqueWork("ReceiptPrinterWork")
                binding.tvStatusTitle.text = "Service Stopped"
                binding.statusIndicator.clearAnimation()
                binding.statusIndicator.alpha = 0.2f
            }
        }

        // 5. Test Print Button
        binding.btnTestPrint.setOnClickListener {
            handleTestPrint()
        }

        // 6. Find Printer (FAB)
        binding.fabScan.setOnClickListener {
            // Placeholder: Open your Scanner Dialog/Activity here
            addLog("System", "Scanner opened", isError = false)
        }
    }

    private fun handleTestPrint() {
        val prefs = getSharedPreferences("printer_prefs", Context.MODE_PRIVATE)
        val savedMacAddress = prefs.getString("last_printer_address", null)

        if (savedMacAddress != null) {
            addLog("Printer", "Attempting test print...", isError = false)
            lifecycleScope.launch {
                val printer = BluetoothPrinterManager(this@MainActivity)
                val result = printer.printReceipt(savedMacAddress, "TEST PRINT\nReceiptFlow Pro Active!\n\n")

                when (result) {
                    is Resource.Success -> {
                        addLog("Success", "Test receipt printed successfully", isError = false)
                        Toast.makeText(this@MainActivity, "Print Successful!", Toast.LENGTH_SHORT).show()
                    }
                    is Resource.Error -> {
                        addLog("Failed", result.message ?: "Unknown Error", isError = true)
                        Toast.makeText(this@MainActivity, "Error: ${result.message}", Toast.LENGTH_LONG).show()
                    }
                    else -> {}
                }
            }
        } else {
            Toast.makeText(this, "Please select a printer first!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addLog(title: String, message: String, isError: Boolean) {
        logsList.add(0, PrintLog(title, message, System.currentTimeMillis(), isError))
        logsAdapter.notifyItemInserted(0)
        binding.logsRecyclerView.scrollToPosition(0)
    }

    private fun loadSavedPrinter() {
        val prefs = getSharedPreferences("printer_prefs", MODE_PRIVATE)
        binding.printerName.text = prefs.getString("printer_name", "No Printer Selected")
        binding.printerMac.text = prefs.getString("last_printer_address", "Connect a device via scan")
    }

    private fun startStatusPulse() {
        val anim = AlphaAnimation(1f, 0.3f).apply {
            duration = 1000
            repeatCount = Animation.INFINITE
            repeatMode = Animation.REVERSE
        }
        binding.statusIndicator.startAnimation(anim)
    }

    private fun checkAndRequestPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        requestPermissionLauncher.launch(permissions.toTypedArray())
    }

    private fun checkBatteryOptimization() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            AlertDialog.Builder(this)
                .setTitle("Background Printing")
                .setMessage("To print receipts while the app is closed, please set battery to 'Unrestricted'.")
                .setPositiveButton("Settings") { _, _ ->
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    intent.data = Uri.parse("package:$packageName")
                    startActivity(intent)
                }
                .setNegativeButton("Later", null)
                .show()
        }
    }

    private fun setupWorkManager() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<AutoPrintWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "ReceiptPrinterWork",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}
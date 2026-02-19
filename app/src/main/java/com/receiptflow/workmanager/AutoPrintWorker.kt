package com.receiptflow.workmanager

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.receiptflow.api.RetrofitClient
import com.receiptflow.utils.Resource

class AutoPrintWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("printer_prefs", Context.MODE_PRIVATE)
        val macAddress = prefs.getString("last_printer_address", null)

        if (macAddress.isNullOrEmpty()) return Result.failure()

        // Use the wrapper we built to handle errors properly
        val resource = RetrofitClient.fetchReceipt()

        return when (resource) {
            is Resource.Success -> {
                val receipt = resource.data
                val printerManager = BluetoothPrinterManager(applicationContext)

                // Execute printing
               // val printResult = printerManager.printReceipt(macAddress, receipt.content)
                val printResult = printerManager.printReceipt(macAddress, receipt.content)
                if (printResult is Resource.Success) {
                    // Success! Tell the server
                    try {
                        RetrofitClient.api.
                        markAsPrinted(receipt.id)
                        Result.success()
                    } catch (e: Exception) {
                        // Printed, but couldn't tell server. Retry to ensure server is updated.
                        Result.retry()
                    }
                } else {
                    // Printer was off or connection failed
                    Result.retry()
                }
            }
            is Resource.Error -> Result.retry() // Network issue, try again later
            else -> Result.failure()
        }
    }
}
package com.receiptflow.workmanager

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.receiptflow.utils.Resource
import java.io.IOException
import java.util.UUID

// Import this at the top
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BluetoothPrinterManager(private val context: Context) {

    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()

    // Added 'suspend' and 'withContext(Dispatchers.IO)'
    suspend fun printReceipt(deviceAddress: String, content: String): Resource<Unit> = withContext(Dispatchers.IO) {
        if (bluetoothAdapter == null) return@withContext Resource.Error("Bluetooth not supported")
        if (!bluetoothAdapter.isEnabled) return@withContext Resource.Error("Bluetooth is off")

        var socket: BluetoothSocket? = null
        try {
            val device = bluetoothAdapter.getRemoteDevice(deviceAddress)
            val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

            // This line blocks the thread, which is why we use Dispatchers.IO
            socket = device.createRfcommSocketToServiceRecord(uuid)
            socket.connect()

            val outputStream = socket.outputStream
            outputStream.write(content.toByteArray())
            outputStream.write("\n\n\n".toByteArray())
            outputStream.flush()

            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error("Connection failed: ${e.message}", e)
        } finally {
            socket?.close()
        }
    }
}
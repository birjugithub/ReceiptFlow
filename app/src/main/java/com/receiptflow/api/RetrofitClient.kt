package com.receiptflow.api

import com.receiptflow.model.ReceiptResponse
import com.receiptflow.utils.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://your-api.com/") // Ensure this ends with /
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val api: ReceiptApi = retrofit.create(ReceiptApi::class.java)

    // Use Dispatchers.IO to ensure this runs off the Main Thread
    suspend fun fetchReceipt(): Resource<ReceiptResponse> = withContext(Dispatchers.IO) {
        try {
            val result = api.getPendingReceipt()

            if (result != null) {
                Resource.Success(result)
            } else {
                // Handle the case where the API returns a 200 OK but an empty body
                Resource.Error("No receipt data found on the server")
            }

        } catch (e: HttpException) {
            Resource.Error("Server error: ${e.code()}", e)
        } catch (e: Exception) {
            Resource.Error("Network failure: ${e.localizedMessage}", e)
        }
    }
}
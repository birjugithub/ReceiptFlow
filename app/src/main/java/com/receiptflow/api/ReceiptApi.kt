package com.receiptflow.api

import com.receiptflow.model.ReceiptResponse
import retrofit2.Response // <--- ENSURE THIS IS THE ONE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ReceiptApi {

    @GET("get-pending-receipt")
    suspend fun getPendingReceipt(): ReceiptResponse

    @POST("mark-printed/{id}")
    suspend fun markAsPrinted(@Path("id") id: String): Response<Unit>
}
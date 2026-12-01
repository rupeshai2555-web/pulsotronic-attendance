package com.pulsotronic.attendance.data.remote

import com.pulsotronic.attendance.model.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface ApiService {

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/v1/devices/register")
    suspend fun registerDevice(
        @Header("Authorization") bearerToken: String,
        @Body request: DeviceRegisterRequest
    ): Response<DeviceRegisterResponse>

    @POST("api/v1/attendance/punch-in")
    suspend fun punchIn(
        @Header("Authorization") bearerToken: String,
        @Body request: PunchApiRequest
    ): Response<PunchApiResponse>

    @POST("api/v1/attendance/punch-out")
    suspend fun punchOut(
        @Header("Authorization") bearerToken: String,
        @Body request: PunchApiRequest
    ): Response<PunchApiResponse>

    @POST("api/v1/attendance/sync")
    suspend fun syncPendingPunches(
        @Header("Authorization") bearerToken: String,
        @Body request: SyncApiRequest
    ): Response<SyncApiResponse>

    @GET("api/v1/config/office")
    suspend fun getOfficeConfig(
        @Header("Authorization") bearerToken: String
    ): Response<OfficeConfig>

    @POST("api/v1/leave/apply")
    suspend fun applyLeave(
        @Header("Authorization") bearerToken: String,
        @Body request: LeaveRequestItem
    ): Response<Map<String, Any>>
}

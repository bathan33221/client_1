package com.safi.business.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.safi.business.BuildConfig
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

interface SafiApi {
    @GET("api/app-version")
    suspend fun getAppVersion(): AppVersionResponse

    @POST("api/admin/upload-apk")
    suspend fun uploadAdminApk(
        @Query("filename") filename: String,
        @Body body: RequestBody
    ): UploadApkResponse

    @POST("api/admin/app-update")
    suspend fun publishAppUpdate(@Body body: PublishUpdateRequest): AppVersionResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("api/me")
    suspend fun getMe(): MeResponse

    @GET("api/otps")
    suspend fun getOtps(): OtpListResponse

    @POST("api/panel/link")
    suspend fun linkPanel(@Body body: LinkPanelRequest): LinkPanelResponse

    @POST("api/panel/unlink")
    suspend fun unlinkPanel(): LinkPanelResponse

    @GET("api/ranges")
    suspend fun getRanges(
        @Query("search") search: String = "",
        @Query("force_sync") forceSync: Boolean = false
    ): RangesResponse

    @GET("api/ranges/{rangeId}/prefixes")
    suspend fun getRangePrefixes(@Path("rangeId") rangeId: Int): PrefixesResponse

    @POST("api/numbers/assign")
    suspend fun assignNumbers(@Body body: AssignRequest): AssignResponse

    @POST("api/numbers/unassign")
    suspend fun unassignNumbers(@Body body: UnassignRequest): Map<String, Any>

    @GET("api/allocations")
    suspend fun getAllocations(): AllocationsResponse

    @POST("api/allocations/delete")
    suspend fun deleteAllocations(@Body body: DeleteAllocationsRequest): DeleteAllocationsResponse

    @GET("api/inventory")
    suspend fun getInventory(): InventoryResponse

    // Master Admin Endpoints
    @GET("api/admin/overview")
    suspend fun getAdminOverview(): AdminOverviewResponse

    @POST("api/admin/sync")
    suspend fun syncLamixApi(): AdminSyncResponse

    @GET("api/admin/clients")
    suspend fun getAdminClients(): AdminClientsResponse

    @POST("api/admin/decide-user")
    suspend fun decideUser(@Body body: AdminDecisionRequest): Map<String, Any>

    @POST("api/admin/set-limit")
    suspend fun setUserLimit(@Body body: AdminSetLimitRequest): Map<String, Any>

    @POST("api/admin/delete-users")
    suspend fun deleteUsers(@Body body: AdminDeleteUsersRequest): Map<String, Any>

    @POST("api/admin/inventory")
    suspend fun addInventoryItem(@Body body: AdminAddInventoryRequest): Map<String, Any>

    @GET("api/admin/panel-links")
    suspend fun getAdminPanelLinks(): PanelLinkRequestsResponse

    @POST("api/admin/panel-links/decide")
    suspend fun decidePanelLink(@Body body: AdminPanelLinkDecisionRequest): Map<String, Any>

    @GET("api/admin/active-summary")
    suspend fun getAdminActiveSummary(@Query("user_id") userId: Long? = null): ActiveSummaryResponse

    @POST("api/admin/return-numbers")
    suspend fun adminReturnNumbers(@Body body: AdminFlexibleReturnNumbersRequest): AdminReturnNumbersResponse
}

object ApiClient {
    fun resolveBaseUrl(session: SessionManager): String {
        val raw = session.baseUrl.trim().ifEmpty { BuildConfig.API_BASE_URL }
        return if (raw.endsWith("/")) raw else "$raw/"
    }

    fun build(session: SessionManager): SafiApi {
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val reqBuilder = chain.request().newBuilder()
                    .addHeader("Accept", "application/json")
                session.token?.let { t ->
                    reqBuilder.addHeader("Authorization", "Bearer $t")
                }
                chain.proceed(reqBuilder.build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(resolveBaseUrl(session))
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SafiApi::class.java)
    }

    fun uriToRequestBody(context: Context, uri: Uri): RequestBody {
        return object : RequestBody() {
            override fun contentType() = "application/vnd.android.package-archive".toMediaTypeOrNull()

            override fun contentLength(): Long {
                return try {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                } catch (_: Exception) {
                    -1L
                }
            }

            override fun writeTo(sink: BufferedSink) {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Unable to read selected APK file")
                input.use { stream ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (stream.read(buffer).also { read = it } != -1) {
                        sink.write(buffer, 0, read)
                    }
                }
            }
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun parseError(throwable: Throwable): String {
        return when (throwable) {
            is HttpException -> {
                try {
                    val raw = throwable.response()?.errorBody()?.string().orEmpty()
                    JSONObject(raw).optString("detail", "Server error (${throwable.code()})")
                } catch (_: Exception) {
                    "Server error (${throwable.code()})"
                }
            }
            is UnknownHostException -> "No internet connection or server unreachable."
            is SocketTimeoutException -> "Connection timed out. Please check your network and retry."
            else -> throwable.localizedMessage ?: "Network connection failed"
        }
    }
}

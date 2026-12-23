package ng.educore.app.core.network

import ng.educore.app.BuildConfig
import ng.educore.app.core.model.*
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface EduCoreApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("api/auth/logout")
    suspend fun logout()

    @GET("api/dashboard")
    suspend fun dashboard(): DashboardResponse

    @GET("api/scores")
    suspend fun scores(): ListResponse<ScoreRecord>

    @GET("api/fees")
    suspend fun fees(): ListResponse<InvoiceRecord>

    @POST("api/fees/{id}/pay")
    suspend fun payInvoice(@Path("id") id: Int, @Body body: Map<String, Double>)

    @GET("api/announcements")
    suspend fun announcements(): ListResponse<AnnouncementItem>

    @POST("api/announcements")
    suspend fun postAnnouncement(@Body body: AnnouncementRequest)

    @GET("api/agent/summary")
    suspend fun agentSummary(): AgentSummaryResponse
}

object EduCoreApiClient {
    fun create(): EduCoreApi {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EduCoreApi::class.java)
    }
}

package ng.educore.app.core.network

import ng.educore.app.BuildConfig
import ng.educore.app.core.model.*
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

interface EduCoreApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("api/auth/logout")
    suspend fun logout()

    @GET("api/health")
    suspend fun health(): HealthResponse

    @GET("api/public/classes")
    suspend fun publicClasses(): PublicClassesResponse

    @POST("api/public/apply")
    suspend fun publicApply(@Body body: PublicApplyRequest): PublicApplyResponse

    @POST("api/public/contact")
    suspend fun publicContact(@Body body: ContactRequest): ContactResponse

    @GET("api/auth/me")
    suspend fun me(): AuthMeResponse

    @GET("api/meta")
    suspend fun meta(): MetaResponse

    @GET("api/pricing")
    suspend fun pricing(@Query("students") students: Int): PricingResponse

    @GET("api/dashboard")
    suspend fun dashboard(): DashboardResponse

    @GET("api/students")
    suspend fun students(): ListResponse<StudentRecord>

    @POST("api/students")
    suspend fun createStudent(@Body request: CreateStudentRequest): CreateStudentResponse

    @GET("api/attendance")
    suspend fun attendance(@Query("date") date: String? = null): AttendanceResponse

    @POST("api/attendance")
    suspend fun saveAttendance(@Body request: AttendanceSaveRequest): AttendanceSaveResponse

    @GET("api/scores")
    suspend fun scores(): ScoresResponse

    @POST("api/scores")
    suspend fun createScore(@Body request: CreateScoreRequest): ItemResponse<ScoreRecord>

    @GET("api/fees")
    suspend fun fees(): FeesResponse

    @POST("api/fees/{id}/pay")
    suspend fun payInvoice(@Path("id") id: Int, @Body body: PayInvoiceRequest): PayInvoiceResponse

    @GET("api/admissions")
    suspend fun admissions(): ListResponse<AdmissionRecord>

    @POST("api/admissions/{id}/status")
    suspend fun updateAdmissionStatus(
        @Path("id") id: Int,
        @Body body: AdmissionStatusRequest,
    ): AdmissionStatusResponse

    @GET("api/timetable")
    suspend fun timetable(): ListResponse<TimetableEntry>

    @GET("api/announcements")
    suspend fun announcements(): ListResponse<AnnouncementItem>

    @POST("api/announcements")
    suspend fun postAnnouncement(@Body body: AnnouncementRequest): ItemResponse<AnnouncementItem>

    @GET("api/agent/summary")
    suspend fun agentSummary(): AgentSummaryResponse

    @GET("api/notifications")
    suspend fun notifications(): NotificationsResponse

    @POST("api/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Int): NotificationReadResponse

    @POST("api/notifications/read-all")
    suspend fun markAllNotificationsRead(): OkResponse

    @POST("api/notifications/token")
    suspend fun registerPushToken(@Body body: DeviceTokenRequest): OkResponse

    @HTTP(method = "DELETE", path = "api/notifications/token", hasBody = true)
    suspend fun unregisterPushToken(@Body body: DeviceTokenRequest): OkResponse

    @GET("api/chat/threads")
    suspend fun chatThreads(): ChatThreadsResponse

    @POST("api/chat/threads")
    suspend fun createChatThread(@Body body: CreateChatThreadRequest): CreateChatThreadResponse

    @GET("api/chat/threads/{id}/messages")
    suspend fun chatMessages(@Path("id") threadId: Int): ChatMessagesResponse

    @POST("api/chat/threads/{id}/messages")
    suspend fun sendChatMessage(
        @Path("id") threadId: Int,
        @Body body: SendChatMessageRequest,
    ): SendChatMessageResponse
}

object EduCoreApiClient {
    fun create(sessionStore: SessionStore): EduCoreApi {
        val authInterceptor = Interceptor { chain ->
            val token = sessionStore.token
            val req = if (!token.isNullOrBlank()) {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(req)
        }

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EduCoreApi::class.java)
    }
}

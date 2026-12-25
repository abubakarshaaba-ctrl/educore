package ng.educore.app.core.network

import ng.educore.app.BuildConfig
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

interface EduCoreApi {
    @POST("api/v1/auth/login")
    suspend fun loginV1(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/v1/auth/logout")
    suspend fun logoutV1(): Response<ResponseBody>

    @POST("api/v1/auth/forgot-password")
    suspend fun forgotPasswordV1(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/bootstrap")
    suspend fun bootstrap(): Response<ResponseBody>

    @GET("api/v1/dashboard")
    suspend fun dashboard(): Response<ResponseBody>

    @GET("api/v1/profile")
    suspend fun profile(): Response<ResponseBody>

    @PUT("api/v1/profile/password")
    suspend fun updateProfilePassword(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/payslips")
    suspend fun payslips(): Response<ResponseBody>

    @GET("api/v1/mobile-release/latest")
    suspend fun mobileReleaseLatest(): Response<ResponseBody>

    @GET("api/v1/classes")
    suspend fun classes(@Query("per_page") perPage: Int = 100): Response<ResponseBody>

    @GET("api/v1/classes/{classArm}/students")
    suspend fun classStudents(
        @Path("classArm") classArmId: Long,
        @Query("per_page") perPage: Int = 100,
    ): Response<ResponseBody>

    @GET("api/v1/classes/{classArm}/attendance")
    suspend fun classAttendance(
        @Path("classArm") classArmId: Long,
        @Query("date") date: String? = null,
        @Query("session") session: String? = null,
    ): Response<ResponseBody>

    @POST("api/v1/classes/{classArm}/attendance")
    suspend fun saveClassAttendance(
        @Path("classArm") classArmId: Long,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @GET("api/v1/staff-attendance")
    suspend fun staffAttendance(): Response<ResponseBody>

    @POST("api/v1/staff-attendance/clock-in")
    suspend fun clockIn(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/v1/staff-attendance/clock-out")
    suspend fun clockOut(): Response<ResponseBody>

    @POST("api/v1/staff-attendance/clock-out")
    suspend fun clockOutWithLocation(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/scores/teaching")
    suspend fun scoreAssignments(): Response<ResponseBody>

    @GET("api/v1/scores/sheet")
    suspend fun scoreSheet(
        @Query("class_arm_id") classId: Long,
        @Query("subject_id") subjectId: Long,
    ): Response<ResponseBody>

    @POST("api/v1/scores/save")
    suspend fun saveScores(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/schedule")
    suspend fun schedule(): Response<ResponseBody>

    @GET("api/v1/exam-timetable")
    suspend fun examTimetable(): Response<ResponseBody>

    @GET("api/v1/duty-timetable")
    suspend fun dutyTimetable(): Response<ResponseBody>

    @GET("api/v1/admin/dashboard")
    suspend fun adminDashboard(): Response<ResponseBody>

    @GET("api/v1/admin/students")
    suspend fun adminStudents(): Response<ResponseBody>

    @POST("api/v1/admin/students")
    suspend fun createAdminStudent(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/admin/academics")
    suspend fun adminAcademics(): Response<ResponseBody>

    @GET("api/v1/admin/finance")
    suspend fun adminFinance(): Response<ResponseBody>

    @GET("api/v1/admin/management")
    suspend fun adminManagement(): Response<ResponseBody>

    @GET("api/v1/admin/staff")
    suspend fun adminStaff(): Response<ResponseBody>

    @POST("api/v1/admin/staff")
    suspend fun createAdminStaff(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/v1/admin/subjects")
    suspend fun createAdminSubject(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/v1/admin/classes")
    suspend fun createAdminClass(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/admissions")
    suspend fun admissions(@Query("per_page") perPage: Int = 50): Response<ResponseBody>

    @PATCH("api/v1/admissions/{id}/status")
    suspend fun updateAdmissionStatus(
        @Path("id") id: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @GET("api/v1/accountant/dashboard")
    suspend fun accountantDashboard(): Response<ResponseBody>

    @GET("api/v1/fees")
    suspend fun feesIndex(): Response<ResponseBody>

    @POST("api/v1/fees/invoices/{invoice}/payments")
    suspend fun recordFeePayment(
        @Path("invoice") invoiceId: Int,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @GET("api/v1/admin/subscription")
    suspend fun adminSubscription(): Response<ResponseBody>

    @GET("api/v1/admin/subscription/invoices")
    suspend fun adminSubscriptionInvoices(): Response<ResponseBody>

    @POST("api/v1/admin/subscription/invoices")
    suspend fun createSubscriptionInvoice(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/v1/admin/subscription/invoices/{invoice}/checkout")
    suspend fun checkoutSubscriptionInvoice(
        @Path("invoice") invoiceId: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @POST("api/v1/admin/subscription/invoices/{invoice}/bank-transfer")
    suspend fun submitSubscriptionBankTransfer(
        @Path("invoice") invoiceId: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @GET("api/v1/admin/subscription/invoices/{invoice}/status")
    suspend fun subscriptionInvoiceStatus(@Path("invoice") invoiceId: Int): Response<ResponseBody>

    @POST("api/v1/admin/subscription/verify")
    suspend fun verifySubscriptionPayment(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/parent/dashboard")
    suspend fun parentDashboard(@Query("child_id") childId: Long? = null): Response<ResponseBody>

    @GET("api/v1/parent/results")
    suspend fun parentResults(@Query("child_id") childId: Long? = null): Response<ResponseBody>

    @GET("api/v1/parent/fees")
    suspend fun parentFees(): Response<ResponseBody>

    @POST("api/v1/parent/fees/{invoice}/checkout")
    suspend fun parentFeeCheckout(
        @Path("invoice") invoiceId: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @POST("api/v1/parent/fees/verify")
    suspend fun verifyParentFeePayment(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/parent/fees/invoices/{invoice}/status")
    suspend fun parentFeeInvoiceStatus(@Path("invoice") invoiceId: Int): Response<ResponseBody>

    @GET("api/v1/parent/fees/payments")
    suspend fun parentFeePayments(): Response<ResponseBody>

    @GET("api/v1/student/dashboard")
    suspend fun studentDashboard(): Response<ResponseBody>

    @GET("api/v1/student/results")
    suspend fun studentResults(): Response<ResponseBody>

    @GET("api/v1/platform/dashboard")
    suspend fun platformDashboard(): Response<ResponseBody>

    @GET("api/v1/platform/tenants")
    suspend fun platformTenants(): Response<ResponseBody>

    @GET("api/v1/platform/billing")
    suspend fun platformBilling(): Response<ResponseBody>

    @GET("api/v1/platform/agents")
    suspend fun platformAgents(@Query("page") page: Int = 1): Response<ResponseBody>

    @GET("api/v1/platform/broadcasts")
    suspend fun platformBroadcasts(): Response<ResponseBody>

    @POST("api/v1/platform/broadcasts")
    suspend fun createPlatformBroadcast(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/platform/agents/chat/group")
    suspend fun platformAgentGroupChat(): Response<ResponseBody>

    @POST("api/v1/platform/agents/chat/group")
    suspend fun sendPlatformAgentGroupChat(@Body body: RequestBody): Response<ResponseBody>

    @Multipart
    @POST("api/v1/platform/agents/chat/group")
    suspend fun sendPlatformAgentGroupChatAttachment(
        @Part("body") body: RequestBody,
        @Part("client_message_id") clientMessageId: RequestBody,
        @Part attachment: MultipartBody.Part,
    ): Response<ResponseBody>

    @GET("api/v1/platform/agents/chat/private/{agent}")
    suspend fun platformAgentPrivateChat(@Path("agent") agentId: Int): Response<ResponseBody>

    @POST("api/v1/platform/agents/chat/private/{agent}")
    suspend fun sendPlatformAgentPrivateChat(
        @Path("agent") agentId: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @Multipart
    @POST("api/v1/platform/agents/chat/private/{agent}")
    suspend fun sendPlatformAgentPrivateChatAttachment(
        @Path("agent") agentId: Int,
        @Part("body") body: RequestBody,
        @Part("client_message_id") clientMessageId: RequestBody,
        @Part attachment: MultipartBody.Part,
    ): Response<ResponseBody>

    @POST("api/v1/platform/agents/chat-push/device")
    suspend fun registerPlatformAgentChatDevice(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/announcements")
    suspend fun announcements(): Response<ResponseBody>

    @POST("api/v1/announcements")
    suspend fun createAnnouncement(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/v1/announcements/{id}/read")
    suspend fun markAnnouncementRead(@Path("id") id: Int): Response<ResponseBody>

    @GET("api/v1/calendar/events")
    suspend fun calendarEvents(): Response<ResponseBody>

    @POST("api/v1/calendar/events")
    suspend fun createCalendarEvent(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/notifications")
    suspend fun notifications(
        @Query("status") status: String = "all",
        @Query("per_page") perPage: Int = 50,
    ): Response<ResponseBody>

    @POST("api/v1/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Int): Response<ResponseBody>

    @POST("api/v1/notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<ResponseBody>

    @GET("api/v1/messages")
    suspend fun messages(@Query("per_page") perPage: Int = 50): Response<ResponseBody>

    @POST("api/v1/messages/{id}/read")
    suspend fun markMessageRead(@Path("id") id: Int): Response<ResponseBody>

    @POST("api/v1/messages/{id}/reply")
    suspend fun replyMessage(
        @Path("id") id: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @Multipart
    @POST("api/v1/messages/{id}/reply")
    suspend fun replyMessageAttachment(
        @Path("id") id: Int,
        @Part("body") body: RequestBody,
        @Part("message") message: RequestBody,
        @Part attachment: MultipartBody.Part,
    ): Response<ResponseBody>

    @POST("api/v1/messages/read-all")
    suspend fun markAllMessagesRead(): Response<ResponseBody>

    @POST("api/v1/push/register")
    suspend fun registerPushToken(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/v1/push/unregister")
    suspend fun unregisterPushToken(@Body body: RequestBody): Response<ResponseBody>

    @GET("agent/portal/login")
    suspend fun agentLoginPage(): Response<ResponseBody>

    @FormUrlEncoded
    @POST("agent/portal/login")
    suspend fun agentLogin(
        @Field("email") email: String,
        @Field("password") password: String,
    ): Response<ResponseBody>

    @GET("agent/portal/forgot-password")
    suspend fun agentForgotPage(): Response<ResponseBody>

    @FormUrlEncoded
    @POST("agent/portal/forgot-password")
    suspend fun agentForgot(@Field("email") email: String): Response<ResponseBody>

    @POST("agent/portal/logout")
    suspend fun agentLogout(): Response<ResponseBody>

    @GET("agent/portal/dashboard")
    suspend fun agentDashboard(): Response<ResponseBody>

    @GET("agent/portal/schools")
    suspend fun agentSchools(): Response<ResponseBody>

    @GET("agent/portal/earnings")
    suspend fun agentEarnings(): Response<ResponseBody>

    @GET("agent/portal/messages")
    suspend fun agentMessages(): Response<ResponseBody>

    @GET("agent/portal/profile")
    suspend fun agentProfile(): Response<ResponseBody>

    @FormUrlEncoded
    @POST("agent/portal/profile")
    suspend fun updateAgentProfile(@FieldMap fields: Map<String, String>): Response<ResponseBody>

    @FormUrlEncoded
    @POST("agent/portal/password")
    suspend fun updateAgentPassword(@FieldMap fields: Map<String, String>): Response<ResponseBody>

    @GET("agent/portal/chat/group")
    suspend fun agentChatGroup(): Response<ResponseBody>

    @FormUrlEncoded
    @POST("agent/portal/chat/group")
    suspend fun sendAgentChatGroup(
        @Field("body") body: String,
        @Field("client_message_id") clientMessageId: String? = null,
    ): Response<ResponseBody>

    @Multipart
    @POST("agent/portal/chat/group")
    suspend fun sendAgentChatGroupAttachment(
        @Part("body") body: RequestBody,
        @Part("client_message_id") clientMessageId: RequestBody,
        @Part attachment: MultipartBody.Part,
    ): Response<ResponseBody>

    @GET("agent/portal/chat/private")
    suspend fun agentChatPrivate(): Response<ResponseBody>

    @FormUrlEncoded
    @POST("agent/portal/chat/private")
    suspend fun sendAgentChatPrivate(
        @Field("body") body: String,
        @Field("client_message_id") clientMessageId: String? = null,
    ): Response<ResponseBody>

    @Multipart
    @POST("agent/portal/chat/private")
    suspend fun sendAgentChatPrivateAttachment(
        @Part("body") body: RequestBody,
        @Part("client_message_id") clientMessageId: RequestBody,
        @Part attachment: MultipartBody.Part,
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST("agent/portal/chat-push/device")
    suspend fun registerAgentChatPush(
        @Field("token") token: String,
        @Field("native_key") nativeKey: String,
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST("agent/portal/chat-push/device")
    suspend fun unregisterAgentChatPush(
        @Field("_method") method: String = "DELETE",
        @Field("token") token: String? = null,
        @Field("native_key") nativeKey: String? = null,
    ): Response<ResponseBody>

    @GET("api/v1/staff-attendance/colleagues")
    suspend fun staffAttendanceColleagues(@Query("search") search: String? = null): Response<ResponseBody>

    @POST("api/v1/staff-attendance/proxy-clock-in")
    suspend fun proxyClockIn(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/admin/staff-attendance")
    suspend fun adminStaffAttendance(): Response<ResponseBody>

    @PUT("api/v1/admin/staff-attendance/settings")
    suspend fun updateAdminStaffAttendanceSettings(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/admin/staff-attendance/qr")
    suspend fun adminStaffAttendanceQr(): Response<ResponseBody>

    @POST("api/v1/admissions")
    suspend fun createAdmission(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/v1/messages/recipients")
    suspend fun messageRecipients(): Response<ResponseBody>

    @GET("api/v1/messages/{id}")
    suspend fun messageThread(@Path("id") id: Int): Response<ResponseBody>

    @POST("api/v1/messages")
    suspend fun createMessage(@Body body: RequestBody): Response<ResponseBody>

    @Multipart
    @POST("api/v1/messages")
    suspend fun createMessageAttachment(
        @Part("recipient_id") recipientId: RequestBody?,
        @Part("to_user_id") toUserId: RequestBody?,
        @Part("target") target: RequestBody,
        @Part("channel") channel: RequestBody?,
        @Part("subject") subject: RequestBody,
        @Part("body") body: RequestBody,
        @Part("message") message: RequestBody,
        @Part attachment: MultipartBody.Part,
    ): Response<ResponseBody>

    @POST("api/v1/platform/agents")
    suspend fun createPlatformAgent(@Body body: RequestBody): Response<ResponseBody>

    @PATCH("api/v1/platform/agents/{agent}")
    suspend fun updatePlatformAgent(
        @Path("agent") agentId: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @GET("api/v1/platform/plans")
    suspend fun platformPlans(): Response<ResponseBody>

    @POST("api/v1/platform/tenants")
    suspend fun createPlatformTenant(@Body body: RequestBody): Response<ResponseBody>

    @PATCH("api/v1/platform/tenants/{tenant}")
    suspend fun updatePlatformTenant(
        @Path("tenant") tenantId: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @DELETE("api/v1/platform/tenants/{tenant}")
    suspend fun deletePlatformTenant(@Path("tenant") tenantId: Int): Response<ResponseBody>

    @GET("api/v1/parent/attendance")
    suspend fun parentAttendance(@Query("child_id") childId: Long? = null): Response<ResponseBody>

    @GET("api/v1/student/attendance")
    suspend fun studentAttendance(): Response<ResponseBody>

    @GET("api/v1/student/timetable")
    suspend fun studentTimetable(): Response<ResponseBody>

    @PATCH("api/v1/admin/students/{id}")
    suspend fun updateAdminStudent(
        @Path("id") id: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @PATCH("api/v1/admin/staff/{id}")
    suspend fun updateAdminStaff(
        @Path("id") id: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @PATCH("api/v1/admin/classes/{id}")
    suspend fun updateAdminClass(
        @Path("id") id: Long,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @PATCH("api/v1/admin/subjects/{id}")
    suspend fun updateAdminSubject(
        @Path("id") id: Int,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @POST("api/v1/support/inquiries")
    suspend fun submitSupportInquiry(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/public/apply")
    suspend fun publicApply(@Body body: RequestBody): Response<ResponseBody>

    @POST("api/public/contact")
    suspend fun publicContact(@Body body: RequestBody): Response<ResponseBody>
}

private class PersistentCookieJar(private val sessionStore: SessionStore) : CookieJar {
    private val lock = Any()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        synchronized(lock) {
            val host = url.host
            val map = linkedMapOf<String, Cookie>()
            readStored(host).forEach { existing ->
                if (existing.expiresAt > System.currentTimeMillis()) {
                    map["${existing.name}|${existing.domain}|${existing.path}"] = existing
                }
            }
            cookies.forEach { cookie ->
                val key = "${cookie.name}|${cookie.domain}|${cookie.path}"
                if (cookie.expiresAt <= System.currentTimeMillis()) {
                    map.remove(key)
                } else {
                    map[key] = cookie
                }
            }
            val arr = JSONArray()
            map.values.forEach { c ->
                arr.put(
                    JSONObject().apply {
                        put("name", c.name)
                        put("value", c.value)
                        put("expiresAt", c.expiresAt)
                        put("domain", c.domain)
                        put("path", c.path)
                        put("secure", c.secure)
                        put("httpOnly", c.httpOnly)
                        put("hostOnly", c.hostOnly)
                    }
                )
            }
            sessionStore.saveCookies(host, arr.toString())
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            return readStored(url.host).filter { it.expiresAt > now && it.matches(url) }
        }
    }

    fun cookieValue(url: HttpUrl, name: String): String? {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            return readStored(url.host)
                .firstOrNull { it.expiresAt > now && it.matches(url) && it.name.equals(name, ignoreCase = true) }
                ?.value
        }
    }

    private fun readStored(host: String): List<Cookie> {
        val arr = sessionStore.loadCookies(host)
        val out = mutableListOf<Cookie>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name")
            val value = o.optString("value")
            val domain = o.optString("domain", host)
            if (name.isBlank()) continue
            val builder = Cookie.Builder()
                .name(name)
                .value(value)
                .expiresAt(o.optLong("expiresAt", System.currentTimeMillis() + 7200_000L))
                .path(o.optString("path", "/"))
            if (o.optBoolean("hostOnly", false)) builder.hostOnlyDomain(domain) else builder.domain(domain)
            if (o.optBoolean("secure", false)) builder.secure()
            if (o.optBoolean("httpOnly", false)) builder.httpOnly()
            out.add(builder.build())
        }
        return out
    }
}

object EduCoreApiClient {
    fun create(sessionStore: SessionStore): EduCoreApi {
        val cookieJar = PersistentCookieJar(sessionStore)
        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val path = original.url.encodedPath
            val builder = original.newBuilder()
                .header("Accept", "application/json")

            val token = sessionStore.token
            if (sessionStore.authMode == SessionStore.MODE_API_V1 &&
                !token.isNullOrBlank() &&
                token != SessionStore.MODE_AGENT &&
                path.contains("/api/")
            ) {
                builder.header("Authorization", "Bearer $token")
            }

            if (path.contains("/agent/portal")) {
                builder.header("X-Requested-With", "XMLHttpRequest")
                if (original.method != "GET") {
                    val rawXsrf = cookieJar.cookieValue(original.url, "XSRF-TOKEN")?.let { encoded ->
                        runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)
                    }
                    val csrf = sessionStore.agentCsrf?.takeIf { it.isNotBlank() }
                    if (!csrf.isNullOrBlank()) {
                        builder.header("X-CSRF-TOKEN", csrf)
                    }
                    if (!rawXsrf.isNullOrBlank()) {
                        builder.header("X-XSRF-TOKEN", rawXsrf)
                    }
                }
            }

            chain.proceed(builder.build())
        }

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .cookieJar(cookieJar)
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

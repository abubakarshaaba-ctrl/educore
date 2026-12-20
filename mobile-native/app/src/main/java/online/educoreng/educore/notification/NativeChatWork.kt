package online.educoreng.educore.notification

import android.content.Context
import android.os.Build
import androidx.work.OutOfQuotaPolicy
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.android.gms.tasks.Tasks
import com.google.firebase.messaging.FirebaseMessaging
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import online.educoreng.educore.BuildConfig
import org.json.JSONObject

internal object NativeChatWork {
    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun acknowledge(context: Context, ticket: String) {
        if (ticket.isBlank() || ticket.length > 4096) return
        val builder = OneTimeWorkRequestBuilder<NativeChatDeliveryWorker>()
            .setConstraints(network)
            .setInputData(workDataOf("ticket" to ticket, "created" to System.currentTimeMillis()))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        }
        val request = builder.build()
        WorkManager.getInstance(context).enqueueUniqueWork("chat-delivered-" + chatHash(ticket), ExistingWorkPolicy.KEEP, request)
    }

    fun renew(context: Context) {
        // The renewal secret is read from Keystore-protected storage, not work data.
        if (NativePushBinding.current(context) == null) return
        val request = OneTimeWorkRequestBuilder<NativeChatRotationWorker>()
            .setConstraints(network)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("chat-native-token-renewal", ExistingWorkPolicy.REPLACE, request)
    }
}

private fun nativePost(path: String, payload: JSONObject): Int {
    val url = URL(URL(BuildConfig.API_BASE_URL), path)
    require(url.protocol == "https") { "Native chat capabilities require HTTPS." }
    val http = url.openConnection() as HttpURLConnection
    try {
        http.instanceFollowRedirects = false
        http.connectTimeout = 10000
        http.readTimeout = 15000
        http.requestMethod = "POST"
        http.doOutput = true
        http.setRequestProperty("Accept", "application/json")
        http.setRequestProperty("Content-Type", "application/json")
        http.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        return http.responseCode
    } finally { http.disconnect() }
}

private fun retryStatus(status: Int): Boolean = status == 408 || status == 429 || status >= 500

// Public worker classes are instantiated by WorkManager, even if the Activity
// and the authenticated portal client are not alive.
class NativeChatDeliveryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val ticket = inputData.getString("ticket") ?: return@withContext Result.failure()
        val created = inputData.getLong("created", 0L)
        if (created <= 0L || System.currentTimeMillis() - created > 30L * 60 * 60 * 1000) return@withContext Result.failure()
        try {
            val status = nativePost("agent-chat/native-delivered", JSONObject().put("ticket", ticket))
            when {
                status in 200..299 -> Result.success()
                retryStatus(status) -> Result.retry()
                else -> Result.failure()
            }
        } catch (e: CancellationException) { throw e }
        catch (_: java.io.IOException) { Result.retry() }
        catch (_: Exception) { Result.failure() }
    }
}

class NativeChatRotationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val binding = NativePushBinding.current(applicationContext) ?: return@withContext Result.success()
        try {
            val token = Tasks.await(FirebaseMessaging.getInstance().token, 15, TimeUnit.SECONDS)
            if (NativePushBinding.current(applicationContext) != binding) return@withContext Result.success()
            val status = nativePost("agent-chat/native-rotate", JSONObject().put("key", binding.key).put("token", token))
            when {
                status in 200..299 -> Result.success()
                retryStatus(status) -> Result.retry()
                // Removed or expired bindings require a fresh authenticated registration.
                else -> Result.failure()
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { if (runAttemptCount < 10) Result.retry() else Result.failure() }
    }
}

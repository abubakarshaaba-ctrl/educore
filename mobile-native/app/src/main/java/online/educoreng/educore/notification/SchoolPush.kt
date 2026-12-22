package online.educoreng.educore.notification

import android.app.NotificationManager
import android.content.Context
import androidx.work.*
import com.google.android.gms.tasks.Tasks
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import online.educoreng.educore.core.common.AppResult
import online.educoreng.educore.core.data.repository.CommunicationRepository
import online.educoreng.educore.core.data.repository.SessionRepository
import online.educoreng.educore.core.model.SessionSnapshot

internal object SchoolPush {
    val updates = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 8)
    const val RECIPIENT = "school_recipient"
    private const val WORK = "school-push-registration"
    private const val PREFIX = "school-alert:"
    fun key(session: SessionSnapshot) = "${session.school.id}:${session.user.id}"
    private fun prefs(context: Context) = context.getSharedPreferences(WORK, Context.MODE_PRIVATE)
    fun enabled(context: Context, recipient: String) = prefs(context).getBoolean("enabled:$recipient", true)

    fun setEnabled(context: Context, session: SessionSnapshot, enabled: Boolean) {
        val recipient = key(session)
        if (active(context) != recipient) return
        prefs(context).edit().putBoolean("enabled:$recipient", enabled).apply()
        if (!enabled) clearNotifications(context)
        register(context)
    }

    private fun clearNotifications(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.activeNotifications.filter { it.tag?.startsWith(PREFIX) == true }
            .forEach { manager.cancel(it.tag, it.id) }
    }

    fun active(context: Context) = prefs(context).getString(RECIPIENT, null)
    fun matches(active: String?, recipient: String?) =
        active != null && active == recipient && active.matches(Regex("[1-9][0-9]*:[1-9][0-9]*"))

    @Synchronized
    fun bind(context: Context, session: SessionSnapshot?) {
        val next = session?.takeIf { it.access.allowed && it.school.id != null }?.let(::key)
        if (active(context) != next) {
            prefs(context).edit().putString(RECIPIENT, next).apply()
            clearNotifications(context)
        }
        if (next == null) WorkManager.getInstance(context).cancelUniqueWork(WORK)
        else register(context)
    }

    fun register(context: Context) {
        val recipient = active(context) ?: return
        val work = OneTimeWorkRequestBuilder<SchoolPushWorker>()
            .setInputData(workDataOf(RECIPIENT to recipient))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, work)
    }

    fun tag(recipient: String, id: String) = "$PREFIX$recipient:$id"
}

class SchoolPushWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun sessions(): SessionRepository
        fun communication(): CommunicationRepository
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        val recipient = inputData.getString(SchoolPush.RECIPIENT)
        val sessions = deps.sessions()
        fun retryLater() = if (runAttemptCount < 5) Result.retry() else Result.failure()
        if (!sessions.hasStoredToken() || !SchoolPush.matches(SchoolPush.active(applicationContext), recipient))
            return@withContext Result.success()
        val token = try {
            Tasks.await(FirebaseMessaging.getInstance().token, 20, TimeUnit.SECONDS)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            return@withContext retryLater()
        } catch (_: java.util.concurrent.ExecutionException) {
            return@withContext retryLater()
        } catch (_: java.util.concurrent.TimeoutException) {
            return@withContext retryLater()
        }
        val session = sessions.session.first() ?: return@withContext Result.success()
        if (!session.access.allowed || SchoolPush.key(session) != recipient ||
            !SchoolPush.matches(SchoolPush.active(applicationContext), recipient)) return@withContext Result.success()
        val result = if (SchoolPush.enabled(applicationContext, SchoolPush.key(session))) {
            deps.communication().registerPushToken(token)
        } else {
            deps.communication().unregisterPushToken(token)
        }
        when (result) {
            is AppResult.Success -> Result.success()
            is AppResult.Failure -> retryLater()
        }
    }
}

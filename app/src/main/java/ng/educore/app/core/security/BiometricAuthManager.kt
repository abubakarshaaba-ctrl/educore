package ng.educore.app.core.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class BiometricCapability {
    AVAILABLE,
    NOT_ENROLLED,
    UNAVAILABLE,
}

data class BiometricEnrollmentMeta(
    val enabled: Boolean = false,
    val userId: Int = 0,
    val displayName: String = "",
    val roleGroup: String = "",
    val roleLabel: String = "",
    val loginHint: String = "",
)

data class BiometricDecryptedCredential(
    val loginId: String,
    val password: String,
    val portalMode: String,
)

class BiometricAuthManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEligibleRoleGroup(roleGroup: String): Boolean {
        return roleGroup in setOf("staff", "student", "parent", "super_admin")
    }

    fun getCapability(): BiometricCapability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricCapability.NOT_ENROLLED
            else -> BiometricCapability.UNAVAILABLE
        }
    }

    fun getEnrollmentMeta(): BiometricEnrollmentMeta {
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val hasPayload = !prefs.getString(KEY_CIPHERTEXT, null).isNullOrBlank() &&
            !prefs.getString(KEY_IV, null).isNullOrBlank()
        val roleGroup = prefs.getString(KEY_ROLE_GROUP, "").orEmpty()
        if (!enabled || !hasPayload || !isEligibleRoleGroup(roleGroup)) {
            return BiometricEnrollmentMeta(enabled = false)
        }
        return BiometricEnrollmentMeta(
            enabled = true,
            userId = prefs.getInt(KEY_USER_ID, 0),
            displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty(),
            roleGroup = roleGroup,
            roleLabel = prefs.getString(KEY_ROLE_LABEL, "").orEmpty(),
            loginHint = prefs.getString(KEY_LOGIN_HINT, "").orEmpty(),
        )
    }

    fun isEnrolledForUser(userId: Int): Boolean {
        val meta = getEnrollmentMeta()
        return meta.enabled && meta.userId == userId
    }

    fun clearEnrollment() {
        prefs.edit().clear().apply()
        runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE)
            ks.load(null)
            if (ks.containsAlias(KEY_ALIAS)) {
                ks.deleteEntry(KEY_ALIAS)
            }
        }
    }

    fun promptForEnrollment(
        activity: FragmentActivity,
        userId: Int,
        displayName: String,
        roleGroup: String,
        roleLabel: String,
        loginId: String,
        password: String,
        onSuccess: (BiometricEnrollmentMeta) -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit = {},
    ) {
        if (!isEligibleRoleGroup(roleGroup)) {
            onError("Biometric sign-in is available for school portal accounts only.")
            return
        }
        if (loginId.isBlank() || password.isBlank()) {
            onError("Account credentials are required to set up biometric sign-in.")
            return
        }
        if (getCapability() != BiometricCapability.AVAILABLE) {
            onError("No biometric authenticator is configured on this device.")
            return
        }

        val cipher = try {
            createEncryptCipher()
        } catch (_: Exception) {
            onError("Unable to initialize secure device keystore for biometric sign-in.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    val authCipher = result.cryptoObject?.cipher
                    if (authCipher == null) {
                        onError("Biometric verification did not return a cryptographic cipher.")
                        return
                    }
                    try {
                        val payloadJson = JSONObject().apply {
                            put("login_id", loginId.trim())
                            put("password", password)
                            put("portal_mode", "auto")
                            put("user_id", userId)
                        }.toString()
                        val plainBytes = payloadJson.toByteArray(StandardCharsets.UTF_8)
                        val encryptedBytes = authCipher.doFinal(plainBytes)
                        plainBytes.fill(0)

                        val ivBase64 = Base64.encodeToString(authCipher.iv, Base64.NO_WRAP)
                        val cipherBase64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
                        val cleanRoleLabel = roleLabel.ifBlank {
                            when (roleGroup) {
                                "student" -> "Student"
                                "parent" -> "Parent"
                                else -> "Staff"
                            }
                        }

                        prefs.edit()
                            .putBoolean(KEY_ENABLED, true)
                            .putInt(KEY_USER_ID, userId)
                            .putString(KEY_DISPLAY_NAME, displayName.trim().ifBlank { "EduCore User" })
                            .putString(KEY_ROLE_GROUP, roleGroup)
                            .putString(KEY_ROLE_LABEL, cleanRoleLabel)
                            .putString(KEY_LOGIN_HINT, maskLoginId(loginId.trim()))
                            .putString(KEY_CIPHERTEXT, cipherBase64)
                            .putString(KEY_IV, ivBase64)
                            .apply()

                        onSuccess(getEnrollmentMeta())
                    } catch (_: Exception) {
                        clearEnrollment()
                        onError("Could not secure biometric credentials. Please try again.")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (isCancelError(errorCode)) {
                        onCancelled()
                    } else {
                        onError(errString.toString().ifBlank { "Biometric setup failed." })
                    }
                }

                override fun onAuthenticationFailed() {}
            },
        )

        val roleText = roleLabel.ifBlank {
            when (roleGroup) {
                "student" -> "Student"
                "parent" -> "Parent"
                else -> "Staff"
            }
        }
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Enable Biometric Sign In")
            .setSubtitle("${displayName.trim()} · $roleText")
            .setDescription("Verify your biometric to enable quick sign-in on this device.")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Cancel")
            .build()

        prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
    }

    fun promptForLogin(
        activity: FragmentActivity,
        onSuccess: (BiometricDecryptedCredential) -> Unit,
        onKeyInvalidated: (String) -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit = {},
    ) {
        val meta = getEnrollmentMeta()
        val cipherBase64 = prefs.getString(KEY_CIPHERTEXT, null)
        val ivBase64 = prefs.getString(KEY_IV, null)

        if (!meta.enabled || cipherBase64.isNullOrBlank() || ivBase64.isNullOrBlank()) {
            clearEnrollment()
            onKeyInvalidated("Saved biometric sign-in is unavailable. Please sign in with your password.")
            return
        }
        if (getCapability() != BiometricCapability.AVAILABLE) {
            onError("Biometric authentication is currently unavailable on this device.")
            return
        }

        val ivBytes = runCatching { Base64.decode(ivBase64, Base64.NO_WRAP) }.getOrNull()
        val cipherBytes = runCatching { Base64.decode(cipherBase64, Base64.NO_WRAP) }.getOrNull()
        if (ivBytes == null || cipherBytes == null || ivBytes.isEmpty() || cipherBytes.isEmpty()) {
            clearEnrollment()
            onKeyInvalidated("Saved biometric data could not be read. Please sign in with your password.")
            return
        }

        val decryptCipher = try {
            createDecryptCipher(ivBytes)
        } catch (_: KeyPermanentlyInvalidatedException) {
            clearEnrollment()
            onKeyInvalidated("Device biometrics changed. Please sign in with your password and re-enable biometric sign-in.")
            return
        } catch (_: Exception) {
            clearEnrollment()
            onKeyInvalidated("Biometric key is no longer valid. Please sign in with your password and re-enable it.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    val authCipher = result.cryptoObject?.cipher
                    if (authCipher == null) {
                        onError("Biometric verification failed to unlock your credentials.")
                        return
                    }
                    try {
                        val plainBytes = authCipher.doFinal(cipherBytes)
                        val jsonStr = String(plainBytes, StandardCharsets.UTF_8)
                        plainBytes.fill(0)

                        val obj = JSONObject(jsonStr)
                        val loginId = obj.optString("login_id").trim()
                        val password = obj.optString("password")
                        val portalMode = obj.optString("portal_mode", "auto").ifBlank { "auto" }
                        if (loginId.isBlank() || password.isBlank()) {
                            clearEnrollment()
                            onKeyInvalidated("Saved credentials were incomplete. Please sign in with your password.")
                            return
                        }
                        onSuccess(
                            BiometricDecryptedCredential(
                                loginId = loginId,
                                password = password,
                                portalMode = portalMode,
                            )
                        )
                    } catch (_: Exception) {
                        clearEnrollment()
                        onKeyInvalidated("Biometric credentials could not be decrypted. Please sign in with your password.")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (isCancelError(errorCode)) {
                        onCancelled()
                    } else {
                        onError(errString.toString().ifBlank { "Biometric authentication failed." })
                    }
                }

                override fun onAuthenticationFailed() {}
            },
        )

        val subtitle = buildString {
            append(meta.displayName.ifBlank { "EduCore Account" })
            if (meta.roleLabel.isNotBlank()) {
                append(" · ")
                append(meta.roleLabel)
            }
        }
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Biometric Sign In")
            .setSubtitle(subtitle)
            .setDescription("Verify your biometric for quick EduCoreNG portal access.")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Use password")
            .build()

        prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(decryptCipher))
    }

    private fun createEncryptCipher(): Cipher {
        return try {
            val key = getOrCreateSecretKey(forceRecreate = false)
            Cipher.getInstance(AES_GCM_TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, key)
            }
        } catch (_: KeyPermanentlyInvalidatedException) {
            val freshKey = getOrCreateSecretKey(forceRecreate = true)
            Cipher.getInstance(AES_GCM_TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, freshKey)
            }
        }
    }

    private fun createDecryptCipher(ivBytes: ByteArray): Cipher {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val key = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: throw KeyPermanentlyInvalidatedException("Biometric keystore key unavailable")
        return Cipher.getInstance(AES_GCM_TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, ivBytes))
        }
    }

    private fun getOrCreateSecretKey(forceRecreate: Boolean): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (forceRecreate && keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null && !forceRecreate) {
            return existing
        }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        keyGenerator.init(builder.build())
        return keyGenerator.generateKey()
    }

    private fun isCancelError(errorCode: Int): Boolean {
        return errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
            errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
            errorCode == BiometricPrompt.ERROR_CANCELED
    }

    private fun maskLoginId(raw: String): String {
        val s = raw.trim()
        val atIdx = s.indexOf('@')
        return if (atIdx > 1) {
            val local = s.substring(0, atIdx)
            val domain = s.substring(atIdx)
            val visible = local.take(2)
            "$visible***$domain"
        } else if (s.length > 4) {
            "${s.take(2)}***${s.takeLast(2)}"
        } else {
            s
        }
    }

    companion object {
        private const val PREFS_NAME = "educore_biometric_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "educore_biometric_login_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128

        private const val KEY_ENABLED = "biometric_enabled"
        private const val KEY_USER_ID = "biometric_user_id"
        private const val KEY_DISPLAY_NAME = "biometric_display_name"
        private const val KEY_ROLE_GROUP = "biometric_role_group"
        private const val KEY_ROLE_LABEL = "biometric_role_label"
        private const val KEY_LOGIN_HINT = "biometric_login_hint"
        private const val KEY_CIPHERTEXT = "biometric_ciphertext"
        private const val KEY_IV = "biometric_iv"
    }
}

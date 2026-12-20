package online.educoreng.educore.notification

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

internal fun chatHash(value: String): String =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it.toInt() and 255) }

// App-private, non-backup storage. AES-GCM authenticates the account/file
// binding and uses a non-exportable Android Keystore key.
internal object ChatPrivateStorage {
    private const val ALIAS = "educoreng_chat_alpha34"
    @Synchronized private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build())
        }.generateKey()
    }

    fun read(file: File, aad: String): ByteArray? {
        val atomic = AtomicFile(file)
        if (!file.exists() && !File(file.path + ".bak").exists()) return null
        val sealed = atomic.readFully()
        if (sealed.size < 29 || sealed[0] != 1.toByte()) throw IOException("Invalid protected chat file.")
        return Cipher.getInstance("AES/GCM/NoPadding").run {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, sealed.copyOfRange(1, 13)))
            updateAAD(aad.toByteArray(Charsets.UTF_8))
            doFinal(sealed, 13, sealed.size - 13)
        }
    }

    fun write(file: File, aad: String, plaintext: ByteArray) {
        file.parentFile?.mkdirs()
        val sealed = Cipher.getInstance("AES/GCM/NoPadding").run {
            init(Cipher.ENCRYPT_MODE, key())
            check(iv.size == 12)
            updateAAD(aad.toByteArray(Charsets.UTF_8))
            byteArrayOf(1) + iv + doFinal(plaintext)
        }
        val atomic = AtomicFile(file)
        val stream = atomic.startWrite()
        try {
            stream.write(sealed)
            atomic.finishWrite(stream)
        } catch (e: Throwable) {
            atomic.failWrite(stream)
            throw e
        }
    }

    fun delete(file: File) { AtomicFile(file).delete() }
}

internal data class NativePushCredential(val account: String, val key: String)

internal object NativePushBinding {
    private fun file(context: Context) = File(context.noBackupFilesDir, "chat-native-binding")
    @Synchronized fun current(context: Context): NativePushCredential? = runCatching {
        val bytes = ChatPrivateStorage.read(file(context), "native-chat-binding-v1") ?: return@runCatching null
        val json = JSONObject(String(bytes, Charsets.UTF_8))
        NativePushCredential(json.getString("account"), json.getString("key"))
            .takeIf { it.key.matches(Regex("[a-f0-9]{64}")) }
    }.getOrNull()

    @Synchronized fun activate(context: Context, account: String): NativePushCredential {
        current(context)?.takeIf { it.account == account }?.let { return it }
        val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        val credential = NativePushCredential(account, key)
        ChatPrivateStorage.write(file(context), "native-chat-binding-v1",
            JSONObject().put("account", account).put("key", key).toString().toByteArray(Charsets.UTF_8))
        return credential
    }

    @Synchronized fun clear(context: Context) { ChatPrivateStorage.delete(file(context)) }

    fun matches(context: Context, binding: String): Boolean =
        current(context)?.key?.let(::chatHash) == binding
}

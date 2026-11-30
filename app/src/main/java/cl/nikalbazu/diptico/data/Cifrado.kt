package cl.nikalbazu.diptico.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cifra las claves de tus cuentas (RetroAchievements, IA, Discord, raspadores) con una llave que vive en el
 * Android Keystore del equipo: aunque alguien copie los archivos de Díptico, no puede leerlas.
 * Si el equipo no tiene Keystore usable, se guardan como antes (y se sigue funcionando).
 */
internal object Cifrado {
    private const val ALIAS = "diptico_credenciales_v1"
    private const val PREFIJO = "enc1:"

    fun estaCifrado(v: String) = v.startsWith(PREFIJO)

    private fun llave(): SecretKey? = try {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey ?: KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply {
                init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build())
            }.generateKey()
    } catch (_: Exception) { null }

    /** El texto cifrado con el prefijo «enc1:», o null si no se pudo. */
    fun cifrar(claro: String): String? {
        val k = llave() ?: return null
        return try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, k)
            val datos = c.iv + c.doFinal(claro.toByteArray(Charsets.UTF_8))
            PREFIJO + Base64.encodeToString(datos, Base64.NO_WRAP)
        } catch (_: Exception) { null }
    }

    /** El texto en claro: si no está cifrado lo devuelve tal cual; si no se puede descifrar, null. */
    fun descifrar(v: String): String? {
        if (!estaCifrado(v)) return v
        return try {
            val datos = Base64.decode(v.removePrefix(PREFIJO), Base64.NO_WRAP)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, llave() ?: return null, GCMParameterSpec(128, datos, 0, 12))
            String(c.doFinal(datos, 12, datos.size - 12), Charsets.UTF_8)
        } catch (_: Exception) { null }
    }
}

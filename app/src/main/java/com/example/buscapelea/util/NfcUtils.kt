package com.example.buscapelea.util

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable

object NfcUtils {
    fun byteArrayToHexString(bytes: ByteArray): String =
        bytes.joinToString(":") { "%02X".format(it) }

    /**
     * Escribe [token] en la tarjeta NFC como un registro NDEF de tipo texto plano (MIME text/plain).
     * Soporta tarjetas ya formateadas (Ndef) y tarjetas vírgenes formateables (NdefFormatable).
     * @return null si se escribe correctamente, o un mensaje de error en caso contrario.
     */
    fun writeNdefToken(tag: Tag, token: String): String? {
        val payload = token.toByteArray(Charsets.UTF_8)
        val mimeType = "text/plain".toByteArray(Charsets.UTF_8)
        val record = NdefRecord(NdefRecord.TNF_MIME_MEDIA, mimeType, ByteArray(0), payload)
        val message = NdefMessage(arrayOf(record))

        return try {
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                try {
                    if (!ndef.isWritable) return "La tarjeta NFC es de solo lectura"
                    if (ndef.maxSize < message.byteArrayLength) return "La tarjeta NFC no tiene espacio suficiente"
                    ndef.writeNdefMessage(message)
                    null
                } finally {
                    ndef.close()
                }
            } else {
                val formatable = NdefFormatable.get(tag)
                    ?: return "La tarjeta no soporta NDEF"
                formatable.connect()
                try {
                    formatable.format(message)
                    null
                } finally {
                    formatable.close()
                }
            }
        } catch (e: Exception) {
            e.message ?: "Error desconocido al escribir la tarjeta"
        }
    }
}

package com.sistema.sistematicket.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

object TicketPhotoUtils {
    private const val TAMAÑO_MAXIMO = 1280
    private const val MAX_BYTES = 300_000

    fun comprimir(contexto: Context, uri: Uri): String? {
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contexto.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
        if (opciones.outWidth <= 0 || opciones.outHeight <= 0) return null

        opciones.inSampleSize = 1
        while (opciones.outWidth / opciones.inSampleSize > TAMAÑO_MAXIMO ||
            opciones.outHeight / opciones.inSampleSize > TAMAÑO_MAXIMO
        ) {
            opciones.inSampleSize *= 2
        }
        opciones.inJustDecodeBounds = false

        val bitmap = contexto.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opciones)
        } ?: return null
        return try {
            ByteArrayOutputStream().use { salida ->
                for (calidad in listOf(76, 60, 44, 28)) {
                    salida.reset()
                    if (bitmap.compress(Bitmap.CompressFormat.JPEG, calidad, salida) && salida.size() <= MAX_BYTES) {
                        return Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP)
                    }
                }
                null
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun decodificar(base64: String?): Bitmap? = try {
        if (base64.isNullOrBlank()) null
        else Base64.decode(base64, Base64.DEFAULT).let { bytes ->
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    } catch (_: IllegalArgumentException) {
        null
    }
}

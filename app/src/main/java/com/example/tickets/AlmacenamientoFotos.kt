package com.example.tickets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.util.UUID

data class FotoCapturada(
    val archivoJpeg: File,
    val previewBitmap: Bitmap,
)

fun crearArchivoFotoTemporal(contexto: Context): Pair<File, Uri> {
    val carpeta = File(contexto.cacheDir, "fotos_tickets")
    if (!carpeta.exists() && !carpeta.mkdirs()) {
        throw IOException("No se pudo crear la carpeta temporal de fotografías")
    }
    val archivo = File(carpeta, "ticket_${UUID.randomUUID()}.jpg")
    val uri = FileProvider.getUriForFile(
        contexto,
        "${contexto.packageName}.fileprovider",
        archivo,
    )
    return archivo to uri
}

fun guardarFotoPendiente(contexto: Context, archivoOrigen: File): File {
    val carpeta = File(contexto.filesDir, "fotos_pendientes")
    if (!carpeta.exists() && !carpeta.mkdirs()) {
        throw IOException("No se pudo crear la carpeta de fotografías pendientes")
    }
    val destino = File(carpeta, "pendiente_${UUID.randomUUID()}.jpg")
    archivoOrigen.copyTo(destino, overwrite = true)
    archivoOrigen.delete()
    return destino
}

fun prepararFotoParaSubida(archivoOrigen: File, maxDimension: Int = 1600): FotoCapturada {
    val opcionesBounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeFile(archivoOrigen.absolutePath, opcionesBounds)

    var sampleSize = 1
    val maxLado = maxOf(opcionesBounds.outWidth, opcionesBounds.outHeight)
    while (maxLado / sampleSize > maxDimension) {
        sampleSize *= 2
    }

    val opcionesDecode = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
    }
    val bitmapBase = BitmapFactory.decodeFile(archivoOrigen.absolutePath, opcionesDecode)
        ?: throw IOException("No se pudo leer la fotografía capturada")

    val bitmapOrientado = rotarSegunExif(archivoOrigen, bitmapBase)

    val archivoSalida = File(archivoOrigen.parentFile, "upload_${archivoOrigen.name}")
    archivoSalida.outputStream().use { salida ->
        if (!bitmapOrientado.compress(Bitmap.CompressFormat.JPEG, 85, salida)) {
            throw IOException("No se pudo comprimir la fotografía")
        }
    }

    return FotoCapturada(
        archivoJpeg = archivoSalida,
        previewBitmap = bitmapOrientado,
    )
}

private fun rotarSegunExif(archivo: File, bitmap: Bitmap): Bitmap {
    val orientacion = ExifInterface(archivo.absolutePath).getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL,
    )
    val grados = when (orientacion) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (grados == 0f) return bitmap

    val matriz = Matrix().apply { postRotate(grados) }
    val rotado = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
    if (rotado != bitmap) {
        bitmap.recycle()
    }
    return rotado
}

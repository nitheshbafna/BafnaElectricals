package com.stockflow.app.ocr

import android.annotation.SuppressLint
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * On-device text recognition. The bundled ML Kit model ships inside the APK, so scanning works
 * with no network and no Play Services download.
 */
object TextScanner {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    @SuppressLint("UnsafeOptInUsageError")
    suspend fun recognize(proxy: ImageProxy): String {
        val media = proxy.image ?: run {
            proxy.close()
            return ""
        }
        val input = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
        return try {
            suspendCoroutine { continuation ->
                recognizer.process(input)
                    .addOnSuccessListener { continuation.resume(it.text) }
                    .addOnFailureListener { continuation.resumeWithException(it) }
            }
        } finally {
            proxy.close()
        }
    }
}

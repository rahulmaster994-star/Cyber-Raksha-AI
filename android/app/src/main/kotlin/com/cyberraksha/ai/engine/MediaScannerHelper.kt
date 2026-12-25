package com.cyberraksha.ai.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/**
 * Unbundled Google Play Services ML Kit helper for:
 * 1. Screenshot OCR text extraction -> UnifiedRiskEngine
 * 2. Gallery / Camera QR decoding -> UpiQrChecker
 */
object MediaScannerHelper {

    fun scanImageForText(
        context: Context,
        imageUri: Uri,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        runCatching {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    onResult(visionText.text ?: "")
                }
                .addOnFailureListener { e ->
                    recognizer.close()
                    onError(e.message ?: "OCR failed (ensure Google Play Services is available).")
                }
        }.onFailure { e ->
            onError(e.message ?: "Failed to load selected image.")
        }
    }

    fun scanImageForQr(
        context: Context,
        imageUri: Uri,
        onResult: (String?) -> Unit,
        onError: (String) -> Unit
    ) {
        runCatching {
            val image = InputImage.fromFilePath(context, imageUri)
            processQrImage(image, onResult, onError)
        }.onFailure { e ->
            onError(e.message ?: "Failed to load QR image.")
        }
    }

    fun scanBitmapForQr(
        bitmap: Bitmap,
        onResult: (String?) -> Unit,
        onError: (String) -> Unit
    ) {
        runCatching {
            val image = InputImage.fromBitmap(bitmap, 0)
            processQrImage(image, onResult, onError)
        }.onFailure { e ->
            onError(e.message ?: "Failed to read camera frame.")
        }
    }

    private fun processQrImage(
        image: InputImage,
        onResult: (String?) -> Unit,
        onError: (String) -> Unit
    ) {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        val scanner = BarcodeScanning.getClient(options)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                scanner.close()
                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                onResult(raw)
            }
            .addOnFailureListener { e ->
                scanner.close()
                onError(e.message ?: "QR scan failed (ensure Google Play Services is available).")
            }
    }
}

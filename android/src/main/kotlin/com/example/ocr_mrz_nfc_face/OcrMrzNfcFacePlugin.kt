package com.example.ocr_mrz_nfc_face

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.nfc.NfcAdapter
import android.util.Log
import com.example.ocr_mrz_nfc_face.config.ScanConfig
import com.example.ocr_mrz_nfc_face.mrz.MrzParser
import com.example.ocr_mrz_nfc_face.ocr.OcrParser
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.flutter.embedding.engine.plugins.FlutterPlugin
import kotlinx.coroutines.CompletableDeferred
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

/** OcrMrzNfcFacePlugin */
class OcrMrzNfcFacePlugin :
    FlutterPlugin,
    OcrMrzNfcFacePluginApi {
    private lateinit var context: Context
    private var activity: Activity? = null
//    private var pendingResult: Result? = null
    private var pendingResult: CompletableDeferred<Map<String?, Any?>?>? = null
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val scanner = BarcodeScanning.getClient()
    private var nfcAdapter: NfcAdapter? = null

    companion object {
        const val MRZ_SCANNER_REQUEST_CODE = 2002
        const val NFC_SCANNER_REQUEST_CODE = 2003
    }

    override fun onAttachedToEngine(flutterPluginBinding: FlutterPlugin.FlutterPluginBinding) {
        context = flutterPluginBinding.applicationContext
        OcrMrzNfcFacePluginApi.setUp(flutterPluginBinding.binaryMessenger, this)
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        OcrMrzNfcFacePluginApi.setUp(binding.binaryMessenger, null)
    }

    override fun parseMrz(text: String): Map<String?, Any?>? {
        if (text.isEmpty()) {
            return null
        }
        val mrzResult = MrzParser.parse(text)
        return mrzResult?.toMap()
    }

    override fun parseMrzLines(lines: List<String>): Map<String?, Any?>? {
        if (lines.isEmpty()) {
            return null
        }
        val mrzResult = MrzParser.parseLines(lines)
        return mrzResult?.toMap()
    }

    override suspend fun parseMrzFromBytes(bytes: ByteArray): Map<String?, Any?>? {
        if (bytes.isEmpty()) {
            Log.e("INVALID_ARGUMENT", "Bytes parameter is required", null)
            return null
        }
        try {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap == null) {
                Log.e("IMAGE_LOAD_FAILED", "Could not decode image bytes", null)
                return null
            }
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val result = Tasks.await(recognizer.process(inputImage))
            if (result != null && result.text.isNotEmpty()) {
                val mrzResult = MrzParser.parse(result.text)
                return mrzResult?.toMap()
            }
        } catch (e: Exception) {
            Log.e("IMAGE_LOAD_FAILED", "Failed to load image: ${e.message}", null)
        }
        return null
    }

    override suspend fun parseMrzFromImage(path: String): Map<String?, Any?>? {
        if (path.isEmpty()) {
            return null
        }
        val file = File(path)
        if (!file.exists()) {
            return null
        }

        try {
            val inputImage = InputImage.fromFilePath(context, Uri.fromFile(file))
            val result = Tasks.await(recognizer.process(inputImage))
            if (result != null && result.text.isNotEmpty()) {
                val mrzResult = MrzParser.parse(result.text)
                return mrzResult?.toMap()
            }
        } catch (e: Exception) {
            Log.e("IMAGE_LOAD_FAILED", "Failed to load image: ${e.message}", null)
        }
        return null
    }

    override suspend fun parseOcrFromBytes(bytes: ByteArray): Map<String?, Any?>? {
        if (bytes.isEmpty()) {
            throw FlutterError("INVALID_ARGUMENT", "Bytes parameter is required", null)
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw FlutterError("IMAGE_LOAD_FAILED", "Could not decode image bytes", null)

        return processOcrImage(InputImage.fromBitmap(bitmap, 0))
    }

    override suspend fun parseOcrFromImage(path: String): Map<String?, Any?>? {
        if (path.isEmpty()) {
            throw FlutterError("INVALID_ARGUMENT", "Image path is required", null)
        }
        val file = File(path)
        if (!file.exists()) {
            throw FlutterError("FILE_NOT_FOUND", "File does not exist: $path", null)
        }
        val inputImage = try {
            InputImage.fromFilePath(context, Uri.fromFile(file))
        } catch (e: Exception) {
            throw FlutterError("IMAGE_LOAD_FAILED", "Failed to load image: ${e.message}", null)
        }
        return processOcrImage(inputImage)
    }

    private fun processOcrImage(image: InputImage): Map<String?, Any?>? =
        try {
            val result = Tasks.await(scanner.process(image))
            if (result != null && result.isNotEmpty()) {
                val ocr = OcrParser.parse(result.firstNotNullOfOrNull { it.rawValue })
                return ocr?.toMap()
            } else {
                throw FlutterError("PROCESSING_FAILED", "ML Kit failed to process image", null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw FlutterError("PROCESSING_FAILED", "ML Kit failed to process image: ${e.message}", null)
        }

    override suspend fun openCamera(data: Map<String?, Any?>?): Map<String?, Any?>? {
        val currentActivity = activity ?: throw FlutterError(
            "NO_ACTIVITY", "Plugin requires a foreground activity to start camera scanner", null
        )
        val intent = Intent(currentActivity, MrzScannerActivity::class.java).apply {
            putExtra(MrzScannerActivity.EXTRA_MRZ_INPUT, ScanConfig.fromMap(data))
        }
        return awaitScan { currentActivity.startActivityForResult(intent, MRZ_SCANNER_REQUEST_CODE) }
    }

    override fun closeCamera(): Boolean {
        MrzScannerActivity.closeScanner()
        finishPendingScan()
        return true
    }

    override fun isNfcSupported(): Boolean = nfcAdapter != null

    override fun isNfcEnabled(): Boolean = nfcAdapter?.isEnabled == true

    override suspend fun startScanNfc(
        docNumber: String,
        birthDate: String,
        expiryDate: String
    ): Map<String?, Any?>? {
        val currentActivity = activity ?: throw FlutterError(
            "NO_ACTIVITY", "Plugin requires a foreground activity to scan NFC", null
        )
        if (!isNfcEnabled()) {
            throw FlutterError("NFC_DISABLED", "NFC is not supported or not enabled", null)
        }
        val intent = Intent(currentActivity, NfcScannerActivity::class.java).apply {
            putExtra(NfcScannerActivity.EXTRA_DOC_NUMBER, docNumber)
            putExtra(NfcScannerActivity.EXTRA_BIRTH_DATE, birthDate)
            putExtra(NfcScannerActivity.EXTRA_EXPIRY_DATE, expiryDate)
        }
        return awaitScan { currentActivity.startActivityForResult(intent, NFC_SCANNER_REQUEST_CODE) }
    }

    override fun stopScanNfc(): Boolean {
        finishPendingScan()
        return true
    }

    private suspend fun awaitScan(launch: () -> Unit): Map<String?, Any?>? {
        if (pendingResult?.isActive == true) {
            throw FlutterError("SCAN_IN_PROGRESS", "A scan operation is already in progress", null)
        }
        val deferred = CompletableDeferred<Map<String?, Any?>?>()
        pendingResult = deferred
        return try {
            launch()
            deferred.await()
        } finally {
            if (pendingResult === deferred) pendingResult = null
        }
    }

    private fun finishPendingScan() {
        pendingResult?.complete(null)
        pendingResult = null
    }
}

package com.example.ocr_mrz_nfc_face

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.ocr_mrz_nfc_face.mrz.MrzParser
import com.example.ocr_mrz_nfc_face.mrz.MrzResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import androidx.core.graphics.toColorInt
import com.example.ocr_mrz_nfc_face.config.MrzConfig

class MrzScannerActivity : AppCompatActivity() {

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var previewView: PreviewView
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val isScanned = AtomicBoolean(false)

    companion object {
        const val CAMERA_PERMISSION_REQUEST_CODE = 1001
        const val EXTRA_MRZ_RESULT = "extra_mrz_result"
        const val EXTRA_MRZ_INPUT = "extra_mrz_input"
        val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)

        @Volatile
        private var activeActivity: MrzScannerActivity? = null

        fun closeScanner() {
            activeActivity?.let {
                it.setResult(RESULT_CANCELED)
                it.finish()
            }
            activeActivity = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        activeActivity = this

        val mrzConfig = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_MRZ_INPUT, MrzConfig::class.java) ?: MrzConfig()
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(EXTRA_MRZ_INPUT) as? MrzConfig ?: MrzConfig()
        }

        val rootLayout = FrameLayout(this)

        previewView = PreviewView(this)
        rootLayout.addView(previewView)

        val overlayView = MrzOverlayView(this, mrzConfig = mrzConfig)
        rootLayout.addView(overlayView)

        setContentView(rootLayout)

        cameraExecutor = Executors.newSingleThreadExecutor()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this, REQUIRED_PERMISSIONS, CAMERA_PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor, MrzImageAnalyzer())
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageAnalyzer
                )
            } catch (exc: Exception) {
                Toast.makeText(this, "Không thể khởi tạo Camera: ${exc.message}", Toast.LENGTH_SHORT).show()
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private inner class MrzImageAnalyzer : ImageAnalysis.Analyzer {

        @OptIn(ExperimentalGetImage::class)
        override fun analyze(imageProxy: ImageProxy) {
            if (isScanned.get()) {
                imageProxy.close()
                return
            }

            val mediaImage = imageProxy.image
            if (mediaImage != null) {
                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val mrzResult = MrzParser.parse(visionText.text)
                        if (mrzResult != null && (mrzResult.isValid || mrzResult.documentNumber.isNotEmpty())) {
                            if (isScanned.compareAndSet(false, true)) {
                                triggerVibration()
                                onMrzDetected(mrzResult)
                            }
                        }
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            } else {
                imageProxy.close()
            }
        }
    }

    private fun onMrzDetected(mrzResult: MrzResult) {
        val intent = Intent().apply {
            putExtra(EXTRA_MRZ_RESULT, HashMap(mrzResult.toMap()))
        }
        setResult(RESULT_OK, intent)
        finish()
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration() {
        val vibrator = getSystemService(VIBRATOR_SERVICE) as? Vibrator
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator.vibrate(100)
            }
        }
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all { permission ->
        ContextCompat.checkSelfPermission(baseContext, permission) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (allPermissionsGranted()) {
                startCamera()
            } else {
                Toast.makeText(this, "Quyền truy cập Camera bị từ chối", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (activeActivity == this) {
            activeActivity = null
        }
        cameraExecutor.shutdown()
        recognizer.close()
    }
}

/**
 * Custom overlay view for Card frame
 */
class MrzOverlayView @JvmOverloads constructor(
    context: Context,
    private val mrzConfig: MrzConfig = MrzConfig()
) : View(context) {

    private val maskPaint = Paint().apply {
        val colorHex = mrzConfig.maskBackgroundColor ?: "#80000000"
        color = parseColorSafely(colorHex, "#80000000")
        style = Paint.Style.FILL
    }

    private val framePaint = Paint().apply {
        val colorHex = mrzConfig.borderColor ?: "#00E676"
        color = parseColorSafely(colorHex, "#00E676")
        style = Paint.Style.STROKE
        strokeWidth = mrzConfig.borderWidth ?: 6f
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        val colorHex = mrzConfig.textColor ?: "#FFFFFF"
        color = parseColorSafely(colorHex, "#FFFFFF")
        textSize = 42f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val cardRect = RectF()

    private fun parseColorSafely(hexString: String, defaultHex: String): Int {
        return try {
            hexString.toColorInt()
        } catch (_: Exception) {
            defaultHex.toColorInt()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()

        if (width == 0f || height == 0f) return

        // Calculate card bounding box (approx 1.58 ratio - ID-1 card format)
        val cardWidth = width * 0.85f
        val cardHeight = cardWidth / 1.58f

        val left = (width - cardWidth) / 2f
        val top = (height - cardHeight) / 2f
        val right = left + cardWidth
        val bottom = top + cardHeight

        cardRect.set(left, top, right, bottom)

        val cornerRadius = mrzConfig.borderRadius ?: 24f

        // Draw dim background
        val path = Path().apply {
            addRect(0f, 0f, width, height, Path.Direction.CW)
            addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CCW)
        }
        canvas.drawPath(path, maskPaint)

        // Draw card frame border
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, framePaint)

        // Draw guide text
        canvas.drawText(
            mrzConfig.title,
            width / 2f,
            top - 40f,
            textPaint
        )
    }
}

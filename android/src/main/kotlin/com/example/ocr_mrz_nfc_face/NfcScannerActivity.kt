package com.example.ocr_mrz_nfc_face

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Color
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.ocr_mrz_nfc_face.nfc.NfcReader
import java.util.concurrent.Executors
import androidx.core.graphics.toColorInt

class NfcScannerActivity : AppCompatActivity() {

    private var nfcAdapter: NfcAdapter? = null
    private var pendingIntent: PendingIntent? = null

    private var docNumber: String = ""
    private var birthDate: String = ""
    private var expiryDate: String = ""

    private val executor = Executors.newSingleThreadExecutor()

    companion object {
        const val EXTRA_DOC_NUMBER = "extra_doc_number"
        const val EXTRA_BIRTH_DATE = "extra_birth_date"
        const val EXTRA_EXPIRY_DATE = "extra_expiry_date"
        const val EXTRA_NFC_RESULT = "extra_nfc_result"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        docNumber = intent.getStringExtra(EXTRA_DOC_NUMBER) ?: ""
        birthDate = intent.getStringExtra(EXTRA_BIRTH_DATE) ?: ""
        expiryDate = intent.getStringExtra(EXTRA_EXPIRY_DATE) ?: ""

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        if (nfcAdapter == null) {
            Toast.makeText(this, "Thiết bị không hỗ trợ NFC", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            flag
        )

        val rootLayout = FrameLayout(this).apply {
            setBackgroundColor("#121212".toColorInt())
        }

        val instructionText = TextView(this).apply {
            text = "Chạm mặt sau thẻ CCCD / Hộ chiếu vào vị trí đầu đọc NFC"
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(48, 0, 48, 0)
        }
        val textParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER
        }
        rootLayout.addView(instructionText, textParams)

        val closeButton = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setOnClickListener {
                setResult(RESULT_CANCELED)
                finish()
            }
        }
        val closeParams = FrameLayout.LayoutParams(120, 120).apply {
            setMargins(64, 64, 0, 0)
        }
        rootLayout.addView(closeButton, closeParams)

        setContentView(rootLayout)

        resolveIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableForegroundDispatch(this, pendingIntent, null, null)
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        resolveIntent(intent)
    }

    private fun resolveIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (NfcAdapter.ACTION_TECH_DISCOVERED == action
            || NfcAdapter.ACTION_NDEF_DISCOVERED == action
        ) {
            val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG) as Tag?
            }

            if (tag != null) {
                readNfcChip(tag)
            }
        }
    }

    private fun readNfcChip(tag: Tag) {
        executor.execute {
            val nfcResult = NfcReader.readPassportTag(tag, docNumber, birthDate, expiryDate)
            runOnUiThread {
                if (nfcResult.isSuccess) {
//                    triggerVibration()
                    val resultIntent = Intent().apply {
                        putExtra(EXTRA_NFC_RESULT, HashMap(nfcResult.toMap()))
                    }
                    setResult(RESULT_OK, resultIntent)
                    finish()
                } else {
                    Toast.makeText(this, nfcResult.error ?: "Lỗi đọc thẻ NFC", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

//    @Suppress("DEPRECATION")
//    private fun triggerVibration() {
//        val vibrator = getSystemService(VIBRATOR_SERVICE) as? Vibrator
//        if (vibrator?.hasVibrator() == true) {
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
//            } else {
//                vibrator.vibrate(100)
//            }
//        }
//    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}

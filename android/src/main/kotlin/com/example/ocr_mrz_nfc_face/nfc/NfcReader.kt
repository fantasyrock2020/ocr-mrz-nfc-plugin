package com.example.ocr_mrz_nfc_face.nfc

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.util.Base64
import org.jmrtd.BACKey
import org.jmrtd.PassportService
import org.jmrtd.lds.CardAccessFile
import org.jmrtd.lds.PACEInfo
import org.jmrtd.lds.icao.DG1File
import org.jmrtd.lds.icao.DG2File
import org.jmrtd.lds.iso19794.FaceImageInfo
import net.sf.scuba.smartcards.CardService
import java.io.ByteArrayOutputStream
import java.io.InputStream

data class NfcResult(
    val documentNumber: String = "",
    val birthDate: String = "",
    val expiryDate: String = "",
    val surname: String = "",
    val givenNames: String = "",
    val nationality: String = "",
    val sex: String = "",
    val faceImageBase64: String? = null,
    val isSuccess: Boolean = false,
    val error: String? = null
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "documentNumber" to documentNumber,
            "birthDate" to birthDate,
            "expiryDate" to expiryDate,
            "surname" to surname,
            "givenNames" to givenNames,
            "nationality" to nationality,
            "sex" to sex,
            "faceImageBase64" to faceImageBase64,
            "isSuccess" to isSuccess,
            "error" to error
        )
    }
}

object NfcReader {

    fun readPassportTag(
        tag: Tag,
        documentNumber: String,
        birthDate: String,
        expiryDate: String
    ): NfcResult {
        val isoDep = IsoDep.get(tag) ?: return NfcResult(error = "Không hỗ trợ IsoDep công nghệ NFC")

        try {
            isoDep.timeout = 10000
            val cardService = CardService.getInstance(isoDep)
            val passportService = PassportService(
                cardService,
                PassportService.NORMAL_MAX_TRANCEIVE_LENGTH,
                224,
                false,
                false
            )

            passportService.open()

            var paceSucceeded = false
            try {
                @Suppress("DEPRECATION")
                val cardAccessFile = CardAccessFile(passportService.getInputStream(PassportService.EF_CARD_ACCESS))
                val securityInfos = cardAccessFile.securityInfos
                for (securityInfo in securityInfos) {
                    if (securityInfo is PACEInfo) {
                        val paceKey = BACKey(documentNumber, birthDate, expiryDate)
                        @Suppress("DEPRECATION")
                        passportService.doPACE(
                            paceKey,
                            securityInfo.objectIdentifier,
                            PACEInfo.toParameterSpec(securityInfo.parameterId)
                        )
                        paceSucceeded = true
                        break
                    }
                }
            } catch (_: Exception) {
                // PACE unsupported or failed, fallback to BAC
            }

            passportService.sendSelectApplet(false)

            if (!paceSucceeded) {
                val bacKey = BACKey(documentNumber, birthDate, expiryDate)
                passportService.doBAC(bacKey)
            }

            // Read DG1 (Personal Info)
            var surname = ""
            var givenNames = ""
            var docNum = documentNumber
            var dob = birthDate
            var doe = expiryDate
            var sex = ""
            var nationality = ""

            try {
                @Suppress("DEPRECATION")
                val dg1In: InputStream = passportService.getInputStream(PassportService.EF_DG1)
                val dg1File = DG1File(dg1In)
                val mrzInfo = dg1File.mrzInfo

                surname = mrzInfo.secondaryIdentifier.replace("<", " ").trim()
                givenNames = mrzInfo.primaryIdentifier.replace("<", " ").trim()
                docNum = mrzInfo.documentNumber
                dob = mrzInfo.dateOfBirth
                doe = mrzInfo.dateOfExpiry
                sex = mrzInfo.gender.toString()
                nationality = mrzInfo.nationality
            } catch (_: Exception) {
                // Ignore DG1 read failure
            }

            // Read DG2 (Face Image)
            var faceImageBase64: String? = null
            try {
                @Suppress("DEPRECATION")
                val dg2In: InputStream = passportService.getInputStream(PassportService.EF_DG2)
                val dg2File = DG2File(dg2In)
                val faceInfos = dg2File.faceInfos
                if (faceInfos.isNotEmpty()) {
                    val faceImageInfos = faceInfos[0].faceImageInfos
                    if (faceImageInfos.isNotEmpty()) {
                        val faceImageInfo = faceImageInfos[0]
                        val imageBytes = readFaceImageBytes(faceImageInfo)
                        if (imageBytes != null) {
                            faceImageBase64 = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore DG2 read failure
            }

            return NfcResult(
                documentNumber = docNum,
                birthDate = dob,
                expiryDate = doe,
                surname = surname,
                givenNames = givenNames,
                nationality = nationality,
                sex = sex,
                faceImageBase64 = faceImageBase64,
                isSuccess = true
            )

        } catch (e: Exception) {
            return NfcResult(
                error = "Lỗi đọc thẻ NFC: ${e.message}"
            )
        } finally {
            try {
                isoDep.close()
            } catch (_: Exception) {}
        }
    }

    private fun readFaceImageBytes(faceImageInfo: FaceImageInfo): ByteArray? {
        val inputStream = faceImageInfo.imageInputStream
        val bytes = inputStream.readBytes()
        if (bytes.isEmpty()) return null

        return try {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap != null) {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                baos.toByteArray()
            } else {
                bytes
            }
        } catch (_: Exception) {
            bytes
        }
    }
}

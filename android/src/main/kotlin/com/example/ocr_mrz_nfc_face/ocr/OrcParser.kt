package com.example.ocr_mrz_nfc_face.ocr

data class OcrResult(
    val idNumber: String?,
    val oldIdNumber: String?,
    val fullName: String?,
    val dob: String?,
    val sex: String?,
    val address: String?,
    val issueDate: String?,
) {
    fun toMap(): Map<String?, Any?> {
        return mapOf(
            "idNumber" to idNumber,
            "oldIdNumber" to oldIdNumber,
            "fullName" to fullName,
            "dob" to dob,
            "sex" to sex,
            "address" to address,
            "issueDate" to issueDate
        )
    }
}

object OcrParser {
    fun parse(text: String?): OcrResult? {
        if (text == null) return null
        val p = text.split("|")
        if (p.size < 7) return null
        fun d(s: String) = if (s.length == 8) "${s.substring(0, 2)}/${s.substring(2, 4)}/${s.substring(4)}" else s
        return OcrResult(
            idNumber = p[0].trim(),
            oldIdNumber = p[1].trim().ifEmpty { null },
            fullName = p[2].trim(),
            dob = d(p[3].trim()),
            sex = p[4].trim(),
            address = p[5].trim(),
            issueDate = d(p[6].trim())
        )
    }
}

package com.example.ocr_mrz_nfc_face.config

import java.io.Serializable
import kotlin.collections.get

data class MrzConfig(
    var title: String = "Đặt thẻ CCCD / Hộ chiếu vào khung",
    var maskBackgroundColor: String? = null,
    var textColor: String? = null,
    var borderColor: String? = null,
    var borderRadius: Float? = null,
    var borderWidth: Float? = null
) : Serializable {
    companion object {
        fun fromMap(map: Map<*, *>?): MrzConfig {
            if (map == null) return MrzConfig()
            return MrzConfig(
                title = (map["title"] as? String) ?: "Đặt thẻ CCCD / Hộ chiếu vào khung",
                maskBackgroundColor = map["maskBackgroundColor"] as? String,
                textColor = map["textColor"] as? String,
                borderColor = map["borderColor"] as? String,
                borderRadius = (map["borderRadius"] as? Number)?.toFloat(),
                borderWidth = (map["borderWidth"] as? Number)?.toFloat()
            )
        }
    }
}

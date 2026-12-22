package com.example.ocr_mrz_nfc_face.config

import java.io.Serializable
import kotlin.collections.get

data class ScanConfig(
    var mrzConfig: MrzConfig? = null
) : Serializable {
    companion object {
        fun fromMap(map: Map<*, *>?): ScanConfig {
            if (map == null) return ScanConfig()
            return ScanConfig(
                mrzConfig = MrzConfig.fromMap(map["mrzConfig"] as? Map<*, *>),
            )
        }
    }
}

package com.example.ocr_mrz_nfc_face

import io.flutter.embedding.engine.plugins.FlutterPlugin

/** OcrMrzNfcFacePlugin */
class OcrMrzNfcFacePlugin :
    FlutterPlugin,
    OcrMrzNfcFacePluginApi {
    override fun onAttachedToEngine(flutterPluginBinding: FlutterPlugin.FlutterPluginBinding) {
        OcrMrzNfcFacePluginApi.setUp(flutterPluginBinding.binaryMessenger, this)
    }
    
    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        OcrMrzNfcFacePluginApi.setUp(binding.binaryMessenger, null)
    }
}

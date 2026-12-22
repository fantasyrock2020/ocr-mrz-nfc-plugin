import 'package:flutter/foundation.dart';

import 'ocr_mrz_nfc_face_platform_interface.dart';
import 'src/messages.g.dart';

/// An implementation of [OcrMrzNfcFacePlatform] that uses Pigeon, for
/// non-web platforms.
class PigeonOcrMrzNfcFace extends OcrMrzNfcFacePlatform {
  /// Creates a new plugin implementation instance.
  PigeonOcrMrzNfcFace({@visibleForTesting OcrMrzNfcFacePluginApi? api})
    : _hostApi = api ?? OcrMrzNfcFacePluginApi();

  final OcrMrzNfcFacePluginApi _hostApi;

  @override
  Future<Map<dynamic, dynamic>?> parseMrz(String text) async {
    return _hostApi.parseMrz(text);
  }

  @override
  Future<Map<dynamic, dynamic>?> parseMrzLines(List<String> lines) async {
    return _hostApi.parseMrzLines(lines);
  }

  /// Parse MRZ from encoded image bytes (JPEG/PNG)
  @override
  Future<Map<dynamic, dynamic>?> parseMrzFromBytes(Uint8List bytes) async {
    return _hostApi.parseMrzFromBytes(bytes);
  }

  @override
  Future<Map<dynamic, dynamic>?> parseMrzFromImage(String path) async {
    return _hostApi.parseMrzFromImage(path);
  }

  @override
  Future<Map<dynamic, dynamic>?> parseOcrFromBytes(Uint8List bytes) async {
    return _hostApi.parseOcrFromBytes(bytes);
  }

  @override
  Future<Map<dynamic, dynamic>?> parseOcrFromImage(String path) async {
    return _hostApi.parseOcrFromImage(path);
  }

  @override
  Future<Map<dynamic, dynamic>?> openCamera([
    Map<String, dynamic>? data,
  ]) async {
    return _hostApi.openCamera(data);
  }

  @override
  Future<bool> closeCamera() async {
    return _hostApi.closeCamera();
  }

  @override
  Future<bool> isNfcSupported() async {
    return _hostApi.isNfcSupported();
  }

  @override
  Future<bool> isNfcEnabled() async {
    return _hostApi.isNfcEnabled();
  }

  @override
  Future<Map<dynamic, dynamic>?> startScanNfc({
    required String docNumber,
    required String birthDate,
    required String expiryDate,
  }) async {
    return _hostApi.startScanNfc(
      docNumber: docNumber,
      birthDate: birthDate,
      expiryDate: expiryDate,
    );
  }

  @override
  Future<bool> stopScanNfc() async {
    return _hostApi.stopScanNfc();
  }
}

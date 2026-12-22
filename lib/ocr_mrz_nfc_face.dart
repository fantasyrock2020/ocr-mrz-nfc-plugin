import 'dart:typed_data';

import 'config/scan_config.dart';
import 'mrz/mrz_result.dart';
import 'nfc/nfc_result.dart';
import 'ocr/ocr_result.dart';
import 'ocr_mrz_nfc_face_platform_interface.dart';

export 'ocr/ocr_result.dart';
export 'config/scan_config.dart';
export 'mrz/mrz_result.dart';
export 'nfc/nfc_result.dart';

class OcrMrzNfcFace {
  /// Parses raw MRZ text block into an [MrzResult].
  Future<MrzResult?> parseMrz(String text) async {
    final map = await OcrMrzNfcFacePlatform.instance.parseMrz(text);
    if (map == null) return null;
    return MrzResult.fromMap(map);
  }

  /// Parses a list of MRZ text lines into an [MrzResult].
  Future<MrzResult?> parseMrzLines(List<String> lines) async {
    final map = await OcrMrzNfcFacePlatform.instance.parseMrzLines(lines);
    if (map == null) return null;
    return MrzResult.fromMap(map);
  }

  /// Parse MRZ from encoded image bytes (JPEG/PNG)
  Future<MrzResult?> parseMrzFromBytes(Uint8List bytes) async {
    final map = await OcrMrzNfcFacePlatform.instance.parseMrzFromBytes(bytes);
    if (map == null) return null;
    return MrzResult.fromMap(map);
  }

  /// Scans an image file using ML Kit Text Recognition and parses any MRZ found.
  Future<MrzResult?> parseMrzFromImage(String path) async {
    final map = await OcrMrzNfcFacePlatform.instance.parseMrzFromImage(path);
    if (map == null) return null;
    return MrzResult.fromMap(map);
  }

  /// OCR parse front side of ID card / CCCD from bytes.
  Future<OcrResult?> parseOcrFromBytes(Uint8List bytes) async {
    final map = await OcrMrzNfcFacePlatform.instance.parseOcrFromBytes(bytes);
    if (map == null) return null;
    return OcrResult.fromMap(map);
  }

  /// OCR parse front side of ID card / CCCD from image path.
  Future<OcrResult?> parseOcrFromImage(String path) async {
    final map = await OcrMrzNfcFacePlatform.instance.parseOcrFromImage(path);
    if (map == null) return null;
    return OcrResult.fromMap(map);
  }

  /// Open camera to scan with optional customization via [data].
  Future<MrzResult?> openCamera([ScanConfig? data]) async {
    final map = await OcrMrzNfcFacePlatform.instance.openCamera(data?.toMap());
    if (map == null) return null;
    return MrzResult.fromMap(map);
  }

  /// End camera to scan
  Future<void> closeCamera() async {
    await OcrMrzNfcFacePlatform.instance.closeCamera();
  }

  /// Check if device supports NFC
  Future<bool> isNfcSupported() {
    return OcrMrzNfcFacePlatform.instance.isNfcSupported();
  }

  /// Check if NFC is enabled on device
  Future<bool> isNfcEnabled() {
    return OcrMrzNfcFacePlatform.instance.isNfcEnabled();
  }

  /// Start NFC chip scanning using MRZ credentials
  Future<NfcResult?> startScanNfc({
    required String docNumber,
    required String birthDate,
    required String expiryDate,
  }) async {
    final map = await OcrMrzNfcFacePlatform.instance.startScanNfc(
      docNumber: docNumber,
      birthDate: birthDate,
      expiryDate: expiryDate,
    );
    if (map == null) return null;
    return NfcResult.fromMap(map);
  }

  /// Stop active NFC scanning
  Future<bool> stopScanNfc() {
    return OcrMrzNfcFacePlatform.instance.stopScanNfc();
  }
}

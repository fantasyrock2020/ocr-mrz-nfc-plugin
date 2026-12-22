import 'dart:typed_data';

import 'package:plugin_platform_interface/plugin_platform_interface.dart';

import 'ocr_mrz_nfc_face_pigeon.dart';

abstract class OcrMrzNfcFacePlatform extends PlatformInterface {
  /// Constructs a OcrMrzNfcFacePlatform.
  OcrMrzNfcFacePlatform() : super(token: _token);

  static final Object _token = Object();

  static OcrMrzNfcFacePlatform _instance = PigeonOcrMrzNfcFace();

  /// The instance of [OcrMrzNfcFacePlatform] to use.
  ///
  /// Defaults to [PigeonOcrMrzNfcFace].
  static OcrMrzNfcFacePlatform get instance => _instance;

  /// Platform-specific implementations should set this with their own
  /// platform-specific class that extends [OcrMrzNfcFacePlatform] when
  /// they register themselves.
  static set instance(OcrMrzNfcFacePlatform instance) {
    PlatformInterface.verifyToken(instance, _token);
    _instance = instance;
  }

  Future<Map<dynamic, dynamic>?> parseMrz(String text) {
    throw UnimplementedError('parseMrz() has not been implemented.');
  }

  Future<Map<dynamic, dynamic>?> parseMrzLines(List<String> lines) {
    throw UnimplementedError('parseMrzLines() has not been implemented.');
  }

  Future<Map<dynamic, dynamic>?> parseMrzFromBytes(Uint8List bytes) async {
    throw UnimplementedError('parseMrzFromBytes() has not been implemented.');
  }

  Future<Map<dynamic, dynamic>?> parseMrzFromImage(String path) {
    throw UnimplementedError('parseMrzFromImage() has not been implemented.');
  }

  Future<Map<dynamic, dynamic>?> parseOcrFromBytes(Uint8List bytes) {
    throw UnimplementedError('parseOcrFromBytes() has not been implemented.');
  }

  Future<Map<dynamic, dynamic>?> parseOcrFromImage(String path) {
    throw UnimplementedError('parseOcrFromImage() has not been implemented.');
  }

  Future<Map<dynamic, dynamic>?> openCamera([Map<String, dynamic>? data]) {
    throw UnimplementedError('openCamera() has not been implemented.');
  }

  Future<bool> closeCamera() {
    throw UnimplementedError('closeCamera() has not been implemented.');
  }

  Future<bool> isNfcSupported() {
    throw UnimplementedError('isNfcSupported() has not been implemented.');
  }

  Future<bool> isNfcEnabled() {
    throw UnimplementedError('isNfcEnabled() has not been implemented.');
  }

  Future<Map<dynamic, dynamic>?> startScanNfc({
    required String docNumber,
    required String birthDate,
    required String expiryDate,
  }) {
    throw UnimplementedError('startScanNfc() has not been implemented.');
  }

  Future<bool> stopScanNfc() {
    throw UnimplementedError('stopScanNfc() has not been implemented.');
  }
}

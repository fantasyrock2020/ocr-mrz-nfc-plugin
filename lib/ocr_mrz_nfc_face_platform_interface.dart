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

  Future<String?> getPlatformVersion() {
    throw UnimplementedError('platformVersion() has not been implemented.');
  }
}

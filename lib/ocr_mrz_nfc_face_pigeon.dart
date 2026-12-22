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
  Future<String?> getPlatformVersion() async {
    return _hostApi.getPlatformVersion();
  }
}

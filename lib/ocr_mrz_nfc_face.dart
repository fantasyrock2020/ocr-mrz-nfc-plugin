
import 'ocr_mrz_nfc_face_platform_interface.dart';

class OcrMrzNfcFace {
  Future<String?> getPlatformVersion() {
    return OcrMrzNfcFacePlatform.instance.getPlatformVersion();
  }
}

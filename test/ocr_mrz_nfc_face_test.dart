import 'package:flutter_test/flutter_test.dart';
import 'package:ocr_mrz_nfc_face/ocr_mrz_nfc_face.dart';
import 'package:ocr_mrz_nfc_face/ocr_mrz_nfc_face_pigeon.dart';
import 'package:ocr_mrz_nfc_face/ocr_mrz_nfc_face_platform_interface.dart';
import 'package:plugin_platform_interface/plugin_platform_interface.dart';

class MockOcrMrzNfcFacePlatform
    with MockPlatformInterfaceMixin
    implements OcrMrzNfcFacePlatform {
  @override
  Future<String?> getPlatformVersion() => Future.value('42');
}

void main() {
  final initialPlatform = OcrMrzNfcFacePlatform.instance;

  test('PigeonOcrMrzNfcFace is the default instance', () {
    expect(initialPlatform, isInstanceOf<PigeonOcrMrzNfcFace>());
  });

  test('getPlatformVersion', () async {
    OcrMrzNfcFace ocrMrzNfcFacePlugin = OcrMrzNfcFace();
    MockOcrMrzNfcFacePlatform fakePlatform = MockOcrMrzNfcFacePlatform();
    OcrMrzNfcFacePlatform.instance = fakePlatform;

    expect(await ocrMrzNfcFacePlugin.getPlatformVersion(), '42');
  });
}

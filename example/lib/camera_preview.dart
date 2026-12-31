import 'package:material_ui/material_ui.dart';
import 'package:ocr_mrz_nfc_face/ocr_mrz_nfc_face.dart';

class CameraPreview extends StatefulWidget {
  const new({super.key});

  @override
  State<CameraPreview> createState() => _CameraPreviewState();
}

class _CameraPreviewState extends State<CameraPreview> {
  final _plugin = OcrMrzNfcFace();

  @override
  void initState() {
    super.initState();
    _plugin.openCamera(
      ScanConfig(
        mrzConfig: MrzConfig(
          maskBackgroundColor: Colors.white,
          borderColor: Colors.yellow,
          title: 'Scan MRZ',
          textColor: Colors.pink,
        ),
      ),
    );
  }
  
  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: const SizedBox.shrink(),
    );
  }

  @override
  void dispose() {
    super.dispose();
    _plugin.closeCamera();
  }
}
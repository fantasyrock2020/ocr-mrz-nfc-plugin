import 'package:image_picker/image_picker.dart';
import 'package:material_ui/material_ui.dart';

import 'dart:async';

import 'package:ocr_mrz_nfc_face/ocr_mrz_nfc_face.dart';
import 'package:ocr_mrz_nfc_face_example/camera_preview.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatefulWidget {
  const MyApp({super.key});

  @override
  State<MyApp> createState() => _MyAppState();
}

class _MyAppState extends State<MyApp> {
  final _plugin = OcrMrzNfcFace();
  final ImagePicker _picker = ImagePicker();
  MrzResult? _mrzResult;
  OcrResult? _ocrResult;
  bool _isNfcEnabled = false;

  @override
  void initState() {
    super.initState();
    _onDetectNfcEnabled();
  }

  Future<void> _onOpenCamera() async {
    Navigator.push(context, MaterialPageRoute(builder:(context) {
      return CameraPreview();
    },));
  }

  Future<void> _onPickBackImage() async {
    final image = await _picker.pickImage(source: ImageSource.gallery);
    if (image != null) {
      final result = await _plugin.parseMrzFromBytes(await image.readAsBytes());
      setState(() {
        _mrzResult = result;
      });
    }
  }

  Future<void> _onPickFrontImage() async {
    final image = await _picker.pickImage(source: ImageSource.gallery);
    if (image != null) {
      final result = await _plugin.parseOcrFromBytes(await image.readAsBytes());
      setState(() {
        _ocrResult = result;
      });
    }
  }

  Future<void> _onDetectNfcEnabled() async {
    final isEnabled = await _plugin.isNfcEnabled();
    setState(() {
      _isNfcEnabled = isEnabled;
    });
  }

  Future<void> _onStartScanNfc() async {
    if (!_isNfcEnabled) {
      debugPrint('NFC is not enabled');
      return;
    }
    final result = await _plugin.startScanNfc(
      docNumber: '123456789',
      birthDate: '19900101',
      expiryDate: '20300101',
    );
    debugPrint('NFC Scan Result: $result');
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      home: Scaffold(
        body: SafeArea(
          child: Padding(
            padding: const EdgeInsets.all(20.0),
            child: Column(
              spacing: 16,
              children: [
                FilledButton(
                  onPressed: _onOpenCamera,
                  child: Text('Open Camera'),
                ),
                Column(
                  children: [
                    Text('${_mrzResult ?? ''}'),
                    FilledButton(
                      onPressed: _onPickBackImage,
                      child: Text('Back'),
                    ),
                  ],
                ),
                Column(
                  children: [
                    Text('${_ocrResult ?? ''}'),
                    FilledButton(
                      onPressed: _onPickFrontImage,
                      child: Text('Front'),
                    ),
                  ],
                ),
                Column(
                  children: [
                    Text(''),
                    FilledButton(
                      onPressed: _onStartScanNfc,
                      child: Text('Scan NFC: $_isNfcEnabled'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

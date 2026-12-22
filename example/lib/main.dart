import 'package:image_picker/image_picker.dart';
import 'package:material_ui/material_ui.dart';

import 'dart:async';

import 'package:ocr_mrz_nfc_face/ocr_mrz_nfc_face.dart';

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

  @override
  void initState() {
    super.initState();
    // _plugin.openCamera(
    //   ScanConfig(
    //     mrzConfig: MrzConfig(
    //       maskBackgroundColor: Colors.white,
    //       borderColor: Colors.yellow,
    //       title: 'Scan MRZ',
    //       textColor: Colors.pink,
    //     ),
    //   ),
    // );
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
              ],
            ),
          ),
        ),
      ),
    );
  }
}

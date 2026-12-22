import 'mrz_config.dart';

export 'mrz_config.dart';

class ScanConfig {
  final MrzConfig? mrzConfig;

  const ScanConfig({this.mrzConfig});

  Map<String, dynamic> toMap() {
    return {'mrzConfig': mrzConfig?.toMap()};
  }
}

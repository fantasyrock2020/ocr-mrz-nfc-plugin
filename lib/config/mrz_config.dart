import 'dart:ui' show Color;

import '../extensions/color_extension.dart';

class MrzConfig {
  final String title;
  final Color? maskBackgroundColor;
  final Color? textColor;
  final Color? borderColor;
  final double? borderRadius;
  final double? borderWidth;

  const MrzConfig({
    this.title = 'Đặt thẻ CCCD / Hộ chiếu vào khung',
    this.maskBackgroundColor,
    this.textColor,
    this.borderColor,
    this.borderRadius,
    this.borderWidth,
  });

  Map<String, dynamic> toMap() {
    return {
      'title': title,
      'maskBackgroundColor': maskBackgroundColor.toHex(),
      'textColor': textColor.toHex(),
      'borderColor': borderColor.toHex(),
      'borderRadius': borderRadius,
      'borderWidth': borderWidth,
    };
  }
}

import 'dart:ui';

extension ColorExtension on Color? {
  String? toHex() {
    if (this == null) {
      return null;
    }
    return '#${this!.toARGB32().toRadixString(16).padLeft(8, '0').toUpperCase()}';
  }
}

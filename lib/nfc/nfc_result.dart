class NfcResult {
  final String documentNumber;
  final String birthDate;
  final String expiryDate;
  final String surname;
  final String givenNames;
  final String nationality;
  final String sex;
  final String? faceImageBase64;
  final bool isSuccess;
  final String? error;

  const NfcResult({
    required this.documentNumber,
    required this.birthDate,
    required this.expiryDate,
    required this.surname,
    required this.givenNames,
    required this.nationality,
    required this.sex,
    this.faceImageBase64,
    required this.isSuccess,
    this.error,
  });

  factory NfcResult.fromMap(Map<dynamic, dynamic> map) {
    return NfcResult(
      documentNumber: map['documentNumber'] as String? ?? '',
      birthDate: map['birthDate'] as String? ?? '',
      expiryDate: map['expiryDate'] as String? ?? '',
      surname: map['surname'] as String? ?? '',
      givenNames: map['givenNames'] as String? ?? '',
      nationality: map['nationality'] as String? ?? '',
      sex: map['sex'] as String? ?? '',
      faceImageBase64: map['faceImageBase64'] as String?,
      isSuccess: map['isSuccess'] as bool? ?? false,
      error: map['error'] as String?,
    );
  }

  Map<String, dynamic> toMap() {
    return {
      'documentNumber': documentNumber,
      'birthDate': birthDate,
      'expiryDate': expiryDate,
      'surname': surname,
      'givenNames': givenNames,
      'nationality': nationality,
      'sex': sex,
      'faceImageBase64': faceImageBase64,
      'isSuccess': isSuccess,
      'error': error,
    };
  }

  @override
  String toString() {
    return 'NfcResult(isSuccess: $isSuccess, documentNumber: $documentNumber, surname: $surname, givenNames: $givenNames, error: $error)';
  }
}

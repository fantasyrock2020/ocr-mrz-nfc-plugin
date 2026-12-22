class MrzResult {
  final String documentType;
  final String countryCode;
  final String surname;
  final String givenNames;
  final String documentNumber;
  final String documentNumberCheckDigit;
  final String nationality;
  final String birthDate;
  final String birthDateCheckDigit;
  final String sex;
  final String expiryDate;
  final String expiryDateCheckDigit;
  final String optionalData;
  final String compositeCheckDigit;
  final String format;
  final String rawMrz;
  final bool isValid;

  const MrzResult({
    required this.documentType,
    required this.countryCode,
    required this.surname,
    required this.givenNames,
    required this.documentNumber,
    required this.documentNumberCheckDigit,
    required this.nationality,
    required this.birthDate,
    required this.birthDateCheckDigit,
    required this.sex,
    required this.expiryDate,
    required this.expiryDateCheckDigit,
    required this.optionalData,
    required this.compositeCheckDigit,
    required this.format,
    required this.rawMrz,
    required this.isValid,
  });

  factory MrzResult.fromMap(Map<dynamic, dynamic> map) {
    return MrzResult(
      documentType: map['documentType'] as String? ?? '',
      countryCode: map['countryCode'] as String? ?? '',
      surname: map['surname'] as String? ?? '',
      givenNames: map['givenNames'] as String? ?? '',
      documentNumber: map['documentNumber'] as String? ?? '',
      documentNumberCheckDigit:
          map['documentNumberCheckDigit'] as String? ?? '',
      nationality: map['nationality'] as String? ?? '',
      birthDate: map['birthDate'] as String? ?? '',
      birthDateCheckDigit: map['birthDateCheckDigit'] as String? ?? '',
      sex: map['sex'] as String? ?? '',
      expiryDate: map['expiryDate'] as String? ?? '',
      expiryDateCheckDigit: map['expiryDateCheckDigit'] as String? ?? '',
      optionalData: map['optionalData'] as String? ?? '',
      compositeCheckDigit: map['compositeCheckDigit'] as String? ?? '',
      format: map['format'] as String? ?? '',
      rawMrz: map['rawMrz'] as String? ?? '',
      isValid: map['isValid'] as bool? ?? false,
    );
  }

  Map<String, dynamic> toMap() {
    return {
      'documentType': documentType,
      'countryCode': countryCode,
      'surname': surname,
      'givenNames': givenNames,
      'documentNumber': documentNumber,
      'documentNumberCheckDigit': documentNumberCheckDigit,
      'nationality': nationality,
      'birthDate': birthDate,
      'birthDateCheckDigit': birthDateCheckDigit,
      'sex': sex,
      'expiryDate': expiryDate,
      'expiryDateCheckDigit': expiryDateCheckDigit,
      'optionalData': optionalData,
      'compositeCheckDigit': compositeCheckDigit,
      'format': format,
      'isValid': isValid,
    };
  }

  @override
  String toString() {
    return 'MrzResult(format: $format, documentType: $documentType, countryCode: $countryCode, '
        'surname: $surname, givenNames: $givenNames, documentNumber: $documentNumber, '
        'birthDate: $birthDate, sex: $sex, expiryDate: $expiryDate, isValid: $isValid)';
  }
}

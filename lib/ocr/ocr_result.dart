class OcrResult {
  final String idNumber;
  final String oldIdNumber;
  final String fullName;
  final String dob;
  final String sex;
  final String address;
  final String issueDate;

  const OcrResult({
    required this.idNumber,
    required this.fullName,
    required this.oldIdNumber,
    required this.sex,
    required this.dob,
    required this.address,
    required this.issueDate,
  });

  factory OcrResult.fromMap(Map<dynamic, dynamic> map) {
    return OcrResult(
      idNumber: map['idNumber'] as String? ?? '',
      oldIdNumber: map['oldIdNumber'] as String? ?? '',
      fullName: map['fullName'] as String? ?? '',
      dob: map['dob'] as String? ?? '',
      sex: map['sex'] as String? ?? '',
      address: map['address'] as String? ?? '',
      issueDate: map['issueDate'] as String? ?? '',
    );
  }

  Map<String, dynamic> toMap() {
    return {
      'idNumber': idNumber,
      'oldIdNumber': oldIdNumber,
      'fullName': fullName,
      'dob': dob,
      'sex': sex,
      'address': address,
      'issueDate': issueDate,
    };
  }

  @override
  String toString() {
    return 'OcrResult(idNumber: $idNumber, oldIdNumber: $oldIdNumber, fullName: $fullName, dob: $dob, sex: $sex, issueDate: $issueDate)';
  }
}

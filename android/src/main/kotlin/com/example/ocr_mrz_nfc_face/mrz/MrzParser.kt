package com.example.ocr_mrz_nfc_face.mrz

import kotlin.text.substring

data class MrzResult(
    val documentType: String = "",
    val countryCode: String = "",
    val surname: String = "",
    val givenNames: String = "",
    val documentNumber: String = "",
    val documentNumberCheckDigit: String = "",
    val nationality: String = "",
    /// YYMMDD
    val birthDate: String = "",
    val birthDateCheckDigit: String = "",
    val sex: String = "",
    /// YYMMDD
    val expiryDate: String = "",
    val expiryDateCheckDigit: String = "",
    val optionalData: String = "",
    val compositeCheckDigit: String = "",
    val format: String = "",
    val isValid: Boolean = false
) {
    fun toMap(): Map<String?, Any?> {
        return mapOf(
            "documentType" to documentType,
            "countryCode" to countryCode,
            "surname" to surname,
            "givenNames" to givenNames,
            "documentNumber" to documentNumber,
            "documentNumberCheckDigit" to documentNumberCheckDigit,
            "nationality" to nationality,
            "birthDate" to birthDate,
            "birthDateCheckDigit" to birthDateCheckDigit,
            "sex" to sex,
            "expiryDate" to expiryDate,
            "expiryDateCheckDigit" to expiryDateCheckDigit,
            "optionalData" to optionalData,
            "compositeCheckDigit" to compositeCheckDigit,
            "format" to format,
            "isValid" to isValid
        )
    }
}

object MrzParser {
    /**
     * Parses raw OCR text into an [MrzResult] if a valid MRZ structure (TD1, TD2, TD3) is found.
     */
    fun parse(text: String): MrzResult? {
        val start = text.indexOf("\nID")
        val lines = text.substring(start).split("\n", "\r")
            .map { cleanLine(it) }
            .filter { it.isNotEmpty() }

        return parseLines(lines)
    }

    fun parseLines(lines: List<String>): MrzResult? {
        return when (lines.size) {
            3 -> parseTd1(lines[0], lines[1], lines[2])
            2 -> {
                val lineLen = lines[0].length
                when (lineLen) {
                    in 42..46 -> {
                        parseTd3(lines[0], lines[1])
                    }
                    in 34..38 -> {
                        parseTd2(lines[0], lines[1])
                    }
                    else -> {
                        null
                    }
                }
            }
            else -> null
        }
    }

    private fun cleanLine(rawLine: String): String {
        return rawLine.trim()
            .uppercase()
            .replace(" ", "")
            .replace("«", "<")
            .replace("—", "-")
    }

    /**
     * TD1 Format (3 lines x 30 characters)
     * Line 1: DocType(2) + Country(3) + DocNum(9) + CheckDigit(1) + Optional1(15)
     * Line 2: BirthDate(6) + Check(1) + Sex(1) + ExpiryDate(6) + Check(1) + Nationality(3) + Optional2(11) + CompositeCheck(1)
     * Line 3: Name(30)
     */
    private fun parseTd1(l1: String, l2: String, l3: String): MrzResult {
        val docType = l1.substring(0, 2).replace("<", "")
        val countryCode = replaceDigitsWithLetters(l1.substring(2, 5))
        val docNumRaw = l1.substring(5, 14)
        val docNum = replaceLettersWithDigitsInDocNum(docNumRaw)
        val docNumCheckDigit = replaceLettersWithDigits(l1.substring(14, 15))

        val optional1 = l1.substring(15, 30)

        val birthDate = replaceLettersWithDigits(l2.substring(0, 6))
        val birthDateCheckDigit = replaceLettersWithDigits(l2.substring(6, 7))
        val sex = replaceDigitsWithLetters(l2.substring(7, 8))
        val expiryDate = replaceLettersWithDigits(l2.substring(8, 14))
        val expiryDateCheckDigit = replaceLettersWithDigits(l2.substring(14, 15))
        val nationality = replaceDigitsWithLetters(l2.substring(15, 18))
        val optional2 = l2.substring(18, 29)
        val compositeCheckDigit = replaceLettersWithDigits(l2.substring(29, 30))

        val (surname, givenNames) = parseNames(l3)

        // Validate check digits
        val isDocNumValid = computeCheckDigit(docNum) == docNumCheckDigit
        val isBirthValid = computeCheckDigit(birthDate) == birthDateCheckDigit
        val isExpiryValid = computeCheckDigit(expiryDate) == expiryDateCheckDigit

        val compositeString = "$docNum$docNumCheckDigit$optional1$birthDate$birthDateCheckDigit$expiryDate$expiryDateCheckDigit$optional2"
        val isCompositeValid = computeCheckDigit(compositeString) == compositeCheckDigit

        val isValid = isDocNumValid && isBirthValid && isExpiryValid && isCompositeValid

        return MrzResult(
            documentType = docType,
            countryCode = countryCode,
            surname = surname,
            givenNames = givenNames,
            documentNumber = cleanField(docNum),
            documentNumberCheckDigit = docNumCheckDigit,
            nationality = nationality,
            birthDate = birthDate,
            birthDateCheckDigit = birthDateCheckDigit,
            sex = cleanField(sex),
            expiryDate = expiryDate,
            expiryDateCheckDigit = expiryDateCheckDigit,
            optionalData = cleanField("$optional1$optional2"),
            compositeCheckDigit = compositeCheckDigit,
            format = "TD1",
            isValid = isValid
        )
    }

    /**
     * TD2 Format (2 lines x 36 characters)
     * Line 1: DocType(2) + Country(3) + Name(31)
     * Line 2: DocNum(9) + Check(1) + Nationality(3) + BirthDate(6) + Check(1) + Sex(1) + ExpiryDate(6) + Check(1) + Optional(7) + CompositeCheck(1)
     */
    private fun parseTd2(l1: String, l2: String): MrzResult {
        val docType = l1.substring(0, 2).replace("<", "")
        val countryCode = replaceDigitsWithLetters(l1.substring(2, 5))
        val (surname, givenNames) = parseNames(l1.substring(5, 36))

        val docNumRaw = l2.substring(0, 9)
        val docNum = replaceLettersWithDigitsInDocNum(docNumRaw)
        val docNumCheckDigit = replaceLettersWithDigits(l2.substring(9, 10))
        val nationality = replaceDigitsWithLetters(l2.substring(10, 13))
        val birthDate = replaceLettersWithDigits(l2.substring(13, 19))
        val birthDateCheckDigit = replaceLettersWithDigits(l2.substring(19, 20))
        val sex = replaceDigitsWithLetters(l2.substring(20, 21))
        val expiryDate = replaceLettersWithDigits(l2.substring(21, 27))
        val expiryDateCheckDigit = replaceLettersWithDigits(l2.substring(27, 28))
        val optionalData = l2.substring(28, 35)
        val compositeCheckDigit = replaceLettersWithDigits(l2.substring(35, 36))

        val isDocNumValid = computeCheckDigit(docNum) == docNumCheckDigit
        val isBirthValid = computeCheckDigit(birthDate) == birthDateCheckDigit
        val isExpiryValid = computeCheckDigit(expiryDate) == expiryDateCheckDigit

        val compositeString = "$docNum$docNumCheckDigit$nationality$birthDate$birthDateCheckDigit$expiryDate$expiryDateCheckDigit$optionalData"
        val isCompositeValid = computeCheckDigit(compositeString) == compositeCheckDigit

        val isValid = isDocNumValid && isBirthValid && isExpiryValid && isCompositeValid

        return MrzResult(
            documentType = docType,
            countryCode = countryCode,
            surname = surname,
            givenNames = givenNames,
            documentNumber = cleanField(docNum),
            documentNumberCheckDigit = docNumCheckDigit,
            nationality = nationality,
            birthDate = birthDate,
            birthDateCheckDigit = birthDateCheckDigit,
            sex = cleanField(sex),
            expiryDate = expiryDate,
            expiryDateCheckDigit = expiryDateCheckDigit,
            optionalData = cleanField(optionalData),
            compositeCheckDigit = compositeCheckDigit,
            format = "TD2",
            isValid = isValid
        )
    }

    /**
     * TD3 Format (Passport - 2 lines x 44 characters)
     * Line 1: P[DocTypeSub](2) + Country(3) + Name(39)
     * Line 2: DocNum(9) + Check(1) + Nationality(3) + BirthDate(6) + Check(1) + Sex(1) + ExpiryDate(6) + Check(1) + PersonalNum(14) + PersonalNumCheck(1) + CompositeCheck(1)
     */
    private fun parseTd3(l1: String, l2: String): MrzResult {
        val docType = l1.substring(0, 2).replace("<", "")
        val countryCode = replaceDigitsWithLetters(l1.substring(2, 5))
        val (surname, givenNames) = parseNames(l1.substring(5, 44))

        val docNumRaw = l2.substring(0, 9)
        val docNum = replaceLettersWithDigitsInDocNum(docNumRaw)
        val docNumCheckDigit = replaceLettersWithDigits(l2.substring(9, 10))
        val nationality = replaceDigitsWithLetters(l2.substring(10, 13))
        val birthDate = replaceLettersWithDigits(l2.substring(13, 19))
        val birthDateCheckDigit = replaceLettersWithDigits(l2.substring(19, 20))
        val sex = replaceDigitsWithLetters(l2.substring(20, 21))
        val expiryDate = replaceLettersWithDigits(l2.substring(21, 27))
        val expiryDateCheckDigit = replaceLettersWithDigits(l2.substring(27, 28))
        val personalNum = l2.substring(28, 42)
        val personalNumCheckDigit = replaceLettersWithDigits(l2.substring(42, 43))
        val compositeCheckDigit = replaceLettersWithDigits(l2.substring(43, 44))

        val isDocNumValid = computeCheckDigit(docNum) == docNumCheckDigit
        val isBirthValid = computeCheckDigit(birthDate) == birthDateCheckDigit
        val isExpiryValid = computeCheckDigit(expiryDate) == expiryDateCheckDigit

        val compositeString = "$docNum$docNumCheckDigit$birthDate$birthDateCheckDigit$expiryDate$expiryDateCheckDigit$personalNum$personalNumCheckDigit"
        val isCompositeValid = computeCheckDigit(compositeString) == compositeCheckDigit

        val isValid = isDocNumValid && isBirthValid && isExpiryValid && isCompositeValid

        return MrzResult(
            documentType = docType,
            countryCode = countryCode,
            surname = surname,
            givenNames = givenNames,
            documentNumber = cleanField(docNum),
            documentNumberCheckDigit = docNumCheckDigit,
            nationality = nationality,
            birthDate = birthDate,
            birthDateCheckDigit = birthDateCheckDigit,
            sex = cleanField(sex),
            expiryDate = expiryDate,
            expiryDateCheckDigit = expiryDateCheckDigit,
            optionalData = cleanField(personalNum),
            compositeCheckDigit = compositeCheckDigit,
            format = "TD3",
            isValid = isValid
        )
    }

    private fun parseNames(nameField: String): Pair<String, String> {
        var name = nameField.trimEnd('<').map { if (it == '0') 'O' else it }.joinToString("")
        if (!name.contains("<<")) name = name.replaceFirst("K<", "<<")
        val parts = name.split("<<")
        val surname = parts.getOrNull(0)?.replace('<', ' ')?.trim() ?: ""
        val given = parts.getOrNull(1)?.replace('<', ' ')?.trim() ?: ""
        return Pair(surname, given)
    }

    private fun cleanField(field: String): String {
        return field.replace("<", "").trim()
    }

    private fun replaceLettersWithDigits(text: String): String {
        return text.map { char ->
            when (char) {
                'O', 'Q', 'D' -> '0'
                'I', 'L', 'l', '!' -> '1'
                'Z' -> '2'
                'E' -> '3'
                'A' -> '4'
                'S' -> '5'
                'G' -> '6'
                'T' -> '7'
                'B' -> '8'
                else -> char
            }
        }.joinToString("")
    }

    private fun replaceLettersWithDigitsInDocNum(text: String): String {
        return text.map { char ->
            when (char) {
                'O', 'Q' -> '0'
                'I', 'L' -> '1'
                'Z' -> '2'
                'S' -> '5'
                'B' -> '8'
                else -> char
            }
        }.joinToString("")
    }

    private fun replaceDigitsWithLetters(text: String): String {
        return text.map { char ->
            when (char) {
                '0' -> 'O'
                '1' -> 'I'
                '2' -> 'Z'
                '5' -> 'S'
                '8' -> 'B'
                else -> char
            }
        }.joinToString("")
    }

    /**
     * ICAO Doc 9303 Check Digit Algorithm (Weight sequence: 7, 3, 1)
     */
    fun computeCheckDigit(str: String): String {
        val weights = intArrayOf(7, 3, 1)
        var sum = 0

        for (i in str.indices) {
            val value = when (val char = str[i]) {
                in '0'..'9' -> char - '0'
                in 'A'..'Z' -> char - 'A' + 10
                '<' -> 0
                else -> 0
            }
            sum += value * weights[i % 3]
        }

        return (sum % 10).toString()
    }
}

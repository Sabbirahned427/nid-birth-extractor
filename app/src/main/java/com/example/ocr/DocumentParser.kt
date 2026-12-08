package com.example.ocr

object DocumentParser {

    private const val LOW_CONFIDENCE_THRESHOLD = 72f

    private val ADDRESS_KEYWORDS = listOf(
        "ঠিকানা", "গ্রাম", "রাস্তা", "মহল্লা", "ডাকঘর", "ডাক:", "উপজেলা", "থানা",
        "জেলা", "বিভাগ", "বাসা", "হোল্ডিং", "ওয়ার্ড", "পৌরসভা", "সিটি কর্পোরেশন",
        "Address", "Village", "Post", "Upazila", "Thana", "District", "Holding", "House", "Road",
    )

    private val NON_NAME_KEYWORDS = listOf(
        "NID No", "ID NO", "PIN", "Date of Birth", "DOB", "Father", "Mother",
        "Government", "People's Republic", "Bangladesh", "National ID", "Smart Card",
        "Blood Group", "Signature", "Issue", "গণপ্রজাতন্ত্রী", "বাংলাদেশ", "সরকার",
        "জাতীয় পরিচয়", "পরিচয়পত্র", "জন্ম তারিখ", "পিতা", "মাতা", "স্বামী", "রক্তের",
        "স্বাক্ষর", "প্রদানকারী", "নিবন্ধন",
    )

    private data class MatchedValue(
        val value: String,
        val rawValue: String,
        val confidence: Float?,
    )

    fun emptyFields(documentType: DocumentType): List<ExtractedField> {
        val emptyResult = OcrResult(rawText = "", meanConfidence = 0f, lines = emptyList())
        return parse(documentType, emptyResult)
    }

    fun parse(documentType: DocumentType, ocrResult: OcrResult): List<ExtractedField> {
        return when (documentType) {
            DocumentType.NID_CARD -> parseNidCard(ocrResult)
            DocumentType.BIRTH_CERTIFICATE -> parseBirthCertificate(ocrResult)
        }
    }

    fun parseNidCard(ocrResult: OcrResult): List<ExtractedField> {
        val lines = cleanLines(ocrResult)
        val usedIndices = mutableSetOf<Int>()

        val nameBn = findNameBangla(lines, usedIndices, listOf("নাম", "নামঃ", "নাম:"))
        val nameEn = findNameEnglish(lines, usedIndices, listOf("Name", "NAME"))

        val fatherBn = findParentBangla(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("পিতার নাম", "পিতা", "পিতাঃ", "পিতা:", "স্বামী", "স্বামীঃ"),
            stopLabels = listOf("Father", "মাতা", "Mother", "Date of Birth", "জন্ম তারিখ"),
        )
        val fatherEn = findParentEnglish(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("Father's Name", "Father Name", "Father"),
            stopLabels = listOf("মাতা", "Mother", "Date of Birth", "NID"),
        )
        val motherBn = findParentBangla(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("মাতার নাম", "মাতা", "মাতাঃ", "মাতা:"),
            stopLabels = listOf("Mother", "Date of Birth", "জন্ম তারিখ", "NID", "ID NO"),
        )
        val motherEn = findParentEnglish(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("Mother's Name", "Mother Name", "Mother"),
            stopLabels = listOf("Date of Birth", "জন্ম তারিখ", "NID", "ID NO"),
        )

        val dobMatched = findDateOfBirth(lines, usedIndices)
        val nidMatched = findNidNumber(lines, usedIndices)
        val bloodMatched = findBloodGroup(lines)
        val addressMatched = findAddress(
            lines = lines,
            labels = listOf("ঠিকানা", "Address", "বাসা/হোল্ডিং", "স্থায়ী ঠিকানা"),
            stopLabels = listOf("Blood Group", "রক্তের গ্রুপ", "প্রদানকারী", "Issue", "NID"),
        )

        return listOf(
            buildField("name_bn", "Name (Bangla)", "নাম (বাংলা)", nameBn, FieldCategory.TEXT_BN, FieldGroup.PERSONAL),
            buildField("name_en", "Name (English)", "নাম (ইংরেজি)", nameEn, FieldCategory.TEXT_EN, FieldGroup.PERSONAL),
            buildNormalizedDateField("dob", "Date of Birth", "জন্ম তারিখ", dobMatched, FieldGroup.PERSONAL),
            buildField("blood_group", "Blood Group", "রক্তের গ্রুপ", bloodMatched, FieldCategory.MIXED, FieldGroup.PERSONAL),
            buildField("father_bn", "Father's Name (Bangla)", "পিতার নাম (বাংলা)", fatherBn, FieldCategory.TEXT_BN, FieldGroup.PARENTS),
            buildField("father_en", "Father's Name (English)", "পিতার নাম (ইংরেজি)", fatherEn, FieldCategory.TEXT_EN, FieldGroup.PARENTS),
            buildField("mother_bn", "Mother's Name (Bangla)", "মাতার নাম (বাংলা)", motherBn, FieldCategory.TEXT_BN, FieldGroup.PARENTS),
            buildField("mother_en", "Mother's Name (English)", "মাতার নাম (ইংরেজি)", motherEn, FieldCategory.TEXT_EN, FieldGroup.PARENTS),
            buildNormalizedNumberField("nid_number", "NID Number", "এনআইডি নম্বর", nidMatched, FieldGroup.ID_BIRTH),
            buildField("address", "Address", "ঠিকানা", addressMatched, FieldCategory.TEXT_BN, FieldGroup.ID_BIRTH, isMultiline = true),
        )
    }

    fun parseBirthCertificate(ocrResult: OcrResult): List<ExtractedField> {
        val lines = cleanLines(ocrResult)
        val usedIndices = mutableSetOf<Int>()

        val birthRegMatched = findBirthRegNumber(
            lines = lines,
            labels = listOf(
                "জন্ম নিবন্ধন নম্বর",
                "জন্ম নিবন্ধন নং",
                "Birth Registration Number",
                "Birth Registration No",
                "BRN",
            ),
            usedIndices = usedIndices,
            prefer17Digits = true,
        )

        val regNumMatched = findAfterLabel(
            lines = lines,
            labels = listOf("নিবন্ধন নম্বর", "নিবন্ধন নং", "Registration Number", "Registration No", "Reg. No", "Reg No"),
            usedIndices = usedIndices,
            allowDigitExtraction = true,
            stopLabels = listOf("জন্ম নিবন্ধন", "Birth Registration", "নাম", "Name", "তারিখ", "Date"),
        )

        val nameBn = findNameBangla(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("নিবন্ধিত ব্যক্তির নাম", "শিশুর নাম", "নাম", "নামঃ", "নাম:"),
        )

        val nameEn = findNameEnglish(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("Registered Person's Name", "Child's Name", "Name"),
        )

        val dobMatched = findDateOfBirth(lines, usedIndices)
        val genderMatched = findGender(lines, usedIndices)

        val fatherBrnMatched = findBirthRegNumber(
            lines = lines,
            labels = listOf(
                "পিতার জন্ম নিবন্ধন নম্বর",
                "পিতার জন্ম নিবন্ধন নং",
                "Father's Birth Registration Number",
                "Father's Birth Registration No",
                "Father Birth Registration",
            ),
            usedIndices = usedIndices,
            prefer17Digits = false,
        )

        val fatherNameBn = findParentBangla(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("পিতার নাম", "পিতা", "পিতাঃ", "পিতা:"),
            stopLabels = listOf("পিতার জন্ম", "Father's Name", "Father's Birth", "মাতা", "Mother", "জাতীয়তা", "Nationality"),
        )
        val fatherNameEn = findParentEnglish(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("Father's Name", "Father Name"),
            stopLabels = listOf("Father's Birth", "মাতা", "Mother", "Nationality"),
        )

        val motherBrnMatched = findBirthRegNumber(
            lines = lines,
            labels = listOf(
                "মাতার জন্ম নিবন্ধন নম্বর",
                "মাতার জন্ম নিবন্ধন নং",
                "Mother's Birth Registration Number",
                "Mother's Birth Registration No",
                "Mother Birth Registration",
            ),
            usedIndices = usedIndices,
            prefer17Digits = false,
        )

        val motherNameBn = findParentBangla(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("মাতার নাম", "মাতা", "মাতাঃ", "মাতা:"),
            stopLabels = listOf("মাতার জন্ম", "Mother's Name", "Mother's Birth", "জন্মস্থান", "Place of Birth", "স্থায়ী ঠিকানা"),
        )
        val motherNameEn = findParentEnglish(
            lines = lines,
            usedIndices = usedIndices,
            labels = listOf("Mother's Name", "Mother Name"),
            stopLabels = listOf("Mother's Birth", "জন্মস্থান", "Place of Birth", "Permanent Address"),
        )

        val birthplaceMatched = findAddress(
            lines = lines,
            labels = listOf("জন্মস্থান", "Place of Birth", "Birthplace", "Birth Place"),
            stopLabels = listOf("স্থায়ী ঠিকানা", "Permanent Address", "নিবন্ধনের তারিখ", "Date of Registration"),
        )

        val permAddressMatched = findAddress(
            lines = lines,
            labels = listOf("স্থায়ী ঠিকানা", "Permanent Address"),
            stopLabels = listOf("নিবন্ধনের তারিখ", "Date of Registration", "ইস্যু", "Issuing", "নিবন্ধক"),
        )

        val regDateMatched = findLabeledDate(
            lines = lines,
            labels = listOf("নিবন্ধনের তারিখ", "Date of Registration", "Registration Date", "প্রদানের তারিখ", "Date of Issue"),
            usedIndices = usedIndices,
        )

        val issuingOfficeMatched = findAddress(
            lines = lines,
            labels = listOf("নিবন্ধক কার্যালয়", "ইস্যুকারী অফিস", "Issuing Office", "Office of the Registrar", "কার্যালয়"),
            stopLabels = listOf("স্বাক্ষর", "Signature", "সীল", "Seal"),
        )

        return listOf(
            buildField("name_bn", "Name (Bangla)", "নাম (বাংলা)", nameBn, FieldCategory.TEXT_BN, FieldGroup.PERSONAL),
            buildField("name_en", "Name (English)", "নাম (ইংরেজি)", nameEn, FieldCategory.TEXT_EN, FieldGroup.PERSONAL),
            buildNormalizedDateField("dob", "Date of Birth", "জন্ম তারিখ", dobMatched, FieldGroup.PERSONAL),
            buildField("gender", "Gender", "লিঙ্গ", genderMatched, FieldCategory.MIXED, FieldGroup.PERSONAL),
            buildField("father_bn", "Father's Name (Bangla)", "পিতার নাম (বাংলা)", fatherNameBn, FieldCategory.TEXT_BN, FieldGroup.PARENTS),
            buildField("father_en", "Father's Name (English)", "পিতার নাম (ইংরেজি)", fatherNameEn, FieldCategory.TEXT_EN, FieldGroup.PARENTS),
            buildNormalizedNumberField("father_brn", "Father's Birth Reg. No.", "পিতার জন্ম নিবন্ধন নম্বর", fatherBrnMatched, FieldGroup.PARENTS),
            buildField("mother_bn", "Mother's Name (Bangla)", "মাতার নাম (বাংলা)", motherNameBn, FieldCategory.TEXT_BN, FieldGroup.PARENTS),
            buildField("mother_en", "Mother's Name (English)", "মাতার নাম (ইংরেজি)", motherNameEn, FieldCategory.TEXT_EN, FieldGroup.PARENTS),
            buildNormalizedNumberField("mother_brn", "Mother's Birth Reg. No.", "মাতার জন্ম নিবন্ধন নম্বর", motherBrnMatched, FieldGroup.PARENTS),
            buildNormalizedNumberField("reg_number", "Registration Number", "নিবন্ধন নম্বর", regNumMatched, FieldGroup.ID_BIRTH),
            buildNormalizedNumberField("birth_reg_number", "Birth Registration Number (17 digits)", "জন্ম নিবন্ধন নম্বর", birthRegMatched, FieldGroup.ID_BIRTH),
            buildField("birthplace", "Birthplace", "জন্মস্থান", birthplaceMatched, FieldCategory.MIXED, FieldGroup.ID_BIRTH, isMultiline = true),
            buildField("permanent_address", "Permanent Address", "স্থায়ী ঠিকানা", permAddressMatched, FieldCategory.MIXED, FieldGroup.ID_BIRTH, isMultiline = true),
            buildNormalizedDateField("reg_date", "Registration Date", "নিবন্ধনের তারিখ", regDateMatched, FieldGroup.ID_BIRTH),
            buildField("issuing_office", "Issuing Office", "ইস্যুকারী অফিস", issuingOfficeMatched, FieldCategory.MIXED, FieldGroup.ID_BIRTH, isMultiline = true),
        )
    }

    fun cleanNoiseText(raw: String, isMultiline: Boolean = false, preferBangla: Boolean = false, preferEnglish: Boolean = false): String {
        var s = raw
            .replace("\r", " ")
            .replace("\n", if (isMultiline) ", " else " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (s.isEmpty()) return ""

        // Remove common OCR edge bracket/pipe/slash/underscore junk
        s = s.replace(Regex("""^[\s|/_\\\[\](){}<>~`.,;:•·\-]+"""), "")
        s = s.replace(Regex("""[\s|/_\\\[\](){}<>~`.,;:•·\-]+$"""), "")

        if (preferBangla) {
            // Strip stray 1-2 letter/digit prefixes like "as মোঃ..." or "১. মোঃ..." or "i) ..."
            s = s.replace(Regex("""^[A-Za-z0-9০-৯]{1,2}[\s.):_-]+(?=[\u0980-\u09FF])"""), "")
            // Strip trailing Bangla danda + 1-2 char fragment or trailing stray digits like " । চু" or " 4"
            s = s.replace(Regex("""[\s।|/_\\\[\]]+[A-Za-z0-9\u0980-\u09FF]{1,2}$"""), "")
            s = s.replace(Regex("""\s+[0-9০-৯]{1,2}$"""), "")
            s = s.replace("।", "").trim()
        } else if (preferEnglish) {
            // Strip stray 1-2 lowercase junk tokens at start like "as MD KARIM" or "a. MD KARIM"
            s = s.replace(Regex("""^[a-z]{1,2}[\s.):_-]+(?=[A-Z])"""), "")
            // Strip non-English trailing stray tokens like " 4" or " a" or " |/"
            s = s.replace(Regex("""[\s|/_\\\[\]]+(?:[0-9]{1,2}|[a-z]{1,2})$"""), "")
            // Strip leading/trailing Bangla fragments accidentally attached to English names
            s = s.replace(Regex("""^[\u0980-\u09FF\s]+(?=[A-Za-z])"""), "")
            s = s.replace(Regex("""(?<=[A-Za-z.])[\s\u0980-\u09FF]+$"""), "")
        } else {
            s = s.replace(Regex("""^[a-z]{1,2}\s+(?=[\u0980-\u09FFA-Z])"""), "")
            s = s.replace(Regex("""[\s|/_\\\[\]]+[0-9]{1,2}$"""), "")
        }

        // Final edge punctuation cleanup
        s = s.replace(Regex("""^[\s|/_\\\[\](){}<>~`,;:•·\-]+"""), "")
        s = s.replace(Regex("""[\s|/_\\\[\](){}<>~`,;:•·\-]+$"""), "")
        return s.replace(Regex("\\s+"), " ").trim()
    }

    private fun findNameBangla(
        lines: List<OcrLine>,
        usedIndices: MutableSet<Int>,
        labels: List<String>,
    ): MatchedValue? {
        val labeled = findAfterLabel(
            lines = lines,
            labels = labels,
            usedIndices = usedIndices,
            preferBangla = true,
            rejectAddress = true,
            stopLabels = listOf("Name", "পিতা", "মাতা", "Father", "Mother", "জন্ম"),
        )
        if (labeled != null) {
            val cleaned = cleanNoiseText(labeled.value, preferBangla = true)
            if (cleaned.length >= 2 && !isAddressLine(cleaned) && !isHeaderOrNonName(cleaned)) {
                return labeled.copy(value = cleaned)
            }
        }

        // Fallback: clean Bangla name line before Father/Name (avoiding address and header lines)
        for (i in lines.indices) {
            if (i in usedIndices) continue
            val text = lines[i].text
            if (isAddressLine(text) || isHeaderOrNonName(text)) continue
            if (!DigitNormalizer.containsBanglaScript(text)) continue
            if (text.any { it.isDigit() || it in '০'..'৯' }) continue
            val cleaned = cleanNoiseText(text, preferBangla = true)
            if (cleaned.length >= 3 && DigitNormalizer.containsBanglaScript(cleaned)) {
                usedIndices.add(i)
                return MatchedValue(cleaned, text, lines[i].confidence)
            }
        }
        return null
    }

    private fun findNameEnglish(
        lines: List<OcrLine>,
        usedIndices: MutableSet<Int>,
        labels: List<String>,
    ): MatchedValue? {
        val labeled = findAfterLabel(
            lines = lines,
            labels = labels,
            usedIndices = usedIndices,
            preferEnglish = true,
            rejectAddress = true,
            stopLabels = listOf("পিতা", "Father", "মাতা", "Mother", "Date of Birth", "NID"),
        )
        if (labeled != null) {
            val cleaned = cleanNoiseText(labeled.value, preferEnglish = true)
            if (isValidEnglishName(cleaned)) {
                return labeled.copy(value = cleaned)
            }
        }

        // Fallback: uppercase/title-case English name line avoiding NID/PIN/DOB/Father/Mother/Govt headers
        val englishNameRegex = Regex("""^[A-Z][A-Za-z.\s'-]{2,}$""")
        for (i in lines.indices) {
            if (i in usedIndices) continue
            val text = lines[i].text
            if (isAddressLine(text) || isHeaderOrNonName(text)) continue
            val cleaned = cleanNoiseText(text, preferEnglish = true)
            if (isValidEnglishName(cleaned) && englishNameRegex.matches(cleaned)) {
                usedIndices.add(i)
                return MatchedValue(cleaned, text, lines[i].confidence)
            }
        }
        return null
    }

    private fun findParentBangla(
        lines: List<OcrLine>,
        usedIndices: MutableSet<Int>,
        labels: List<String>,
        stopLabels: List<String>,
    ): MatchedValue? {
        val matched = findAfterLabel(
            lines = lines,
            labels = labels,
            usedIndices = usedIndices,
            preferBangla = true,
            rejectAddress = true,
            stopLabels = stopLabels,
        ) ?: return null
        val cleaned = cleanNoiseText(matched.value, preferBangla = true)
        if (cleaned.length < 2 || isAddressLine(cleaned) || isHeaderOrNonName(cleaned)) return null
        return matched.copy(value = cleaned)
    }

    private fun findParentEnglish(
        lines: List<OcrLine>,
        usedIndices: MutableSet<Int>,
        labels: List<String>,
        stopLabels: List<String>,
    ): MatchedValue? {
        val matched = findAfterLabel(
            lines = lines,
            labels = labels,
            usedIndices = usedIndices,
            preferEnglish = true,
            rejectAddress = true,
            stopLabels = stopLabels,
        ) ?: return null
        val cleaned = cleanNoiseText(matched.value, preferEnglish = true)
        if (!isValidEnglishName(cleaned)) return null
        return matched.copy(value = cleaned)
    }

    private fun isValidEnglishName(text: String): Boolean {
        if (text.length < 3) return false
        if (!DigitNormalizer.containsEnglishLetters(text)) return false
        if (text.any { it.isDigit() }) return false
        if (isAddressLine(text) || isHeaderOrNonName(text)) return false
        val letterCount = text.count { it in 'A'..'Z' || it in 'a'..'z' }
        return letterCount >= 3
    }

    private fun isAddressLine(text: String): Boolean {
        val normalized = text.replace("ঃ", ":")
        return ADDRESS_KEYWORDS.any { normalized.contains(it, ignoreCase = true) }
    }

    private fun isHeaderOrNonName(text: String): Boolean {
        val normalized = text.replace("ঃ", ":")
        return NON_NAME_KEYWORDS.any { normalized.contains(it, ignoreCase = true) }
    }

    private fun cleanLines(ocrResult: OcrResult): List<OcrLine> {
        if (ocrResult.lines.isNotEmpty()) {
            return ocrResult.lines
                .map { it.copy(text = it.text.trim()) }
                .filter { it.text.isNotBlank() }
        }
        return ocrResult.rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { OcrLine(it, ocrResult.meanConfidence) }
    }

    private fun findAfterLabel(
        lines: List<OcrLine>,
        labels: List<String>,
        usedIndices: MutableSet<Int>,
        preferBangla: Boolean = false,
        preferEnglish: Boolean = false,
        allowDigitExtraction: Boolean = false,
        rejectAddress: Boolean = false,
        stopLabels: List<String> = emptyList(),
    ): MatchedValue? {
        for (i in lines.indices) {
            if (i in usedIndices) continue
            val lineText = lines[i].text
            val matchedLabel = labels.firstOrNull { label ->
                containsLabel(lineText, label) && !isPrecededByOtherFieldPrefix(lineText, label)
            } ?: continue

            val remainder = stripLabelPrefix(lineText, matchedLabel)
            if (remainder.isNotBlank() && !startsWithAnyLabel(remainder, stopLabels) && !(rejectAddress && isAddressLine(remainder))) {
                val validScript = checkScriptPreference(remainder, preferBangla, preferEnglish)
                if (validScript || allowDigitExtraction) {
                    usedIndices.add(i)
                    return MatchedValue(
                        value = remainder,
                        rawValue = remainder,
                        confidence = lines[i].confidence,
                    )
                }
            }

            if (i + 1 < lines.size && (i + 1) !in usedIndices) {
                val nextLine = lines[i + 1].text.trim()
                if (nextLine.isNotBlank() && !startsWithAnyLabel(nextLine, stopLabels + labels) && !(rejectAddress && isAddressLine(nextLine))) {
                    val validScript = checkScriptPreference(nextLine, preferBangla, preferEnglish)
                    if (validScript || allowDigitExtraction) {
                        usedIndices.add(i)
                        usedIndices.add(i + 1)
                        val avgConf = (lines[i].confidence + lines[i + 1].confidence) / 2f
                        return MatchedValue(
                            value = nextLine,
                            rawValue = nextLine,
                            confidence = avgConf,
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findDateOfBirth(lines: List<OcrLine>, usedIndices: MutableSet<Int>): MatchedValue? {
        val labeled = findLabeledDate(
            lines = lines,
            labels = listOf("জন্ম তারিখ", "Date of Birth", "DOB", "Birth Date"),
            usedIndices = usedIndices,
        )
        if (labeled != null) {
            val extracted = extractBestDateMatch(labeled.value, allowContiguousBoxedDigits = true)
                ?: extractBestDateMatch(labeled.rawValue, allowContiguousBoxedDigits = true)
                ?: labeled.rawValue
            return labeled.copy(value = extracted, rawValue = labeled.rawValue)
        }

        for (i in lines.indices) {
            if (i in usedIndices) continue
            val match = extractBestDateMatch(lines[i].text)
            if (match != null) {
                usedIndices.add(i)
                return MatchedValue(match, match, lines[i].confidence)
            }
        }
        return null
    }

    private fun cleanBoxedSeparators(text: String): String {
        var s = DigitNormalizer.convertBanglaDigitsToEnglish(text)
            .replace(Regex("""[|¦\[\](){}]"""), " ")
            .replace(Regex("""(?<=\d)[Oo](?=\d)|(?<=\b)[Oo](?=\d)"""), "0")
            .replace(Regex("""\s+"""), " ")
            .trim()
        // Collapse single spaces inside boxed numeric sequences (e.g. "0 5 / 0 8 / 1 9 9 5" -> "05/08/1995")
        s = s.replace(Regex("""(?<=\d)\s+(?=\d)"""), "")
        return s
    }

    private fun extractBestDateMatch(text: String, allowContiguousBoxedDigits: Boolean = false): String? {
        val rawNorm = DigitNormalizer.convertBanglaDigitsToEnglish(text)
            .replace(Regex("""[|¦\[\](){}]"""), " ")
            .replace(Regex("""(?<=\d)[Oo](?=\d)|(?<=\b)[Oo](?=\d)"""), "0")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // Also create a digit-joined variant for boxed dates like "| 0 | 5 | / | 0 | 8 | / | 1 | 9 | 9 | 5 |"
        val boxedNorm = rawNorm.replace(Regex("""(?<=\d)\s+(?=\d)"""), "")

        for (candidate in listOf(rawNorm, boxedNorm)) {
            val monthWordDate = Regex(
                """\b0?\s*([0-3]?\d)\s*[-/. ]*\s*(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec|January|February|March|April|June|July|August|September|October|November|December|জানুয়ারি|জানুয়ারি|জানুয়ারী|জানুয়ারী|ফেব্রুয়ারি|ফেব্রুয়ারি|মার্চ|এপ্রিল|মে|জুন|জুলাই|আগস্ট|আগষ্ট|সেপ্টেম্বর|অক্টোবর|নভেম্বর|ডিসেম্বর)\s*[-/. ,]*\s*((?:19|20)\d{2})\b""",
                RegexOption.IGNORE_CASE,
            )
            val mWord = monthWordDate.find(candidate)
            if (mWord != null) {
                val dayRaw = mWord.groupValues[1].toIntOrNull() ?: 0
                if (dayRaw in 1..31) {
                    val dayPadded = dayRaw.toString().padStart(2, '0')
                    val month = DigitNormalizer.normalizeDateField(mWord.groupValues[2])
                    val year = mWord.groupValues[3]
                    return "$dayPadded $month $year"
                }
            }

            val numericDate = Regex("""\b(?:0\s+)?([0-3]?\d)\s*[-/.]\s*([01]?\d)\s*[-/.]\s*((?:19|20)\d{2})\b""")
            val mNum = numericDate.find(candidate)
            if (mNum != null) {
                val dayRaw = mNum.groupValues[1].toIntOrNull() ?: 0
                val monRaw = mNum.groupValues[2].toIntOrNull() ?: 0
                if (dayRaw in 1..31 && monRaw in 1..12) {
                    return "${dayRaw.toString().padStart(2, '0')}/${monRaw.toString().padStart(2, '0')}/${mNum.groupValues[3]}"
                }
            }
        }

        // Boxed 8-digit DOB without slashes, e.g. "| ০ | ৫ | ০ | ৮ | ১ | ৯ | ৯ | ৫ |"
        if (allowContiguousBoxedDigits) {
            val m8 = Regex("""\b([0-3]\d)([01]\d)((?:19|20)\d{2})\b""").find(boxedNorm)
            if (m8 != null) {
                val dayRaw = m8.groupValues[1].toIntOrNull() ?: 0
                val monRaw = m8.groupValues[2].toIntOrNull() ?: 0
                if (dayRaw in 1..31 && monRaw in 1..12) {
                    return "${m8.groupValues[1]}/${m8.groupValues[2]}/${m8.groupValues[3]}"
                }
            }
        }
        return null
    }

    private fun findLabeledDate(
        lines: List<OcrLine>,
        labels: List<String>,
        usedIndices: MutableSet<Int>,
    ): MatchedValue? {
        for (i in lines.indices) {
            if (i in usedIndices) continue
            val text = lines[i].text
            val label = labels.firstOrNull { containsLabel(text, it) } ?: continue
            val after = stripLabelPrefix(text, label)
            if (after.any { it.isDigit() || it in '০'..'৯' }) {
                usedIndices.add(i)
                val parsed = extractBestDateMatch(after, allowContiguousBoxedDigits = true) ?: after
                return MatchedValue(parsed, after, lines[i].confidence)
            }
            if (i + 1 < lines.size && (i + 1) !in usedIndices) {
                val next = lines[i + 1].text
                if (next.any { it.isDigit() || it in '০'..'৯' }) {
                    usedIndices.add(i)
                    usedIndices.add(i + 1)
                    val parsed = extractBestDateMatch(next, allowContiguousBoxedDigits = true) ?: next
                    return MatchedValue(parsed, next, (lines[i].confidence + lines[i + 1].confidence) / 2f)
                }
            }
        }
        return null
    }

    private fun findNidNumber(lines: List<OcrLine>, usedIndices: MutableSet<Int>): MatchedValue? {
        val labels = listOf("NID No", "NID NO", "ID NO", "ID No", "National ID", "এনআইডি", "আইডি নং", "পরিচয়পত্র নং")
        for (i in lines.indices) {
            val text = lines[i].text
            val matched = labels.firstOrNull { containsLabel(text, it) }
            if (matched != null) {
                val after = stripLabelPrefix(text, matched)
                val digits = DigitNormalizer.extractDigitsOnly(cleanBoxedSeparators(after))
                if (digits.length in listOf(10, 13, 17)) {
                    usedIndices.add(i)
                    return MatchedValue(digits, after, lines[i].confidence)
                }
                if (i + 1 < lines.size) {
                    val next = lines[i + 1].text
                    val nextDigits = DigitNormalizer.extractDigitsOnly(cleanBoxedSeparators(next))
                    if (nextDigits.length in listOf(10, 13, 17)) {
                        usedIndices.add(i)
                        usedIndices.add(i + 1)
                        return MatchedValue(nextDigits, next, (lines[i].confidence + lines[i + 1].confidence) / 2f)
                    }
                }
            }
        }
        val nidRegex = Regex("""[0-9০-৯][0-9০-৯\s\-|¦\[\]]{8,42}[0-9০-৯]""")
        for (i in lines.indices) {
            if (i in usedIndices) continue
            val match = nidRegex.find(lines[i].text)
            if (match != null) {
                val digits = DigitNormalizer.extractDigitsOnly(cleanBoxedSeparators(match.value))
                if (digits.length == 10 || digits.length == 13 || digits.length == 17) {
                    usedIndices.add(i)
                    return MatchedValue(digits, match.value.trim(), lines[i].confidence)
                }
            }
        }
        return null
    }

    private fun findBirthRegNumber(
        lines: List<OcrLine>,
        labels: List<String>,
        usedIndices: MutableSet<Int>,
        prefer17Digits: Boolean,
    ): MatchedValue? {
        for (i in lines.indices) {
            if (i in usedIndices) continue
            val text = lines[i].text
            val matched = labels.firstOrNull { containsLabel(text, it) } ?: continue
            val after = stripLabelPrefix(text, matched)
            val digits = DigitNormalizer.extractDigitsOnly(cleanBoxedSeparators(after))
            if (digits.length >= 8) {
                usedIndices.add(i)
                return MatchedValue(digits, after, lines[i].confidence)
            }
            if (i + 1 < lines.size && (i + 1) !in usedIndices) {
                val next = lines[i + 1].text
                val nextDigits = DigitNormalizer.extractDigitsOnly(cleanBoxedSeparators(next))
                if (nextDigits.length >= 8) {
                    usedIndices.add(i)
                    usedIndices.add(i + 1)
                    return MatchedValue(nextDigits, next, (lines[i].confidence + lines[i + 1].confidence) / 2f)
                }
            }
        }
        if (prefer17Digits) {
            val brnRegex = Regex("""[0-9০-৯][0-9০-৯\s\-|¦\[\]]{15,52}[0-9০-৯]""")
            for (i in lines.indices) {
                if (i in usedIndices) continue
                val match = brnRegex.find(lines[i].text)
                if (match != null) {
                    val digits = DigitNormalizer.extractDigitsOnly(cleanBoxedSeparators(match.value))
                    if (digits.length == 17) {
                        usedIndices.add(i)
                        return MatchedValue(digits, match.value.trim(), lines[i].confidence)
                    }
                }
            }
        }
        return null
    }

    private fun findBloodGroup(lines: List<OcrLine>): MatchedValue? {
        val labelMatch = lines.firstOrNull {
            containsLabel(it.text, "Blood Group") || containsLabel(it.text, "রক্তের গ্রুপ")
        }
        val bgRegex = Regex("""\b(AB|A|B|O)\s*([+-]|ve\b|positive\b|negative\b)(?=$|[\s,.;])""", RegexOption.IGNORE_CASE)
        if (labelMatch != null) {
            val m = bgRegex.find(labelMatch.text)
            if (m != null) {
                val normalized = normalizeBloodGroup(m.groupValues[1], m.groupValues[2])
                return MatchedValue(normalized, m.value, labelMatch.confidence)
            }
        }
        for (line in lines) {
            val m = bgRegex.find(line.text)
            if (m != null) {
                val normalized = normalizeBloodGroup(m.groupValues[1], m.groupValues[2])
                return MatchedValue(normalized, m.value, line.confidence)
            }
        }
        return null
    }

    private fun normalizeBloodGroup(group: String, rh: String): String {
        val sign = when {
            rh.contains("-") || rh.equals("negative", ignoreCase = true) -> "-"
            else -> "+"
        }
        return "${group.uppercase()}$sign"
    }

    private fun findGender(lines: List<OcrLine>, usedIndices: MutableSet<Int>): MatchedValue? {
        val labels = listOf("লিঙ্গ", "Gender", "Sex")
        for (i in lines.indices) {
            if (i in usedIndices) continue
            val text = lines[i].text
            val label = labels.firstOrNull { containsLabel(text, it) }
            if (label != null) {
                val after = cleanNoiseText(stripLabelPrefix(text, label))
                if (after.isNotBlank()) {
                    usedIndices.add(i)
                    return MatchedValue(after, after, lines[i].confidence)
                }
            }
            val lower = text.lowercase()
            when {
                text.contains("পুরুষ") || Regex("""\bmale\b""").containsMatchIn(lower) -> {
                    usedIndices.add(i)
                    val v = if (text.contains("পুরুষ") && lower.contains("male")) "পুরুষ / Male"
                    else if (text.contains("পুরুষ")) "পুরুষ" else "Male"
                    return MatchedValue(v, text, lines[i].confidence)
                }
                text.contains("মহিলা") || text.contains("নারী") || Regex("""\bfemale\b""").containsMatchIn(lower) -> {
                    usedIndices.add(i)
                    val v = if (text.contains("মহিলা") && lower.contains("female")) "মহিলা / Female"
                    else if (text.contains("মহিলা")) "মহিলা" else "Female"
                    return MatchedValue(v, text, lines[i].confidence)
                }
            }
        }
        return null
    }

    private fun findAddress(
        lines: List<OcrLine>,
        labels: List<String>,
        stopLabels: List<String>,
    ): MatchedValue? {
        for (i in lines.indices) {
            val text = lines[i].text
            val label = labels.firstOrNull { containsLabel(text, it) } ?: continue
            val collected = mutableListOf<String>()
            val confidences = mutableListOf<Float>()
            val firstPart = cleanNoiseText(stripLabelPrefix(text, label), isMultiline = true)
            if (firstPart.isNotBlank()) {
                collected.add(firstPart)
                confidences.add(lines[i].confidence)
            }
            var j = i + 1
            while (j < lines.size && collected.size < 3) {
                val next = cleanNoiseText(lines[j].text, isMultiline = true)
                if (next.isBlank() || startsWithAnyLabel(next, stopLabels)) break
                collected.add(next)
                confidences.add(lines[j].confidence)
                j++
            }
            if (collected.isNotEmpty()) {
                val joined = collected.joinToString(", ")
                val avgConf = confidences.average().toFloat()
                return MatchedValue(joined, joined, avgConf)
            }
        }
        return null
    }

    private fun containsLabel(line: String, label: String): Boolean {
        val normalizedLine = line.replace("ঃ", ":").trim()
        val normalizedLabel = label.replace("ঃ", ":").trim()
        return normalizedLine.contains(normalizedLabel, ignoreCase = true)
    }

    private fun isPrecededByOtherFieldPrefix(line: String, label: String): Boolean {
        val normalizedLabel = label.replace("ঃ", ":").trim().trimEnd(':')
        if (!normalizedLabel.equals("Name", ignoreCase = true) && normalizedLabel != "নাম") {
            return false
        }
        val normalizedLine = line.replace("ঃ", ":")
        val idx = normalizedLine.indexOf(normalizedLabel, ignoreCase = true)
        if (idx <= 0) return false
        val prefix = normalizedLine.substring(0, idx)
        val conflictingPrefixes = listOf(
            "পিতা", "মাতা", "স্বামী", "স্ত্রী", "নিবন্ধন", "কার্যালয়", "স্থান",
            "Father", "Mother", "Husband", "Spouse", "Office", "Place",
        )
        return conflictingPrefixes.any { prefix.contains(it, ignoreCase = true) }
    }

    private fun startsWithAnyLabel(line: String, labels: List<String>): Boolean {
        val clean = line.replace("ঃ", ":").trim()
        return labels.any { label ->
            clean.startsWith(label.replace("ঃ", ":"), ignoreCase = true)
        }
    }

    private fun stripLabelPrefix(line: String, label: String): String {
        val idx = line.indexOf(label, ignoreCase = true)
        if (idx < 0) return line.trim()
        var after = line.substring(idx + label.length).trim()
        after = after.trimStart(':', 'ঃ', '-', '.', ';', ' ')
        return after.trim()
    }

    private fun checkScriptPreference(text: String, preferBangla: Boolean, preferEnglish: Boolean): Boolean {
        if (preferBangla) return DigitNormalizer.containsBanglaScript(text)
        if (preferEnglish) return DigitNormalizer.containsEnglishLetters(text)
        return true
    }

    private fun buildField(
        key: String,
        labelEn: String,
        labelBn: String,
        matched: MatchedValue?,
        category: FieldCategory,
        group: FieldGroup,
        isMultiline: Boolean = false,
    ): ExtractedField {
        val value = matched?.value?.trim().orEmpty()
        val conf = matched?.confidence
        return ExtractedField(
            key = key,
            labelEn = labelEn,
            labelBn = labelBn,
            value = value,
            rawOcrValue = matched?.rawValue?.trim().orEmpty(),
            confidence = conf,
            isLowConfidence = value.isNotEmpty() && conf != null && conf < LOW_CONFIDENCE_THRESHOLD,
            category = category,
            group = group,
            isMultiline = isMultiline,
        )
    }

    private fun buildNormalizedNumberField(
        key: String,
        labelEn: String,
        labelBn: String,
        matched: MatchedValue?,
        group: FieldGroup,
    ): ExtractedField {
        val raw = matched?.rawValue?.trim().orEmpty()
        val normalized = if (raw.isNotEmpty()) DigitNormalizer.normalizeNumberField(raw) else ""
        val conf = matched?.confidence
        return ExtractedField(
            key = key,
            labelEn = labelEn,
            labelBn = labelBn,
            value = normalized,
            rawOcrValue = raw,
            confidence = conf,
            isLowConfidence = normalized.isNotEmpty() && conf != null && conf < LOW_CONFIDENCE_THRESHOLD,
            category = FieldCategory.NUMBER,
            group = group,
        )
    }

    private fun buildNormalizedDateField(
        key: String,
        labelEn: String,
        labelBn: String,
        matched: MatchedValue?,
        group: FieldGroup,
    ): ExtractedField {
        val raw = matched?.rawValue?.trim().orEmpty()
        val normalized = if (matched != null) {
            extractBestDateMatch(matched.value, allowContiguousBoxedDigits = true)
                ?: DigitNormalizer.normalizeDateField(raw)
        } else ""
        val conf = matched?.confidence
        return ExtractedField(
            key = key,
            labelEn = labelEn,
            labelBn = labelBn,
            value = normalized,
            rawOcrValue = raw,
            confidence = conf,
            isLowConfidence = normalized.isNotEmpty() && conf != null && conf < LOW_CONFIDENCE_THRESHOLD,
            category = FieldCategory.NUMBER,
            group = group,
        )
    }
}

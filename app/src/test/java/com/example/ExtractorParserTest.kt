package com.example

import com.example.ocr.DigitNormalizer
import com.example.ocr.DocumentParser
import com.example.ocr.OcrLine
import com.example.ocr.OcrResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtractorParserTest {

    @Test
    fun banglaDigitsConvertToEnglishPreservingLeadingZeros() {
        assertEquals("0123456789", DigitNormalizer.convertBanglaDigitsToEnglish("০১২৩৪৫৬৭৮৯"))
        assertEquals("00199512345678901", DigitNormalizer.normalizeNumberField("০০১৯৯৫১২৩৪৫৬৭৮৯০১"))
        assertEquals("15 Aug 1995", DigitNormalizer.normalizeDateField("১৫ আগষ্ট ১৯৯৫"))
    }

    @Test
    fun nidParserExtractsBilingualFieldsAndFlagsLowConfidence() {
        val sampleLines = listOf(
            OcrLine("নাম: মোঃ রফিকুল ইসলাম", 91f),
            OcrLine("Name: MD RAFIQUL ISLAM", 88f),
            OcrLine("পিতা: মোঃ আব্দুল করিম", 85f),
            OcrLine("Father: MD ABDUL KARIM", 86f),
            OcrLine("মাতা: মোছাঃ আমেনা বেগম", 84f),
            OcrLine("Mother: MST AMENA BEGUM", 82f),
            OcrLine("Date of Birth: ১৫/০৮/১৯৯২", 65f),
            OcrLine("NID No: ০০১৯৯২৫৬৭৮", 90f),
            OcrLine("Blood Group: O+", 78f),
            OcrLine("ঠিকানা: গ্রাম- মিরপুর, ডাকঘর- ঢাকা ১২১৬", 80f),
        )
        val result = OcrResult(
            rawText = sampleLines.joinToString("\n") { it.text },
            meanConfidence = 83f,
            lines = sampleLines,
        )

        val fields = DocumentParser.parseNidCard(result).associateBy { it.key }
        assertEquals("মোঃ রফিকুল ইসলাম", fields["name_bn"]?.value)
        assertEquals("MD RAFIQUL ISLAM", fields["name_en"]?.value)
        assertEquals("মোঃ আব্দুল করিম", fields["father_bn"]?.value)
        assertEquals("MD ABDUL KARIM", fields["father_en"]?.value)
        assertEquals("মোছাঃ আমেনা বেগম", fields["mother_bn"]?.value)
        assertEquals("MST AMENA BEGUM", fields["mother_en"]?.value)
        assertEquals("15/08/1992", fields["dob"]?.value)
        assertEquals("১৫/০৮/১৯৯২", fields["dob"]?.rawOcrValue)
        assertTrue(fields["dob"]?.isLowConfidence == true)
        assertEquals("0019925678", fields["nid_number"]?.value)
        assertEquals("O+", fields["blood_group"]?.value)
        assertTrue(fields["address"]?.value?.contains("মিরপুর") == true)
    }

    @Test
    fun nidParserCleansNoisyTokensIsolatesAddressAndFixesBrokenDates() {
        val noisyLines = listOf(
            OcrLine("ঠিকানা: গ্রাম- শিমুলতলী, ডাকঘর- গাজীপুর, জেলা- গাজীপুর", 82f),
            OcrLine("নাম: as মোঃ কামরুল হাসান । চু _]", 76f),
            OcrLine("as MD KAMRUL HASAN | / 4", 79f),
            OcrLine("পিতা: ১. মোঃ মোবারক আলী / 4", 75f),
            OcrLine("মাতা: _ মোছাঃ হালিমা খাতুন |", 74f),
            OcrLine("Date of Birth: 0 5 Aug 1995", 81f),
            OcrLine("NID No: 1995331024501", 88f),
        )
        val result = OcrResult(
            rawText = noisyLines.joinToString("\n") { it.text },
            meanConfidence = 79f,
            lines = noisyLines,
        )

        val fields = DocumentParser.parseNidCard(result).associateBy { it.key }
        assertEquals("মোঃ কামরুল হাসান", fields["name_bn"]?.value)
        assertEquals("MD KAMRUL HASAN", fields["name_en"]?.value)
        assertEquals("মোঃ মোবারক আলী", fields["father_bn"]?.value)
        assertEquals("মোছাঃ হালিমা খাতুন", fields["mother_bn"]?.value)
        assertEquals("05 Aug 1995", fields["dob"]?.value)
        assertEquals("1995331024501", fields["nid_number"]?.value)
        // English parent fields not on card must remain blank, never guessed
        assertEquals("", fields["father_en"]?.value)
        assertEquals("", fields["mother_en"]?.value)
        assertTrue(fields["address"]?.value?.contains("শিমুলতলী") == true)
    }

    @Test
    fun birthCertificateParserExtracts14FieldsWithoutGuessingMissingData() {
        val sampleLines = listOf(
            OcrLine("নিবন্ধন নম্বর: ০০৪৫১২", 88f),
            OcrLine("জন্ম নিবন্ধন নম্বর: ২০০১০৯১২৩৪৫৬৭৮৯০১", 92f),
            OcrLine("নাম: তানজিনা আক্তার", 87f),
            OcrLine("Name: TANZINA AKTER", 89f),
            OcrLine("জন্ম তারিখ: ০১ জানুয়ারি ২০০১", 84f),
            OcrLine("লিঙ্গ: মহিলা / Female", 85f),
            OcrLine("পিতার নাম: মোঃ জসিম উদ্দিন", 86f),
            OcrLine("পিতার জন্ম নিবন্ধন নম্বর: ১৯৭৫০৯১২৩৪৫৬৭৮৯০১", 81f),
            OcrLine("মাতার নাম: সালেহা বেগম", 85f),
            OcrLine("জন্মস্থান: ঢাকা, বাংলাদেশ", 80f),
            OcrLine("স্থায়ী ঠিকানা: মিরপুর-১০, ঢাকা", 82f),
            OcrLine("নিবন্ধনের তারিখ: ১০/০৫/২০১৮", 84f),
            OcrLine("নিবন্ধক কার্যালয়: ঢাকা উত্তর সিটি কর্পোরেশন", 79f),
        )
        val result = OcrResult(
            rawText = sampleLines.joinToString("\n") { it.text },
            meanConfidence = 84f,
            lines = sampleLines,
        )

        val fields = DocumentParser.parseBirthCertificate(result).associateBy { it.key }
        assertEquals("004512", fields["reg_number"]?.value)
        assertEquals("20010912345678901", fields["birth_reg_number"]?.value)
        assertEquals("তানজিনা আক্তার", fields["name_bn"]?.value)
        assertEquals("TANZINA AKTER", fields["name_en"]?.value)
        assertEquals("01 Jan 2001", fields["dob"]?.value)
        assertEquals("মহিলা / Female", fields["gender"]?.value)
        assertEquals("মোঃ জসিম উদ্দিন", fields["father_bn"]?.value)
        assertEquals("", fields["father_en"]?.value)
        assertEquals("19750912345678901", fields["father_brn"]?.value)
        assertEquals("সালেহা বেগম", fields["mother_bn"]?.value)
        assertEquals("", fields["mother_en"]?.value)
        assertEquals("", fields["mother_brn"]?.value)
        assertFalse(fields["mother_brn"]?.isLowConfidence == true)
        assertEquals("ঢাকা, বাংলাদেশ", fields["birthplace"]?.value)
        assertEquals("মিরপুর-১০, ঢাকা", fields["permanent_address"]?.value)
        assertEquals("10/05/2018", fields["reg_date"]?.value)
        assertEquals("ঢাকা উত্তর সিটি কর্পোরেশন", fields["issuing_office"]?.value)
    }

    @Test
    fun boxedBanglaDigitsDatesAndDivisionAddressGuardParseCleanly() {
        val boxedLines = listOf(
            OcrLine("জন্ম নিবন্ধন নম্বর: | ২ | ০ | ০ | ১ | ০ | ৯ | ১ | ২ | ৩ | ৪ | ৫ | ৬ | ৭ | ৮ | ৯ | ০ | ১ |", 85f),
            OcrLine("নাম: মাহফুজুর রহমান", 86f),
            OcrLine("জন্ম তারিখ: | ০ | ৫ | / | ০ | ৮ | / | ১ | ৯ | ৯ | ৫ |", 83f),
            OcrLine("পিতার নাম: মোঃ রফিকুল ইসলাম", 84f),
            OcrLine("Father's Name: MD RAFIQUL ISLAM", 82f),
            OcrLine("মাতার নাম: বিভাগ: ঢাকা, জেলা: ঢাকা", 79f),
        )
        val result = OcrResult(
            rawText = boxedLines.joinToString("\n") { it.text },
            meanConfidence = 83f,
            lines = boxedLines,
        )

        val fields = DocumentParser.parseBirthCertificate(result).associateBy { it.key }
        assertEquals("20010912345678901", fields["birth_reg_number"]?.value)
        assertEquals("05/08/1995", fields["dob"]?.value)
        assertEquals("মাহফুজুর রহমান", fields["name_bn"]?.value)
        assertEquals("মোঃ রফিকুল ইসলাম", fields["father_bn"]?.value)
        assertEquals("MD RAFIQUL ISLAM", fields["father_en"]?.value)
        // Division/district address keywords must never leak into Mother's Name
        assertEquals("", fields["mother_bn"]?.value)
    }

    @Test
    fun boxed8DigitDobWithoutSlashesParsesWhenLabeled() {
        val lines = listOf(
            OcrLine("নাম: মোঃ সুমন মিয়া", 88f),
            OcrLine("Date of Birth: | ০ | ৫ | ০ | ৮ | ১ | ৯ | ৯ | ৫ |", 84f),
            OcrLine("NID No: [ ১ | ৯ | ৯ | ৫ | ৩ | ৩ | ১ | ০ | ২ | ৪ | ৫ | ০ | ১ ]", 86f),
        )
        val result = OcrResult(
            rawText = lines.joinToString("\n") { it.text },
            meanConfidence = 86f,
            lines = lines,
        )

        val fields = DocumentParser.parseNidCard(result).associateBy { it.key }
        assertEquals("05/08/1995", fields["dob"]?.value)
        assertEquals("1995331024501", fields["nid_number"]?.value)
    }
}

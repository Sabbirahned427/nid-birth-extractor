package com.example.ocr

object DigitNormalizer {

    private val banglaToEnglishMap = mapOf(
        '০' to '0',
        '১' to '1',
        '২' to '2',
        '৩' to '3',
        '৪' to '4',
        '৫' to '5',
        '৬' to '6',
        '৭' to '7',
        '৮' to '8',
        '৯' to '9',
    )

    private val banglaMonths = mapOf(
        "জানুয়ারি" to "Jan",
        "জানুয়ারি" to "Jan",
        "জানুয়ারী" to "Jan",
        "জানুয়ারী" to "Jan",
        "ফেব্রুয়ারি" to "Feb",
        "ফেব্রুয়ারি" to "Feb",
        "ফেব্রুয়ারী" to "Feb",
        "মার্চ" to "Mar",
        "এপ্রিল" to "Apr",
        "মে" to "May",
        "জুন" to "Jun",
        "জুলাই" to "Jul",
        "আগস্ট" to "Aug",
        "আগষ্ট" to "Aug",
        "সেপ্টেম্বর" to "Sep",
        "অক্টোবর" to "Oct",
        "নভেম্বর" to "Nov",
        "ডিসেম্বর" to "Dec",
    )

    fun convertBanglaDigitsToEnglish(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(banglaToEnglishMap[ch] ?: ch)
        }
        return sb.toString()
    }

    fun containsBanglaDigits(input: String): Boolean {
        return input.any { it in banglaToEnglishMap }
    }

    fun containsBanglaScript(input: String): Boolean {
        return input.any { ch -> ch in '\u0980'..'\u09FF' }
    }

    fun containsEnglishLetters(input: String): Boolean {
        return input.any { it in 'A'..'Z' || it in 'a'..'z' }
    }

    fun extractDigitsOnly(input: String): String {
        val converted = convertBanglaDigitsToEnglish(input)
        return buildString {
            for (ch in converted) {
                if (ch in '0'..'9') append(ch)
            }
        }
    }

    fun normalizeNumberField(input: String): String {
        val converted = convertBanglaDigitsToEnglish(input).trim()
        // Keep only digits when clearly an ID/registration number, preserving leading zeros
        val digits = extractDigitsOnly(converted)
        return digits.ifEmpty { converted }
    }

    fun normalizeDateField(input: String): String {
        var result = convertBanglaDigitsToEnglish(input).trim()
        for ((bnMonth, enMonth) in banglaMonths) {
            if (result.contains(bnMonth)) {
                result = result.replace(bnMonth, enMonth)
            }
        }
        return result.replace(Regex("\\s+"), " ").trim()
    }
}

package com.example.ocr

enum class DocumentType(
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
) {
    NID_CARD(
        titleEn = "NID Card Extractor",
        titleBn = "জাতীয় পরিচয়পত্র",
        subtitleEn = "Old & Smart NID • Front & Back",
    ),
    BIRTH_CERTIFICATE(
        titleEn = "Birth Certificate Extractor",
        titleBn = "জন্ম নিবন্ধন সনদ",
        subtitleEn = "Bangla, English & Bilingual BDRIS",
    ),
}

enum class OcrLanguage(
    val tesseractCode: String,
    val labelEn: String,
    val labelBn: String,
) {
    BANGLA_ENGLISH("ben+eng", "Bangla + English", "বাংলা + ইংরেজি"),
    BANGLA("ben", "Bangla", "বাংলা"),
    ENGLISH("eng", "English", "ইংরেজি"),
}

enum class UiLanguage {
    BILINGUAL,
    ENGLISH,
    BANGLA,
}

enum class FieldCategory {
    TEXT_BN,
    TEXT_EN,
    NUMBER,
    MIXED,
}

enum class FieldGroup(
    val titleEn: String,
    val titleBn: String,
) {
    PERSONAL("Personal Info", "ব্যক্তিগত তথ্য"),
    PARENTS("Parent Info", "পিতা-মাতার তথ্য"),
    ID_BIRTH("ID & Birth Info", "পরিচয় ও জন্ম সংক্রান্ত তথ্য"),
}

data class ExtractedField(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val value: String,
    val rawOcrValue: String = "",
    val confidence: Float? = null,
    val isLowConfidence: Boolean = false,
    val category: FieldCategory = FieldCategory.MIXED,
    val group: FieldGroup = FieldGroup.PERSONAL,
    val isMultiline: Boolean = false,
)

data class OcrLine(
    val text: String,
    val confidence: Float,
)

data class OcrResult(
    val rawText: String,
    val meanConfidence: Float,
    val lines: List<OcrLine>,
)

data class ImageAdjustments(
    val rotationDegrees: Int = 0,
    val brightness: Float = 0f,     // -80f .. +80f
    val contrast: Float = 1.2f,     // 0.6f .. 2.2f
    val enhanceForOcr: Boolean = true, // Grayscale + contrast + low-res upscaling
    val photocopyThresholdSharpen: Boolean = false, // Sharpen + threshold for faded photocopies
    val cropLeftFrac: Float = 0f,
    val cropTopFrac: Float = 0f,
    val cropRightFrac: Float = 1f,
    val cropBottomFrac: Float = 1f,
) {
    val hasCrop: Boolean
        get() = cropLeftFrac > 0.01f || cropTopFrac > 0.01f || cropRightFrac < 0.99f || cropBottomFrac < 0.99f
}

data class OcrProgressState(
    val isRunning: Boolean = false,
    val progressPercent: Int = 0,
    val statusMessage: String = "",
)

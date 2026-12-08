package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ocr.DigitNormalizer
import com.example.ocr.DocumentParser
import com.example.ocr.DocumentType
import com.example.ocr.ExtractedField
import com.example.ocr.FieldCategory
import com.example.ocr.ImageAdjustments
import com.example.ocr.ImagePreprocessor
import com.example.ocr.OcrLanguage
import com.example.ocr.OcrProgressState
import com.example.ocr.OcrResult
import com.example.ocr.UiLanguage
import com.example.ocr.WebViewOcrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ExtractorUiState(
    val selectedDocType: DocumentType? = null,
    val uiLanguage: UiLanguage = UiLanguage.BILINGUAL,
    val ocrLanguage: OcrLanguage = OcrLanguage.BANGLA_ENGLISH,
    val originalBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val adjustments: ImageAdjustments = ImageAdjustments(),
    val isCropMode: Boolean = false,
    val ocrProgress: OcrProgressState = OcrProgressState(),
    val ocrResult: OcrResult? = null,
    val extractedFields: List<ExtractedField> = emptyList(),
    val errorMessage: String? = null,
    val showRawOcrModal: Boolean = false,
    val toastMessage: String? = null,
)

class ExtractorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ExtractorUiState())
    val uiState: StateFlow<ExtractorUiState> = _uiState.asStateFlow()

    fun selectDocumentType(docType: DocumentType) {
        _uiState.update {
            it.copy(
                selectedDocType = docType,
                extractedFields = DocumentParser.emptyFields(docType),
                ocrResult = null,
                errorMessage = null,
            )
        }
    }

    fun navigateBackToDashboard(context: Context, ocrEngine: WebViewOcrEngine?) {
        clearSessionData(context, ocrEngine, keepDocType = false)
    }

    fun setUiLanguage(language: UiLanguage) {
        _uiState.update { it.copy(uiLanguage = language) }
    }

    fun setOcrLanguage(language: OcrLanguage) {
        _uiState.update { it.copy(ocrLanguage = language) }
    }

    fun toggleCropMode(enabled: Boolean) {
        _uiState.update { it.copy(isCropMode = enabled) }
    }

    fun setShowRawOcrModal(show: Boolean) {
        _uiState.update { it.copy(showRawOcrModal = show) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun loadImageFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, ocrResult = null, extractedFields = emptyList()) }
            val decoded = withContext(Dispatchers.IO) {
                ImagePreprocessor.decodeUriWithExif(context, uri)
            }
            if (decoded == null) {
                _uiState.update { it.copy(errorMessage = "Could not load selected image. Supported formats: JPG, JPEG, PNG, WEBP.") }
                return@launch
            }
            val defaultAdj = ImageAdjustments()
            val preview = withContext(Dispatchers.Default) {
                ImagePreprocessor.applyAdjustments(decoded, defaultAdj, forOcrExecution = false)
            }
            val docType = _uiState.value.selectedDocType
            _uiState.update { current ->
                current.originalBitmap?.recycle()
                current.previewBitmap?.recycle()
                current.copy(
                    originalBitmap = decoded,
                    previewBitmap = preview,
                    adjustments = defaultAdj,
                    isCropMode = false,
                    ocrResult = null,
                    extractedFields = if (docType != null) DocumentParser.emptyFields(docType) else emptyList(),
                )
            }
        }
    }

    fun rotateImage(deltaDegrees: Int) {
        updateAdjustments { adj ->
            adj.copy(rotationDegrees = ((adj.rotationDegrees + deltaDegrees) % 360 + 360) % 360)
        }
    }

    fun updateBrightness(brightness: Float) {
        updateAdjustments { it.copy(brightness = brightness) }
    }

    fun updateContrast(contrast: Float) {
        updateAdjustments { it.copy(contrast = contrast) }
    }

    fun toggleEnhanceForOcr() {
        updateAdjustments { it.copy(enhanceForOcr = !it.enhanceForOcr) }
    }

    fun togglePhotocopyThresholdSharpen() {
        updateAdjustments { it.copy(photocopyThresholdSharpen = !it.photocopyThresholdSharpen) }
    }

    fun updateCropRect(left: Float, top: Float, right: Float, bottom: Float) {
        updateAdjustments {
            it.copy(
                cropLeftFrac = left.coerceIn(0f, 0.9f),
                cropTopFrac = top.coerceIn(0f, 0.9f),
                cropRightFrac = right.coerceIn(0.1f, 1f),
                cropBottomFrac = bottom.coerceIn(0.1f, 1f),
            )
        }
    }

    fun resetImageAdjustments() {
        updateAdjustments { ImageAdjustments() }
    }

    private fun updateAdjustments(transform: (ImageAdjustments) -> ImageAdjustments) {
        val currentState = _uiState.value
        val orig = currentState.originalBitmap ?: return
        val newAdj = transform(currentState.adjustments)
        _uiState.update { it.copy(adjustments = newAdj) }
        viewModelScope.launch {
            val preview = withContext(Dispatchers.Default) {
                ImagePreprocessor.applyAdjustments(orig, newAdj, forOcrExecution = false)
            }
            _uiState.update { state ->
                if (state.previewBitmap !== state.originalBitmap) {
                    state.previewBitmap?.recycle()
                }
                state.copy(previewBitmap = preview)
            }
        }
    }

    fun runOcr(ocrEngine: WebViewOcrEngine) {
        val state = _uiState.value
        val orig = state.originalBitmap
        if (orig == null) {
            _uiState.update { it.copy(errorMessage = "Please upload or capture a document image first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    errorMessage = null,
                    ocrProgress = OcrProgressState(isRunning = true, progressPercent = 5, statusMessage = "Optimizing image for OCR..."),
                )
            }
            val dataUrl = withContext(Dispatchers.Default) {
                val ocrBitmap = ImagePreprocessor.applyAdjustments(orig, state.adjustments, forOcrExecution = true)
                val url = ImagePreprocessor.bitmapToBase64DataUrl(ocrBitmap)
                if (ocrBitmap !== orig) ocrBitmap.recycle()
                url
            }
            ocrEngine.recognize(dataUrl, state.ocrLanguage)
        }
    }

    fun onOcrProgress(percent: Int, status: String) {
        _uiState.update {
            it.copy(
                ocrProgress = OcrProgressState(
                    isRunning = true,
                    progressPercent = percent,
                    statusMessage = status,
                )
            )
        }
    }

    fun onOcrSuccess(result: OcrResult) {
        val docType = _uiState.value.selectedDocType ?: DocumentType.NID_CARD
        val fields = DocumentParser.parse(docType, result)
        _uiState.update {
            it.copy(
                ocrProgress = OcrProgressState(isRunning = false, progressPercent = 100, statusMessage = "Completed"),
                ocrResult = result,
                extractedFields = fields,
                errorMessage = if (result.rawText.isBlank()) {
                    "No readable text was detected. Try cropping closer, rotating, or adjusting contrast."
                } else null,
            )
        }
    }

    fun onOcrError(message: String) {
        _uiState.update {
            it.copy(
                ocrProgress = OcrProgressState(isRunning = false, progressPercent = 0, statusMessage = ""),
                errorMessage = message,
            )
        }
    }

    fun updateFieldValue(key: String, newValue: String) {
        _uiState.update { state ->
            val updated = state.extractedFields.map { field ->
                if (field.key == key) {
                    field.copy(value = newValue, isLowConfidence = false)
                } else {
                    field
                }
            }
            state.copy(extractedFields = updated)
        }
    }

    fun clearSessionData(context: Context, ocrEngine: WebViewOcrEngine?, keepDocType: Boolean = true) {
        ocrEngine?.clearMemory()
        viewModelScope.launch(Dispatchers.IO) {
            val captureDir = File(context.cacheDir, "captures")
            if (captureDir.exists()) {
                captureDir.listFiles()?.forEach { it.delete() }
            }
        }
        _uiState.update { current ->
            current.originalBitmap?.recycle()
            if (current.previewBitmap !== current.originalBitmap) {
                current.previewBitmap?.recycle()
            }
            val nextDocType = if (keepDocType) current.selectedDocType else null
            ExtractorUiState(
                selectedDocType = nextDocType,
                uiLanguage = current.uiLanguage,
                ocrLanguage = current.ocrLanguage,
                extractedFields = if (nextDocType != null) DocumentParser.emptyFields(nextDocType) else emptyList(),
            )
        }
    }

    fun buildCopyAllText(): String {
        val state = _uiState.value
        val nonBlank = state.extractedFields.filter { it.value.isNotBlank() }
        if (nonBlank.isEmpty()) return ""
        val docTitle = state.selectedDocType?.titleEn ?: "Document"
        val sb = StringBuilder()
        sb.appendLine("=== $docTitle ===")
        nonBlank.groupBy { it.group }.forEach { (group, groupFields) ->
            sb.appendLine()
            sb.appendLine("[${group.titleEn}]")
            groupFields.forEach { field ->
                sb.appendLine("${field.labelEn}: ${field.value}")
            }
        }
        return sb.toString().trim()
    }

    fun buildCopyNumbersText(): String {
        return _uiState.value.extractedFields
            .filter { it.category == FieldCategory.NUMBER && it.value.isNotBlank() }
            .joinToString("\n") { "${it.labelEn}: ${it.value}" }
    }

    fun buildCopyEnglishText(): String {
        return _uiState.value.extractedFields
            .filter { field ->
                field.value.isNotBlank() &&
                    (field.category == FieldCategory.TEXT_EN ||
                        field.category == FieldCategory.NUMBER ||
                        (field.category == FieldCategory.MIXED && DigitNormalizer.containsEnglishLetters(field.value)))
            }
            .joinToString("\n") { "${it.labelEn}: ${it.value}" }
    }

    fun buildCopyBanglaText(): String {
        return _uiState.value.extractedFields
            .filter { field ->
                field.value.isNotBlank() &&
                    (field.category == FieldCategory.TEXT_BN ||
                        DigitNormalizer.containsBanglaScript(field.value))
            }
            .joinToString("\n") { "${it.labelBn}: ${it.value}" }
    }

    fun buildExportTxtContent(): String {
        val state = _uiState.value
        val docTitle = state.selectedDocType?.titleEn ?: "Document"
        val sb = StringBuilder()
        sb.appendLine("==========================================")
        sb.appendLine("NID & Birth Certificate Data Extractor")
        sb.appendLine("Document Type: $docTitle")
        sb.appendLine("==========================================")
        sb.appendLine()
        state.extractedFields.forEach { field ->
            val v = field.value.ifBlank { "(Not detected)" }
            sb.appendLine("${field.labelEn} (${field.labelBn}): $v")
            if (field.rawOcrValue.isNotBlank() && field.rawOcrValue != field.value) {
                sb.appendLine("  [Original OCR]: ${field.rawOcrValue}")
            }
        }
        sb.appendLine()
        sb.appendLine("--- Original Raw OCR Output ---")
        sb.appendLine(state.ocrResult?.rawText.orEmpty())
        sb.appendLine()
        sb.appendLine("DISCLAIMER: Data extraction assistant only, not an official verification service.")
        return sb.toString()
    }

    fun buildPrintableHtml(): String {
        val state = _uiState.value
        val docTitle = escapeHtml(state.selectedDocType?.titleEn ?: "Document")
        val rows = state.extractedFields.joinToString("") { field ->
            val v = escapeHtml(field.value.ifBlank { "—" })
            val rawNote = if (field.rawOcrValue.isNotBlank() && field.rawOcrValue != field.value) {
                "<div style='font-size:11px;color:#475569;'>OCR: ${escapeHtml(field.rawOcrValue)}</div>"
            } else ""
            "<tr><td style='padding:8px;border:1px solid #cbd5e1;font-weight:600;width:38%;'>${escapeHtml(field.labelEn)}<br><small style='color:#64748b;'>${escapeHtml(field.labelBn)}</small></td><td style='padding:8px;border:1px solid #cbd5e1;'>${v}${rawNote}</td></tr>"
        }
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="utf-8"><title>$docTitle</title></head>
            <body style="font-family:sans-serif;padding:24px;color:#0f172a;">
              <h2 style="color:#0f3d6e;margin-bottom:4px;">NID &amp; Birth Certificate Data Extractor</h2>
              <p style="color:#0e7c5b;font-weight:600;margin-top:0;">$docTitle</p>
              <table style="width:100%;border-collapse:collapse;margin-top:16px;">$rows</table>
              <p style="margin-top:20px;font-size:12px;color:#64748b;">
                Disclaimer: This output was generated locally on-device via OCR. Verify every field against the original document. Not an official government verification service.
              </p>
            </body>
            </html>
        """.trimIndent()
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}

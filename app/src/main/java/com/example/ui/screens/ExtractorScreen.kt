package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ocr.DocumentType
import com.example.ocr.ExtractedField
import com.example.ocr.OcrLanguage
import com.example.ui.components.ExtractedFieldsSection
import com.example.ui.components.ImageWorkspaceCard
import com.example.ui.components.PrivacyAndDisclaimerCard
import com.example.ui.components.RawOcrDialog
import com.example.viewmodel.ExtractorUiState

@Composable
fun ExtractorScreen(
    uiState: ExtractorUiState,
    onBack: () -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onCaptureCamera: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onToggleCropMode: () -> Unit,
    onUpdateCropRect: (Float, Float, Float, Float) -> Unit,
    onUpdateBrightness: (Float) -> Unit,
    onUpdateContrast: (Float) -> Unit,
    onToggleEnhance: () -> Unit,
    onTogglePhotocopyThreshold: () -> Unit,
    onResetAdjustments: () -> Unit,
    onSelectOcrLanguage: (OcrLanguage) -> Unit,
    onRunOcr: () -> Unit,
    onUpdateField: (String, String) -> Unit,
    onCopyField: (ExtractedField) -> Unit,
    onCopyAll: () -> Unit,
    onCopyNumbers: () -> Unit,
    onCopyEnglish: () -> Unit,
    onCopyBangla: () -> Unit,
    onDownloadTxt: () -> Unit,
    onPrint: () -> Unit,
    onShowRawOcr: (Boolean) -> Unit,
    onCopyRawText: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        onBack()
    }

    val docType = uiState.selectedDocType ?: DocumentType.NID_CARD

    if (uiState.showRawOcrModal && uiState.ocrResult != null) {
        RawOcrDialog(
            ocrResult = uiState.ocrResult,
            onCopyRaw = onCopyRawText,
            onDismiss = { onShowRawOcr(false) },
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)),
    ) {
        val isTabletTwoPane = maxWidth >= 840.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1200.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header Strip
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "${docType.titleEn} • ${docType.titleBn}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = docType.subtitleEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                if (!uiState.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (isTabletTwoPane) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        ImageWorkspaceCard(
                            previewBitmap = uiState.previewBitmap,
                            adjustments = uiState.adjustments,
                            isCropMode = uiState.isCropMode,
                            ocrLanguage = uiState.ocrLanguage,
                            ocrProgress = uiState.ocrProgress,
                            onPickFromGallery = onPickFromGallery,
                            onPickFromFiles = onPickFromFiles,
                            onCaptureCamera = onCaptureCamera,
                            onRotateLeft = onRotateLeft,
                            onRotateRight = onRotateRight,
                            onToggleCropMode = onToggleCropMode,
                            onUpdateCropRect = onUpdateCropRect,
                            onUpdateBrightness = onUpdateBrightness,
                            onUpdateContrast = onUpdateContrast,
                            onToggleEnhance = onToggleEnhance,
                            onTogglePhotocopyThreshold = onTogglePhotocopyThreshold,
                            onResetAdjustments = onResetAdjustments,
                            onSelectOcrLanguage = onSelectOcrLanguage,
                            onRunOcr = onRunOcr,
                            modifier = Modifier.weight(0.46f),
                        )

                        ExtractedFieldsSection(
                            fields = uiState.extractedFields,
                            ocrResult = uiState.ocrResult,
                            uiLanguage = uiState.uiLanguage,
                            onUpdateField = onUpdateField,
                            onCopyField = onCopyField,
                            onCopyAll = onCopyAll,
                            onCopyNumbers = onCopyNumbers,
                            onCopyEnglish = onCopyEnglish,
                            onCopyBangla = onCopyBangla,
                            onDownloadTxt = onDownloadTxt,
                            onPrint = onPrint,
                            onShowRawOcr = { onShowRawOcr(true) },
                            onClearAll = onClearAll,
                            modifier = Modifier.weight(0.54f),
                        )
                    }
                } else {
                    ImageWorkspaceCard(
                        previewBitmap = uiState.previewBitmap,
                        adjustments = uiState.adjustments,
                        isCropMode = uiState.isCropMode,
                        ocrLanguage = uiState.ocrLanguage,
                        ocrProgress = uiState.ocrProgress,
                        onPickFromGallery = onPickFromGallery,
                        onPickFromFiles = onPickFromFiles,
                        onCaptureCamera = onCaptureCamera,
                        onRotateLeft = onRotateLeft,
                        onRotateRight = onRotateRight,
                        onToggleCropMode = onToggleCropMode,
                        onUpdateCropRect = onUpdateCropRect,
                        onUpdateBrightness = onUpdateBrightness,
                        onUpdateContrast = onUpdateContrast,
                        onToggleEnhance = onToggleEnhance,
                        onTogglePhotocopyThreshold = onTogglePhotocopyThreshold,
                        onResetAdjustments = onResetAdjustments,
                        onSelectOcrLanguage = onSelectOcrLanguage,
                        onRunOcr = onRunOcr,
                    )

                    ExtractedFieldsSection(
                        fields = uiState.extractedFields,
                        ocrResult = uiState.ocrResult,
                        uiLanguage = uiState.uiLanguage,
                        onUpdateField = onUpdateField,
                        onCopyField = onCopyField,
                        onCopyAll = onCopyAll,
                        onCopyNumbers = onCopyNumbers,
                        onCopyEnglish = onCopyEnglish,
                        onCopyBangla = onCopyBangla,
                        onDownloadTxt = onDownloadTxt,
                        onPrint = onPrint,
                        onShowRawOcr = { onShowRawOcr(true) },
                        onClearAll = onClearAll,
                    )
                }

                PrivacyAndDisclaimerCard(uiLanguage = uiState.uiLanguage)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

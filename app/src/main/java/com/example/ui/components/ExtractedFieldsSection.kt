package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ocr.ExtractedField
import com.example.ocr.FieldCategory
import com.example.ocr.OcrResult
import com.example.ocr.UiLanguage
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtractedFieldsSection(
    fields: List<ExtractedField>,
    ocrResult: OcrResult?,
    uiLanguage: UiLanguage,
    onUpdateField: (String, String) -> Unit,
    onCopyField: (ExtractedField) -> Unit,
    onCopyAll: () -> Unit,
    onCopyNumbers: () -> Unit,
    onCopyEnglish: () -> Unit,
    onCopyBangla: () -> Unit,
    onDownloadTxt: () -> Unit,
    onPrint: () -> Unit,
    onShowRawOcr: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "2. Extracted Fields (Editable)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (ocrResult != null) {
                        Text(
                            text = "Mean OCR confidence: ${ocrResult.meanConfidence.toInt()}% • Verify all fields",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (ocrResult != null) {
                    OutlinedButton(
                        onClick = onShowRawOcr,
                        modifier = Modifier.testTag("view_raw_ocr_button"),
                    ) {
                        Icon(Icons.Default.TextSnippet, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Raw OCR")
                    }
                }
            }

            // Bulk Copy & Export Controls
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onCopyAll,
                    enabled = fields.any { it.value.isNotBlank() },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier.testTag("copy_all_button"),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy All Fields")
                }

                FilledTonalButton(
                    onClick = onCopyNumbers,
                    enabled = fields.any { it.category == FieldCategory.NUMBER && it.value.isNotBlank() },
                    modifier = Modifier.testTag("copy_numbers_button"),
                ) {
                    Icon(Icons.Default.Numbers, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy Numbers")
                }

                OutlinedButton(
                    onClick = onCopyEnglish,
                    enabled = fields.any { it.value.isNotBlank() },
                    modifier = Modifier.testTag("copy_english_button"),
                ) {
                    Text("Copy English Text")
                }

                OutlinedButton(
                    onClick = onCopyBangla,
                    enabled = fields.any { it.value.isNotBlank() },
                    modifier = Modifier.testTag("copy_bangla_button"),
                ) {
                    Text("Copy Bangla Text")
                }

                OutlinedButton(
                    onClick = onDownloadTxt,
                    enabled = fields.any { it.value.isNotBlank() },
                    modifier = Modifier.testTag("download_txt_button"),
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save TXT")
                }

                OutlinedButton(
                    onClick = onPrint,
                    enabled = fields.any { it.value.isNotBlank() },
                    modifier = Modifier.testTag("print_button"),
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print")
                }

                OutlinedButton(
                    onClick = onClearAll,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("clear_all_button"),
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset / Clear All")
                }
            }

            if (fields.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Upload or capture a document and tap 'Extract Information (Local OCR)' to populate editable fields here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    fields.forEach { field ->
                        ExtractedFieldRow(
                            field = field,
                            uiLanguage = uiLanguage,
                            onValueChange = { onUpdateField(field.key, it) },
                            onCopy = { onCopyField(field) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtractedFieldRow(
    field: ExtractedField,
    uiLanguage: UiLanguage,
    onValueChange: (String) -> Unit,
    onCopy: () -> Unit,
) {
    val labelText = when (uiLanguage) {
        UiLanguage.ENGLISH -> field.labelEn
        UiLanguage.BANGLA -> field.labelBn
        UiLanguage.BILINGUAL -> "${field.labelEn} • ${field.labelBn}"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = 1.dp,
            color = if (field.isLowConfidence) WarningAmber.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )

                if (field.isLowConfidence) {
                    Surface(
                        color = WarningContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "Low confidence warning",
                                tint = WarningAmber,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Low confidence (${field.confidence?.toInt() ?: 0}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = field.value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_${field.key}"),
                    singleLine = !field.isMultiline,
                    maxLines = if (field.isMultiline) 4 else 1,
                    placeholder = {
                        Text(
                            text = "Not detected (edit manually if needed)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    textStyle = if (field.category == FieldCategory.NUMBER) {
                        MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                )

                FilledTonalButton(
                    onClick = onCopy,
                    enabled = field.value.isNotBlank(),
                    modifier = Modifier.testTag("copy_${field.key}"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = EmeraldSecondary.copy(alpha = 0.14f),
                        contentColor = EmeraldSecondary,
                    ),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy ${field.labelEn}", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
            }

            // Show original OCR text separately if Bangla numerals were converted to English
            if (field.rawOcrValue.isNotBlank() && field.rawOcrValue != field.value) {
                Text(
                    text = "Original OCR: ${field.rawOcrValue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

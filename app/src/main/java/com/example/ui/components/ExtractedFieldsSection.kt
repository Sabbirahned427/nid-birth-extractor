package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ocr.ExtractedField
import com.example.ocr.FieldCategory
import com.example.ocr.FieldGroup
import com.example.ocr.OcrResult
import com.example.ocr.UiLanguage
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import kotlinx.coroutines.delay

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
    var copiedKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedKey) {
        if (copiedKey != null) {
            delay(1600)
            copiedKey = null
        }
    }

    val hasAnyValue = fields.any { it.value.isNotBlank() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Summary & Actions Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (uiLanguage) {
                                UiLanguage.BANGLA -> "উত্তোলিত তথ্য (সম্পাদনাযোগ্য)"
                                else -> "Extracted Information"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (ocrResult != null) {
                                "Mean OCR confidence: ${ocrResult.meanConfidence.toInt()}% • Tap any field to edit"
                            } else {
                                "Upload & run OCR, or fill fields manually"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (ocrResult != null) {
                        OutlinedButton(
                            onClick = onShowRawOcr,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("view_raw_ocr_button"),
                        ) {
                            Icon(Icons.Default.TextSnippet, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Raw OCR")
                        }
                    }
                }

                // Primary Copy All (Formatted) + Reset Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            onCopyAll()
                            copiedKey = "__ALL__"
                        },
                        enabled = hasAnyValue,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (copiedKey == "__ALL__") EmeraldSecondary else NavyPrimary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("copy_all_button"),
                    ) {
                        Icon(
                            imageVector = if (copiedKey == "__ALL__") Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (copiedKey == "__ALL__") "Copied!" else "Copy All (Formatted)")
                    }

                    OutlinedButton(
                        onClick = onClearAll,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clear_all_button"),
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }

                // Secondary Quick-Copy & Export Actions
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onCopyNumbers,
                        enabled = fields.any { it.category == FieldCategory.NUMBER && it.value.isNotBlank() },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("copy_numbers_button"),
                    ) {
                        Icon(Icons.Default.Numbers, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Numbers")
                    }

                    OutlinedButton(
                        onClick = onCopyEnglish,
                        enabled = hasAnyValue,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("copy_english_button"),
                    ) {
                        Text("Copy English")
                    }

                    OutlinedButton(
                        onClick = onCopyBangla,
                        enabled = hasAnyValue,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("copy_bangla_button"),
                    ) {
                        Text("Copy Bangla")
                    }

                    OutlinedButton(
                        onClick = onDownloadTxt,
                        enabled = hasAnyValue,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("download_txt_button"),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save TXT")
                    }

                    OutlinedButton(
                        onClick = onPrint,
                        enabled = hasAnyValue,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("print_button"),
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Print")
                    }
                }
            }
        }

        // Logically Grouped Field Cards
        FieldGroup.entries.forEach { group ->
            val groupFields = fields.filter { it.group == group }
            if (groupFields.isNotEmpty()) {
                FieldGroupCard(
                    group = group,
                    fields = groupFields,
                    uiLanguage = uiLanguage,
                    copiedKey = copiedKey,
                    onUpdateField = onUpdateField,
                    onCopyField = { field ->
                        onCopyField(field)
                        copiedKey = field.key
                    },
                )
            }
        }
    }
}

@Composable
private fun FieldGroupCard(
    group: FieldGroup,
    fields: List<ExtractedField>,
    uiLanguage: UiLanguage,
    copiedKey: String?,
    onUpdateField: (String, String) -> Unit,
    onCopyField: (ExtractedField) -> Unit,
) {
    val groupIcon = when (group) {
        FieldGroup.PERSONAL -> Icons.Default.Person
        FieldGroup.PARENTS -> Icons.Default.Group
        FieldGroup.ID_BIRTH -> Icons.Default.Badge
    }
    val groupTitle = when (uiLanguage) {
        UiLanguage.ENGLISH -> group.titleEn
        UiLanguage.BANGLA -> group.titleBn
        UiLanguage.BILINGUAL -> "${group.titleEn} • ${group.titleBn}"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = groupIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(7.dp),
                    )
                }
                Text(
                    text = groupTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            fields.forEach { field ->
                ExtractedFieldItem(
                    field = field,
                    uiLanguage = uiLanguage,
                    isCopied = copiedKey == field.key,
                    onValueChange = { onUpdateField(field.key, it) },
                    onCopy = { onCopyField(field) },
                )
            }
        }
    }
}

@Composable
private fun ExtractedFieldItem(
    field: ExtractedField,
    uiLanguage: UiLanguage,
    isCopied: Boolean,
    onValueChange: (String) -> Unit,
    onCopy: () -> Unit,
) {
    val labelText = when (uiLanguage) {
        UiLanguage.ENGLISH -> field.labelEn
        UiLanguage.BANGLA -> field.labelBn
        UiLanguage.BILINGUAL -> "${field.labelEn} • ${field.labelBn}"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        border = BorderStroke(
            width = 1.dp,
            color = if (field.isLowConfidence) {
                WarningAmber.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header: Label + subtle confidence/N/A badge + inline Copy button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (field.isLowConfidence) {
                        Surface(
                            color = WarningContainer,
                            shape = RoundedCornerShape(50),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "Low confidence warning",
                                    tint = WarningAmber,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Low confidence (${field.confidence?.toInt() ?: 0}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber,
                                )
                            }
                        }
                    } else if (field.value.isBlank()) {
                        Text(
                            text = "Not on card / N/A",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onCopy,
                    enabled = field.value.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("copy_${field.key}"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isCopied) EmeraldContainer else EmeraldSecondary.copy(alpha = 0.12f),
                        contentColor = if (isCopied) OnEmeraldContainer else EmeraldSecondary,
                    ),
                ) {
                    Icon(
                        imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = "Copy ${field.labelEn}",
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isCopied) "Copied!" else "Copy",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Full-width input so text or placeholder never truncates on mobile
            OutlinedTextField(
                value = field.value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_${field.key}"),
                singleLine = !field.isMultiline,
                maxLines = if (field.isMultiline) 4 else 1,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                ),
                placeholder = {
                    Text(
                        text = "Not on card / N/A",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    )
                },
                textStyle = if (field.category == FieldCategory.NUMBER) {
                    MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                } else {
                    MaterialTheme.typography.bodyLarge
                },
            )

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

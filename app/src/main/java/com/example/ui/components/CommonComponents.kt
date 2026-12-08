package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ocr.OcrResult
import com.example.ocr.UiLanguage
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractorTopBar(
    title: String,
    showBack: Boolean,
    uiLanguage: UiLanguage,
    onBack: () -> Unit,
    onCycleUiLanguage: () -> Unit,
    onReset: (() -> Unit)? = null,
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Local On-Device OCR • Zero Server Upload",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            if (showBack) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Dashboard",
                    )
                }
            }
        },
        actions = {
            FilterChip(
                selected = false,
                onClick = onCycleUiLanguage,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .testTag("ui_language_toggle"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(
                        text = when (uiLanguage) {
                            UiLanguage.BILINGUAL -> "BN+EN"
                            UiLanguage.ENGLISH -> "EN"
                            UiLanguage.BANGLA -> "বাংলা"
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
            )
            if (onReset != null) {
                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("top_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset and clear all data",
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

@Composable
fun PrivacyAndDisclaimerCard(
    uiLanguage: UiLanguage,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = EmeraldContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Privacy Protected",
                    tint = OnEmeraldContainer,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = when (uiLanguage) {
                            UiLanguage.BANGLA -> "১০০% ব্রাউজার/ডিভাইস ভিত্তিক প্রসেসিং"
                            else -> "100% Private Local Processing"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = OnEmeraldContainer,
                    )
                    Text(
                        text = when (uiLanguage) {
                            UiLanguage.BANGLA -> "কোনো ছবি বা ব্যক্তিগত তথ্য সার্ভারে পাঠানো বা স্থায়ীভাবে সংরক্ষণ করা হয় না। রিসেট করলে মেমরি থেকে সব মুছে যায়।"
                            else -> "Images and extracted personal data never leave your device and are never stored permanently. Press Reset to wipe all data from memory."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = OnEmeraldContainer,
                    )
                }
            }
        }

        Surface(
            color = WarningContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Disclaimer",
                    tint = WarningAmber,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = when (uiLanguage) {
                        UiLanguage.BANGLA -> "সতর্কতা: এটি শুধুমাত্র তথ্য উত্তোলন সহায়ক টুল, কোনো সরকারি যাচাইকরণ সেবা নয়। OCR ভুল করতে পারে — মূল সনদ/কার্ডের সাথে প্রতিটি তথ্য মিলিয়ে নিন।"
                        else -> "Important: This is a data extraction assistant, not an official government verification service. OCR can make mistakes — verify every field against the original document."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningAmber,
                )
            }
        }
    }
}

@Composable
fun RawOcrDialog(
    ocrResult: OcrResult,
    onCopyRaw: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Original OCR Output",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Mean confidence: ${ocrResult.meanConfidence.toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                Text(
                    text = ocrResult.rawText.ifBlank { "(No text detected)" },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onCopyRaw(ocrResult.rawText) }) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Raw Text")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

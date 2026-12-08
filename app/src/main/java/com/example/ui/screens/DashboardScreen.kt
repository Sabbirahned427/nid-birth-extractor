package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ocr.DocumentType
import com.example.ocr.UiLanguage
import com.example.ui.components.PrivacyAndDisclaimerCard
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryDark
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnNavyContainer

@Composable
fun DashboardScreen(
    uiLanguage: UiLanguage,
    onSelectDocumentType: (DocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWide = maxWidth >= 640.dp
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
                    .widthIn(max = 900.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero Civic Banner
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.Transparent,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(NavyPrimaryDark, NavyPrimary, EmeraldSecondary),
                                )
                            )
                            .padding(20.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = "BANGLADESH DOCUMENT OCR ASSISTANT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = when (uiLanguage) {
                                    UiLanguage.BANGLA -> "জাতীয় পরিচয়পত্র ও জন্ম সনদ তথ্য উত্তোলন"
                                    else -> "NID & Birth Certificate Data Extractor"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = when (uiLanguage) {
                                    UiLanguage.BANGLA -> "আপনার ডিভাইসেই বাংলা ও ইংরেজি OCR • স্বয়ংক্রিয় বাংলা-ইংরেজি সংখ্যা রূপান্তর • নিরাপদ কপি ও রপ্তানি"
                                    else -> "Local Bangla + English OCR in your browser/device • Automatic বাংলা → English digit conversion • One-tap copy & TXT export"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }

                Text(
                    text = when (uiLanguage) {
                        UiLanguage.BANGLA -> "ডকুমেন্ট নির্বাচন করুন"
                        UiLanguage.ENGLISH -> "Choose Document Type"
                        UiLanguage.BILINGUAL -> "Choose Document Type / ডকুমেন্ট নির্বাচন করুন"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                // Two Large Primary Options
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        DocumentOptionCard(
                            title = "NID CARD EXTRACTOR",
                            banglaTitle = "জাতীয় পরিচয়পত্র তথ্য উত্তোলন",
                            description = "Supports Old & Smart NID cards (front & back). Extracts 10 fields including Bangla/English names, DOB, NID number, blood group & address.",
                            badgeText = "10 Fields • Old & Smart NID",
                            icon = Icons.Default.Badge,
                            accentColor = NavyPrimary,
                            containerColor = NavyContainer,
                            onContainerColor = OnNavyContainer,
                            testTag = "card_nid_extractor",
                            onClick = { onSelectDocumentType(DocumentType.NID_CARD) },
                            modifier = Modifier.weight(1f),
                        )
                        DocumentOptionCard(
                            title = "BIRTH CERTIFICATE EXTRACTOR",
                            banglaTitle = "জন্ম নিবন্ধন সনদ তথ্য উত্তোলন",
                            description = "Supports Bangla, English & Bilingual BDRIS certificates. Extracts 14 fields including 17-digit BRN, parents' BRN, birthplace & issuing office.",
                            badgeText = "14 Fields • 17-Digit BRN",
                            icon = Icons.Default.Description,
                            accentColor = EmeraldSecondary,
                            containerColor = EmeraldContainer,
                            onContainerColor = OnEmeraldContainer,
                            testTag = "card_birth_extractor",
                            onClick = { onSelectDocumentType(DocumentType.BIRTH_CERTIFICATE) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    DocumentOptionCard(
                        title = "NID CARD EXTRACTOR",
                        banglaTitle = "জাতীয় পরিচয়পত্র তথ্য উত্তোলন",
                        description = "Supports Old & Smart NID cards (front & back). Extracts 10 fields including Bangla/English names, DOB, NID number, blood group & address.",
                        badgeText = "10 Fields • Old & Smart NID",
                        icon = Icons.Default.Badge,
                        accentColor = NavyPrimary,
                        containerColor = NavyContainer,
                        onContainerColor = OnNavyContainer,
                        testTag = "card_nid_extractor",
                        onClick = { onSelectDocumentType(DocumentType.NID_CARD) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DocumentOptionCard(
                        title = "BIRTH CERTIFICATE EXTRACTOR",
                        banglaTitle = "জন্ম নিবন্ধন সনদ তথ্য উত্তোলন",
                        description = "Supports Bangla, English & Bilingual BDRIS certificates. Extracts 14 fields including 17-digit BRN, parents' BRN, birthplace & issuing office.",
                        badgeText = "14 Fields • 17-Digit BRN",
                        icon = Icons.Default.Description,
                        accentColor = EmeraldSecondary,
                        containerColor = EmeraldContainer,
                        onContainerColor = OnEmeraldContainer,
                        testTag = "card_birth_extractor",
                        onClick = { onSelectDocumentType(DocumentType.BIRTH_CERTIFICATE) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Key Capabilities Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FeaturePill(
                        icon = Icons.Default.Translate,
                        title = "০১২৩ → 0123",
                        subtitle = "Auto Digit Fix",
                        modifier = Modifier.weight(1f),
                    )
                    FeaturePill(
                        icon = Icons.Default.CameraAlt,
                        title = "Crop & Enhance",
                        subtitle = "Low-Res Boost",
                        modifier = Modifier.weight(1f),
                    )
                    FeaturePill(
                        icon = Icons.Default.ContentCopy,
                        title = "1-Tap Copy",
                        subtitle = "Field / All / TXT",
                        modifier = Modifier.weight(1f),
                    )
                    FeaturePill(
                        icon = Icons.Default.Shield,
                        title = "No Storage",
                        subtitle = "RAM-Only Mode",
                        modifier = Modifier.weight(1f),
                    )
                }

                PrivacyAndDisclaimerCard(uiLanguage = uiLanguage)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DocumentOptionCard(
    title: String,
    banglaTitle: String,
    description: String,
    badgeText: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    onContainerColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = containerColor,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Surface(
                    color = containerColor,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = onContainerColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
                Text(
                    text = banglaTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = accentColor,
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Open Extractor",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturePill(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

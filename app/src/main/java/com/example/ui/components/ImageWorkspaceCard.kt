package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ocr.ImageAdjustments
import com.example.ocr.OcrLanguage
import com.example.ocr.OcrProgressState
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.NavyPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageWorkspaceCard(
    previewBitmap: Bitmap?,
    adjustments: ImageAdjustments,
    isCropMode: Boolean,
    ocrLanguage: OcrLanguage,
    ocrProgress: OcrProgressState,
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
    modifier: Modifier = Modifier,
) {
    var zoomScale by remember(previewBitmap) { mutableFloatStateOf(1f) }
    var panOffset by remember(previewBitmap) { mutableStateOf(Offset.Zero) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Document Preview & Controls",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            // Upload / Camera Actions
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPickFromGallery,
                    modifier = Modifier.testTag("upload_gallery_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Photo")
                }

                OutlinedButton(
                    onClick = onPickFromFiles,
                    modifier = Modifier.testTag("upload_file_button"),
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("JPG/PNG/WEBP")
                }

                OutlinedButton(
                    onClick = onCaptureCamera,
                    modifier = Modifier.testTag("capture_camera_button"),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }

            // Image Preview + Zoom + Interactive Crop Overlay
            if (previewBitmap != null) {
                val aspectRatio = (previewBitmap.width.toFloat() / previewBitmap.height.toFloat()).coerceIn(0.6f, 2.2f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp, max = 360.dp)
                        .aspectRatio(aspectRatio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0F172A))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCropMode) {
                        CropOverlayView(
                            bitmap = previewBitmap,
                            adjustments = adjustments,
                            onUpdateCropRect = onUpdateCropRect,
                        )
                    } else {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Uploaded document preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(previewBitmap) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                        panOffset = if (zoomScale > 1f) {
                                            panOffset + pan
                                        } else {
                                            Offset.Zero
                                        }
                                    }
                                }
                                .graphicsLayer(
                                    scaleX = zoomScale,
                                    scaleY = zoomScale,
                                    translationX = panOffset.x,
                                    translationY = panOffset.y,
                                ),
                        )
                    }

                    // Zoom controls pill overlay
                    if (!isCropMode) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                        if (zoomScale == 1f) panOffset = Offset.Zero
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "${(zoomScale * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                                IconButton(
                                    onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(4f) },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { zoomScale = 1f; panOffset = Offset.Zero },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset zoom", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // Rotate / Crop / Reset Toolbar
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onRotateLeft) {
                        Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rotate -90°")
                    }
                    OutlinedButton(onClick = onRotateRight) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rotate +90°")
                    }
                    FilterChip(
                        selected = isCropMode,
                        onClick = onToggleCropMode,
                        leadingIcon = { Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text(if (isCropMode) "Done Cropping" else "Crop Area") },
                    )
                    OutlinedButton(onClick = onResetAdjustments) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset Image")
                    }
                }

                // Brightness, Contrast & OCR Enhancement Controls
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Auto-Enhance for OCR", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "Grayscale + upscale for low-res photos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = adjustments.enhanceForOcr,
                                onCheckedChange = { onToggleEnhance() },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Photocopy Threshold & Sharpen", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "Clears faded scan background & sharpens ink",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = adjustments.photocopyThresholdSharpen,
                                onCheckedChange = { onTogglePhotocopyThreshold() },
                                modifier = Modifier.testTag("photocopy_threshold_switch"),
                            )
                        }

                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Brightness", style = MaterialTheme.typography.labelMedium)
                                Text("${adjustments.brightness.toInt()}", style = MaterialTheme.typography.labelMedium)
                            }
                            Slider(
                                value = adjustments.brightness,
                                onValueChange = onUpdateBrightness,
                                valueRange = -70f..70f,
                            )
                        }

                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Contrast", style = MaterialTheme.typography.labelMedium)
                                Text("${String.format("%.2f", adjustments.contrast)}x", style = MaterialTheme.typography.labelMedium)
                            }
                            Slider(
                                value = adjustments.contrast,
                                onValueChange = onUpdateContrast,
                                valueRange = 0.7f..2.2f,
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.DocumentScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Upload an NID card or Birth Certificate image",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Supports JPG, JPEG, PNG, WEBP or live Camera capture",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // OCR Language Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "OCR Language Engine",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OcrLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = ocrLanguage == lang,
                            onClick = { onSelectOcrLanguage(lang) },
                            modifier = Modifier.testTag("ocr_lang_${lang.name.lowercase()}"),
                            label = { Text(lang.labelEn) },
                        )
                    }
                }
            }

            // Run OCR Button + Live Progress
            Button(
                onClick = onRunOcr,
                enabled = previewBitmap != null && !ocrProgress.isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("run_ocr_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (ocrProgress.isRunning) "Processing OCR..." else "Extract Information (Local OCR)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (ocrProgress.isRunning) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { (ocrProgress.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = EmeraldSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = ocrProgress.statusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${ocrProgress.progressPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CropOverlayView(
    bitmap: Bitmap,
    adjustments: ImageAdjustments,
    onUpdateCropRect: (Float, Float, Float, Float) -> Unit,
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var left by remember(adjustments.cropLeftFrac) { mutableFloatStateOf(adjustments.cropLeftFrac) }
    var top by remember(adjustments.cropTopFrac) { mutableFloatStateOf(adjustments.cropTopFrac) }
    var right by remember(adjustments.cropRightFrac) { mutableFloatStateOf(adjustments.cropRightFrac) }
    var bottom by remember(adjustments.cropBottomFrac) { mutableFloatStateOf(adjustments.cropBottomFrac) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it },
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Crop preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dragTarget = 0 // 1=TL, 2=TR, 3=BL, 4=BR, 5=MOVE
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val w = boxSize.width.toFloat().coerceAtLeast(1f)
                            val h = boxSize.height.toFloat().coerceAtLeast(1f)
                            val nx = startOffset.x / w
                            val ny = startOffset.y / h
                            val tol = 0.12f
                            dragTarget = when {
                                kotlin.math.abs(nx - left) < tol && kotlin.math.abs(ny - top) < tol -> 1
                                kotlin.math.abs(nx - right) < tol && kotlin.math.abs(ny - top) < tol -> 2
                                kotlin.math.abs(nx - left) < tol && kotlin.math.abs(ny - bottom) < tol -> 3
                                kotlin.math.abs(nx - right) < tol && kotlin.math.abs(ny - bottom) < tol -> 4
                                nx in left..right && ny in top..bottom -> 5
                                else -> 0
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val w = boxSize.width.toFloat().coerceAtLeast(1f)
                            val h = boxSize.height.toFloat().coerceAtLeast(1f)
                            val dx = dragAmount.x / w
                            val dy = dragAmount.y / h
                            when (dragTarget) {
                                1 -> {
                                    left = (left + dx).coerceIn(0f, right - 0.15f)
                                    top = (top + dy).coerceIn(0f, bottom - 0.15f)
                                }
                                2 -> {
                                    right = (right + dx).coerceIn(left + 0.15f, 1f)
                                    top = (top + dy).coerceIn(0f, bottom - 0.15f)
                                }
                                3 -> {
                                    left = (left + dx).coerceIn(0f, right - 0.15f)
                                    bottom = (bottom + dy).coerceIn(top + 0.15f, 1f)
                                }
                                4 -> {
                                    right = (right + dx).coerceIn(left + 0.15f, 1f)
                                    bottom = (bottom + dy).coerceIn(top + 0.15f, 1f)
                                }
                                5 -> {
                                    val width = right - left
                                    val height = bottom - top
                                    val newL = (left + dx).coerceIn(0f, 1f - width)
                                    val newT = (top + dy).coerceIn(0f, 1f - height)
                                    left = newL
                                    right = newL + width
                                    top = newT
                                    bottom = newT + height
                                }
                            }
                        },
                        onDragEnd = {
                            onUpdateCropRect(left, top, right, bottom)
                        },
                    )
                },
        ) {
            val l = left * size.width
            val t = top * size.height
            val r = right * size.width
            val b = bottom * size.height
            // Dim outside crop
            drawRect(Color.Black.copy(alpha = 0.45f), Offset.Zero, Size(size.width, t))
            drawRect(Color.Black.copy(alpha = 0.45f), Offset(0f, b), Size(size.width, size.height - b))
            drawRect(Color.Black.copy(alpha = 0.45f), Offset(0f, t), Size(l, b - t))
            drawRect(Color.Black.copy(alpha = 0.45f), Offset(r, t), Size(size.width - r, b - t))
            // Border & corner handles
            drawRect(
                color = Color(0xFF10B981),
                topLeft = Offset(l, t),
                size = Size(r - l, b - t),
                style = Stroke(width = 3.dp.toPx()),
            )
            val handleRadius = 8.dp.toPx()
            listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { pt ->
                drawCircle(color = Color.White, radius = handleRadius, center = pt)
                drawCircle(color = Color(0xFF10B981), radius = handleRadius - 2.dp.toPx(), center = pt)
            }
        }
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(8.dp),
        ) {
            Text(
                text = "Drag corners to crop • Tap 'Done Cropping' to apply",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

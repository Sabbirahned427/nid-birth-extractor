package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ocr.UiLanguage
import com.example.ocr.WebViewOcrEngine
import com.example.ui.components.ExtractorTopBar
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExtractorScreen
import com.example.ui.theme.NidExtractorTheme
import com.example.viewmodel.ExtractorViewModel
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NidExtractorTheme {
                val context = LocalContext.current
                val viewModel: ExtractorViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                val ocrEngine = remember {
                    WebViewOcrEngine(
                        context = context,
                        onProgress = { pct, msg -> viewModel.onOcrProgress(pct, msg) },
                        onResult = { res -> viewModel.onOcrSuccess(res) },
                        onError = { err -> viewModel.onOcrError(err) },
                    )
                }

                DisposableEffect(Unit) {
                    onDispose {
                        ocrEngine.destroy()
                    }
                }

                var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    uri?.let { viewModel.loadImageFromUri(context, it) }
                }

                val filePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    uri?.let { viewModel.loadImageFromUri(context, it) }
                }

                val cameraLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.TakePicture(),
                ) { success ->
                    if (success) {
                        pendingCameraUri?.let { viewModel.loadImageFromUri(context, it) }
                    }
                }

                val cameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    if (granted) {
                        val uri = createTempCaptureUri(context)
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("Camera permission is needed to capture a document photo.")
                        }
                    }
                }

                val exportTxtLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/plain"),
                ) { uri ->
                    if (uri != null) {
                        try {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(viewModel.buildExportTxtContent().toByteArray(Charsets.UTF_8))
                            }
                            viewModel.showToast("TXT file exported successfully")
                        } catch (e: Exception) {
                            viewModel.showToast("Export failed: ${e.message}")
                        }
                    }
                }

                fun copyToClipboard(label: String, text: String) {
                    if (text.isBlank()) {
                        viewModel.showToast("Nothing to copy")
                        return
                    }
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
                    viewModel.showToast("Copied Successfully")
                }

                fun launchCamera() {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        val uri = createTempCaptureUri(context)
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                fun printDocument() {
                    val html = viewModel.buildPrintableHtml()
                    val printWebView = WebView(context)
                    printWebView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                            val adapter = printWebView.createPrintDocumentAdapter("NID_Birth_Extract")
                            printManager.print("NID_Birth_Extract", adapter, PrintAttributes.Builder().build())
                        }
                    }
                    printWebView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                }

                LaunchedEffect(uiState.toastMessage) {
                    val msg = uiState.toastMessage
                    if (msg != null) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearToast()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Hidden WebView host for local Tesseract.js worker execution
                    AndroidView(
                        factory = { ocrEngine.webView },
                        modifier = Modifier
                            .size(1.dp)
                            .alpha(0f),
                    )

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        topBar = {
                            ExtractorTopBar(
                                title = uiState.selectedDocType?.titleEn ?: "NID & Birth Certificate Extractor",
                                showBack = uiState.selectedDocType != null,
                                uiLanguage = uiState.uiLanguage,
                                onBack = { viewModel.navigateBackToDashboard(context, ocrEngine) },
                                onCycleUiLanguage = {
                                    val next = when (uiState.uiLanguage) {
                                        UiLanguage.BILINGUAL -> UiLanguage.ENGLISH
                                        UiLanguage.ENGLISH -> UiLanguage.BANGLA
                                        UiLanguage.BANGLA -> UiLanguage.BILINGUAL
                                    }
                                    viewModel.setUiLanguage(next)
                                },
                                onReset = if (uiState.selectedDocType != null) {
                                    { viewModel.clearSessionData(context, ocrEngine, keepDocType = true) }
                                } else null,
                            )
                        },
                    ) { innerPadding ->
                        if (uiState.selectedDocType == null) {
                            DashboardScreen(
                                uiLanguage = uiState.uiLanguage,
                                onSelectDocumentType = { viewModel.selectDocumentType(it) },
                                modifier = Modifier.padding(innerPadding),
                            )
                        } else {
                            ExtractorScreen(
                                uiState = uiState,
                                onBack = { viewModel.navigateBackToDashboard(context, ocrEngine) },
                                onPickFromGallery = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onPickFromFiles = {
                                    filePickerLauncher.launch(
                                        arrayOf("image/jpeg", "image/png", "image/webp")
                                    )
                                },
                                onCaptureCamera = { launchCamera() },
                                onRotateLeft = { viewModel.rotateImage(-90) },
                                onRotateRight = { viewModel.rotateImage(90) },
                                onToggleCropMode = { viewModel.toggleCropMode(!uiState.isCropMode) },
                                onUpdateCropRect = { l, t, r, b -> viewModel.updateCropRect(l, t, r, b) },
                                onUpdateBrightness = { viewModel.updateBrightness(it) },
                                onUpdateContrast = { viewModel.updateContrast(it) },
                                onToggleEnhance = { viewModel.toggleEnhanceForOcr() },
                                onTogglePhotocopyThreshold = { viewModel.togglePhotocopyThresholdSharpen() },
                                onResetAdjustments = { viewModel.resetImageAdjustments() },
                                onSelectOcrLanguage = { viewModel.setOcrLanguage(it) },
                                onRunOcr = { viewModel.runOcr(ocrEngine) },
                                onUpdateField = { key, value -> viewModel.updateFieldValue(key, value) },
                                onCopyField = { field -> copyToClipboard(field.labelEn, field.value) },
                                onCopyAll = { copyToClipboard("All Fields", viewModel.buildCopyAllText()) },
                                onCopyNumbers = { copyToClipboard("Numbers Only", viewModel.buildCopyNumbersText()) },
                                onCopyEnglish = { copyToClipboard("English Text", viewModel.buildCopyEnglishText()) },
                                onCopyBangla = { copyToClipboard("Bangla Text", viewModel.buildCopyBanglaText()) },
                                onDownloadTxt = {
                                    val prefix = uiState.selectedDocType?.name?.lowercase() ?: "document"
                                    exportTxtLauncher.launch("${prefix}_extracted.txt")
                                },
                                onPrint = { printDocument() },
                                onShowRawOcr = { viewModel.setShowRawOcrModal(it) },
                                onCopyRawText = { raw -> copyToClipboard("Raw OCR", raw) },
                                onClearAll = { viewModel.clearSessionData(context, ocrEngine, keepDocType = true) },
                                modifier = Modifier.padding(innerPadding),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun createTempCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}

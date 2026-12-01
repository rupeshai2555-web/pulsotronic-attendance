package com.example.todayspassword

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.github.barteksc.pdfviewer.PDFView
import java.io.File
import java.io.FileOutputStream

class PDFActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pdfName = intent.getStringExtra("pdfName") ?: return

        setContent {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(pdfName.removeSuffix(".pdf"), fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            IconButton(onClick = { sharePdf(pdfName) }) {
                                Icon(Icons.Default.Share, contentDescription = "Share")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color(0xFF752D3E),
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        )
                    )
                }
            ) { padding ->
                PdfViewerScreen(pdfName, Modifier.padding(padding))
            }
        }
    }

    private fun sharePdf(pdfName: String) {
        try {
            val assetManager = assets
            val inputStream = assetManager.open(pdfName)
            val outputDir = File(cacheDir, "pdfs")
            if (!outputDir.exists()) {
                outputDir.mkdirs()
            }
            val outputFile = File(outputDir, pdfName)
            val outputStream = FileOutputStream(outputFile)

            val buffer = ByteArray(1024)
            var read: Int
            while (inputStream.read(buffer).also { read = it } != -1) {
                outputStream.write(buffer, 0, read)
            }

            inputStream.close()
            outputStream.flush()
            outputStream.close()

            val uri: Uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                outputFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share PDF using"))

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

@Composable
fun PdfViewerScreen(pdfName: String, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { context ->
            PDFView(context, null).apply {
                fromAsset(pdfName)
                    .enableSwipe(true)
                    .swipeHorizontal(false)
                    .enableDoubletap(true)
                    .load()
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

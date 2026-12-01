package com.example.todayspassword

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ReportArchiveActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            var reportFiles by remember { mutableStateOf(getAllGeneratedReports(context)) }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Report & Claim Archive", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            IconButton(onClick = { reportFiles = getAllGeneratedReports(context) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh")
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
                Box(modifier = Modifier.padding(padding).fillMaxSize().background(Color(0xFFF4F6F9))) {
                    if (reportFiles.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(54.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No generated reports found in archive.", fontWeight = FontWeight.Bold, color = Color.Gray)
                                Text("PDF and CSV reports you generate will appear here.", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(reportFiles) { file ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        openReportFile(context, file)
                                    },
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    elevation = CardDefaults.cardElevation(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Icon(
                                            if (file.name.endsWith(".pdf")) Icons.Default.PictureAsPdf else Icons.Default.TableChart,
                                            contentDescription = null,
                                            tint = Color(0xFF752D3E),
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Black)
                                            Text(
                                                "Size: ${file.length() / 1024} KB  |  Modified: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(file.lastModified()))}",
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { shareReportFile(context, file) }) {
                                                Icon(Icons.Default.Share, contentDescription = "Share", tint = Color(0xFF0288D1))
                                            }
                                            IconButton(onClick = {
                                                if (file.delete()) {
                                                    reportFiles = getAllGeneratedReports(context)
                                                    Toast.makeText(context, "Report deleted", Toast.LENGTH_SHORT).show()
                                                }
                                            }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun getAllGeneratedReports(context: Context): List<File> {
        val files = mutableListOf<File>()
        val dirs = listOf(
            File(context.filesDir, "expense_reports"),
            File(context.filesDir, "monthly_reports"),
            File(context.filesDir, "leave_requests"),
            File(context.filesDir, "service_reports")
        )
        dirs.forEach { dir ->
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.let { files.addAll(it) }
            }
        }
        return files.sortedByDescending { it.lastModified() }
    }

    private fun openReportFile(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                val mime = if (file.name.endsWith(".pdf")) "application/pdf" else "text/csv"
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open Report"))
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to open file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareReportFile(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (file.name.endsWith(".pdf")) "application/pdf" else "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Pulsotronic Report: ${file.name}")
                putExtra(Intent.EXTRA_TEXT, "Please find attached the report file: ${file.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Report File"))
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to share file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

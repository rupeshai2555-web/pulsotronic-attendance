package com.example.todayspassword

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.rememberAsyncImagePainter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

data class XRayReportData(
    val reportId: String = "",
    val systemType: String = "Packed Product X-Ray", // "Packed Product X-Ray" or "Bulk Product X-Ray"
    val customer: String = "",
    val location: String = "",
    val date: String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()),
    val machineModel: String = "PTX 400",
    val serialNumber: String = "",
    val kvSetting: String = "60 kV",
    val maSetting: String = "1.5 mA",
    val beltSpeed: String = "30 m/min",
    val productName: String = "",
    val packageDimensions: String = "",
    val sensitivitySS: String = "0.8 mm",
    val sensitivityGlass: String = "1.5 mm",
    val sensitivityCeramic: String = "2.0 mm",
    val sensitivityDensePlastic: String = "2.5 mm",
    val rejectionType: String = "Pusher", // Pusher, Air Blast, Drop Flap, Retracting Belt
    val safetyCurtainOk: Boolean = true,
    val interlocksOk: Boolean = true,
    val emergencyStopOk: Boolean = true,
    val radiationLevel: String = "< 0.5 µSv/h (Safe)",
    val remarks: String = "Machine calibrated and verified for production.",
    val engineerName: String = "Rupesh Naik",
    val customerName: String = "",
    val attachedImageUri: String? = null
)

class XRayServiceReportActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val systemTypeExtra = intent.getStringExtra("systemType") ?: "Packed Product X-Ray"

        setContent {
            var currentScreen by rememberSaveable { mutableStateOf("form") }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(if (currentScreen == "form") "$systemTypeExtra Report" else "Past X-Ray Reports", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { if (currentScreen == "list") currentScreen = "form" else finish() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            if (currentScreen == "form") {
                                IconButton(onClick = { currentScreen = "list" }) {
                                    Icon(Icons.Default.History, contentDescription = "History")
                                }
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
                if (currentScreen == "form") {
                    XRayReportFormScreen(
                        modifier = Modifier.padding(padding),
                        initialSystemType = systemTypeExtra,
                        onGenerate = { data ->
                            generateAndSharePdf(data)
                        }
                    )
                } else {
                    XRayReportsListScreen(Modifier.padding(padding))
                }
            }
        }
    }

    private fun generateAndSharePdf(data: XRayReportData) {
        val pdfDocument = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val options = BitmapFactory.Options().apply { inScaled = false }
            val maroonColor = android.graphics.Color.rgb(117, 45, 62)

            val titlePaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 11.5f; color = maroonColor }
            val sectionPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 10f; color = maroonColor }
            val boldTextPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 8.5f; color = android.graphics.Color.BLACK }
            val textPaint = Paint().apply { textSize = 8.5f; color = android.graphics.Color.BLACK }

            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var currentY = 0f

            // Header Banner
            try {
                val headerBitmap = BitmapFactory.decodeResource(resources, R.drawable.offer_header, options)
                if (headerBitmap != null) {
                    val targetHeight = pageWidth.toFloat() / (headerBitmap.width.toFloat() / headerBitmap.height.toFloat())
                    canvas.drawBitmap(headerBitmap, null, RectF(0f, 0f, pageWidth.toFloat(), targetHeight), null)
                    currentY = targetHeight + 12f
                } else currentY = 24f
            } catch (e: Exception) { currentY = 24f }

            val headerTitle = "MINUTES OF MEETING (MoM) - ${data.systemType.uppercase(Locale.getDefault())} SERVICE REPORT"
            canvas.drawText(headerTitle, 40f, currentY, titlePaint); currentY += 15f
            canvas.drawText("Report No: ${data.reportId}", 40f, currentY, boldTextPaint); currentY += 15f

            fun drawRow(label1: String, val1: String, x1: Float, label2: String, val2: String, x2: Float, y: Float) {
                canvas.drawText("$label1: ", x1, y, boldTextPaint)
                canvas.drawText(val1, x1 + boldTextPaint.measureText("$label1: "), y, textPaint)
                canvas.drawText("$label2: ", x2, y, boldTextPaint)
                canvas.drawText(val2, x2 + boldTextPaint.measureText("$label2: "), y, textPaint)
            }

            // Customer Info
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 14f, Paint().apply { color = android.graphics.Color.rgb(240, 240, 240) })
            canvas.drawText("1. CUSTOMER & MACHINE DETAILS", 42f, currentY + 10f, sectionPaint); currentY += 18f
            drawRow("Customer Name", data.customer, 40f, "Plant Location", data.location, 300f, currentY); currentY += 12f
            drawRow("Machine Model", data.machineModel, 40f, "Serial Number", data.serialNumber, 300f, currentY); currentY += 12f
            drawRow("Service Date", data.date, 40f, "Inspection Type", data.systemType, 300f, currentY); currentY += 16f

            // Operating & X-Ray Parameters
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 14f, Paint().apply { color = android.graphics.Color.rgb(240, 240, 240) })
            canvas.drawText("2. X-RAY OPERATING PARAMETERS", 42f, currentY + 10f, sectionPaint); currentY += 18f
            drawRow("KV Setting", data.kvSetting, 40f, "mA Current", data.maSetting, 300f, currentY); currentY += 12f
            drawRow("Conveyance Speed", data.beltSpeed, 40f, "Product Tested", data.productName, 300f, currentY); currentY += 12f
            drawRow("Package Size", data.packageDimensions, 40f, "Rejection Mechanism", data.rejectionType, 300f, currentY); currentY += 16f

            // Sensitivity Verification Table
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 14f, Paint().apply { color = android.graphics.Color.rgb(240, 240, 240) })
            canvas.drawText("3. CONTAMINANT SENSITIVITY VERIFICATION", 42f, currentY + 10f, sectionPaint); currentY += 18f

            val tablePaint = Paint().apply { color = maroonColor }
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 14f, tablePaint)
            val thPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 8f; color = android.graphics.Color.WHITE }
            canvas.drawText("Contaminant Type", 45f, currentY + 10f, thPaint)
            canvas.drawText("Test Sphere Size", 220f, currentY + 10f, thPaint)
            canvas.drawText("Detection & Rejection Result", 380f, currentY + 10f, thPaint)
            currentY += 18f

            fun drawTableLine(type: String, size: String) {
                canvas.drawText(type, 45f, currentY, textPaint)
                canvas.drawText(size, 220f, currentY, boldTextPaint)
                canvas.drawText("PASSED & REJECTED", 380f, currentY, boldTextPaint)
                canvas.drawLine(40f, currentY + 4f, pageWidth - 40f, currentY + 4f, Paint().apply { color = android.graphics.Color.LTGRAY; strokeWidth = 0.5f })
                currentY += 14f
            }

            drawTableLine("Stainless Steel (SS 316)", data.sensitivitySS)
            drawTableLine("Glass Contaminant", data.sensitivityGlass)
            drawTableLine("Ceramic / Stone", data.sensitivityCeramic)
            drawTableLine("Dense Rubber / Plastic", data.sensitivityDensePlastic)

            currentY += 10f
            // Safety & Radiation Compliance
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 14f, Paint().apply { color = android.graphics.Color.rgb(240, 240, 240) })
            canvas.drawText("4. SAFETY & RADIATION LEAKAGE TEST", 42f, currentY + 10f, sectionPaint); currentY += 18f
            drawRow("Lead Curtain Check", if (data.safetyCurtainOk) "PASS (Intact)" else "FAIL", 40f, "Safety Interlocks", if (data.interlocksOk) "PASS (Active)" else "FAIL", 300f, currentY); currentY += 12f
            drawRow("Emergency Stop Test", if (data.emergencyStopOk) "PASS (Functional)" else "FAIL", 40f, "Radiation Leakage Level", data.radiationLevel, 300f, currentY); currentY += 16f

            // Remarks & Signatures
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 14f, Paint().apply { color = android.graphics.Color.rgb(240, 240, 240) })
            canvas.drawText("5. OBSERVATIONS & SIGN-OFF", 42f, currentY + 10f, sectionPaint); currentY += 18f
            canvas.drawText("Engineer Notes: ${data.remarks}", 40f, currentY, textPaint); currentY += 30f

            canvas.drawText("Pulsotronic Engineer: ${data.engineerName} (Sign)", 40f, currentY, boldTextPaint)
            canvas.drawText("Customer Representative: ${data.customerName.ifEmpty { "Authorized Manager" }} (Sign)", 300f, currentY, boldTextPaint)

            // Footer Image
            try {
                val footerBitmap = BitmapFactory.decodeResource(resources, R.drawable.footer3, options)
                if (footerBitmap != null) {
                    val targetFH = pageWidth.toFloat() / (footerBitmap.width.toFloat() / footerBitmap.height.toFloat())
                    canvas.drawBitmap(footerBitmap, null, RectF(0f, pageHeight - targetFH, pageWidth.toFloat(), pageHeight.toFloat()), null)
                }
            } catch (e: Exception) {}

            pdfDocument.finishPage(page)

            val outputDir = File(filesDir, "reports")
            if (!outputDir.exists()) outputDir.mkdirs()
            val file = File(outputDir, "XRAY-${data.reportId.replace("/", "-")}.pdf")
            pdfDocument.writeTo(FileOutputStream(file))

            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, "PULSOTRONIC X-RAY SERVICE REPORT: ${data.customer} (${data.reportId})")
                putExtra(Intent.EXTRA_TEXT, "Hello Team,\n\nPlease find attached the X-Ray Inspection System Service & MoM Report for ${data.customer} (${data.systemType}).\n\nReport Ref: ${data.reportId}\nMachine Model: ${data.machineModel}\nSerial No: ${data.serialNumber}\n\nBest Regards,\nPulsotronic India Technology LLP")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Email X-Ray Service Report"))

        } catch (e: Exception) {
            Toast.makeText(this, "Error generating X-Ray PDF: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XRayReportFormScreen(
    modifier: Modifier = Modifier,
    initialSystemType: String,
    onGenerate: (XRayReportData) -> Unit
) {
    var systemType by rememberSaveable { mutableStateOf(initialSystemType) }
    var customer by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var date by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())) }
    var machineModel by rememberSaveable { mutableStateOf(if (systemType.contains("Bulk")) "Bulk XR-250" else "PTX 400") }
    var serialNumber by rememberSaveable { mutableStateOf("") }
    var kvSetting by rememberSaveable { mutableStateOf("60 kV") }
    var maSetting by rememberSaveable { mutableStateOf("1.5 mA") }
    var beltSpeed by rememberSaveable { mutableStateOf("30 m/min") }
    var productName by rememberSaveable { mutableStateOf("") }
    var packageDimensions by rememberSaveable { mutableStateOf("") }
    var sensitivitySS by rememberSaveable { mutableStateOf("0.8 mm") }
    var sensitivityGlass by rememberSaveable { mutableStateOf("1.5 mm") }
    var sensitivityCeramic by rememberSaveable { mutableStateOf("2.0 mm") }
    var sensitivityDensePlastic by rememberSaveable { mutableStateOf("2.5 mm") }
    var rejectionType by rememberSaveable { mutableStateOf(if (systemType.contains("Bulk")) "Drop Flap" else "Pusher") }
    var remarks by rememberSaveable { mutableStateOf("Machine calibrated and verified for production.") }
    var engineerName by rememberSaveable { mutableStateOf("Rupesh Naik") }
    var customerName by rememberSaveable { mutableStateOf("") }

    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("X-Ray Inspection System Service MoM", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("System Configuration Type", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = systemType == "Packed Product X-Ray",
                        onClick = {
                            systemType = "Packed Product X-Ray"
                            machineModel = "PTX 400"
                            rejectionType = "Pusher"
                        },
                        label = { Text("Packed Product X-Ray", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = systemType == "Bulk Product X-Ray",
                        onClick = {
                            systemType = "Bulk Product X-Ray"
                            machineModel = "Bulk XR-250"
                            rejectionType = "Drop Flap"
                        },
                        label = { Text("Bulk Flow X-Ray", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(value = customer, onValueChange = { customer = it }, label = { Text("Customer / Plant Name") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Service Date") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = machineModel, onValueChange = { machineModel = it }, label = { Text("X-Ray Model") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = serialNumber, onValueChange = { serialNumber = it }, label = { Text("Serial No.") }, modifier = Modifier.weight(1f))
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("X-Ray Parameters & Test Product", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kvSetting, onValueChange = { kvSetting = it }, label = { Text("Voltage (kV)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = maSetting, onValueChange = { maSetting = it }, label = { Text("Current (mA)") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = beltSpeed, onValueChange = { beltSpeed = it }, label = { Text("Belt Speed") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = productName, onValueChange = { productName = it }, label = { Text("Product Name") }, modifier = Modifier.weight(1f))
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sensitivity Verification Spheres", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sensitivitySS, onValueChange = { sensitivitySS = it }, label = { Text("SS 316 Size") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sensitivityGlass, onValueChange = { sensitivityGlass = it }, label = { Text("Glass Size") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sensitivityCeramic, onValueChange = { sensitivityCeramic = it }, label = { Text("Ceramic/Stone") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sensitivityDensePlastic, onValueChange = { sensitivityDensePlastic = it }, label = { Text("Dense Plastic") }, modifier = Modifier.weight(1f))
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Engineer Notes & Signatures", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Observations / Calibration Notes") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = engineerName, onValueChange = { engineerName = it }, label = { Text("Pulsotronic Engineer") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = customerName, onValueChange = { customerName = it }, label = { Text("Customer Manager") }, modifier = Modifier.weight(1f))
                }
            }
        }

        Button(
            onClick = {
                if (customer.isBlank()) {
                    Toast.makeText(context, "Please enter customer name.", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val repId = "XR-" + SimpleDateFormat("ddMM", Locale.getDefault()).format(Date()) + "-" + (System.currentTimeMillis() % 1000).toString().padStart(3, '0')
                val reportData = XRayReportData(
                    reportId = repId,
                    systemType = systemType,
                    customer = customer.trim(),
                    location = location.trim(),
                    date = date.trim(),
                    machineModel = machineModel.trim(),
                    serialNumber = serialNumber.trim(),
                    kvSetting = kvSetting.trim(),
                    maSetting = maSetting.trim(),
                    beltSpeed = beltSpeed.trim(),
                    productName = productName.trim(),
                    packageDimensions = packageDimensions.trim(),
                    sensitivitySS = sensitivitySS.trim(),
                    sensitivityGlass = sensitivityGlass.trim(),
                    sensitivityCeramic = sensitivityCeramic.trim(),
                    sensitivityDensePlastic = sensitivityDensePlastic.trim(),
                    rejectionType = rejectionType,
                    remarks = remarks.trim(),
                    engineerName = engineerName.trim(),
                    customerName = customerName.trim()
                )
                onGenerate(reportData)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E)),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("GENERATE & EMAIL X-RAY REPORT", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun XRayReportsListScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val reportsDir = File(context.filesDir, "reports")
    var reportsFiles by remember {
        mutableStateOf(reportsDir.listFiles { _, name -> name.startsWith("XRAY-") }?.toList()?.sortedByDescending { it.lastModified() } ?: emptyList())
    }

    if (reportsFiles.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No past X-Ray service reports found.")
        }
    } else {
        LazyColumn(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(reportsFiles) { file ->
                Card(modifier = Modifier.fillMaxWidth().clickable {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Open X-Ray Report"))
                }) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFF752D3E))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, fontWeight = FontWeight.Bold)
                            Text(SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(file.lastModified())), fontSize = 12.sp, color = Color.Gray)
                        }
                        IconButton(onClick = {
                            if (file.delete()) {
                                reportsFiles = reportsDir.listFiles { _, name -> name.startsWith("XRAY-") }?.toList() ?: emptyList()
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

package com.example.todayspassword

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.util.Log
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
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.*

class InstallationReportActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var currentScreen by rememberSaveable { mutableStateOf("form") }
            
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(if (currentScreen == "form") "New Report" else "Past Reports", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { if (currentScreen == "list") currentScreen = "form" else finish() }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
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
                    ReportFormScreen(Modifier.padding(padding)) { reportData ->
                        generateAndSharePdf(reportData)
                    }
                } else {
                    ReportsListScreen(Modifier.padding(padding))
                }
            }
        }
    }

    private fun generateAndSharePdf(data: ReportData) {
        val pdfDocument = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            
            val maroonColor = android.graphics.Color.rgb(117, 45, 62)
            val grayColor = android.graphics.Color.rgb(128, 128, 128)
            val options = BitmapFactory.Options().apply { inScaled = false }

            var currentY = 0f

            // 1. Header using header.png
            try {
                val headerBitmap = BitmapFactory.decodeResource(resources, R.drawable.offer_header, options)
                if (headerBitmap != null) {
                    val bitmapWidth = headerBitmap.width.toFloat()
                    val bitmapHeight = headerBitmap.height.toFloat()
                    val aspectRatio = bitmapWidth / bitmapHeight
                    val targetWidth = pageWidth.toFloat()
                    val targetHeight = targetWidth / aspectRatio
                    val destRect = RectF(0f, 0f, targetWidth, targetHeight)
                    canvas.drawBitmap(headerBitmap, null, destRect, null)
                    currentY = targetHeight + 15f
                } else {
                    currentY = 20f
                }
            } catch (e: Exception) {
                currentY = 20f
            }

            val titlePaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 11.5f; color = maroonColor }
            val sectionPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 10f; color = maroonColor }
            val textPaint = Paint().apply { textSize = 8.5f; color = android.graphics.Color.BLACK }
            val boldTextPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 8.5f; color = android.graphics.Color.BLACK }
            val answerPaint = Paint().apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC); textSize = 8.5f; color = maroonColor }
            val linePaint = Paint().apply { color = maroonColor; strokeWidth = 0.5f; style = Paint.Style.STROKE }

            canvas.drawText("Minutes of Meeting (MoM) - Checkweigher Installation & Commissioning", 50f, currentY, titlePaint)
            currentY += 16f
            canvas.drawText("Report No: ${data.reportId}", 50f, currentY, boldTextPaint)
            currentY += 18f
            
            val infoStartX = 50f
            val infoTopY = currentY
            
            fun drawInfoLine(label: String, value: String, x: Float, y: Float) {
                canvas.drawText("$label: ", x, y, boldTextPaint)
                val labelWidth = boldTextPaint.measureText("$label: ")
                canvas.drawText(value, x + labelWidth, y, textPaint)
            }

            drawInfoLine("Customer", data.customer, infoStartX, currentY); currentY += 13f
            drawInfoLine("Location", data.location, infoStartX, currentY); currentY += 13f
            drawInfoLine("Machine Model", data.machineModel, infoStartX, currentY); currentY += 13f
            drawInfoLine("Serial Number", data.serialNumber, infoStartX, currentY); currentY += 13f
            drawInfoLine("Date of Installation", data.installDate, infoStartX, currentY); currentY += 13f
            drawInfoLine("Meeting Date", data.meetingDate, infoStartX, currentY)
            
            // Image right side
            data.imageUriString?.let { uriString ->
                try {
                    val uri = Uri.parse(uriString)
                    contentResolver.openInputStream(uri)?.use { stream ->
                        val bitmap = BitmapFactory.decodeStream(stream)
                        if (bitmap != null) {
                            val imgMaxWidth = 200f
                            val imgMaxHeight = 100f
                            val bWidth = bitmap.width.toFloat()
                            val bHeight = bitmap.height.toFloat()
                            val ratio = bWidth / bHeight
                            var targetW = imgMaxWidth
                            var targetH = targetW / ratio
                            if (targetH > imgMaxHeight) {
                                targetH = imgMaxHeight
                                targetW = targetH * ratio
                            }
                            val left = pageWidth - targetW - 50f
                            val destRect = RectF(left, infoTopY, left + targetW, infoTopY + targetH)
                            canvas.drawBitmap(bitmap, null, destRect, null)
                        }
                    }
                } catch (e: Exception) {}
            }
            
            currentY += 20f
            canvas.drawLine(50f, currentY, pageWidth - 50f, currentY, linePaint)
            currentY += 12f

            // 3. Agenda
            canvas.drawText("Agenda", 50f, currentY, sectionPaint)
            currentY += 13f
            val agenda = listOf("1. Review of activities.", "2. Machine functionality.", "3. System performance.", "4. Operator training.", "5. Open observations.", "6. Project handover.")
            agenda.forEach { item -> canvas.drawText(item, 60f, currentY, textPaint); currentY += 10.5f }
            currentY += 8f

            // 4. Discussion & Status
            canvas.drawText("Discussion & Status", 50f, currentY, sectionPaint)
            currentY += 13f
            
            fun drawStatusPoint(label: String, status: String, x: Float, y: Float) {
                canvas.drawText(label, x, y, textPaint)
                val labelWidth = textPaint.measureText(label)
                canvas.drawText(" [ $status ]", x + labelWidth, y, answerPaint)
            }

            canvas.drawText("1. Installation", 60f, currentY, boldTextPaint); currentY += 11f
            drawStatusPoint("• Installed at production line", data.installLineStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Mechanical installation completed", data.installMechStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Electrical connections completed", data.installElecStatus, 70f, currentY); currentY += 10f
            canvas.drawText("  - Power Supply Required 230 VAC Actual: ", 80f, currentY, textPaint)
            canvas.drawText("${data.powerSupplyActual} VAC", 80f + textPaint.measureText("  - Power Supply Required 230 VAC Actual: "), currentY, answerPaint); currentY += 10f
            canvas.drawText("  - N-E Voltage < 2VAC Actual: ", 80f, currentY, textPaint)
            canvas.drawText("${data.neVoltageActual} VAC", 80f + textPaint.measureText("  - N-E Voltage < 2VAC Actual: "), currentY, answerPaint); currentY += 10f
            drawStatusPoint("• Safety & Emergency stop verified", data.installSafetyStatus, 70f, currentY); currentY += 14f

            canvas.drawText("2. Commissioning", 60f, currentY, boldTextPaint); currentY += 11f
            drawStatusPoint("• Machine startup successful", data.commStartupStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Belt tracking & alignment verified", data.commBeltStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Product recipes configured", data.commRecipeStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Weight calibration performed", data.commCalibStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Reject mechanism verified", data.commRejectStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Upstream/Downstream comm checked", data.commUpstreamStatus, 70f, currentY); currentY += 14f

            canvas.drawText("3. Performance Verification", 60f, currentY, boldTextPaint); currentY += 11f
            drawStatusPoint("• Test products run through system", data.perfTestStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Weight accuracy verified", data.perfAccuracyStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Repeatability confirmed", data.perfRepeatStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Reject system functioning correctly", data.perfRejectFuncStatus, 70f, currentY); currentY += 10f
            drawStatusPoint("• Satisfactory production operation", data.perfSatisfactoryStatus, 70f, currentY); currentY += 10f
            canvas.drawText("Standard Deviation Achieved: ", 70f, currentY, textPaint)
            canvas.drawText(data.stdDev, 70f + textPaint.measureText("Standard Deviation Achieved: "), currentY, answerPaint); currentY += 14f

            canvas.drawText("4. Operator Training Provided On:", 60f, currentY, boldTextPaint); currentY += 11f
            var trainingStr = ""
            if (data.trainOp) trainingStr += "Operation, "
            if (data.trainRecipe) trainingStr += "Recipes, "
            if (data.trainChange) trainingStr += "Changeover, "
            if (data.trainAlarm) trainingStr += "Alarms, "
            if (data.trainClean) trainingStr += "Cleaning, "
            if (data.trainMaint) trainingStr += "Maint, "
            if (data.trainCalib) trainingStr += "Calib, "
            if (data.trainSafety) trainingStr += "Safety, "
            canvas.drawText(trainingStr.trimEnd(',', ' '), 70f, currentY, answerPaint); currentY += 10f
            canvas.drawText("Operators Trained: ", 70f, currentY, textPaint)
            canvas.drawText(data.operatorsTrainedCount, 70f + textPaint.measureText("Operators Trained: "), currentY, answerPaint); currentY += 14f

            canvas.drawText("5. Documentation Handed Over:", 60f, currentY, boldTextPaint); currentY += 11f
            var docStr = ""
            if (data.docManual) docStr += "User Manual, "
            if (data.docElec) docStr += "Electrical Drawings"
            canvas.drawText(docStr.trimEnd(',', ' '), 70f, currentY, answerPaint); currentY += 14f

            canvas.drawText("6. Observations / Pending Items:", 60f, currentY, boldTextPaint); currentY += 11f
            data.observations.chunked(110).forEach { line -> canvas.drawText(line, 70f, currentY, textPaint); currentY += 10f }
            currentY += 10f

            canvas.drawText("7. Customer Confirmation", 50f, currentY, sectionPaint); currentY += 12f
            canvas.drawText("The customer confirms successful installation, commissioning, and operator training.", 60f, currentY, textPaint); currentY += 20f

            canvas.drawText("Sign-Off", 50f, currentY, sectionPaint); currentY += 13f
            canvas.drawText("For Customer:", 50f, currentY, boldTextPaint)
            canvas.drawText("For Pulsotronic India Technology LLP:", 310f, currentY, boldTextPaint); currentY += 13f
            
            canvas.drawText("1. ${data.custName1} (${data.custDesig1})", 50f, currentY, textPaint)
            canvas.drawText("1. ${data.pulsoName1} (${data.pulsoDesig1})", 310f, currentY, textPaint); currentY += 13f
            
            canvas.drawText("2. ${data.custName2} (${data.custDesig2})", 50f, currentY, textPaint)
            canvas.drawText("2. ${data.pulsoName2} (${data.pulsoDesig2})", 310f, currentY, textPaint)

            // 5. Footer using footer3.png
            try {
                val footerBitmap = BitmapFactory.decodeResource(resources, R.drawable.footer3, options)
                if (footerBitmap != null) {
                    val fW = footerBitmap.width.toFloat()
                    val fH = footerBitmap.height.toFloat()
                    val fRatio = fW / fH
                    val targetFW = pageWidth.toFloat()
                    val targetFH = targetFW / fRatio
                    val fDestRect = RectF(0f, pageHeight - targetFH, targetFW, pageHeight.toFloat())
                    canvas.drawBitmap(footerBitmap, null, fDestRect, null)
                }
            } catch (e: Exception) {}

            pdfDocument.finishPage(page)
            
            val outputDir = File(filesDir, "reports")
            if (!outputDir.exists()) outputDir.mkdirs()
            val filename = "${data.reportId.replace("/", "-")}.pdf"
            val file = File(outputDir, filename)
            pdfDocument.writeTo(FileOutputStream(file))
            sharePdf(file)
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun sharePdf(file: File) {
        val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share Report"))
    }
}

data class ReportData(
    val reportId: String = "",
    val customer: String = "",
    val location: String = "",
    val machineModel: String = "",
    val serialNumber: String = "",
    val installDate: String = "",
    val meetingDate: String = "",
    val imageUriString: String? = null,
    val installLineStatus: String = "Pending",
    val installMechStatus: String = "Pending",
    val installElecStatus: String = "Pending",
    val powerSupplyActual: String = "",
    val neVoltageActual: String = "",
    val installSafetyStatus: String = "Pending",
    val commStartupStatus: String = "Pending",
    val commBeltStatus: String = "Pending",
    val commRecipeStatus: String = "Pending",
    val commCalibStatus: String = "Pending",
    val commRejectStatus: String = "Pending",
    val commUpstreamStatus: String = "N/A",
    val perfTestStatus: String = "Pending",
    val perfAccuracyStatus: String = "Pending",
    val perfRepeatStatus: String = "Pending",
    val perfRejectFuncStatus: String = "Pending",
    val perfSatisfactoryStatus: String = "Pending",
    val stdDev: String = "",
    val remarks: String = "",
    val trainOp: Boolean = false,
    val trainRecipe: Boolean = false,
    val trainChange: Boolean = false,
    val trainAlarm: Boolean = false,
    val trainClean: Boolean = false,
    val trainMaint: Boolean = false,
    val trainCalib: Boolean = false,
    val trainSafety: Boolean = false,
    val operatorsTrainedCount: String = "",
    val docManual: Boolean = false,
    val docElec: Boolean = false,
    val observations: String = "",
    val custName1: String = "", val custDesig1: String = "",
    val custName2: String = "", val custDesig2: String = "",
    val pulsoName1: String = "", val pulsoDesig1: String = "",
    val pulsoName2: String = "", val pulsoDesig2: String = ""
)

@Composable
fun ReportFormScreen(modifier: Modifier = Modifier, onGenerate: (ReportData) -> Unit) {
    var customer by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var machineModel by rememberSaveable { mutableStateOf("") }
    var serialNumber by rememberSaveable { mutableStateOf("") }
    var installDate by rememberSaveable { mutableStateOf("") }
    var meetingDate by rememberSaveable { mutableStateOf("") }
    var imageUriString by rememberSaveable { mutableStateOf<String?>(null) }
    
    var installLineStatus by rememberSaveable { mutableStateOf("Pending") }
    var installMechStatus by rememberSaveable { mutableStateOf("Pending") }
    var installElecStatus by rememberSaveable { mutableStateOf("Pending") }
    var powerSupplyActual by rememberSaveable { mutableStateOf("") }
    var neVoltageActual by rememberSaveable { mutableStateOf("") }
    var installSafetyStatus by rememberSaveable { mutableStateOf("Pending") }
    
    var commStartupStatus by rememberSaveable { mutableStateOf("Pending") }
    var commBeltStatus by rememberSaveable { mutableStateOf("Pending") }
    var commRecipeStatus by rememberSaveable { mutableStateOf("Pending") }
    var commCalibStatus by rememberSaveable { mutableStateOf("Pending") }
    var commRejectStatus by rememberSaveable { mutableStateOf("Pending") }
    var commUpstreamStatus by rememberSaveable { mutableStateOf("N/A") }
    
    var perfTestStatus by rememberSaveable { mutableStateOf("Pending") }
    var perfAccuracyStatus by rememberSaveable { mutableStateOf("Pending") }
    var perfRepeatStatus by rememberSaveable { mutableStateOf("Pending") }
    var perfRejectFuncStatus by rememberSaveable { mutableStateOf("Pending") }
    var perfSatisfactoryStatus by rememberSaveable { mutableStateOf("Pending") }
    var stdDev by rememberSaveable { mutableStateOf("") }
    
    var trainOp by rememberSaveable { mutableStateOf(false) }
    var trainRecipe by rememberSaveable { mutableStateOf(false) }
    var trainChange by rememberSaveable { mutableStateOf(false) }
    var trainAlarm by rememberSaveable { mutableStateOf(false) }
    var trainClean by rememberSaveable { mutableStateOf(false) }
    var trainMaint by rememberSaveable { mutableStateOf(false) }
    var trainCalib by rememberSaveable { mutableStateOf(false) }
    var trainSafety by rememberSaveable { mutableStateOf(false) }
    var operatorsTrainedCount by rememberSaveable { mutableStateOf("") }
    
    var docManual by rememberSaveable { mutableStateOf(false) }
    var docElec by rememberSaveable { mutableStateOf(false) }
    var observations by rememberSaveable { mutableStateOf("") }
    
    var custName1 by rememberSaveable { mutableStateOf("") }
    var custDesig1 by rememberSaveable { mutableStateOf("") }
    var custName2 by rememberSaveable { mutableStateOf("") }
    var custDesig2 by rememberSaveable { mutableStateOf("") }
    var pulsoName1 by rememberSaveable { mutableStateOf("") }
    var pulsoDesig1 by rememberSaveable { mutableStateOf("") }
    var pulsoName2 by rememberSaveable { mutableStateOf("") }
    var pulsoDesig2 by rememberSaveable { mutableStateOf("") }

    val scrollState = rememberScrollState()
    val context = LocalContext.current

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { imageUriString = it.toString() }
    }

    var cameraImageUriString by rememberSaveable { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) { cameraImageUriString?.let { imageUriString = it } }
    }

    fun launchCamera() {
        val file = File(context.cacheDir, "camera_image_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraImageUriString = uri.toString()
        cameraLauncher.launch(uri)
    }

    fun showDatePicker(onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(context, { _, year, month, day ->
            onDateSelected(String.format("%02d/%02d/%d", day, month + 1, year))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("General Information", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        OutlinedTextField(value = customer, onValueChange = { customer = it }, label = { Text("Customer") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = machineModel, onValueChange = { machineModel = it }, label = { Text("Machine Model") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = serialNumber, onValueChange = { serialNumber = it }, label = { Text("Serial Number") }, modifier = Modifier.fillMaxWidth())
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = installDate, onValueChange = {}, label = { Text("Install Date") }, modifier = Modifier.weight(1f).clickable { showDatePicker { installDate = it } }, enabled = false, trailingIcon = { Icon(Icons.Default.DateRange, "") }, colors = OutlinedTextFieldDefaults.colors(disabledTextColor = Color.Black, disabledBorderColor = Color.Gray, disabledLabelColor = Color.DarkGray))
            OutlinedTextField(value = meetingDate, onValueChange = {}, label = { Text("Meeting Date") }, modifier = Modifier.weight(1f).clickable { showDatePicker { meetingDate = it } }, enabled = false, trailingIcon = { Icon(Icons.Default.DateRange, "") }, colors = OutlinedTextFieldDefaults.colors(disabledTextColor = Color.Black, disabledBorderColor = Color.Gray, disabledLabelColor = Color.DarkGray))
        }

        HorizontalDivider()
        Text("Machine Installation Picture", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        Box(modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, Color.Gray, RoundedCornerShape(8.dp)).background(Color.LightGray.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            if (imageUriString != null) {
                Image(painter = rememberAsyncImagePainter(imageUriString), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text("No image selected", color = Color.Gray)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { launchCamera() }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E))) { Text("Camera", color = Color.White) }
            Button(onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E))) { Text("Gallery", color = Color.White) }
        }

        HorizontalDivider()
        Text("1. Installation", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        StatusToggle("Installed at production line", installLineStatus) { installLineStatus = it }
        StatusToggle("Mechanical installation completed", installMechStatus) { installMechStatus = it }
        StatusToggle("Electrical connections completed", installElecStatus) { installElecStatus = it }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = powerSupplyActual, onValueChange = { powerSupplyActual = it }, label = { Text("Power 230VAC Actual") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = neVoltageActual, onValueChange = { neVoltageActual = it }, label = { Text("N-E <2VAC Actual") }, modifier = Modifier.weight(1f))
        }
        StatusToggle("Safety & Emergency stop verified", installSafetyStatus) { installSafetyStatus = it }

        HorizontalDivider()
        Text("2. Commissioning", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        StatusToggle("Machine startup successful", commStartupStatus) { commStartupStatus = it }
        StatusToggle("Belt tracking & alignment verified", commBeltStatus) { commBeltStatus = it }
        StatusToggle("Product recipes configured", commRecipeStatus) { commRecipeStatus = it }
        StatusToggle("Weight calibration performed", commCalibStatus) { commCalibStatus = it }
        StatusToggle("Reject mechanism verified", commRejectStatus) { commRejectStatus = it }
        StatusToggle("Upstream/Downstream comm checked", commUpstreamStatus, true) { commUpstreamStatus = it }

        HorizontalDivider()
        Text("3. Performance Verification", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        StatusToggle("Test products run through system", perfTestStatus) { perfTestStatus = it }
        StatusToggle("Weight accuracy verified", perfAccuracyStatus) { perfAccuracyStatus = it }
        StatusToggle("Repeatability confirmed", perfRepeatStatus) { perfRepeatStatus = it }
        StatusToggle("Reject system functioning correctly", perfRejectFuncStatus) { perfRejectFuncStatus = it }
        StatusToggle("Satisfactory production operation", perfSatisfactoryStatus) { perfSatisfactoryStatus = it }
        OutlinedTextField(value = stdDev, onValueChange = { stdDev = it }, label = { Text("Standard Deviation Achieved") }, modifier = Modifier.fillMaxWidth())

        HorizontalDivider()
        Text("4. Operator Training", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        LabeledCheckbox("Machine operation", trainOp) { trainOp = it }
        LabeledCheckbox("Recipe creation and management", trainRecipe) { trainRecipe = it }
        LabeledCheckbox("Product changeover", trainChange) { trainChange = it }
        LabeledCheckbox("Alarm handling", trainAlarm) { trainAlarm = it }
        LabeledCheckbox("Daily cleaning procedure", trainClean) { trainClean = it }
        LabeledCheckbox("Basic preventive maintenance", trainMaint) { trainMaint = it }
        LabeledCheckbox("Calibration procedure", trainCalib) { trainCalib = it }
        LabeledCheckbox("Safety precautions", trainSafety) { trainSafety = it }
        OutlinedTextField(value = operatorsTrainedCount, onValueChange = { operatorsTrainedCount = it }, label = { Text("Operators Trained") }, modifier = Modifier.fillMaxWidth())

        HorizontalDivider()
        Text("Sign-Off", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        OutlinedTextField(value = custName1, onValueChange = { custName1 = it }, label = { Text("Customer Name 1") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = pulsoName1, onValueChange = { pulsoName1 = it }, label = { Text("Pulsotronic Name 1") }, modifier = Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.height(100.dp))

        Button(
            onClick = {
                val reportId = "IR-CW-${SimpleDateFormat("ddMM", Locale.getDefault()).format(Date())}-${(System.currentTimeMillis() % 1000).toString().padStart(3, '0')}"
                onGenerate(ReportData(
                    reportId = reportId, customer = customer, location = location, machineModel = machineModel,
                    serialNumber = serialNumber, installDate = installDate, meetingDate = meetingDate, imageUriString = imageUriString,
                    installLineStatus = installLineStatus, installMechStatus = installMechStatus, installElecStatus = installElecStatus,
                    powerSupplyActual = powerSupplyActual, neVoltageActual = neVoltageActual, installSafetyStatus = installSafetyStatus,
                    commStartupStatus = commStartupStatus, commBeltStatus = commBeltStatus, commRecipeStatus = commRecipeStatus,
                    commCalibStatus = commCalibStatus, commRejectStatus = commRejectStatus, commUpstreamStatus = commUpstreamStatus,
                    perfTestStatus = perfTestStatus, perfAccuracyStatus = perfAccuracyStatus, perfRepeatStatus = perfRepeatStatus,
                    perfRejectFuncStatus = perfRejectFuncStatus, perfSatisfactoryStatus = perfSatisfactoryStatus, stdDev = stdDev,
                    trainOp = trainOp, trainRecipe = trainRecipe, trainChange = trainChange,
                    trainAlarm = trainAlarm, trainClean = trainClean, trainMaint = trainMaint, trainCalib = trainCalib,
                    trainSafety = trainSafety, operatorsTrainedCount = operatorsTrainedCount, docManual = docManual, docElec = docElec,
                    observations = observations, custName1 = custName1, custDesig1 = custDesig1, custName2 = custName2,
                    custDesig2 = custDesig2, pulsoName1 = pulsoName1, pulsoDesig1 = pulsoDesig1, pulsoName2 = pulsoName2, pulsoDesig2 = pulsoDesig2
                ))
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E))
        ) {
            Text("GENERATE & SHARE PDF REPORT", color = Color.White)
        }
    }
}

@Composable
fun ReportsListScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val reportsDir = File(context.filesDir, "reports")
    var reportsFiles by remember { mutableStateOf(reportsDir.listFiles { _, name -> name.startsWith("IR-CW") }?.toList()?.sortedByDescending { it.lastModified() } ?: emptyList()) }

    if (reportsFiles.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No reports found.")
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
                    context.startActivity(Intent.createChooser(intent, "Open Report"))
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
                                reportsFiles = reportsDir.listFiles { _, name -> name.startsWith("IR-CW") }?.toList() ?: emptyList()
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

@Composable
fun StatusToggle(label: String, selected: String, allowNA: Boolean = false, onSelected: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 14.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected == "Completed", onClick = { onSelected("Completed") })
            Text("Completed", fontSize = 12.sp)
            Spacer(modifier = Modifier.width(8.dp))
            RadioButton(selected == "Pending", onClick = { onSelected("Pending") })
            Text("Pending", fontSize = 12.sp)
            if (allowNA) {
                Spacer(modifier = Modifier.width(8.dp))
                RadioButton(selected == "N/A", onClick = { onSelected("N/A") })
                Text("N/A", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun LabeledCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, fontSize = 14.sp)
    }
}

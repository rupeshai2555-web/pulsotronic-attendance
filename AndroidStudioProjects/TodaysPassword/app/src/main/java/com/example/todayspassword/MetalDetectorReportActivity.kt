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

class MetalDetectorReportActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var currentScreen by rememberSaveable { mutableStateOf("form") }
            
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(if (currentScreen == "form") "Metal Detector Report" else "Past MD Reports", fontWeight = FontWeight.Bold) },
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
                    MDReportFormScreen(Modifier.padding(padding)) { reportData ->
                        generateAndSharePdf(reportData)
                    }
                } else {
                    MDReportsListScreen(Modifier.padding(padding))
                }
            }
        }
    }

    private fun generateAndSharePdf(data: MDReportData) {
        val pdfDocument = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val options = BitmapFactory.Options().apply { inScaled = false }
            val maroonColor = android.graphics.Color.rgb(117, 45, 62)
            
            val titlePaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 11.5f; color = maroonColor }
            val sectionPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 10f; color = maroonColor }
            val textPaint = Paint().apply { textSize = 8.5f; color = android.graphics.Color.BLACK }
            val boldTextPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 8.5f; color = android.graphics.Color.BLACK }
            val answerPaint = Paint().apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC); textSize = 8.5f; color = maroonColor }
            val symbolPaint = Paint().apply { color = maroonColor; strokeWidth = 1f; style = Paint.Style.STROKE }

            // --- PAGE 1 ---
            var pageNum = 1
            var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum++).create())
            var canvas: Canvas = page.canvas
            drawHeaderImage(canvas, pageWidth, resources, options)
            
            var currentY = 70f
            canvas.drawText("MINUTES OF MEETING (MoM) - Installation & Commissioning Report – Metal Separator", 50f, currentY, titlePaint)
            currentY += 16f
            canvas.drawText("Report No: ${data.reportId}", 50f, currentY, boldTextPaint)
            currentY += 20f

            canvas.drawText("1. Customer Details", 50f, currentY, sectionPaint); currentY += 14f
            drawInfoLine(canvas, "Customer Name", data.customerName, 60f, currentY, boldTextPaint, textPaint); currentY += 13f
            drawInfoLine(canvas, "Plant Location", data.plantLocation, 60f, currentY, boldTextPaint, textPaint); currentY += 13f
            drawInfoLine(canvas, "Project / Line", data.projectLine, 60f, currentY, boldTextPaint, textPaint); currentY += 13f
            drawInfoLine(canvas, "Installation Date", data.installDate, 60f, currentY, boldTextPaint, textPaint); currentY += 13f
            drawInfoLine(canvas, "Meeting Date", data.meetingDate, 60f, currentY, boldTextPaint, textPaint); currentY += 20f

            // Image - Center, larger, aspect ratio kept
            data.imageUriString?.let { uriString ->
                try {
                    val uri = Uri.parse(uriString)
                    contentResolver.openInputStream(uri)?.use { stream ->
                        val bitmap = BitmapFactory.decodeStream(stream)
                        if (bitmap != null) {
                            val targetW = 150f
                            val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
                            val targetH = targetW / aspect
                            val destRect = RectF(pageWidth - targetW - 50f, 90f, pageWidth - 50f, 90f + targetH)
                            canvas.drawBitmap(bitmap, null, destRect, null)
                        }
                    }
                } catch (e: Exception) {}
            }

            canvas.drawText("2. Equipment Details", 50f, currentY, sectionPaint); currentY += 14f
            drawInfoLine(canvas, "Equipment Type", data.equipmentType, 60f, currentY, boldTextPaint, textPaint); currentY += 13f
            drawInfoLine(canvas, "Control Unit", data.controlUnit, 60f, currentY, boldTextPaint, textPaint); currentY += 13f
            drawInfoLine(canvas, "Model", data.model, 60f, currentY, boldTextPaint, textPaint); currentY += 13f
            drawInfoLine(canvas, "Serial Number", data.serialNumber, 60f, currentY, boldTextPaint, textPaint); currentY += 13f
            drawInfoLine(canvas, "Product", data.product, 60f, currentY, boldTextPaint, textPaint); currentY += 20f

            canvas.drawText("3. Machine Configuration", 50f, currentY, sectionPaint); currentY += 14f
            drawConfigLine(canvas, "Aperture Size", data.apertureSize, currentY, boldTextPaint, answerPaint); currentY += 12f
            drawConfigLine(canvas, "Separator Type", data.separatorType, currentY, boldTextPaint, answerPaint); currentY += 12f
            drawConfigLine(canvas, "Mounting Orientation", data.mountingOrientation, currentY, boldTextPaint, answerPaint); currentY += 12f
            drawConfigLine(canvas, "Throughput", data.throughput, currentY, boldTextPaint, answerPaint); currentY += 12f
            drawConfigLine(canvas, "Power Supply", data.powerSupply, currentY, boldTextPaint, answerPaint); currentY += 20f

            canvas.drawText("4. Participants", 50f, currentY, sectionPaint); currentY += 14f
            canvas.drawText("Customer: ${data.custPart1} / ${data.custPart2}", 60f, currentY, textPaint); currentY += 13f
            canvas.drawText("Pulsotronic: ${data.pulsoPart1} / ${data.pulsoPart2}", 60f, currentY, textPaint); currentY += 20f

            canvas.drawText("5. Site Conditions", 50f, currentY, sectionPaint); currentY += 14f
            drawStatusWithTick(canvas, "• Electrical Supply", data.elecSupply, 60f, currentY, textPaint, symbolPaint); currentY += 12f
            drawInfoLine(canvas, "• Supply Voltage (L-N)", "${data.supplyVoltage} VAC", 60f, currentY, boldTextPaint, textPaint); currentY += 12f
            drawInfoLine(canvas, "• Neutral-Earth Voltage", "${data.neVoltage} VAC", 60f, currentY, boldTextPaint, textPaint); currentY += 12f
            drawStatusWithTick(canvas, "• Earthing Available", data.earthingAvailable, 60f, currentY, textPaint, symbolPaint); currentY += 12f
            drawStatusWithTick(canvas, "• Air Available", data.airAvailable, 60f, currentY, textPaint, symbolPaint); currentY += 12f
            canvas.drawText("• Amb Temp: ${data.ambTemp} C, Prod Temp: ${data.prodTemp} C", 60f, currentY, textPaint); currentY += 20f

            canvas.drawText("6. Mechanical Installation", 50f, currentY, sectionPaint); currentY += 14f
            drawStatusWithTick(canvas, "• Separator installed at location", data.mechInstalled, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Vertical alignment verified", data.mechAlign, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Product flow direction verified", data.mechFlowDir, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Pneumatic connections completed", data.mechPneu, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Fasteners tightened", data.mechFasteners, 60f, currentY, textPaint, symbolPaint); currentY += 20f

            drawFooterImage(canvas, pageWidth, pageHeight, resources, options)
            pdfDocument.finishPage(page)

            // --- PAGE 2 ---
            page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum++).create())
            canvas = page.canvas
            drawHeaderImage(canvas, pageWidth, resources, options)
            currentY = 70f

            canvas.drawText("8. Commissioning", 50f, currentY, sectionPaint); currentY += 14f
            drawStatusWithTick(canvas, "• Initialization completed", data.commInit, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Product Recipe / Learn completed", data.commRecipe, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Sensitivity optimized", data.commSensitivity, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• False Reject Verification", data.commFalseReject, 60f, currentY, textPaint, symbolPaint); currentY += 20f

            canvas.drawText("9. Functional Verification", 50f, currentY, sectionPaint); currentY += 14f
            drawStatusWithTick(canvas, "• Alarm indication verified", data.funcAlarm, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Reject Confirmation verified", data.funcRejectConf, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Bin Full Sensor verified", data.funcBinFull, 60f, currentY, textPaint, symbolPaint); currentY += 11f
            drawStatusWithTick(canvas, "• Fail Safe Function verified", data.funcFailSafe, 60f, currentY, textPaint, symbolPaint); currentY += 20f

            canvas.drawText("10. Metal Detection Performance Verification", 50f, currentY, sectionPaint); currentY += 14f
            canvas.drawText("Ferrous (Fe): ${data.sizeFe} mm", 60f, currentY, textPaint)
            drawCheckIcon(canvas, pageWidth - 100f, currentY, data.detFe == "OK", symbolPaint); currentY += 12f
            canvas.drawText("Non-Ferrous: ${data.sizeNonFe} mm", 60f, currentY, textPaint)
            drawCheckIcon(canvas, pageWidth - 100f, currentY, data.detNonFe == "OK", symbolPaint); currentY += 12f
            canvas.drawText("SS316: ${data.sizeSS} mm", 60f, currentY, textPaint)
            drawCheckIcon(canvas, pageWidth - 100f, currentY, data.detSS == "OK", symbolPaint); currentY += 20f

            canvas.drawText("12. Operator Training", 50f, currentY, sectionPaint); currentY += 14f
            var trStr = ""
            if (data.trOp) trStr += "Operation, "
            if (data.trRecipe) trStr += "Recipe, "
            if (data.trTest) trStr += "Test Pieces, "
            if (data.trReject) trStr += "Reject System, "
            if (data.trAlarm) trStr += "Alarms, "
            if (data.trClean) trStr += "Cleaning, "
            if (data.trMaint) trStr += "Maint, "
            if (data.trTrouble) trStr += "Troubleshooting, "
            if (data.trSafety) trStr += "Safety, "
            canvas.drawText("Provided: ${trStr.trimEnd(',', ' ')}", 60f, currentY, answerPaint); currentY += 12f
            canvas.drawText("Operators Trained: ${data.opsTrainedCount}", 60f, currentY, textPaint); currentY += 20f

            canvas.drawText("15. Customer Acceptance & Signatures", 50f, currentY, sectionPaint); currentY += 14f
            canvas.drawText("Equipment installed and commissioned successfully as per scope.", 60f, currentY, textPaint); currentY += 30f
            canvas.drawText("Customer: ${data.signCustName}", 50f, currentY, boldTextPaint)
            canvas.drawText("Pulsotronic: ${data.signPulsoName}", 310f, currentY, boldTextPaint)

            drawFooterImage(canvas, pageWidth, pageHeight, resources, options)
            pdfDocument.finishPage(page)

            val outputDir = File(filesDir, "reports")
            if (!outputDir.exists()) outputDir.mkdirs()
            val file = File(outputDir, "MD-${data.reportId.replace("/", "-")}.pdf")
            pdfDocument.writeTo(FileOutputStream(file))
            sharePdf(file)
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun drawStatusWithTick(canvas: Canvas, label: String, status: String, x: Float, y: Float, textPaint: Paint, symbolPaint: Paint) {
        canvas.drawText(label, x, y, textPaint)
        val symbolX = x + 300f 
        val isOk = status == "Completed" || status == "Yes"
        drawCheckIcon(canvas, symbolX, y, isOk, symbolPaint)
    }

    private fun drawCheckIcon(canvas: Canvas, x: Float, y: Float, checked: Boolean, paint: Paint) {
        val r = 5f
        canvas.drawRect(x - r, y - r, x + r, y + r, paint)
        if (checked) {
            canvas.drawLine(x - r + 1f, y, x - 1f, y + r - 1f, paint)
            canvas.drawLine(x - 1f, y + r - 1f, x + r - 1f, y - r + 1f, paint)
        }
    }

    private fun drawHeaderImage(canvas: Canvas, pageWidth: Int, resources: android.content.res.Resources, options: BitmapFactory.Options) {
        try {
            val headerBitmap = BitmapFactory.decodeResource(resources, R.drawable.offer_header, options)
            headerBitmap?.let {
                val targetH = pageWidth.toFloat() / (it.width.toFloat() / it.height.toFloat())
                canvas.drawBitmap(it, null, RectF(0f, 0f, pageWidth.toFloat(), targetH), null)
            }
        } catch (e: Exception) {}
    }

    private fun drawFooterImage(canvas: Canvas, pageWidth: Int, pageHeight: Int, resources: android.content.res.Resources, options: BitmapFactory.Options) {
        try {
            val footerBitmap = BitmapFactory.decodeResource(resources, R.drawable.footer3, options)
            footerBitmap?.let {
                val targetH = pageWidth.toFloat() / (it.width.toFloat() / it.height.toFloat())
                canvas.drawBitmap(it, null, RectF(0f, pageHeight - targetH, pageWidth.toFloat(), pageHeight.toFloat()), null)
            }
        } catch (e: Exception) {}
    }

    private fun drawInfoLine(canvas: Canvas, label: String, value: String, x: Float, y: Float, bold: Paint, norm: Paint) {
        canvas.drawText("$label: ", x, y, bold)
        canvas.drawText(value, x + bold.measureText("$label: "), y, norm)
    }

    private fun drawConfigLine(canvas: Canvas, label: String, value: String, y: Float, bold: Paint, ans: Paint) {
        canvas.drawText(label, 60f, y, bold)
        canvas.drawText(value, 200f, y, ans)
    }

    private fun sharePdf(file: File) {
        val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share MD Report"))
    }
}

data class MDReportData(
    val reportId: String = "",
    val customerName: String = "",
    val plantLocation: String = "",
    val projectLine: String = "",
    val installDate: String = "",
    val meetingDate: String = "",
    val imageUriString: String? = null,
    val equipmentType: String = "",
    val controlUnit: String = "",
    val model: String = "",
    val serialNumber: String = "",
    val product: String = "",
    val apertureSize: String = "",
    val separatorType: String = "",
    val mountingOrientation: String = "",
    val throughput: String = "",
    val rejectConfirmation: String = "",
    val powerSupply: String = "",
    val custPart1: String = "", val custPart2: String = "",
    val pulsoPart1: String = "", val pulsoPart2: String = "",
    val elecSupply: String = "",
    val supplyVoltage: String = "",
    val neVoltage: String = "",
    val earthingAvailable: String = "",
    val ambTemp: String = "",
    val prodTemp: String = "",
    val airAvailable: String = "",
    val areaClean: String = "",
    val mechInstalled: String = "",
    val mechAlign: String = "",
    val mechFlowDir: String = "",
    val mechPneu: String = "",
    val mechFasteners: String = "",
    val commInit: String = "",
    val commRecipe: String = "",
    val commSensitivity: String = "",
    val commFalseReject: String = "",
    val funcAlarm: String = "",
    val funcRejectConf: String = "",
    val funcBinFull: String = "",
    val funcFailSafe: String = "",
    val sizeFe: String = "", val detFe: String = "",
    val sizeNonFe: String = "", val detNonFe: String = "",
    val sizeSS: String = "", val detSS: String = "",
    val trOp: Boolean = false, val trRecipe: Boolean = false,
    val trTest: Boolean = false, val trReject: Boolean = false,
    val trAlarm: Boolean = false, val trClean: Boolean = false,
    val trMaint: Boolean = false, val trTrouble: Boolean = false,
    val trSafety: Boolean = false,
    val opsTrainedCount: String = "",
    val signCustName: String = "", val signPulsoName: String = "",
    val signCustDesig: String = "", val signPulsoDesig: String = ""
)

@Composable
fun MDReportFormScreen(modifier: Modifier = Modifier, onGenerate: (MDReportData) -> Unit) {
    var data by remember { mutableStateOf(MDReportData()) }
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { data = data.copy(imageUriString = it.toString()) }
    }

    var cameraImageUriString by rememberSaveable { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) { data = data.copy(imageUriString = cameraImageUriString) }
    }

    fun launchCamera() {
        val file = File(context.cacheDir, "md_cam_${System.currentTimeMillis()}.jpg")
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
        Text("1. Customer Details", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        OutlinedTextField(value = data.customerName, onValueChange = { data = data.copy(customerName = it) }, label = { Text("Customer Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.plantLocation, onValueChange = { data = data.copy(plantLocation = it) }, label = { Text("Plant Location") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.projectLine, onValueChange = { data = data.copy(projectLine = it) }, label = { Text("Project / Line") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = data.installDate, onValueChange = {}, label = { Text("Install Date") }, modifier = Modifier.weight(1f).clickable { showDatePicker { data = data.copy(installDate = it) } }, enabled = false)
            OutlinedTextField(value = data.meetingDate, onValueChange = {}, label = { Text("Meeting Date") }, modifier = Modifier.weight(1f).clickable { showDatePicker { data = data.copy(meetingDate = it) } }, enabled = false)
        }

        HorizontalDivider()
        Text("2. Equipment Details", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        OutlinedTextField(value = data.equipmentType, onValueChange = { data = data.copy(equipmentType = it) }, label = { Text("Equipment Type") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.model, onValueChange = { data = data.copy(model = it) }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.serialNumber, onValueChange = { data = data.copy(serialNumber = it) }, label = { Text("Serial Number") }, modifier = Modifier.fillMaxWidth())

        HorizontalDivider()
        Text("Machine Image", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        Box(modifier = Modifier.fillMaxWidth().height(150.dp).border(1.dp, Color.Gray).background(Color.LightGray.copy(0.1f)), contentAlignment = Alignment.Center) {
            if (data.imageUriString != null) {
                Image(painter = rememberAsyncImagePainter(data.imageUriString), contentDescription = null, modifier = Modifier.fillMaxSize())
            } else { Text("No Image", color = Color.Gray) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { launchCamera() }, modifier = Modifier.weight(1f)) { Text("Camera") }
            Button(onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("Gallery") }
        }

        HorizontalDivider()
        Text("5. Site Conditions", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        OutlinedTextField(value = data.elecSupply, onValueChange = { data = data.copy(elecSupply = it) }, label = { Text("Electrical Supply Available") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.supplyVoltage, onValueChange = { data = data.copy(supplyVoltage = it) }, label = { Text("Supply Voltage (L-N)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.neVoltage, onValueChange = { data = data.copy(neVoltage = it) }, label = { Text("N-E Voltage") }, modifier = Modifier.fillMaxWidth())
        StatusToggleMD3("Earthing Available", data.earthingAvailable) { data = data.copy(earthingAvailable = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = data.ambTemp, onValueChange = { data = data.copy(ambTemp = it) }, label = { Text("Amb Temp") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = data.prodTemp, onValueChange = { data = data.copy(prodTemp = it) }, label = { Text("Prod Temp") }, modifier = Modifier.weight(1f))
        }
        StatusToggleMD3("Air Available", data.airAvailable) { data = data.copy(airAvailable = it) }
        StatusToggleMD3("Area Clean", data.areaClean) { data = data.copy(areaClean = it) }

        HorizontalDivider()
        Text("6. Mechanical Installation", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        StatusToggleMD3("Separator installed at location", data.mechInstalled) { data = data.copy(mechInstalled = it) }
        StatusToggleMD3("Vertical alignment verified", data.mechAlign) { data = data.copy(mechAlign = it) }
        StatusToggleMD3("Product flow direction verified", data.mechFlowDir) { data = data.copy(mechFlowDir = it) }
        StatusToggleMD3("Pneumatic connections completed", data.mechPneu) { data = data.copy(mechPneu = it) }
        StatusToggleMD3("Fasteners tightened", data.mechFasteners) { data = data.copy(mechFasteners = it) }

        HorizontalDivider()
        Text("8. Commissioning", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        StatusToggleMD3("Initialization completed", data.commInit) { data = data.copy(commInit = it) }
        StatusToggleMD3("Product Recipe / Learn", data.commRecipe) { data = data.copy(commRecipe = it) }
        StatusToggleMD3("Sensitivity optimized", data.commSensitivity) { data = data.copy(commSensitivity = it) }
        StatusToggleMD3("False Reject Verification", data.commFalseReject) { data = data.copy(commFalseReject = it) }

        HorizontalDivider()
        Text("9. Functional Verification", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        StatusToggleMD3("Alarm indication verified", data.funcAlarm) { data = data.copy(funcAlarm = it) }
        StatusToggleMD3("Reject Confirmation verified", data.funcRejectConf, true) { data = data.copy(funcRejectConf = it) }
        StatusToggleMD3("Bin Full Sensor verified", data.funcBinFull, true) { data = data.copy(funcBinFull = it) }
        StatusToggleMD3("Fail Safe Function verified", data.funcFailSafe, true) { data = data.copy(funcFailSafe = it) }

        HorizontalDivider()
        Text("10. Metal Detection Performance", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = data.sizeFe, onValueChange = { data = data.copy(sizeFe = it) }, label = { Text("Fe Size") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = data.detFe, onValueChange = { data = data.copy(detFe = it) }, label = { Text("Result") }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = data.sizeNonFe, onValueChange = { data = data.copy(sizeNonFe = it) }, label = { Text("Non-Fe Size") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = data.detNonFe, onValueChange = { data = data.copy(detNonFe = it) }, label = { Text("Result") }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = data.sizeSS, onValueChange = { data = data.copy(sizeSS = it) }, label = { Text("SS Size") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = data.detSS, onValueChange = { data = data.copy(detSS = it) }, label = { Text("Result") }, modifier = Modifier.weight(1f))
        }

        HorizontalDivider()
        Text("12. Training", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        LabeledCheckboxMD3("Machine Operation", data.trOp) { data = data.copy(trOp = it) }
        LabeledCheckboxMD3("Product Recipe Management", data.trRecipe) { data = data.copy(trRecipe = it) }
        LabeledCheckboxMD3("Test Piece Verification", data.trTest) { data = data.copy(trTest = it) }
        LabeledCheckboxMD3("Reject System Operation", data.trReject) { data = data.copy(trReject = it) }
        LabeledCheckboxMD3("Alarm Handling", data.trAlarm) { data = data.copy(trAlarm = it) }
        LabeledCheckboxMD3("Cleaning Procedure", data.trClean) { data = data.copy(trClean = it) }
        LabeledCheckboxMD3("Preventive Maintenance", data.trMaint) { data = data.copy(trMaint = it) }
        LabeledCheckboxMD3("Basic Troubleshooting", data.trTrouble) { data = data.copy(trTrouble = it) }
        LabeledCheckboxMD3("Safety Precautions", data.trSafety) { data = data.copy(trSafety = it) }
        OutlinedTextField(value = data.opsTrainedCount, onValueChange = { data = data.copy(opsTrainedCount = it) }, label = { Text("Ops Trained") }, modifier = Modifier.fillMaxWidth())

        HorizontalDivider()
        Text("Sign-Off", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        OutlinedTextField(value = data.signCustName, onValueChange = { data = data.copy(signCustName = it) }, label = { Text("Customer Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.signCustDesig, onValueChange = { data = data.copy(signCustDesig = it) }, label = { Text("Customer Designation") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.signPulsoName, onValueChange = { data = data.copy(signPulsoName = it) }, label = { Text("Pulsotronic Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = data.signPulsoDesig, onValueChange = { data = data.copy(signPulsoDesig = it) }, label = { Text("Pulsotronic Designation") }, modifier = Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.height(100.dp))

        Button(
            onClick = {
                val reportId = "IR-MD-${SimpleDateFormat("ddMM", Locale.getDefault()).format(Date())}-${(System.currentTimeMillis() % 1000).toString().padStart(3, '0')}"
                onGenerate(data.copy(reportId = reportId))
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E))
        ) {
            Text("GENERATE COMPLETE MD REPORT", color = Color.White)
        }
    }
}

@Composable
fun StatusToggleMD3(label: String, selected: String, allowNA: Boolean = false, onSelected: (String) -> Unit) {
    Column {
        Text(label, fontSize = 14.sp)
        Row {
            val options = if(label.contains("Available") || label.contains("Clean")) listOf("Yes", "No") else listOf("Completed", "Pending")
            options.forEach { opt ->
                RadioButton(selected == opt, onClick = { onSelected(opt) })
                Text(opt, modifier = Modifier.padding(top = 12.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            if (allowNA) {
                RadioButton(selected == "N/A", onClick = { onSelected("N/A") })
                Text("N/A", modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}

@Composable
fun LabeledCheckboxMD3(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { checked != checked /* handled by onCheckedChange */ }) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, fontSize = 14.sp)
    }
}

@Composable
fun MDReportsListScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val reportsDir = File(context.filesDir, "reports")
    var reportsFiles by remember { mutableStateOf(reportsDir.listFiles { _, name -> name.startsWith("MD-") }?.toList()?.sortedByDescending { it.lastModified() } ?: emptyList()) }

    if (reportsFiles.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No MD reports found.")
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
                        }
                        IconButton(onClick = { if (file.delete()) reportsFiles = reportsDir.listFiles { _, name -> name.startsWith("MD-") }?.toList() ?: emptyList() }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                        }
                    }
                }
            }
        }
    }
}

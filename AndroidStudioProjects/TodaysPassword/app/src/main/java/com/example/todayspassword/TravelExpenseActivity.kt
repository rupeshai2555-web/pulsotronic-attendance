package com.example.todayspassword

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.CircleShape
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
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

data class TravelExpenseItem(
    val id: String = UUID.randomUUID().toString(),
    var date: String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()),
    var customerVisited: String = "",
    var fromPlace: String = "",
    var toPlace: String = "",
    var category: String = "Hotel", // Hotel, Train, Flight, Bus, Taxi/Cab, Auto, Food, Conveyance, Other
    var isOutstation: Boolean = true,
    var kmLocal: Double = 0.0,
    var conveyanceAmount: Double = 0.0,
    var transportationAmount: Double = 0.0,
    var transportationBillNo: String = "",
    var hotelAmount: Double = 0.0,
    var hotelBillNo: String = "",
    var foodAmount: Double = 0.0,
    var foodBillNo: String = "",
    var totalAmount: Double = 0.0,
    var remarks: String = "",
    var proofImageUri: String? = null,
    var hasBill: Boolean = true,
    var isOcrExtracted: Boolean = false
)

data class TravelClaimData(
    val claimId: String = "EXP-" + SimpleDateFormat("ddMM", Locale.getDefault()).format(Date()) + "-" + (System.currentTimeMillis() % 1000).toString().padStart(3, '0'),
    val empId: String = "",
    val empName: String = "",
    val designation: String = "Field Service Engineer",
    val location: String = "Pune",
    val managerEmail: String = "manager@pulsotronic.in",
    val travelFor: String = "",
    val advanceReceived: Double = 0.0,
    val dateCreated: String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()),
    val items: List<TravelExpenseItem> = emptyList()
)

class TravelExpenseActivity : androidx.fragment.app.FragmentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var currentScreen by rememberSaveable { mutableStateOf("form") }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(if (currentScreen == "form") "Travel Expense Claim" else "Past Claims", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { if (currentScreen == "history") currentScreen = "form" else finish() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            if (currentScreen == "form") {
                                IconButton(onClick = { currentScreen = "history" }) {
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
                    TravelExpenseFormScreen(
                        modifier = Modifier.padding(padding),
                        onGeneratePdf = { claimData ->
                            BiometricHelper.authenticate(
                                this,
                                title = "Secure Expense Claim PDF",
                                subtitle = "Authenticate with Fingerprint or Face ID",
                                onSuccess = {
                                    saveClaimLocally(claimData)
                                    generateAndSendPdf(claimData)
                                },
                                onError = { err ->
                                    Toast.makeText(this, "Biometric authentication required: $err", Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        onGenerateCsv = { claimData ->
                            BiometricHelper.authenticate(
                                this,
                                title = "Secure Expense Claim CSV",
                                subtitle = "Authenticate with Fingerprint or Face ID",
                                onSuccess = {
                                    saveClaimLocally(claimData)
                                    generateAndSendCsv(claimData)
                                },
                                onError = { err ->
                                    Toast.makeText(this, "Biometric authentication required: $err", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    )
                } else {
                    TravelClaimsListScreen(Modifier.padding(padding))
                }
            }
        }
    }

    private fun saveClaimLocally(claim: TravelClaimData) {
        val prefs = getSharedPreferences("travel_expense_prefs", Context.MODE_PRIVATE)
        val existingJson = prefs.getString("saved_claims", "[]") ?: "[]"
        val array = JSONArray(existingJson)

        val newObj = JSONObject().apply {
            put("claimId", claim.claimId)
            put("empId", claim.empId)
            put("empName", claim.empName)
            put("designation", claim.designation)
            put("location", claim.location)
            put("managerEmail", claim.managerEmail)
            put("travelFor", claim.travelFor)
            put("advanceReceived", claim.advanceReceived)
            put("dateCreated", claim.dateCreated)

            val itemsArr = JSONArray()
            claim.items.forEach { item ->
                val itemObj = JSONObject().apply {
                    put("id", item.id)
                    put("date", item.date)
                    put("customerVisited", item.customerVisited)
                    put("fromPlace", item.fromPlace)
                    put("toPlace", item.toPlace)
                    put("category", item.category)
                    put("isOutstation", item.isOutstation)
                    put("kmLocal", item.kmLocal)
                    put("conveyanceAmount", item.conveyanceAmount)
                    put("transportationAmount", item.transportationAmount)
                    put("transportationBillNo", item.transportationBillNo)
                    put("hotelAmount", item.hotelAmount)
                    put("hotelBillNo", item.hotelBillNo)
                    put("foodAmount", item.foodAmount)
                    put("foodBillNo", item.foodBillNo)
                    put("totalAmount", item.totalAmount)
                    put("remarks", item.remarks)
                    put("proofImageUri", item.proofImageUri ?: "")
                    put("hasBill", item.hasBill)
                    put("isOcrExtracted", item.isOcrExtracted)
                }
                itemsArr.put(itemObj)
            }
            put("items", itemsArr)
        }

        val newArray = JSONArray()
        newArray.put(newObj)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            if (obj.optString("claimId") != claim.claimId) {
                newArray.put(obj)
            }
        }
        prefs.edit().putString("saved_claims", newArray.toString()).apply()
    }

    private fun generateAndSendPdf(claim: TravelClaimData) {
        val pdfDocument = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val maroonColor = AndroidColor.rgb(117, 45, 62)
            val options = BitmapFactory.Options().apply { inScaled = false }
            var currentY = 0f

            // Header Banner (Natural Aspect Ratio & Capped Height)
            try {
                val headerBitmap = BitmapFactory.decodeResource(resources, R.drawable.offer_header, options)
                if (headerBitmap != null) {
                    val bmpW = headerBitmap.width.toFloat()
                    val bmpH = headerBitmap.height.toFloat()
                    val targetH = minOf(pageWidth.toFloat() * (bmpH / bmpW), 55f)
                    canvas.drawBitmap(headerBitmap, null, RectF(0f, 0f, pageWidth.toFloat(), targetH), null)
                    currentY = targetH + 12f
                } else currentY = 24f
            } catch (e: Exception) { currentY = 24f }

            val titlePaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 12f; color = maroonColor }
            val boldPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 8.5f; color = AndroidColor.BLACK }
            val textPaint = Paint().apply { textSize = 8f; color = AndroidColor.BLACK }
            val linePaint = Paint().apply { color = maroonColor; strokeWidth = 0.5f; style = Paint.Style.STROKE }

            canvas.drawText("TRAVEL EXPENSE & DA CLAIM REPORT", 40f, currentY, titlePaint); currentY += 16f
            canvas.drawText("Claim Ref No: ${claim.claimId}  |  Date: ${claim.dateCreated}", 40f, currentY, boldPaint); currentY += 16f

            // Details Block
            fun drawDetailLine(label: String, val1: String, x1: Float, label2: String, val2: String, x2: Float, y: Float) {
                canvas.drawText("$label: ", x1, y, boldPaint)
                canvas.drawText(val1, x1 + boldPaint.measureText("$label: "), y, textPaint)
                canvas.drawText("$label2: ", x2, y, boldPaint)
                canvas.drawText(val2, x2 + boldPaint.measureText("$label2: "), y, textPaint)
            }

            drawDetailLine("Employee Name", claim.empName, 40f, "Employee ID", claim.empId, 320f, currentY); currentY += 12f
            drawDetailLine("Designation", claim.designation, 40f, "Location", claim.location, 320f, currentY); currentY += 12f
            drawDetailLine("Tour Purpose", claim.travelFor.ifEmpty { "Onsite Technical Visit" }, 40f, "Manager Email", claim.managerEmail, 320f, currentY); currentY += 16f

            canvas.drawLine(40f, currentY, pageWidth - 40f, currentY, linePaint); currentY += 10f

            // Item Table Header
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 16f, Paint().apply { color = maroonColor })
            val headerTextPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 8f; color = AndroidColor.WHITE }
            canvas.drawText("Date", 43f, currentY + 11f, headerTextPaint)
            canvas.drawText("Customer / Vendor", 95f, currentY + 11f, headerTextPaint)
            canvas.drawText("Category", 210f, currentY + 11f, headerTextPaint)
            canvas.drawText("Type", 270f, currentY + 11f, headerTextPaint)
            canvas.drawText("Conveyance", 325f, currentY + 11f, headerTextPaint)
            canvas.drawText("Transport", 385f, currentY + 11f, headerTextPaint)
            canvas.drawText("Hotel", 445f, currentY + 11f, headerTextPaint)
            canvas.drawText("Food", 495f, currentY + 11f, headerTextPaint)
            canvas.drawText("Total (₹)", 540f, currentY + 11f, headerTextPaint)
            currentY += 20f

            val rowPaint = Paint().apply { color = AndroidColor.LTGRAY; style = Paint.Style.STROKE; strokeWidth = 0.5f }

            var sumConveyance = 0.0
            var sumTransport = 0.0
            var sumHotel = 0.0
            var sumFood = 0.0
            var grandTotal = 0.0

            claim.items.forEach { item ->
                if (currentY > pageHeight - 120f) return@forEach
                sumConveyance += item.conveyanceAmount
                sumTransport += item.transportationAmount
                sumHotel += item.hotelAmount
                sumFood += item.foodAmount
                val itemTot = item.conveyanceAmount + item.transportationAmount + item.hotelAmount + item.foodAmount
                grandTotal += itemTot

                canvas.drawText(item.date, 43f, currentY + 10f, textPaint)
                canvas.drawText(item.customerVisited.take(18), 95f, currentY + 10f, textPaint)
                canvas.drawText(item.category.take(10), 210f, currentY + 10f, textPaint)
                canvas.drawText(if (item.isOutstation) "Outstn" else "Local", 270f, currentY + 10f, textPaint)
                canvas.drawText("₹${item.conveyanceAmount.toInt()}", 325f, currentY + 10f, textPaint)
                canvas.drawText("₹${item.transportationAmount.toInt()}", 385f, currentY + 10f, textPaint)
                canvas.drawText("₹${item.hotelAmount.toInt()}", 445f, currentY + 10f, textPaint)
                canvas.drawText("₹${item.foodAmount.toInt()}", 495f, currentY + 10f, textPaint)
                canvas.drawText("₹${itemTot.toInt()}", 540f, currentY + 10f, boldPaint)

                canvas.drawLine(40f, currentY + 14f, pageWidth - 40f, currentY + 14f, rowPaint)
                currentY += 16f
            }

            currentY += 10f
            val summaryBoxHeight = 56f
            canvas.drawRoundRect(RectF(40f, currentY, pageWidth - 40f, currentY + summaryBoxHeight), 6f, 6f, Paint().apply { color = AndroidColor.rgb(250, 250, 250); style = Paint.Style.FILL })
            canvas.drawRoundRect(RectF(40f, currentY, pageWidth - 40f, currentY + summaryBoxHeight), 6f, 6f, linePaint)

            val summaryY = currentY + 14f
            canvas.drawText("Summary Total Expense: ₹${grandTotal.toInt()}", 50f, summaryY, boldPaint)
            canvas.drawText("Total Conveyance: ₹${sumConveyance.toInt()}", 50f, summaryY + 13f, textPaint)
            canvas.drawText("Total Transport: ₹${sumTransport.toInt()}", 50f, summaryY + 25f, textPaint)

            canvas.drawText("Total Hotel: ₹${sumHotel.toInt()}", 240f, summaryY + 13f, textPaint)
            canvas.drawText("Total Food: ₹${sumFood.toInt()}", 240f, summaryY + 25f, textPaint)

            val balance = grandTotal - claim.advanceReceived
            canvas.drawText("Advance Received: ₹${claim.advanceReceived.toInt()}", 390f, summaryY + 13f, boldPaint)
            canvas.drawText("Net Payable: ₹${balance.toInt()}", 390f, summaryY + 28f, Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 10f; color = maroonColor })

            currentY += summaryBoxHeight + 12f
            if (currentY < pageHeight - 130f && grandTotal > 0) {
                val sectionP = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 9.5f; color = maroonColor }
                canvas.drawText("Expense Category Breakdown", 40f, currentY, sectionP)
                currentY += 10f

                val chartCenterX = 85f
                val chartCenterY = currentY + 30f
                val chartRadius = 26f

                val slices = listOf(
                    Triple("Conveyance", sumConveyance, AndroidColor.rgb(2, 136, 209)), // Blue
                    Triple("Transport", sumTransport, AndroidColor.rgb(46, 125, 50)),   // Green
                    Triple("Hotel", sumHotel, maroonColor),                              // Maroon
                    Triple("Food", sumFood, AndroidColor.rgb(230, 81, 0))               // Orange
                ).filter { it.second > 0 }

                var startAngle = 0f
                val slicePaint = Paint().apply { style = Paint.Style.FILL }
                val oval = RectF(chartCenterX - chartRadius, chartCenterY - chartRadius, chartCenterX + chartRadius, chartCenterY + chartRadius)

                slices.forEach { triple ->
                    val amt = triple.second
                    val col = triple.third
                    val sweepAngle = (amt / grandTotal * 360f).toFloat()
                    slicePaint.color = col
                    canvas.drawArc(oval, startAngle, sweepAngle, true, slicePaint)
                    startAngle += sweepAngle
                }

                val legendX = 135f
                var legendY = currentY + 6f
                slices.forEach { triple ->
                    val cat = triple.first
                    val amt = triple.second
                    val col = triple.third
                    val pct = (amt / grandTotal * 100).toInt()
                    canvas.drawRect(legendX, legendY, legendX + 8f, legendY + 8f, Paint().apply { this.color = col })
                    canvas.drawText("$cat: ₹${amt.toInt()} ($pct%)", legendX + 13f, legendY + 7f, textPaint)
                    legendY += 13f
                }
                currentY += 68f
            }

            canvas.drawLine(40f, currentY, 230f, currentY, linePaint)
            canvas.drawLine(350f, currentY, pageWidth - 40f, currentY, linePaint)
            currentY += 12f
            canvas.drawText("Claimed By: ${claim.empName} (Signature)", 40f, currentY, boldPaint)
            canvas.drawText("Verified / Approved By: Manager", 350f, currentY, boldPaint)

            // Footer Image (Natural Aspect Ratio & Capped Height)
            try {
                val footerBitmap = BitmapFactory.decodeResource(resources, R.drawable.footer3, options)
                if (footerBitmap != null) {
                    val rawFH = pageWidth.toFloat() / (footerBitmap.width.toFloat() / footerBitmap.height.toFloat())
                    val targetFH = minOf(rawFH, 45f)
                    canvas.drawBitmap(footerBitmap, null, RectF(0f, pageHeight - targetFH, pageWidth.toFloat(), pageHeight.toFloat()), null)
                }
            } catch (e: Exception) {}

            pdfDocument.finishPage(page)

            // Append attached bill receipt proof pages for items that have proof images
            var pageIndex = 2
            claim.items.forEach { item ->
                val uriStr = item.proofImageUri
                if (!uriStr.isNullOrEmpty()) {
                    try {
                        val uri = Uri.parse(uriStr)
                        contentResolver.openInputStream(uri)?.use { inputStream ->
                            val billBitmap = BitmapFactory.decodeStream(inputStream)
                            if (billBitmap != null) {
                                val billPageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex++).create()
                                val billPage = pdfDocument.startPage(billPageInfo)
                                val billCanvas = billPage.canvas

                                val billTitlePaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 11f; color = maroonColor }
                                val billMetaPaint = Paint().apply { textSize = 9f; color = AndroidColor.DKGRAY }

                                billCanvas.drawText("ATTACHED BILL RECEIPT / PROOF", 40f, 40f, billTitlePaint)
                                val itemTot = item.conveyanceAmount + item.transportationAmount + item.hotelAmount + item.foodAmount
                                val billNoStr = item.transportationBillNo.ifEmpty { item.hotelBillNo.ifEmpty { item.foodBillNo.ifEmpty { "N/A" } } }
                                billCanvas.drawText("Date: ${item.date}  |  Category: ${item.category}  |  Amount: ₹${itemTot.toInt()}  |  Bill No: $billNoStr", 40f, 56f, billMetaPaint)
                                billCanvas.drawText("Customer: ${item.customerVisited.ifEmpty { "N/A" }}  |  Route: ${item.fromPlace} -> ${item.toPlace}", 40f, 70f, billMetaPaint)

                                val lineP = Paint().apply { color = maroonColor; strokeWidth = 0.5f }
                                billCanvas.drawLine(40f, 78f, pageWidth - 40f, 78f, lineP)

                                // Scale bitmap to fit nicely within bounds
                                val maxW = (pageWidth - 80).toFloat()
                                val maxH = 720f
                                val bmpW = billBitmap.width.toFloat()
                                val bmpH = billBitmap.height.toFloat()
                                val scale = minOf(maxW / bmpW, maxH / bmpH)
                                val targetW = bmpW * scale
                                val targetH = bmpH * scale
                                val left = 40f + (maxW - targetW) / 2f
                                val top = 90f + (maxH - targetH) / 2f

                                billCanvas.drawBitmap(billBitmap, null, RectF(left, top, left + targetW, top + targetH), null)

                                pdfDocument.finishPage(billPage)
                            }
                        }
                    } catch (e: Exception) {
                        // ignore if image cannot be loaded
                    }
                }
            }

            val outputDir = File(filesDir, "expense_reports")
            if (!outputDir.exists()) outputDir.mkdirs()
            val file = File(outputDir, "${claim.claimId}.pdf")
            pdfDocument.writeTo(FileOutputStream(file))

            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                if (claim.managerEmail.isNotEmpty()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(claim.managerEmail))
                }
                putExtra(Intent.EXTRA_SUBJECT, "PULSOTRONIC TRAVEL EXPENSE CLAIM: ${claim.empName} (${claim.claimId})")
                putExtra(Intent.EXTRA_TEXT, "Hello Manager,\n\nPlease find attached the travel expense claim report for ${claim.empName} (${claim.travelFor.ifEmpty { "Onsite Technical Visit" }}).\n\nClaim Ref: ${claim.claimId}\nTotal Claimed: ₹${grandTotal.toInt()}\nAdvance Received: ₹${claim.advanceReceived.toInt()}\nNet Payable: ₹${balance.toInt()}\n\nBest Regards,\nPulsotronic Attendance & Expense System")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Email Travel Expense Claim PDF"))

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error generating Travel Expense PDF: ${e.localizedMessage ?: e.toString()}", Toast.LENGTH_LONG).show()
        } finally {
            try {
                pdfDocument.close()
            } catch (_: Exception) {}
        }
    }

    private fun generateAndSendCsv(claim: TravelClaimData) {
        try {
            val csvBuilder = StringBuilder()
            csvBuilder.append("Claim Ref,Employee ID,Employee Name,Designation,Location,Tour Purpose,Advance Received\n")
            csvBuilder.append("\"${claim.claimId}\",\"${claim.empId}\",\"${claim.empName}\",\"${claim.designation}\",\"${claim.location}\",\"${claim.travelFor}\",\"${claim.advanceReceived}\"\n\n")

            csvBuilder.append("Travel Date,Customer Visited,From Place,To Place,Category,Local/Outstation,KM Local,Conveyance Amt,Transport Amt,Transport Bill No,Hotel Amt,Hotel Bill No,Food Amt,Food Bill No,Total Amt,Has Bill Proof,Remarks\n")

            var grandTotal = 0.0
            claim.items.forEach { item ->
                val rowTot = item.conveyanceAmount + item.transportationAmount + item.hotelAmount + item.foodAmount
                grandTotal += rowTot
                csvBuilder.append("\"${item.date}\",\"${item.customerVisited}\",\"${item.fromPlace}\",\"${item.toPlace}\",\"${item.category}\",\"${if (item.isOutstation) "Outstation" else "Local"}\",\"${item.kmLocal}\",\"${item.conveyanceAmount}\",\"${item.transportationAmount}\",\"${item.transportationBillNo}\",\"${item.hotelAmount}\",\"${item.hotelBillNo}\",\"${item.foodAmount}\",\"${item.foodBillNo}\",\"$rowTot\",\"${if (item.hasBill) "Yes (Bill Attached)" else "No (Manual Entry)"}\",\"${item.remarks.replace("\"", "'")}\"\n")
            }

            val balance = grandTotal - claim.advanceReceived
            csvBuilder.append("\nSummary Total Expense,Advance Received,Net Payable / Refundable Balance\n")
            csvBuilder.append("\"$grandTotal\",\"${claim.advanceReceived}\",\"$balance\"\n")

            val outputDir = File(filesDir, "expense_reports")
            if (!outputDir.exists()) outputDir.mkdirs()
            val file = File(outputDir, "${claim.claimId}.csv")
            file.writeText(csvBuilder.toString())

            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                if (claim.managerEmail.isNotEmpty()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(claim.managerEmail))
                }
                putExtra(Intent.EXTRA_SUBJECT, "PULSOTRONIC TRAVEL EXPENSE CSV REPORT: ${claim.empName} (${claim.claimId})")
                putExtra(Intent.EXTRA_TEXT, "Hello Manager,\n\nPlease find attached the itemized travel expense CSV report for ${claim.empName} (${claim.travelFor}).\n\nTotal Claimed: ₹${grandTotal.toInt()}\nNet Payable: ₹${balance.toInt()}\n\nBest Regards,\nPulsotronic Attendance & Expense System")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Email Travel Expense CSV"))

        } catch (e: Exception) {
            Toast.makeText(this, "Error generating CSV: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelExpenseFormScreen(
    modifier: Modifier = Modifier,
    onGeneratePdf: (TravelClaimData) -> Unit,
    onGenerateCsv: (TravelClaimData) -> Unit
) {
    val context = LocalContext.current
    val authPrefs = remember { context.getSharedPreferences("pulsotronic_auth_prefs", Context.MODE_PRIVATE) }
    val travelPrefs = remember { context.getSharedPreferences("travel_expense_prefs", Context.MODE_PRIVATE) }
    val savedEmpId = remember { authPrefs.getString("emp_id", "PULSO004") ?: "PULSO004" }
    val savedEmpName = remember { authPrefs.getString("emp_name", "Rupesh Naik") ?: "Rupesh Naik" }
    val savedDesig = remember { authPrefs.getString("emp_desig", "Technical Lead & Manager") ?: "Technical Lead & Manager" }

    var empId by rememberSaveable { mutableStateOf(savedEmpId) }
    var empName by rememberSaveable { mutableStateOf(savedEmpName) }
    var designation by rememberSaveable { mutableStateOf(savedDesig) }
    var location by rememberSaveable { mutableStateOf("Pune") }
    var managerEmail by rememberSaveable { mutableStateOf("manager@pulsotronic.in") }
    var travelFor by rememberSaveable { mutableStateOf(travelPrefs.getString("draft_travel_for", "") ?: "") }
    var advanceReceivedText by rememberSaveable { mutableStateOf(travelPrefs.getString("draft_advance", "0") ?: "0") }

    var expenseItems by remember {
        mutableStateOf(
            try {
                val jsonStr = travelPrefs.getString("draft_items", "[]") ?: "[]"
                val arr = JSONArray(jsonStr)
                val list = mutableListOf<TravelExpenseItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        TravelExpenseItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            date = obj.optString("date", SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())),
                            customerVisited = obj.optString("customerVisited"),
                            fromPlace = obj.optString("fromPlace"),
                            toPlace = obj.optString("toPlace"),
                            category = obj.optString("category", "Hotel"),
                            isOutstation = obj.optBoolean("isOutstation", true),
                            kmLocal = obj.optDouble("kmLocal", 0.0),
                            conveyanceAmount = obj.optDouble("conveyanceAmount", 0.0),
                            transportationAmount = obj.optDouble("transportationAmount", 0.0),
                            transportationBillNo = obj.optString("transportationBillNo"),
                            hotelAmount = obj.optDouble("hotelAmount", 0.0),
                            hotelBillNo = obj.optString("hotelBillNo"),
                            foodAmount = obj.optDouble("foodAmount", 0.0),
                            foodBillNo = obj.optString("foodBillNo"),
                            totalAmount = obj.optDouble("totalAmount", 0.0),
                            remarks = obj.optString("remarks"),
                            proofImageUri = obj.optString("proofImageUri").ifEmpty { null },
                            hasBill = obj.optBoolean("hasBill", true),
                            isOcrExtracted = obj.optBoolean("isOcrExtracted", false)
                        )
                    )
                }
                list
            } catch (e: Exception) {
                emptyList()
            }
        )
    }
    var showAddItemModal by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var zoomedImageUri by remember { mutableStateOf<String?>(null) }

    fun saveDraft() {
        val arr = JSONArray()
        expenseItems.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("date", item.date)
                put("customerVisited", item.customerVisited)
                put("fromPlace", item.fromPlace)
                put("toPlace", item.toPlace)
                put("category", item.category)
                put("isOutstation", item.isOutstation)
                put("kmLocal", item.kmLocal)
                put("conveyanceAmount", item.conveyanceAmount)
                put("transportationAmount", item.transportationAmount)
                put("transportationBillNo", item.transportationBillNo)
                put("hotelAmount", item.hotelAmount)
                put("hotelBillNo", item.hotelBillNo)
                put("foodAmount", item.foodAmount)
                put("foodBillNo", item.foodBillNo)
                put("totalAmount", item.totalAmount)
                put("remarks", item.remarks)
                put("proofImageUri", item.proofImageUri ?: "")
                put("hasBill", item.hasBill)
                put("isOcrExtracted", item.isOcrExtracted)
            }
            arr.put(obj)
        }
        travelPrefs.edit()
            .putString("draft_items", arr.toString())
            .putString("draft_travel_for", travelFor)
            .putString("draft_advance", advanceReceivedText)
            .apply()
    }

    LaunchedEffect(expenseItems, travelFor, advanceReceivedText) {
        saveDraft()
    }

    val advanceReceived = advanceReceivedText.toDoubleOrNull() ?: 0.0
    val totalExpenseSum = expenseItems.sumOf { it.conveyanceAmount + it.transportationAmount + it.hotelAmount + it.foodAmount }
    val netBalance = totalExpenseSum - advanceReceived

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Employee & Tour Details", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = empName,
                        onValueChange = { empName = it },
                        label = { Text("Employee Name") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = empId,
                        onValueChange = { empId = it },
                        label = { Text("ID") },
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = designation,
                        onValueChange = { designation = it },
                        label = { Text("Designation") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Base Location") },
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = travelFor,
                    onValueChange = { travelFor = it },
                    label = { Text("Tour Purpose / Customer Visited (e.g. Onsite Visit at Desai Foods)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = managerEmail,
                        onValueChange = { managerEmail = it },
                        label = { Text("Manager Email") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = advanceReceivedText,
                        onValueChange = { advanceReceivedText = it },
                        label = { Text("Advance Received (₹)") },
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Date-wise Expenses (${expenseItems.size})", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
            Button(
                onClick = { showAddItemModal = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E))
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("ADD EXPENSE")
            }
        }

        if (expenseItems.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No expense entries added yet.", fontWeight = FontWeight.Bold, color = Color.Gray)
                    Text("Click '+ ADD EXPENSE' to attach/capture bill receipt or enter manual expense.", fontSize = 12.sp, color = Color.Gray)
                }
            }
        } else {
            expenseItems.forEachIndexed { idx, item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${idx + 1}. ${item.date} - ${item.category}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF752D3E))
                                if (item.isOcrExtracted) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(color = Color(0xFF2E7D32).copy(alpha = 0.12f), shape = RoundedCornerShape(4.dp)) {
                                        Text("⚡ OCR Scanned", fontSize = 10.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Text("₹${(item.conveyanceAmount + item.transportationAmount + item.hotelAmount + item.foodAmount).toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF2E7D32))
                        }
                        Text("Visited: ${item.customerVisited.ifEmpty { "N/A" }}  |  Route: ${item.fromPlace} -> ${item.toPlace}", fontSize = 12.sp, color = Color.DarkGray)
                        Text("Type: ${if (item.isOutstation) "Outstation" else "Local Travel"}  |  Proof: ${if (item.hasBill) "Bill/Receipt Attached" else "Manual Entry"}", fontSize = 11.sp, color = Color.Gray)
                        if (item.proofImageUri != null) {
                            Box(
                                modifier = Modifier
                                    .height(80.dp)
                                    .width(120.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, Color.Gray, RoundedCornerShape(6.dp))
                                    .clickable { zoomedImageUri = item.proofImageUri }
                            ) {
                                Image(painter = rememberAsyncImagePainter(item.proofImageUri), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = {
                                expenseItems = expenseItems.filter { it.id != item.id }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                            }
                        }
                    }
                }
            }
        }

        // Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF752D3E).copy(alpha = 0.08f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Expense Claim Summary", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF752D3E))
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Itemized Expenses:", fontSize = 13.sp)
                    Text("₹${totalExpenseSum.toInt()}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Advance Received:", fontSize = 13.sp)
                    Text("₹${advanceReceived.toInt()}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Net Refundable / Payable:", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF752D3E))
                    Text("₹${netBalance.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = if (netBalance >= 0) Color(0xFF2E7D32) else Color.Red)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (expenseItems.isEmpty()) {
                        Toast.makeText(context, "Please add at least 1 expense item.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val claim = TravelClaimData(
                        empId = empId,
                        empName = empName,
                        designation = designation,
                        location = location,
                        managerEmail = managerEmail,
                        travelFor = travelFor,
                        advanceReceived = advanceReceived,
                        items = expenseItems
                    )
                    onGeneratePdf(claim)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E)),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("EMAIL PDF", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
            }

            Button(
                onClick = {
                    if (expenseItems.isEmpty()) {
                        Toast.makeText(context, "Please add at least 1 expense item.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val claim = TravelClaimData(
                        empId = empId,
                        empName = empName,
                        designation = designation,
                        location = location,
                        managerEmail = managerEmail,
                        travelFor = travelFor,
                        advanceReceived = advanceReceived,
                        items = expenseItems
                    )
                    onGenerateCsv(claim)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("EMAIL CSV", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
            }

            OutlinedButton(
                onClick = { showClearConfirmation = true },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                border = BorderStroke(1.dp, Color.Red),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("CLEAR ALL", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
            }
        }
    }

    if (zoomedImageUri != null) {
        ZoomableImageDialog(
            imageUri = zoomedImageUri!!,
            onDismiss = { zoomedImageUri = null }
        )
    }
    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear All Entries?", fontWeight = FontWeight.Bold, color = Color(0xFF752D3E)) },
            text = { Text("Are you sure you want to delete all expense entries and tour details?") },
            confirmButton = {
                Button(
                    onClick = {
                        expenseItems = emptyList()
                        travelFor = ""
                        advanceReceivedText = "0"
                        travelPrefs.edit().remove("draft_items").remove("draft_travel_for").remove("draft_advance").apply()
                        showClearConfirmation = false
                        Toast.makeText(context, "All expense entries cleared.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("YES, DELETE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("NO", color = Color.Gray)
                }
            }
        )
    }

    if (showAddItemModal) {
        AddExpenseItemDialog(
            onDismiss = { showAddItemModal = false },
            onAdd = { newItem ->
                expenseItems = expenseItems + newItem
                showAddItemModal = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseItemDialog(
    onDismiss: () -> Unit,
    onAdd: (TravelExpenseItem) -> Unit
) {
    val context = LocalContext.current

    var date by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())) }
    var customerVisited by remember { mutableStateOf("") }
    var fromPlace by remember { mutableStateOf("") }
    var toPlace by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Hotel") }
    var isOutstation by remember { mutableStateOf(true) }

    var mainAmountText by remember { mutableStateOf("") }
    var mainBillNo by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }
    var hasBill by remember { mutableStateOf(true) }
    var proofImageUriString by remember { mutableStateOf<String?>(null) }

    var isScanningOcr by remember { mutableStateOf(false) }
    var isOcrExtracted by remember { mutableStateOf(false) }
    var ocrStatusText by remember { mutableStateOf<String?>(null) }

    fun processOcrForUri(uri: Uri) {
        isScanningOcr = true
        ocrStatusText = "AI Vision analyzing bill & extracting data..."
        try {
            val inputImg = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(inputImg)
                .addOnSuccessListener { visionText ->
                    isScanningOcr = false
                    val text = visionText.text
                    val lines = text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }

                    var extractedAmt: String? = null
                    var extractedBillNo: String? = null
                    var extractedDate: String? = null
                    var detectedCategory: String? = null
                    var detectedCustomer: String? = null

                    val fullTextUpper = text.uppercase(Locale.getDefault())

                    // 1. AI Category Detection based on keywords
                    when {
                        fullTextUpper.contains("HOTEL") || fullTextUpper.contains("ROOM") || fullTextUpper.contains("RESORT") || fullTextUpper.contains("STAY") -> detectedCategory = "Hotel"
                        fullTextUpper.contains("FLIGHT") || fullTextUpper.contains("AIRLINE") || fullTextUpper.contains("AIRWAYS") || fullTextUpper.contains("PNR") -> detectedCategory = "Flight"
                        fullTextUpper.contains("TRAIN") || fullTextUpper.contains("RAILWAY") || fullTextUpper.contains("IRCTC") -> detectedCategory = "Train"
                        fullTextUpper.contains("UBER") || fullTextUpper.contains("OLA") || fullTextUpper.contains("CAB") || fullTextUpper.contains("TAXI") || fullTextUpper.contains("AUTO") -> detectedCategory = "Taxi/Cab"
                        fullTextUpper.contains("BUS") || fullTextUpper.contains("TRAVELS") || fullTextUpper.contains("TICKET") -> detectedCategory = "Bus"
                        fullTextUpper.contains("RESTAURANT") || fullTextUpper.contains("CAFE") || fullTextUpper.contains("FOOD") || fullTextUpper.contains("DINING") || fullTextUpper.contains("MEAL") -> detectedCategory = "Food"
                    }

                    // 2. AI Vendor / Customer Detection
                    if (lines.isNotEmpty()) {
                        detectedCustomer = lines.firstOrNull { it.length > 3 && !it.contains("TOTAL", ignoreCase = true) }
                    }

                    // 3. Ultra-Intelligent Grand Total Price Extraction (Bottom-up scanning, ignoring taxes/subtotals)
                    val primaryTotalKeywords = listOf("GRAND TOTAL", "NET PAYABLE", "FINAL TOTAL", "TOTAL DUE", "TOTAL AMOUNT", "TOTAL AMT")
                    val secondaryTotalKeywords = listOf("TOTAL", "AMOUNT", "PAID", "INR", "RS", "₹")
                    val ignoreKeywords = listOf("TAX", "GST", "CGST", "SGST", "VAT", "DISCOUNT", "ROUND", "SUBTOTAL")
                    val numberRegex = Regex("""\d{1,3}(?:,\d{3})*(?:\.\d{2})?|\d+(?:\.\d{2})?""")

                    // Pass 1: Primary grand total keywords from bottom up
                    for (line in lines.reversed()) {
                        val upper = line.uppercase(Locale.getDefault())
                        if (ignoreKeywords.any { upper.contains(it) } && !primaryTotalKeywords.any { upper.contains(it) }) continue
                        if (primaryTotalKeywords.any { upper.contains(it) }) {
                            val matches = numberRegex.findAll(line).toList()
                            if (matches.isNotEmpty()) {
                                val numStr = matches.last().value.replace(",", "")
                                numStr.toDoubleOrNull()?.let {
                                    if (it > 0.0) {
                                        extractedAmt = it.toInt().toString()
                                        break
                                    }
                                }
                            }
                        }
                    }

                    // Pass 2: Secondary total keywords from bottom up
                    if (extractedAmt == null) {
                        for (line in lines.reversed()) {
                            val upper = line.uppercase(Locale.getDefault())
                            if (ignoreKeywords.any { upper.contains(it) }) continue
                            if (secondaryTotalKeywords.any { upper.contains(it) }) {
                                val matches = numberRegex.findAll(line).toList()
                                if (matches.isNotEmpty()) {
                                    val numStr = matches.last().value.replace(",", "")
                                    numStr.toDoubleOrNull()?.let {
                                        if (it > 5.0) {
                                            extractedAmt = it.toInt().toString()
                                            break
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Pass 3: Fallback to largest reasonable number on receipt
                    if (extractedAmt == null) {
                        val allNums = mutableListOf<Double>()
                        for (line in lines) {
                            val upper = line.uppercase(Locale.getDefault())
                            if (ignoreKeywords.any { upper.contains(it) }) continue
                            numberRegex.findAll(line).forEach { match ->
                                match.value.replace(",", "").toDoubleOrNull()?.let {
                                    if (it > 10.0 && it < 500000.0) allNums.add(it)
                                }
                            }
                        }
                        if (allNums.isNotEmpty()) {
                            extractedAmt = allNums.maxOrNull()?.toInt()?.toString()
                        }
                    }

                    // 4. AI Intelligent Bill / Ticket Number / PNR Extraction
                    val billRegex = Regex("""(?:BILL\s*NO|INV\s*NO|INVOICE|TICKET\s*NO|PNR|REF\s*NO|TXN\s*ID|REC\s*NO|RECEIPT\s*NO|ORDER\s*NO|BOOKING|TRANSACTION|NO|NUM|#)[.:#\s]*([A-Z0-9\/-]{3,25})""", RegexOption.IGNORE_CASE)
                    for (line in lines) {
                        val match = billRegex.find(line)
                        if (match != null) {
                            extractedBillNo = match.groupValues[1].trim()
                            break
                        }
                    }

                    // 5. AI Intelligent Date Extraction
                    val dateRegex = Regex("""\b(\d{1,2}[\/\.-]\d{1,2}[\/\.-]\d{2,4})\b""")
                    for (line in lines) {
                        val match = dateRegex.find(line)
                        if (match != null) {
                            extractedDate = match.groupValues[1].trim()
                            break
                        }
                    }

                    if (!extractedAmt.isNullOrEmpty()) mainAmountText = extractedAmt
                    if (!extractedBillNo.isNullOrEmpty()) mainBillNo = extractedBillNo
                    if (!extractedDate.isNullOrEmpty()) date = extractedDate
                    if (!detectedCategory.isNullOrEmpty()) category = detectedCategory
                    if (!detectedCustomer.isNullOrEmpty() && customerVisited.isEmpty()) customerVisited = detectedCustomer

                    isOcrExtracted = true
                    ocrStatusText = "🤖 AI Vision Analyzed: Category ($category), Amt (₹${extractedAmt ?: "Manual"}), Bill No (${extractedBillNo ?: "Manual"})"
                    Toast.makeText(context, "AI Bill Understanding Complete! Review extracted details.", Toast.LENGTH_LONG).show()
                }
                .addOnFailureListener {
                    isScanningOcr = false
                    ocrStatusText = "Receipt attached. Enter amount manually below."
                }
        } catch (e: Exception) {
            isScanningOcr = false
            ocrStatusText = "Receipt attached. Enter amount manually below."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            proofImageUriString = it.toString()
            processOcrForUri(it)
        }
    }

    var cameraUriString by remember { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && cameraUriString != null) {
            val uri = Uri.parse(cameraUriString)
            proofImageUriString = cameraUriString
            processOcrForUri(uri)
        }
    }

    fun launchCamera() {
        val file = File(context.cacheDir, "expense_bill_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraUriString = uri.toString()
        cameraLauncher.launch(uri)
    }

    fun showDatePicker(onSelected: (String) -> Unit) {
        val c = Calendar.getInstance()
        DatePickerDialog(context, { _, y, m, d ->
            onSelected(String.format(Locale.getDefault(), "%02d/%02d/%d", d, m + 1, y))
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Expense Item", fontWeight = FontWeight.Bold, color = Color(0xFF752D3E)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Section 1: Attach Receipt First with OCR
                Text("1. Attach Bill / Ticket Proof (OCR Auto-Scan)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasBill, onCheckedChange = { hasBill = it })
                    Text("Bill / Ticket Receipt Available", fontSize = 13.sp)
                }

                if (hasBill) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, Color.Gray, RoundedCornerShape(8.dp)).background(Color.LightGray.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (proofImageUriString != null) {
                            Image(painter = rememberAsyncImagePainter(proofImageUriString), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(32.dp))
                                Text("Attach receipt photo / ticket PDF first", color = Color.Gray, fontSize = 11.sp)
                            }
                        }
                    }

                    if (isScanningOcr) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF752D3E))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scanning receipt text with OCR...", fontSize = 12.sp, color = Color(0xFF752D3E), fontWeight = FontWeight.Bold)
                        }
                    } else if (!ocrStatusText.isNullOrEmpty()) {
                        Surface(color = Color(0xFF2E7D32).copy(alpha = 0.12f), shape = RoundedCornerShape(6.dp)) {
                            Text(ocrStatusText!!, color = Color(0xFF2E7D32), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { launchCamera() }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E)), contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp)) { Text("CAMERA", fontSize = 10.sp, maxLines = 1) }
                        Button(onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E)), contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp)) { Text("GALLERY", fontSize = 10.sp, maxLines = 1) }
                        Button(onClick = { galleryLauncher.launch("application/pdf,image/*") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1)), contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp)) { Text("PDF / FILE", fontSize = 10.sp, maxLines = 1) }
                    }
                }

                HorizontalDivider()

                // Section 2: Details & Manual Verification
                Text("2. Verify & Edit Details", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))

                Text("Category / Particulars", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Hotel", "Train", "Flight").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Bus", "Taxi/Cab", "Auto").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Food", "Commute", "Other").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = {},
                        label = { Text("Travel Date") },
                        modifier = Modifier.weight(1f).clickable { showDatePicker { date = it } },
                        enabled = false,
                        trailingIcon = { Icon(Icons.Default.DateRange, "") },
                        colors = OutlinedTextFieldDefaults.colors(disabledTextColor = Color.Black, disabledBorderColor = Color.Gray)
                    )
                }

                OutlinedTextField(
                    value = customerVisited,
                    onValueChange = { customerVisited = it },
                    label = { Text("Customer / Vendor Visited") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fromPlace,
                        onValueChange = { fromPlace = it },
                        label = { Text("From Place") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = toPlace,
                        onValueChange = { toPlace = it },
                        label = { Text("To Place") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mainAmountText,
                        onValueChange = { mainAmountText = it },
                        label = { Text("Total Amount (₹)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mainBillNo,
                        onValueChange = { mainBillNo = it },
                        label = { Text("Ticket / Bill No.") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isOutstation, onCheckedChange = { isOutstation = it })
                    Text("Outstation Travel", fontSize = 13.sp)
                }

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks / Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = mainAmountText.toDoubleOrNull() ?: 0.0
                    val item = TravelExpenseItem(
                        date = date,
                        customerVisited = customerVisited.trim(),
                        fromPlace = fromPlace.trim(),
                        toPlace = toPlace.trim(),
                        category = category,
                        isOutstation = isOutstation,
                        conveyanceAmount = if (category == "Commute" || category == "Conveyance" || category == "Auto") amt else 0.0,
                        transportationAmount = if (category !in listOf("Hotel", "Food", "Commute", "Conveyance", "Auto")) amt else 0.0,
                        transportationBillNo = mainBillNo.trim(),
                        hotelAmount = if (category == "Hotel") amt else 0.0,
                        hotelBillNo = mainBillNo.trim(),
                        foodAmount = if (category == "Food") amt else 0.0,
                        foodBillNo = mainBillNo.trim(),
                        remarks = remarks.trim(),
                        proofImageUri = proofImageUriString,
                        hasBill = hasBill,
                        isOcrExtracted = isOcrExtracted
                    )
                    onAdd(item)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E))
            ) {
                Text("ADD ITEM", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Color.Gray)
            }
        }
    )
}

@Composable
fun TravelClaimsListScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val reportsDir = File(context.filesDir, "expense_reports")
    var reportsFiles by remember {
        mutableStateOf(reportsDir.listFiles { _, name -> name.startsWith("EXP-") }?.toList()?.sortedByDescending { it.lastModified() } ?: emptyList())
    }

    if (reportsFiles.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No past travel claims found.")
        }
    } else {
        LazyColumn(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(reportsFiles) { file ->
                Card(modifier = Modifier.fillMaxWidth().clickable {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        val mime = if (file.name.endsWith(".pdf")) "application/pdf" else "text/csv"
                        setDataAndType(uri, mime)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Open Claim File"))
                }) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (file.name.endsWith(".pdf")) Icons.Default.PictureAsPdf else Icons.Default.TableChart, contentDescription = null, tint = Color(0xFF752D3E))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, fontWeight = FontWeight.Bold)
                            Text(SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(file.lastModified())), fontSize = 12.sp, color = Color.Gray)
                        }
                        IconButton(onClick = {
                            if (file.delete()) {
                                reportsFiles = reportsDir.listFiles { _, name -> name.startsWith("EXP-") }?.toList() ?: emptyList()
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
fun ZoomableImageDialog(
    imageUri: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.9f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        if (scale == 1f) {
                            offset = androidx.compose.ui.geometry.Offset.Zero
                        } else {
                            offset += pan
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = rememberAsyncImagePainter(imageUri),
                contentDescription = "Zoomable Receipt",
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    ),
                contentScale = ContentScale.Fit
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}

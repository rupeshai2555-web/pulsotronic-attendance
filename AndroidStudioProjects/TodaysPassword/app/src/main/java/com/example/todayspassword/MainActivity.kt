package com.example.todayspassword

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.*

val PulsotronicMaroon = Color(0xFF752D3E)
val DarkGrey = Color(20, 20, 20)
val MetallicAccent = Color(0xFFB0BEC5)

enum class AppLanguage {
    ENGLISH, MARATHI, HINDI
}

data class LocalizedStrings(
    val appTitle: String,
    val tab1Manuals: String,
    val tab2Reports: String,
    val tab3Expenses: String,
    val tab4Attendance: String,
    val openManual: String,
    val openPortal: String,
    val createReport: String,
    val serviceTools: String,
    val hrPortal: String,
    val docsHeader: String,
    val user: String,
    val password: String,
    val passwordSeries: String
)

val EnglishStrings = LocalizedStrings(
    appTitle = "Pulsotronic Service App",
    tab1Manuals = "Manuals",
    tab2Reports = "Service Reports",
    tab3Expenses = "Travel Expenses",
    tab4Attendance = "Attendance Portal",
    openManual = "OPEN MANUAL",
    openPortal = "OPEN PORTAL",
    createReport = "CREATE REPORT",
    serviceTools = "SERVICE REPORTS PORTAL",
    hrPortal = "HR & ATTENDANCE MANAGEMENT",
    docsHeader = "TECHNICAL MANUALS & PASSWORDS",
    user = "USER",
    password = "PASSWORD",
    passwordSeries = "PASSWORD SERIES"
)

val MarathiStrings = LocalizedStrings(
    appTitle = "पल्सोट्रॉनिक सर्व्हिस ॲप",
    tab1Manuals = "मॅन्युअल",
    tab2Reports = "सर्व्हिस रिपोर्ट्स",
    tab3Expenses = "प्रवास खर्च (DA)",
    tab4Attendance = "हजेरी पोर्टल",
    openManual = "मॅन्युअल उघडा",
    openPortal = "पोर्टल उघडा",
    createReport = "रिपोर्ट बनवा",
    serviceTools = "सर्व्हिस रिपोर्ट पोर्टल",
    hrPortal = "HR आणि हजेरी व्यवस्थापन",
    docsHeader = "तांत्रिक मॅन्युअल आणि पासवर्ड",
    user = "युजर",
    password = "पासवर्ड",
    passwordSeries = "पासवर्ड सिरीज"
)

val HindiStrings = LocalizedStrings(
    appTitle = "पल्सोट्रॉनिक सर्विस ऐप",
    tab1Manuals = "मैनुअल",
    tab2Reports = "सर्विस रिपोर्ट",
    tab3Expenses = "यात्रा खर्च (DA)",
    tab4Attendance = "उपस्थिति पोर्टल",
    openManual = "मैनुअल खोलें",
    openPortal = "पोर्टल खोलें",
    createReport = "रिपोर्ट बनाएं",
    serviceTools = "सर्विस रिपोर्ट पोर्टल",
    hrPortal = "HR एवं उपस्थिति प्रबंधन",
    docsHeader = "तकनीकी मैनुअल और पासवर्ड",
    user = "उपयोगकर्ता",
    password = "पासवर्ड",
    passwordSeries = "पासवर्ड सीरीज"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PulstotronicApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulstotronicApp() {
    val context = LocalContext.current
    val themePrefs = remember { context.getSharedPreferences("pulsotronic_theme_prefs", Context.MODE_PRIVATE) }
    var isDarkMode by rememberSaveable { mutableStateOf(themePrefs.getBoolean("is_dark_mode", true)) }

    LaunchedEffect(isDarkMode) {
        themePrefs.edit().putBoolean("is_dark_mode", isDarkMode).apply()
    }

    var selectedLanguage by rememberSaveable { mutableStateOf(AppLanguage.ENGLISH) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showLangMenu by remember { mutableStateOf(false) }

    val strings = when (selectedLanguage) {
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.MARATHI -> MarathiStrings
        AppLanguage.HINDI -> HindiStrings
    }

    val gradient = if (isDarkMode) {
        Brush.verticalGradient(colors = listOf(PulsotronicMaroon.copy(alpha = 0.9f), DarkGrey, Color.Black))
    } else {
        Brush.verticalGradient(colors = listOf(PulsotronicMaroon, Color(0xFF9C3A52), Color(0xFF5A2230)))
    }

    MaterialTheme(
        colorScheme = if (isDarkMode) darkColorScheme(primary = PulsotronicMaroon) else lightColorScheme(primary = PulsotronicMaroon)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.appTitle, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    },
                    actions = {
                        IconButton(onClick = { isDarkMode = !isDarkMode }) {
                            Icon(
                                if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Theme",
                                tint = Color.White
                            )
                        }

                        IconButton(onClick = {
                            val intent = Intent(context, ReportArchiveActivity::class.java)
                            context.startActivity(intent)
                        }) {
                            Icon(Icons.Default.FolderZip, contentDescription = "Report Archive", tint = Color.White)
                        }

                        Box {
                            TextButton(
                                onClick = { showLangMenu = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    when (selectedLanguage) {
                                        AppLanguage.ENGLISH -> "English"
                                        AppLanguage.MARATHI -> "मराठी"
                                        AppLanguage.HINDI -> "हिंदी"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }

                            DropdownMenu(
                                expanded = showLangMenu,
                                onDismissRequest = { showLangMenu = false }
                            ) {
                            DropdownMenuItem(
                                text = { Text("English") },
                                onClick = { selectedLanguage = AppLanguage.ENGLISH; showLangMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("मराठी (Marathi)") },
                                onClick = { selectedLanguage = AppLanguage.MARATHI; showLangMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("हिंदी (Hindi)") },
                                onClick = { selectedLanguage = AppLanguage.HINDI; showLangMenu = false }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PulsotronicMaroon,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = PulsotronicMaroon) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                    label = { Text(strings.tab1Manuals, fontSize = 9.sp, maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PulsotronicMaroon,
                        unselectedIconColor = Color.White.copy(alpha = 0.7f),
                        selectedTextColor = Color.White,
                        unselectedTextColor = Color.White.copy(alpha = 0.7f),
                        indicatorColor = Color.White
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null) },
                    label = { Text(strings.tab2Reports, fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PulsotronicMaroon,
                        unselectedIconColor = Color.White.copy(alpha = 0.7f),
                        selectedTextColor = Color.White,
                        unselectedTextColor = Color.White.copy(alpha = 0.7f),
                        indicatorColor = Color.White
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                    label = { Text(strings.tab3Expenses, fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PulsotronicMaroon,
                        unselectedIconColor = Color.White.copy(alpha = 0.7f),
                        selectedTextColor = Color.White,
                        unselectedTextColor = Color.White.copy(alpha = 0.7f),
                        indicatorColor = Color.White
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.AccessTime, contentDescription = null) },
                    label = { Text(strings.tab4Attendance, fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PulsotronicMaroon,
                        unselectedIconColor = Color.White.copy(alpha = 0.7f),
                        selectedTextColor = Color.White,
                        unselectedTextColor = Color.White.copy(alpha = 0.7f),
                        indicatorColor = Color.White
                    )
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(gradient)
        ) {
            when (selectedTab) {
                0 -> ManualsAndPasswordTab(strings)
                1 -> ServiceReportsTab(strings)
                2 -> TravelExpenseTab(strings)
                3 -> AttendanceTab(strings)
            }
        }
    }
  }
}

@Composable
fun HeaderLogoBlock() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(900)) + scaleIn(initialScale = 0.8f, animationSpec = tween(900))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .shadow(12.dp, RoundedCornerShape(12.dp)),
                color = Color.Transparent
            ) {
                Image(
                    painter = painterResource(id = R.drawable.pulsotronic_logo1),
                    contentDescription = "Pulsotronic Logo",
                    modifier = Modifier.height(90.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

// ---------------- TAB 1: MANUALS & PASSWORDS ----------------
@Composable
fun ManualsAndPasswordTab(strings: LocalizedStrings) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeaderLogoBlock()

        SectionHeader(strings.docsHeader)
        BrochurePanel(strings)

        Spacer(modifier = Modifier.height(12.dp))

        CheckweigherPanel(
            title = "Checkweigher",
            username = "PULSO",
            password = generateCheckweigherPassword(),
            imageRes = R.drawable.checkweigher,
            strings = strings
        )

        MachinePanel(
            title = "Metal Detector BD MPulse 2 Pro",
            username = "ps",
            password = generateMPulsePassword(),
            pdfName = "MPulse2ProManual.pdf",
            imageRes = R.drawable.metal_detector,
            strings = strings
        )

        MachinePanel(
            title = "Metal Detector Digital 2",
            username = "",
            password = 772,
            pdfName = "Digital2Manual.pdf",
            imageRes = R.drawable.metal_detector,
            strings = strings
        )

        MachinePanel(
            title = "Pulsotronic PTX Series X-Ray",
            username = "",
            password = 123456,
            pdfName = "PTXSeriesXRayManual.pdf",
            imageRes = R.drawable.ptx_xray,
            strings = strings
        )

        AiconXRayPanel(strings)

        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Pulsotronic India Technology LLP",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------- TAB 2: SERVICE REPORTS PORTAL ----------------
@Composable
fun ServiceReportsTab(strings: LocalizedStrings) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeaderLogoBlock()

        SectionHeader(strings.serviceTools)

        InstallationReportPanel(strings)
        Spacer(modifier = Modifier.height(12.dp))

        MetalDetectorReportPanel(strings)
        Spacer(modifier = Modifier.height(12.dp))

        XRayReportPanel(systemType = "Packed Product X-Ray", strings = strings)
        Spacer(modifier = Modifier.height(12.dp))

        XRayReportPanel(systemType = "Bulk Product X-Ray", strings = strings)
        Spacer(modifier = Modifier.height(32.dp))
    }
}

// ---------------- TAB 3: TRAVEL EXPENSE TRACKER ----------------
@Composable
fun TravelExpenseTab(strings: LocalizedStrings) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        HeaderLogoBlock()

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PulsotronicMaroon.copy(alpha = 0.35f)),
            border = CardDefaults.outlinedCardBorder().copy(width = 2.dp, brush = Brush.linearGradient(listOf(PulsotronicMaroon, MetallicAccent)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.ReceiptLong,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "TRAVEL EXPENSE & DA CLAIM",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 1.sp
                )
                Text(
                    "Date-wise Expenses, Bill Receipt OCR Scan & PDF/CSV Claims",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val intent = Intent(context, TravelExpenseActivity::class.java)
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    Text("OPEN TRAVEL EXPENSE PORTAL", color = PulsotronicMaroon, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                }
            }
        }
    }
}

// ---------------- TAB 4: ATTENDANCE PORTAL ----------------
@Composable
fun AttendanceTab(strings: LocalizedStrings) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        HeaderLogoBlock()

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PulsotronicMaroon.copy(alpha = 0.4f)),
            border = CardDefaults.outlinedCardBorder().copy(width = 2.dp, brush = Brush.linearGradient(listOf(PulsotronicMaroon, MetallicAccent)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "ATTENDANCE & LEAVE PORTAL",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 1.sp
                )
                Text(
                    "Daily Punch In/Out, Geofence Status, Leave Desk & Manager View",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val intent = Intent(context, com.pulsotronic.attendance.PulsotronicAttendanceActivity::class.java)
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    Text(strings.openPortal, color = PulsotronicMaroon, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .height(1.dp)
                .weight(1f)
                .background(Color.White.copy(alpha = 0.2f))
        )
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Box(
            modifier = Modifier
                .height(1.dp)
                .weight(1f)
                .background(Color.White.copy(alpha = 0.2f))
        )
    }
}

@Composable
fun BrochurePanel(strings: LocalizedStrings) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f)),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(PulsotronicMaroon, Color.White.copy(0.2f))))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Pulsotronic Brochure", 
                    fontSize = 18.sp, 
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "Full Product Catalogue",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }

            Button(
                onClick = {
                    val intent = Intent(context, PDFActivity::class.java)
                    intent.putExtra("pdfName", "Brochure.pdf")
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroon),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.openManual, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CheckweigherPanel(title: String, username: String, password: Any, imageRes: Int, strings: LocalizedStrings) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(Color.White.copy(0.2f), Color.Transparent)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                title, 
                fontSize = 18.sp, 
                fontWeight = FontWeight.Bold, 
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Password Section
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                color = Color.Black.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (username.isNotEmpty()) {
                            Text(
                                "${strings.user}: $username", 
                                fontSize = 11.sp, 
                                fontWeight = FontWeight.Bold,
                                color = MetallicAccent,
                                letterSpacing = 1.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${strings.password}: ",
                                fontSize = 14.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "$password",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val intent = Intent(context, PDFActivity::class.java)
                            intent.putExtra("pdfName", "CheckweigherManual.pdf")
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroon),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("STANDARD MANUAL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }

                    Button(
                        onClick = {
                            val intent = Intent(context, PDFActivity::class.java)
                            intent.putExtra("pdfName", "CW_IN_P_CheckweigherManual.pdf")
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF880E4F)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CW-IN-P (UPGRADE)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }

                    Button(
                        onClick = {
                            val intent = Intent(context, PDFActivity::class.java)
                            intent.putExtra("pdfName", "CW_IN_L_TechnicalManual.pdf")
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFAD1457)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CW-IN-L (HMI)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                    color = Color.Black.copy(alpha = 0.4f)
                ) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}

@Composable
fun MachinePanel(title: String, username: String, password: Any, pdfName: String, imageRes: Int, strings: LocalizedStrings) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(Color.White.copy(0.2f), Color.Transparent)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                title, 
                fontSize = 18.sp, 
                fontWeight = FontWeight.Bold, 
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Password Section
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                color = Color.Black.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (username.isNotEmpty()) {
                            Text(
                                "${strings.user}: $username", 
                                fontSize = 11.sp, 
                                fontWeight = FontWeight.Bold,
                                color = MetallicAccent,
                                letterSpacing = 1.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${strings.password}: ",
                                fontSize = 14.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "$password",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        val intent = Intent(context, PDFActivity::class.java)
                        intent.putExtra("pdfName", pdfName)
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroon),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.openManual, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                Surface(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                    color = Color.Black.copy(alpha = 0.4f)
                ) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}

@Composable
fun AiconXRayPanel(strings: LocalizedStrings) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(Color.White.copy(0.2f), Color.Transparent)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "AICON X-Ray", 
                fontSize = 18.sp, 
                fontWeight = FontWeight.Bold, 
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                color = Color.Black.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        strings.passwordSeries,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MetallicAccent,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("OPERATOR", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.SemiBold)
                            Text("op 01", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = 0.2f)))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SERVICE", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.SemiBold)
                            Text("as01", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = 0.2f)))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("TECHNICIAN", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.SemiBold)
                            Text("tt01", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val intent = Intent(context, PDFActivity::class.java)
                            intent.putExtra("pdfName", "AiconXRayGeneralManual.pdf")
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroon),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("GENERAL MANUAL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            val intent = Intent(context, PDFActivity::class.java)
                            intent.putExtra("pdfName", "AiconXRayTechnicalManual.pdf")
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroon),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TECHNICAL MANUAL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                    color = Color.Black.copy(alpha = 0.4f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.aicon_xray),
                        contentDescription = "AICON X-Ray",
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}

@Composable
fun InstallationReportPanel(strings: LocalizedStrings) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PulsotronicMaroon.copy(alpha = 0.3f)),
        border = CardDefaults.outlinedCardBorder().copy(width = 2.dp, brush = Brush.linearGradient(listOf(PulsotronicMaroon, Color.White.copy(0.4f))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("CHECKWEIGHER SERVICE REPORT", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("Installation & Commissioning MoM", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val intent = Intent(context, InstallationReportActivity::class.java)
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.createReport, color = PulsotronicMaroon, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun MetalDetectorReportPanel(strings: LocalizedStrings) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.4f)),
        border = CardDefaults.outlinedCardBorder().copy(width = 2.dp, brush = Brush.linearGradient(listOf(MetallicAccent, PulsotronicMaroon)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("METAL DETECTOR / SEPARATOR REPORT", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("Free Fall & Pipeline Separator MoM", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val intent = Intent(context, MetalDetectorReportActivity::class.java)
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroon),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.createReport, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun XRayReportPanel(systemType: String, strings: LocalizedStrings) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PulsotronicMaroon.copy(alpha = 0.35f)),
        border = CardDefaults.outlinedCardBorder().copy(width = 2.dp, brush = Brush.linearGradient(listOf(PulsotronicMaroon, MetallicAccent)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("${systemType.uppercase(Locale.getDefault())} REPORT", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(if (systemType.contains("Bulk")) "Bulk Flow X-Ray Inspection MoM" else "Packed Package X-Ray Inspection MoM", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val intent = Intent(context, XRayServiceReportActivity::class.java).apply {
                        putExtra("systemType", systemType)
                    }
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.createReport, color = PulsotronicMaroon, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

fun generateCheckweigherPassword(): Int {
    val calendar = Calendar.getInstance()
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val month = calendar.get(Calendar.MONTH) + 1
    val year = calendar.get(Calendar.YEAR)
    return day * 4 + month * 3 + year * 2
}

fun generateMPulsePassword(): Int {
    val calendar = Calendar.getInstance()
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val month = calendar.get(Calendar.MONTH) + 1
    val year = calendar.get(Calendar.YEAR)

    val firstTwo = year / 100
    val lastTwo = year % 100

    return (day + firstTwo) * 100 + (month + lastTwo)
}

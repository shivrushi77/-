package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MarathiDateUtils
import com.example.model.BirthdayEntry
import com.example.model.BirthdayHelper
import com.example.model.DinvisheshItem
import com.example.model.NotificationSettings
import com.example.model.SchoolProfile
import com.example.model.SuvicharItem
import com.example.model.UserRole
import com.example.notifications.SchoolNotificationHelper
import com.example.pdf.FileExportHelper
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolMaroon
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolTeal
import java.util.Calendar
import java.util.Locale

// =========================================================================
// 1. दैनिक सुविचार (Daily Suvichar Screen)
// =========================================================================
@Composable
fun DailySuvicharScreen(
    profile: SchoolProfile,
    suvicharList: List<SuvicharItem>,
    onBack: () -> Unit,
    onAddSuvichar: (SuvicharItem) -> Unit,
    onDeleteSuvichar: (String) -> Unit
) {
    val context = LocalContext.current
    val todayItem = remember(suvicharList) { BirthdayHelper.getTodaySuvichar(suvicharList) }
    var textInput by remember { mutableStateOf("") }
    var authorInput by remember { mutableStateOf("") }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "दैनिक सुविचार",
                subtitle = profile.schoolName,
                userRole = UserRole.TEACHER,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Today's highlighted quote
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, Color(0xFFE11D48).copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(Color(0xFFFFF1F2), Color(0xFFFEF3C7)))
                            )
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(16.dp), color = SchoolMaroon) {
                            Text(
                                text = "आजचा सुविचार • ${MarathiDateUtils.todayDDMMYYYY()}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Icon(
                            Icons.Default.AutoStories,
                            contentDescription = null,
                            tint = SchoolRoyalBlue,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "“${todayItem.text}”",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = SchoolNavy,
                            textAlign = TextAlign.Center
                        )
                        if (todayItem.author.isNotBlank()) {
                            Text(
                                text = "— ${todayItem.author}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = SchoolMaroon
                            )
                        }
                        Button(
                            onClick = {
                                val msg = "📖 आजचा सुविचार (${MarathiDateUtils.todayDDMMYYYY()})\n\n\"${todayItem.text}\"\n— ${todayItem.author}\n\n${profile.schoolName}"
                                FileExportHelper.sharePlainText(context, "आजचा सुविचार", msg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp / शेअर करा")
                        }
                    }
                }
            }

            // Add new Suvichar
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("➕ नवीन सुविचार जोडा (डुप्लिकेट होणार नाही)", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            label = { Text("सुविचार मजकूर") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = authorInput,
                            onValueChange = { authorInput = it },
                            label = { Text("लेखक / संत / महापुरुष") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (textInput.isNotBlank()) {
                                    onAddSuvichar(
                                        SuvicharItem(
                                            text = textInput.trim(),
                                            author = authorInput.trim().ifBlank { "शैक्षणिक विचार" }
                                        )
                                    )
                                    textInput = ""
                                    authorInput = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("सुविचार सेव्ह करा")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "सर्व संग्रहित सुविचार (${suvicharList.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SchoolNavy
                )
            }

            items(suvicharList, key = { it.id }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("“${item.text}”", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text("— ${item.author}", fontSize = 12.sp, color = SchoolRoyalBlue)
                        }
                        IconButton(
                            onClick = {
                                FileExportHelper.sharePlainText(context, "सुविचार", "“${item.text}”\n— ${item.author}")
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "शेअर", tint = SchoolTeal)
                        }
                        IconButton(
                            onClick = { onDeleteSuvichar(item.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "हटवा", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. दिनविशेष — आजचा दिवस (Dinvishesh Screen)
// =========================================================================
@Composable
fun DinvisheshScreen(
    profile: SchoolProfile,
    dinvisheshList: List<DinvisheshItem>,
    onBack: () -> Unit,
    onAddDinvishesh: (DinvisheshItem) -> Unit,
    onDeleteDinvishesh: (String) -> Unit
) {
    val context = LocalContext.current
    val todayItems = remember(dinvisheshList) { BirthdayHelper.getTodayDinvishesh(dinvisheshList) }
    val cal = remember { Calendar.getInstance() }
    var dayText by remember { mutableStateOf(cal.get(Calendar.DAY_OF_MONTH).toString()) }
    var monthText by remember { mutableStateOf((cal.get(Calendar.MONTH) + 1).toString()) }
    var titleText by remember { mutableStateOf("") }
    var descText by remember { mutableStateOf("") }
    var selectedMonthFilter by remember { mutableStateOf(0) } // 0 = all

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "दिनविशेष (आजचा दिवस)",
                subtitle = "${profile.schoolName} • ${MarathiDateUtils.todayDDMMYYYY()}",
                userRole = UserRole.TEACHER,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F3FF)),
                    border = BorderStroke(1.5.dp, Color(0xFF7C3AED).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "📅 आजचा दिनविशेष (${MarathiDateUtils.todayDDMMYYYY()})",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF5B21B6),
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (todayItems.isEmpty()) {
                            Text(
                                text = "आजसाठी विशेष नोंद उपलब्ध नाही — खालील फॉर्ममधून तुम्ही आजचा शालेय दिनविशेष जोडू शकता.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            todayItems.forEach { d ->
                                Text(d.title, fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                                Text(d.description, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(
                                    onClick = {
                                        FileExportHelper.sharePlainText(
                                            context,
                                            d.title,
                                            "📅 आजचा दिनविशेष (${MarathiDateUtils.todayDDMMYYYY()})\n\n${d.title}\n${d.description}\n\n${profile.schoolName}"
                                        )
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("शेअर करा")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("➕ नवीन दिनविशेष / शालेय कार्यक्रम जोडा", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = dayText,
                                onValueChange = { dayText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("तारीख (1-31)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = monthText,
                                onValueChange = { monthText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("महिना (1-12)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(titleText, { titleText = it }, label = { Text("दिनविशेष शीर्षक") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(descText, { descText = it }, label = { Text("थोडक्यात माहिती") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                val d = dayText.toIntOrNull()?.coerceIn(1, 31) ?: 1
                                val m = monthText.toIntOrNull()?.coerceIn(1, 12) ?: 1
                                if (titleText.isNotBlank()) {
                                    onAddDinvishesh(
                                        DinvisheshItem(day = d, month = m, title = titleText.trim(), description = descText.trim())
                                    )
                                    titleText = ""
                                    descText = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("दिनविशेष सेव्ह करा")
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedMonthFilter == 0,
                        onClick = { selectedMonthFilter = 0 },
                        label = { Text("सर्व (${dinvisheshList.size})") }
                    )
                    FilterChip(
                        selected = selectedMonthFilter == cal.get(Calendar.MONTH) + 1,
                        onClick = { selectedMonthFilter = cal.get(Calendar.MONTH) + 1 },
                        label = { Text("या महिन्याचे") }
                    )
                }
            }

            val shown = if (selectedMonthFilter == 0) dinvisheshList else dinvisheshList.filter { it.month == selectedMonthFilter }
            items(shown, key = { it.id }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFEDE9FE),
                            modifier = Modifier.width(56.dp)
                        ) {
                            Text(
                                text = item.dateLabel,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF5B21B6),
                                fontSize = 12.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            if (item.description.isNotBlank()) {
                                Text(item.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDeleteDinvishesh(item.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "हटवा", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. वाढदिवस — शिक्षक व विद्यार्थी (Auto-linked, ZERO Duplicate Data!)
// =========================================================================
@Composable
fun BirthdaysScreen(
    profile: SchoolProfile,
    birthdays: List<BirthdayEntry>,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var filterMode by remember { mutableStateOf("all") } // all, today, teacher, student

    val filtered = remember(birthdays, filterMode) {
        when (filterMode) {
            "today" -> birthdays.filter { it.isToday }
            "teacher" -> birthdays.filter { it.roleLabel == "शिक्षक" }
            "student" -> birthdays.filter { it.roleLabel == "विद्यार्थी" }
            else -> birthdays
        }
    }
    val todayCount = birthdays.count { it.isToday }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "वाढदिवस (शिक्षक / विद्यार्थी)",
                subtitle = "जनरल रजिस्टर व शिक्षक नोंदींमधून स्वयंचलित",
                userRole = UserRole.TEACHER,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                    border = BorderStroke(1.5.dp, Color(0xFFD97706).copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (todayCount > 0) "🎂 आज $todayCount जणांचा वाढदिवस आहे!" else "🎂 आज वाढदिवस यादी तपासली",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF92400E)
                        )
                        Text(
                            text = "हा डेटा डबल सेव्ह केलेला नाही — विद्यार्थी रजिस्टर व शिक्षक विभागातील जन्मतारखांवरून आपोआप तयार केला आहे.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = filterMode == "all", onClick = { filterMode = "all" }, label = { Text("सर्व (${birthdays.size})") })
                    FilterChip(selected = filterMode == "today", onClick = { filterMode = "today" }, label = { Text("आज ($todayCount)") })
                    FilterChip(selected = filterMode == "teacher", onClick = { filterMode = "teacher" }, label = { Text("शिक्षक") })
                    FilterChip(selected = filterMode == "student", onClick = { filterMode = "student" }, label = { Text("विद्यार्थी") })
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                        Text(
                            text = "या फिल्टरसाठी कोणताही वाढदिवस आढळला नाही.",
                            modifier = Modifier.padding(20.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { b ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (b.isToday) Color(0xFFFEF3C7) else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (b.roleLabel == "शिक्षक") Color(0xFFDBEAFE) else Color(0xFFFCE7F3),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Cake,
                                        contentDescription = null,
                                        tint = if (b.roleLabel == "शिक्षक") SchoolRoyalBlue else Color(0xFFDB2777)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.name, fontWeight = FontWeight.ExtraBold)
                                Text("${b.roleLabel} • ${b.subLabel}", fontSize = 12.sp, color = SchoolNavy)
                                Text(
                                    text = "जन्मतारीख: ${b.dobRaw} • ${if (b.isToday) "🎉 आजच!" else "${b.daysRemaining} दिवसांनी"}",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (b.isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (b.isToday) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    val wish = "🎂 वाढदिवसाच्या हार्दिक शुभेच्छा!\n\nप्रिय ${b.name} (${b.subLabel}), तुम्हाला वाढदिवसाच्या खूप खूप शुभेच्छा व उज्ज्वल भविष्यासाठी मनःपूर्वक सदिच्छा!\n\n— ${profile.schoolName}"
                                    if (b.mobile.length >= 10) {
                                        val ok = FileExportHelper.openWhatsAppMessage(context, b.mobile, wish)
                                        if (!ok) FileExportHelper.sharePlainText(context, "वाढदिवस शुभेच्छा", wish)
                                    } else {
                                        FileExportHelper.sharePlainText(context, "वाढदिवस शुभेच्छा", wish)
                                    }
                                    onShowToast("शुभेच्छा संदेश शेअरसाठी उघडला!")
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = "शुभेच्छा", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("शुभेच्छा")
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. स्वयंचलित सूचना (Automated Notifications Center & Settings)
// =========================================================================
@Composable
fun AutoNotificationsScreen(
    profile: SchoolProfile,
    settings: NotificationSettings,
    todayBirthdays: List<BirthdayEntry>,
    todayDinvishesh: List<DinvisheshItem>,
    todaySuvichar: SuvicharItem,
    onBack: () -> Unit,
    onSaveSettings: (NotificationSettings) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var hasPerm by remember { mutableStateOf(SchoolNotificationHelper.hasNotificationPermission(context)) }
    var state by remember(settings) { mutableStateOf(settings) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPerm = granted
        if (granted) {
            SchoolNotificationHelper.scheduleDailyAlarm(context, state)
            onShowToast("नोटिफिकेशन परवानगी दिली गेली! स्वयंचलित सूचना चालू आहेत.")
        } else {
            onShowToast("कृपया मोबाईल सेटिंग्जमधून नोटिफिकेशन परवानगी चालू करा.")
        }
    }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "स्वयंचलित सूचना (नोटिफिकेशन)",
                subtitle = "वाढदिवस, दिनविशेष, सुविचार व शालेय स्मरणपत्रे",
                userRole = UserRole.TEACHER,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Permission Status
            if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                        border = BorderStroke(1.dp, Color(0xFFDC2626)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🔔 नोटिफिकेशन परवानगी आवश्यक आहे", fontWeight = FontWeight.ExtraBold, color = Color(0xFFB91C1C))
                            Text("वाढदिवस आणि दिनविशेषांच्या दररोजच्या स्वयंचलित सूचना मोबाईलवर दिसण्यासाठी परवानगी द्या.", style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("परवानगी द्या (Allow Notifications)")
                            }
                        }
                    }
                }
            }

            // Live Today Feed
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("📌 आजच्या सक्रिय सूचना (${MarathiDateUtils.todayDDMMYYYY()})", fontWeight = FontWeight.ExtraBold, color = SchoolEmerald)
                        Text(
                            text = if (todayBirthdays.isEmpty()) "🎂 आज कोणताही वाढदिवस नाही."
                            else "🎂 आज वाढदिवस: ${todayBirthdays.joinToString(", ") { "${it.name} (${it.roleLabel})" }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = if (todayDinvishesh.isEmpty()) "📅 आज विशेष दिनविशेष नोंद नाही."
                            else "📅 दिनविशेष: ${todayDinvishesh.joinToString(" | ") { it.title }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("📖 आजचा सुविचार: “${todaySuvichar.text}”", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Automated Toggle Settings
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("⚙️ दररोजच्या स्वयंचलित सूचना सेटिंग्ज", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                        NotifToggleRow("सर्व स्वयंचलित सूचना चालू ठेवा", state.enabled) { state = state.copy(enabled = it) }
                        NotifToggleRow("🎂 वाढदिवस सूचना (शिक्षक / विद्यार्थी)", state.notifyBirthdays) { state = state.copy(notifyBirthdays = it) }
                        NotifToggleRow("📅 दिनविशेष सूचना (आजचा दिवस)", state.notifyDinvishesh) { state = state.copy(notifyDinvishesh = it) }
                        NotifToggleRow("📖 दैनिक सुविचार सूचना", state.notifySuvichar) { state = state.copy(notifySuvichar = it) }
                        NotifToggleRow("✅ दैनिक उपस्थिती व पोषण स्मरणपत्र", state.notifyAttendance) { state = state.copy(notifyAttendance = it) }

                        Text(
                            text = "नोटिफिकेशन वेळ: सकाळी ${String.format(Locale.US, "%02d:%02d", state.hourOfDay, state.minute)} वाजता",
                            style = MaterialTheme.typography.labelLarge,
                            color = SchoolRoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7, 8, 9, 10).forEach { hr ->
                                FilterChip(
                                    selected = state.hourOfDay == hr,
                                    onClick = { state = state.copy(hourOfDay = hr, minute = 0) },
                                    label = { Text("$hr:00") }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                onSaveSettings(state)
                                SchoolNotificationHelper.scheduleDailyAlarm(context, state)
                                onShowToast("स्वयंचलित सूचना वेळ व सेटिंग्ज सेव्ह झाल्या!")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_notif_settings_button")
                        ) {
                            Text("सेटिंग्ज सेव्ह करा व अलार्म सुरू करा")
                        }
                        OutlinedButton(
                            onClick = {
                                if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val (t, b) = SchoolNotificationHelper.buildTodaySummary(context)
                                    val shown = SchoolNotificationHelper.showNotification(context, t, b, isTest = true)
                                    onShowToast(if (shown) "टेस्ट नोटिफिकेशन वरती पाठवले आहे! 🔔" else "नोटिफिकेशन परवानगी तपासा.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_test_notif_button")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("आत्ताच टेस्ट नोटिफिकेशन पाठवा")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotifToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

// =========================================================================
// 5. संपर्क (Contact Tab matching Bottom Bar in the image)
// =========================================================================
@Composable
fun ContactScreen(
    profile: SchoolProfile,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "शाळा संपर्क व पत्ता",
                subtitle = "UDISE: ${profile.udise}",
                userRole = UserRole.TEACHER,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.School, contentDescription = null, tint = SchoolMaroon, modifier = Modifier.size(40.dp))
                    Text(profile.schoolName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = SchoolMaroon)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = SchoolRoyalBlue)
                        Text("केंद्र: ${profile.kendra}, ता. ${profile.taluka}, जि. ${profile.district} (महाराष्ट्र)")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = SchoolEmerald)
                        Text("फोन: ${profile.phone}")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Email, contentDescription = null, tint = SchoolTeal)
                        Text("ई-मेल: ${profile.email}")
                    }
                    Text("UDISE कोड: ${profile.udise}", fontWeight = FontWeight.Bold, color = SchoolNavy)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${profile.phone}"))
                                context.startActivity(dial)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("कॉल करा")
                        }
                        Button(
                            onClick = {
                                FileExportHelper.openWhatsAppMessage(context, profile.phone, "सस्नेह नमस्कार, ${profile.schoolName}.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }
        }
    }
}

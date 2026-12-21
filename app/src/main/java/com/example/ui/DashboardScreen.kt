package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.SchoolProfile
import com.example.ui.theme.SchoolMaroon
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.TileGoldEnd
import com.example.ui.theme.TileGoldStart
import com.example.ui.theme.TileGreenEnd
import com.example.ui.theme.TileGreenStart
import com.example.ui.theme.TileLavenderEnd
import com.example.ui.theme.TileLavenderStart
import com.example.ui.theme.TileOrangeEnd
import com.example.ui.theme.TileOrangeStart
import com.example.ui.theme.TilePeachEnd
import com.example.ui.theme.TilePeachStart
import com.example.ui.theme.TilePinkEnd
import com.example.ui.theme.TilePinkStart
import com.example.ui.theme.TileSkyEnd
import com.example.ui.theme.TileSkyStart
import com.example.ui.theme.TileTealEnd
import com.example.ui.theme.TileTealStart
import com.example.viewmodel.AppScreen

private data class DashboardTileItem(
    val title: String,
    val subtitle: String = "",
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val borderColor: Color = Color.White.copy(alpha = 0.78f),
    val iconTint: Color = endColor,
    val badgeCount: Int = 0,
    val isOutlinedWhite: Boolean = false,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun DashboardScreen(
    profile: SchoolProfile,
    notificationBadgeCount: Int,
    onNavigate: (AppScreen) -> Unit,
    onOpenStudentDept: () -> Unit,
    onOpenGeneralRegister: () -> Unit,
    onOpenPhotosAndOcr: () -> Unit,
    onOpenQuickCertificate: () -> Unit,
    modifier: Modifier = Modifier
) {
    // EXACT 3x3 Top Grid matching the user's attached image (Zero Duplicates!)
    val primaryGrid3x3 = remember(onNavigate, onOpenStudentDept, onOpenGeneralRegister, onOpenPhotosAndOcr) {
        listOf(
            // Row 1
            DashboardTileItem(
                title = "शाळा व्यवस्थापन",
                icon = Icons.Default.School,
                startColor = TileOrangeStart,
                endColor = TileOrangeEnd,
                iconTint = Color(0xFF7C2D12),
                tag = "tile_school_mgmt"
            ) { onNavigate(AppScreen.SCHOOL_MANAGEMENT) },
            DashboardTileItem(
                title = "शिक्षक विभाग",
                icon = Icons.Default.Groups,
                startColor = TileSkyStart,
                endColor = TileSkyEnd,
                iconTint = Color(0xFF0C4A6E),
                tag = "tile_teacher_dept"
            ) { onNavigate(AppScreen.TEACHER_DEPT) },
            DashboardTileItem(
                title = "विद्यार्थी विभाग",
                icon = Icons.Default.Badge,
                startColor = TileGreenStart,
                endColor = TileGreenEnd,
                iconTint = Color(0xFF14532D),
                tag = "tile_student_dept"
            ) { onOpenStudentDept() },
            // Row 2
            DashboardTileItem(
                title = "शालेय\nपोषण आहार",
                icon = Icons.Default.Restaurant,
                startColor = TileGoldStart,
                endColor = TileGoldEnd,
                iconTint = Color(0xFF78350F),
                tag = "tile_poshan"
            ) { onNavigate(AppScreen.POSHAN) },
            DashboardTileItem(
                title = "दैनिक उपस्थिती",
                icon = Icons.Default.EventAvailable,
                startColor = TilePinkStart,
                endColor = TilePinkEnd,
                iconTint = Color(0xFF881337),
                tag = "tile_attendance"
            ) { onNavigate(AppScreen.ATTENDANCE) },
            DashboardTileItem(
                title = "विविध अर्ज\n(ऑनलाईन)",
                icon = Icons.Default.EditNote,
                startColor = TileLavenderStart,
                endColor = TileLavenderEnd,
                iconTint = Color(0xFF4C1D95),
                tag = "tile_ai_applications"
            ) { onNavigate(AppScreen.AI_APPLICATIONS) },
            // Row 3
            DashboardTileItem(
                title = "जनरल रजिस्टर",
                icon = Icons.Default.FolderCopy,
                startColor = TileTealStart,
                endColor = TileTealEnd,
                iconTint = Color(0xFF0F766E),
                tag = "tile_general_register"
            ) { onOpenGeneralRegister() },
            DashboardTileItem(
                title = "अहवाल व\nसांख्यिकी",
                icon = Icons.Default.Assessment,
                startColor = TileSkyStart,
                endColor = TileSkyEnd,
                iconTint = Color(0xFF1E3A8A),
                tag = "tile_reports_stats"
            ) { onNavigate(AppScreen.ADMIN_REPORTS) },
            DashboardTileItem(
                title = "शालेय फोटो\nव उपक्रम",
                icon = Icons.Default.PhotoLibrary,
                startColor = TilePeachStart,
                endColor = TilePeachEnd,
                iconTint = Color(0xFF9A3412),
                tag = "tile_photos_activities"
            ) { onOpenPhotosAndOcr() }
        )
    }

    // EXACT Row 4 (4 columns matching the attached image)
    val row4Tiles = remember(onNavigate, onOpenQuickCertificate) {
        listOf(
            DashboardTileItem(
                title = "प्रमाणपत्रे\n(ऑटो PDF)",
                icon = Icons.Default.Description,
                startColor = TileLavenderStart,
                endColor = TileLavenderEnd,
                iconTint = Color(0xFF6B21A8),
                tag = "tile_certificates"
            ) { onOpenQuickCertificate() },
            DashboardTileItem(
                title = "WhatsApp\nसूचना",
                icon = Icons.Default.Chat,
                startColor = TilePinkStart,
                endColor = TilePinkEnd,
                iconTint = Color(0xFF16A34A),
                tag = "tile_whatsapp_msg"
            ) { onNavigate(AppScreen.ATTENDANCE) },
            DashboardTileItem(
                title = "डेटा बॅकअप\n(Google Drive)",
                icon = Icons.Default.CloudUpload,
                startColor = TileSkyStart,
                endColor = TileSkyEnd,
                iconTint = Color(0xFF0284C7),
                tag = "tile_backup_sync"
            ) { onNavigate(AppScreen.BACKUP_SETTINGS) },
            DashboardTileItem(
                title = "सूचना व\nदिनविशेष",
                icon = Icons.Default.Notifications,
                startColor = TileGoldStart,
                endColor = TileGoldEnd,
                iconTint = Color(0xFFB45309),
                tag = "tile_notices_info"
            ) { onNavigate(AppScreen.NOTICES_INFO) }
        )
    }

    // EXACT Row 5 (4 outlined feature cards matching the attached image!)
    val row5Tiles = remember(onNavigate, notificationBadgeCount) {
        listOf(
            DashboardTileItem(
                title = "दैनिक\nसुविचार",
                icon = Icons.Default.AutoStories,
                startColor = Color(0xFFFFF1F2),
                endColor = Color(0xFFFFE4E6),
                borderColor = Color(0xFFE11D48),
                iconTint = Color(0xFF1D4ED8),
                isOutlinedWhite = true,
                tag = "tile_daily_suvichar"
            ) { onNavigate(AppScreen.DAILY_SUVICHAR) },
            DashboardTileItem(
                title = "दिनविशेष\n(आजचा दिवस)",
                icon = Icons.Default.CalendarMonth,
                startColor = Color(0xFFF5F3FF),
                endColor = Color(0xFFEDE9FE),
                borderColor = Color(0xFF7C3AED),
                iconTint = Color(0xFFDC2626),
                isOutlinedWhite = true,
                tag = "tile_dinvishesh"
            ) { onNavigate(AppScreen.DINVISHESH) },
            DashboardTileItem(
                title = "वाढदिवस\n(शिक्षक / विद्यार्थी)",
                icon = Icons.Default.Cake,
                startColor = Color(0xFFFFFBEB),
                endColor = Color(0xFFFEF3C7),
                borderColor = Color(0xFFD97706),
                iconTint = Color(0xFFDB2777),
                isOutlinedWhite = true,
                tag = "tile_birthdays"
            ) { onNavigate(AppScreen.BIRTHDAYS) },
            DashboardTileItem(
                title = "स्वयंचलित सूचना\n(वाढदिवस/दिनविशेष)",
                icon = Icons.Default.NotificationsActive,
                startColor = Color(0xFFFFFBEB),
                endColor = Color(0xFFFEF08A),
                borderColor = Color(0xFFCA8A04),
                iconTint = Color(0xFFD97706),
                badgeCount = notificationBadgeCount.coerceAtLeast(1),
                isOutlinedWhite = true,
                tag = "tile_auto_notifications"
            ) { onNavigate(AppScreen.AUTO_NOTIFICATIONS) }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFCE7F3), Color(0xFFF8FAFC), Color(0xFFE0F2FE))
                )
            ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Exact Top Header + Banner matching the image (NO Login Bar!)
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = profile.schoolName.removePrefix("जिल्हा परिषद मराठी प्राथमिक ").ifBlank { profile.schoolName },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SchoolMaroon,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "UDISE : ${profile.udise}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = SchoolNavy
                        )
                        Text(
                            text = "ता. ${profile.taluka}, जि. ${profile.district} (महाराष्ट्र)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SchoolNavy
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(2.dp, SchoolRoyalBlue),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "शाळा लोगो",
                                tint = Color(0xFFEA580C),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // School Hero Banner + Maroon Pill overlapping bottom
                Box(modifier = Modifier.fillMaxWidth()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .height(148.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_school_hero_banner),
                            contentDescription = "कन्या शाळा सुलतानपूर",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SchoolMaroon,
                        border = BorderStroke(1.5.dp, Color(0xFFFDE68A)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                    ) {
                        Text(
                            text = "शाळा व्यवस्थापन व शैक्षणिक माहिती प्रणाली",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 2. Primary 3x3 Colorful Tile Grid (Exact match to image!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                primaryGrid3x3.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            PastelDashboardTile(
                                item = item,
                                heightDp = 96,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Row 4: 4-Column Quick Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                row4Tiles.forEach { item ->
                    PastelDashboardTile(
                        item = item,
                        heightDp = 92,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Row 5: 4-Column Daily Features Row (Suvichar, Dinvishesh, Birthdays, Auto Notifications!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                row5Tiles.forEach { item ->
                    PastelDashboardTile(
                        item = item,
                        heightDp = 96,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Bottom Decorative Strip matching the image
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFECFCCB),
                border = BorderStroke(1.dp, Color(0xFF84CC16).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📖 मुलगी वाचवा • मुलगी शिकवा",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF14532D)
                    )
                    Text(
                        text = "प्रगत शैक्षणिक महाराष्ट्र ☀️",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF9A3412)
                    )
                }
            }
        }
    }
}

@Composable
private fun PastelDashboardTile(
    item: DashboardTileItem,
    heightDp: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(if (item.isOutlinedWhite) 1.8.dp else 1.dp, item.borderColor),
        shadowElevation = if (item.isOutlinedWhite) 2.dp else 3.dp,
        modifier = modifier
            .height(heightDp.dp)
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (item.isOutlinedWhite) {
                            listOf(Color.White, item.endColor)
                        } else {
                            listOf(item.startColor.copy(alpha = 0.35f), item.endColor.copy(alpha = 0.90f))
                        }
                    )
                )
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (item.isOutlinedWhite) Color.White else Color.White.copy(alpha = 0.88f),
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(if (compact) 36.dp else 44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.iconTint,
                                modifier = Modifier.size(if (compact) 22.dp else 27.dp)
                            )
                        }
                    }

                    if (item.badgeCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFDC2626),
                            modifier = Modifier
                                .offset(x = 5.dp, y = (-5).dp)
                                .size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (item.badgeCount > 9) "9+" else item.badgeCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = item.title,
                    fontSize = if (compact) 10.5.sp else 12.sp,
                    lineHeight = if (compact) 12.5.sp else 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (item.isOutlinedWhite) Color(0xFF1E293B) else Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

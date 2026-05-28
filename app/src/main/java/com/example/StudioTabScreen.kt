package com.example

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import android.content.Intent
import com.example.viewmodel.ThumbnailViewModel
import com.example.viewmodel.GeminiStatus
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.Manifest

// Class representation for local home messaging
data class HomeChatMessage(
    val sender: String,
    val text: String
)

data class PermissionItemInfo(
    val name: String,
    val desc: String,
    val granted: Boolean,
    val onRequest: () -> Unit
)

// Main layout dispatching subcomponents based on selected navigation drawer or active bottom tabs
@Composable
fun StudioTabScreen(
    viewModel: ThumbnailViewModel,
    hasSaved: Boolean,
    activeTab: Int = 0,
    onNavigateToCreate: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDark by viewModel.isDarkMode.collectAsState()

    // Render themed container. Support dark mode default with cyberpunk gradients.
    val darkBg = Color(0xFF0F0C1B)
    val lightBg = Color(0xFFF7F4F9)
    val defaultBg = if (isDark) darkBg else lightBg

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(defaultBg)
    ) {
        when (activeTab) {
            0 -> StudioHomeTab(viewModel, onNavigateToCreate)
            1 -> StudioTemplatesTab(viewModel, onNavigateToCreate)
            2 -> StudioCreateTab(viewModel)
            3 -> StudioAiToolsTab(viewModel)
            4 -> StudioProfileTab(viewModel)
            else -> StudioHomeTab(viewModel, onNavigateToCreate)
        }
    }
}

// ==========================================
// SUB-TAB 0: MODERN MINIMALIST HOME SCREEN
// ==========================================
@Composable
fun StudioHomeTab(viewModel: ThumbnailViewModel, onNavigateToCreate: () -> Unit = {}) {
    val context = LocalContext.current
    val outputPreset by viewModel.outputPreset.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()
    val scope = rememberCoroutineScope()

    val accentGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF8E24AA), Color(0xFF00ACC1)) // Purple and Cyan Accents
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        // Hero Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_create_btn_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentGradient)
                        .clickable {
                            Toast.makeText(context, "Redirecting to Creative Workspace Canvas! 🎨 Ready to design.", Toast.LENGTH_SHORT).show()
                            onNavigateToCreate()
                        }
                        .padding(20.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("VERSION 4.2 Pro 🔥", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Black)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Fast AI Renderer", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Create New Stunning Design",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "One-click auto-resizer for vertical video covers, posts, and thumbnails.",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Open Live Canvas Editor", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Quick Format Preset Toggle
        item {
            Column {
                Text(
                    text = "Select Quick Target Platform Dimensions",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isDark) Color.White else Color.Black,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                val selectColor = if (isDark) Color(0xFF1F1B35) else Color(0xFFECE5F5)
                val platformsList = listOf(
                    Triple("TikTok Video Cover (1080x1920)", "TikTok 9:16", Icons.Default.MusicNote),
                    Triple("YouTube Thumbnail (1280x720)", "YouTube 16:9", Icons.Default.PlayCircle),
                    Triple("Instagram Square Feed (1080x1080)", "Instagram 1:1", Icons.Default.PhotoCamera),
                    Triple("Facebook Post Ad (1200x630)", "Facebook 1.91:1", Icons.Default.Facebook),
                    Triple("LinkedIn Standard Post (1200x628)", "LinkedIn Post", Icons.Default.Work),
                    Triple("X/Twitter Header (1500x500)", "X Banner", Icons.Default.Share)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    platformsList.forEach { (preset, label, icon) ->
                        val isSelected = outputPreset == preset
                        val accentCyan = Color(0xFF00E5FF)
                        val accentPurple = Color(0xFFD500F9)

                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) selectColor else if (isDark) Color(0xFF131124) else Color.White
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                brush = if (isSelected) accentGradient else SolidColor((if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f)))
                            ),
                            modifier = Modifier
                                .clickable {
                                    viewModel.outputPreset.value = preset
                                    viewModel.targetPlatform.value = when {
                                        preset.contains("TikTok") -> "TikTok"
                                        preset.contains("YouTube") -> "YouTube"
                                        preset.contains("Instagram") -> "Instagram"
                                        preset.contains("Facebook") -> "Facebook"
                                        preset.contains("LinkedIn") -> "LinkedIn"
                                        else -> "X/Twitter"
                                    }
                                    Toast.makeText(context, "$label Dimension Activated! ⚡ Go to Create tab to customize.", Toast.LENGTH_SHORT).show()
                                }
                                .width(136.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isSelected) accentCyan else if (isDark) Color.White.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.5f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isSelected) accentPurple else if (isDark) Color.White else Color.Black
                                )
                                Text(
                                    text = preset.substringAfter("(").substringBefore(")"),
                                    fontSize = 9.sp,
                                    color = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Projects Carousel
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Draft Projects",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else Color.Black
                    )
                    Text(
                        text = "History (${if (isDark) 4 else 2})",
                        fontSize = 10.sp,
                        color = Color(0xFF8E24AA),
                        fontWeight = FontWeight.Bold
                    )
                }

                val simulatedDrafts = listOf(
                    "Kathmandu Vlog Cover" to "Sunset background, overlay grid",
                    "Tech Review Unboxing" to "Royal blue style, badge 8K TECH",
                    "Nepal Cup Esports LIVE" to "Dark Velvet canvas, badge LIVE",
                    "Aesthetic Coffee Reel" to "Golden hour filter, 9:16 layout"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    simulatedDrafts.forEach { (title, desc) ->
                        Card(
                            modifier = Modifier.width(170.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) Color(0xFF141125) else Color.White
                            ),
                            border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(86.dp)
                                    .background(
                                        Brush.sweepGradient(
                                            colors = listOf(Color(0xFF8E24AA).copy(alpha = 0.2f), Color(0xFF00ACC1).copy(alpha = 0.2f))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Brush, contentDescription = null, tint = Color(0xFF8E24AA), modifier = Modifier.size(24.dp))
                            }
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isDark) Color.White else Color.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = desc,
                                    fontSize = 9.sp,
                                    color = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.6f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Trending Templates Banner
        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Weekly Trending Templates",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else Color.Black,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                val trendings = listOf(
                    Triple("Cyberpunk Gaming Vibe 🎮", "High contrast neon highlights block style for streaming", "YouTube"),
                    Triple("VLOG: Exploring Nepal Roads ⛰️", "Sunset warm landscape layout with glowing badge labels", "TikTok"),
                    Triple("Minimal Fashion Editorial 👠", "Clean geometry grid setup for professional branding", "Instagram")
                )

                trendings.forEach { (name, details, platform) ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                viewModel.manualTitle.value = name.substringBefore(" 🎮").substringBefore(" ⛰️")
                                viewModel.subtitle.value = "CHAMPIONSHIP MASHUP"
                                viewModel.badgeLabel.value = "HOT 🔥"
                                Toast.makeText(context, "Template context applied. Jumping to Canvas editor!", Toast.LENGTH_SHORT).show()
                                onNavigateToCreate()
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF141125) else Color.White
                        ),
                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF8E24AA).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✨", fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isDark) Color.White else Color.Black
                                )
                                Text(
                                    text = details,
                                    fontSize = 10.sp,
                                    color = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.6f)
                                )
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SUB-TAB 1: PREMIUM TEMPLATES GRID
// ==========================================
@Composable
fun StudioTemplatesTab(viewModel: ThumbnailViewModel, onNavigateToCreate: () -> Unit = {}) {
    val context = LocalContext.current
    val isDark by viewModel.isDarkMode.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf("All") }

    val categories = listOf("All", "Vlogs ⛰️", "Esports 🎮", "Aesthetics 🌸", "Branding 🛍️")

    val allTemplates = listOf(
        // Vlogs
        TemplateItem("NEPAL WILD HUSTLE", "Unseen Pokhara Travel Series", "Vlogs ⛰️", 2, "NEW 📍"),
        TemplateItem("HIMALAYAN TREK", "Annapurna Base Camp Journey", "Vlogs ⛰️", 0, "TRENDING 🚀"),
        TemplateItem("KATHMANDU STREETS", "Local Food Tour & Hidden Gems", "Vlogs ⛰️", 1, "FOOD 🍜"),
        TemplateItem("LAKESIDE CHILL", "Morning Vibes at Phewa Lake", "Vlogs ⛰️", 3, "CALM 🍃"),
        TemplateItem("MOUNTAIN BIKING", "Extreme Trails Over The Hills", "Vlogs ⛰️", 2, "ACTION 🔥"),
        
        // Esports
        TemplateItem("BATTLEGROUND FIGHT", "Kathmandu Major Cup Invitational", "Esports 🎮", 0, "LIVE 🔴"),
        TemplateItem("VALORANT RANKED CUP", "Pro gaming live ranked stream match", "Esports 🎮", 0, "MATCH 👾"),
        TemplateItem("PUBGM HIGHLIGHTS", "Insane Clutches and Snipes", "Esports 🎮", 1, "PRO 👑"),
        TemplateItem("FIFA FINALS", "Local E-Sports Tournament Grand Final", "Esports 🎮", 3, "FINALS 🏆"),
        TemplateItem("FREEFIRE RUSH", "Aggressive Gameplay & Tips", "Esports 🎮", 2, "HOT 🔥"),
        
        // Aesthetics
        TemplateItem("SLOW AFTERNOON TEA", "Golden hour sunset vibes coffee review", "Aesthetics 🌸", 2, "CALM ✨"),
        TemplateItem("MINIMAL STUDY SPACE", "Desk setup and productivity tips", "Aesthetics 🌸", 3, "CLEAN 📓"),
        TemplateItem("MORNING ROUTINE", "Healthy habits for a better day", "Aesthetics 🌸", 2, "VIBE ☕"),
        TemplateItem("VINTAGE FASHION", "Thrifted finds and 90s styles", "Aesthetics 🌸", 0, "RETRO 📼"),
        TemplateItem("NEON CITY NIGHTS", "Cyberpunk themed photography", "Aesthetics 🌸", 1, "DARK 🌃"),
        
        // Branding
        TemplateItem("FESTIVAL COUTURE SPECIAL", "Modern traditional handmade outfit dress", "Branding 🛍️", 1, "50% OFF 🏷️"),
        TemplateItem("SMARTPHONE REVIEW", "Tech Beast review & camera test", "Branding 🛍️", 1, "8K TECH 👑"),
        TemplateItem("STARTUP LAUNCH", "Introducing the next big app", "Branding 🛍️", 3, "SAAS 🚀"),
        TemplateItem("FITNESS MASTERCLASS", "Full body workout program 2026", "Branding 🛍️", 0, "PRO 💪"),
        TemplateItem("LUXURY WATCHES", "Premium collection showcase", "Branding 🛍️", 2, "PREMIUM 💎")
    )

    val filteredTemplates = allTemplates.filter {
        (activeCategory == "All" || it.category == activeCategory) &&
                (it.title.lowercase().contains(searchQuery.lowercase()) || it.subtitle.lowercase().contains(searchQuery.lowercase()))
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // Search & Category Filters
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            placeholder = { Text("Search premium local templates...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp)) },
            shape = RoundedCornerShape(12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                val isActive = activeCategory == cat
                val buttonBg = if (isActive) Color(0xFF8E24AA) else if (isDark) Color(0xFF141125) else Color(0xFFECE5F5)
                val buttonColor = if (isActive) Color.White else if (isDark) Color.White.copy(alpha = 0.7f) else Color.Black

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(buttonBg)
                        .clickable { activeCategory = cat }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Black, color = buttonColor)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Templates Layout List
        if (filteredTemplates.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No matching design templates found under \"$activeCategory\"", color = Color.Gray, fontSize = 12.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredTemplates) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.manualTitle.value = item.title
                                viewModel.subtitle.value = item.subtitle
                                viewModel.badgeLabel.value = item.badge
                                viewModel.canvasBgIndex.value = item.bgIndex
                                
                                // Auto-build canvas elements for advanced canvas
                                val badgeHeight = if (item.badge.isNotEmpty()) 12f else 0f
                                val titleOffset = if (item.badge.isNotEmpty()) badgeHeight + 10f else 0f
                                val subtitleOffset = titleOffset + 40f
                                
                                val initialElements = mutableListOf<com.example.model.CanvasElement>()
                                if (item.badge.isNotEmpty()) {
                                    initialElements.add(com.example.model.CanvasElement.TextElement(text = item.badge.uppercase(), isBadge = true, offset = androidx.compose.ui.geometry.Offset(0f, -60f), zIndex = 2, fontSize = 10f))
                                }
                                initialElements.add(com.example.model.CanvasElement.TextElement(text = item.title, offset = androidx.compose.ui.geometry.Offset(0f, -10f), zIndex = 1, fontSize = 20f, isBold = true))
                                initialElements.add(com.example.model.CanvasElement.TextElement(text = item.subtitle, offset = androidx.compose.ui.geometry.Offset(0f, 30f), zIndex = 0, fontSize = 12f, isBold = false))
                                
                                viewModel.canvasElements.value = initialElements
                                
                                Toast.makeText(context, "Template applied! Workspace configured. 🌸 See Create tab.", Toast.LENGTH_SHORT).show()
                                onNavigateToCreate()
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f))
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .background(
                                        Brush.linearGradient(
                                            when (item.bgIndex) {
                                                0 -> listOf(Color(0xFF8B0000), Color(0xFF2B0000))
                                                1 -> listOf(Color(0xFF002244), Color(0xFF00081C))
                                                2 -> listOf(Color(0xFFFF4E50), Color(0xFFF9D423))
                                                else -> listOf(Color(0xFF1E1428), Color(0xFF09040F))
                                            }
                                        )
                                    )
                                    .padding(14.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.Yellow)
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(item.badge, color = Color.Black, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                    Text(item.subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 9.sp)
                                }
                            }
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Layers, contentDescription = null, tint = Color(0xFF00ACC1), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(item.category, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.LightGray else Color.DarkGray)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Apply Workspace", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF8E24AA))
                                    Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF8E24AA), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class TemplateItem(
    val title: String,
    val subtitle: String,
    val category: String,
    val bgIndex: Int,
    val badge: String
)

// ==========================================
// SUB-TAB 2: HIGH-FIDELITY INTERACTIVE CANVAS EDITOR
// ==========================================
@Composable
fun StudioCreateTab(viewModel: ThumbnailViewModel) {
    val context = LocalContext.current
    val isDark by viewModel.isDarkMode.collectAsState()
    val scope = rememberCoroutineScope()

    // Editor Model States
    val outputPreset by viewModel.outputPreset.collectAsState()
    val bgIndex by viewModel.canvasBgIndex.collectAsState()
    val overlayIndex by viewModel.canvasOverlayIndex.collectAsState()
    val sideAccentIndex by viewModel.canvasSideAccentIndex.collectAsState()
    val fontName by viewModel.canvasFontName.collectAsState()

    var showSafeZones by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0f) }

    // Colors mapping
    val bgBrushes = listOf(
        Brush.verticalGradient(listOf(Color(0xFF8B0000), Color(0xFF2B0000))), // Burgundy Velvet
        Brush.linearGradient(listOf(Color(0xFF002244), Color(0xFF00081C))), // Cobalt Blue Star
        Brush.linearGradient(listOf(Color(0xFFFF4E50), Color(0xFFF9D423))), // Sunset Glow ☀️
        Brush.verticalGradient(listOf(Color(0xFF1E1428), Color(0xFF09040F))) // Obsidian Noir Cyber 💜
    )

    val canvasFont = when (fontName) {
        "Futuristic Tech" -> FontFamily.Monospace
        "Playful Serif" -> FontFamily.Serif
        "Elegant Cursive" -> FontFamily.Cursive
        else -> FontFamily.SansSerif
    }

    // Determine preview aspect ratio based on format preset
    val aspectRatio = when {
        outputPreset.contains("9:16") || outputPreset.contains("1080x1920") -> 9f/16f
        outputPreset.contains("1:1") || outputPreset.contains("200x200") || outputPreset.contains("800x800") || outputPreset.contains("1080x1080") -> 1f
        outputPreset.contains("4:5") || outputPreset.contains("1350") -> 4f/5f
        outputPreset.contains("2.6:1") || outputPreset.contains("820x312") -> 2.6f
        outputPreset.contains("3:1") -> 3f
        else -> 16f/9f // Default Landscape YouTube
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // Platform Label & Size Specs
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1F1B34) else Color(0xFFECE5F5)),
                modifier = Modifier.fillMaxWidth().testTag("format_badge_spec")
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color(0xFF8E24AA))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(outputPreset, fontWeight = FontWeight.Black, fontSize = 12.sp, color = if (isDark) Color.White else Color.Black)
                        Text("Touch and drag visual headings directly inside the Canvas below!", fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }
        }

        // Live Preview Canvas with Drag gesture, Overlays & Transparent Glass Safezones
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio.coerceIn(0.5625f, 3f))
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(listOf(Color(0xFF8E24AA).copy(alpha = 0.5f), Color(0xFF00ACC1).copy(alpha = 0.5f)))
                        ),
                        RoundedCornerShape(18.dp)
                    )
                    .background(bgBrushes[bgIndex])
                    .testTag("preview_interactive_canvas")
            ) {
                // Background Filters
                when (overlayIndex) {
                    1 -> Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.08f))) {
                        Text("✨ Sparkles Overlay active", fontSize = 8.sp, color = Color.White.copy(0.4f), modifier = Modifier.padding(6.dp))
                    }
                    2 -> Box(modifier = Modifier.fillMaxSize().background(Color.Blue.copy(alpha = 0.06f)))
                    3 -> Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF00ACC1).copy(alpha=0.1f), Color.Transparent))))
                    4 -> Box(modifier = Modifier.fillMaxSize().background(Color.Red.copy(alpha = 0.05f)))
                }
                
                // Side accents / decorations
                when (sideAccentIndex) {
                    1 -> { // Tech Lines
                        Box(modifier = Modifier.fillMaxHeight().width(40.dp).align(Alignment.CenterStart).border(1.dp, Color.Cyan).background(Color.Cyan.copy(alpha=0.1f)))
                        Box(modifier = Modifier.fillMaxHeight().width(4.dp).align(Alignment.CenterEnd).background(Color.Cyan))
                    }
                    2 -> { // Cyber Borders
                        Box(modifier = Modifier.fillMaxWidth().height(10.dp).align(Alignment.TopCenter).background(Brush.horizontalGradient(listOf(Color.Magenta, Color.Blue))))
                        Box(modifier = Modifier.fillMaxHeight().width(10.dp).align(Alignment.CenterStart).background(Brush.verticalGradient(listOf(Color.Magenta, Color.Transparent))))
                    }
                    3 -> { // Painted Edge
                        Box(modifier = Modifier.fillMaxHeight().width(20.dp).align(Alignment.CenterEnd).background(Color(0xFFFFA000), shape = RoundedCornerShape(topStart = 40.dp, bottomStart = 40.dp)))
                    }
                }

                com.example.ui.AdvancedCanvasRenderer(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                    onSelectElement = { viewModel.selectedElementId.value = it }
                )

                // Smart Safe Zone Guidelines overlay
                if (showSafeZones) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(BorderStroke(1.5.dp, Color.Red.copy(alpha = 0.6f)), RoundedCornerShape(18.dp))
                    ) {
                        // Header boundary limits
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .background(Color.Red.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("TOP BANNER SAFE ZONE LIMIT 🛑", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        // Bottom constraints
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .align(Alignment.BottomCenter)
                                .background(Color.Red.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("PLATFORM COMMENT DOCK OVERLAY AREA", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            com.example.ui.AdvancedCanvasEditorTools(
                viewModel = viewModel,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            )
        }

        // Toggles & Safety zones Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Safezones Toggle
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = showSafeZones,
                        onCheckedChange = { showSafeZones = it },
                        modifier = Modifier.testTag("safe_zone_toggle_check")
                    )
                    Text(
                        "Show Creator Safe Zone Guides 📐",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else Color.Black
                    )
                }

                // Reset positions / Clear Canvas
                Button(
                    onClick = { viewModel.canvasElements.value = emptyList() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text("Clear Canvas", fontSize = 10.sp, color = if (isDark) Color.White else Color.Black)
                }
            }
        }

        // Font selections and Settings
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Canvas Global Settings", fontSize = 12.sp, fontWeight = FontWeight.Black)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Font selections
                        Box(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                            var showFontMenu by remember { mutableStateOf(false) }
                            Button(
                                onClick = { showFontMenu = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA).copy(0.12f))
                            ) {
                                Text("Font: $fontName", fontSize = 11.sp, color = Color(0xFF8E24AA), fontWeight = FontWeight.Bold)
                            }
                            DropdownMenu(expanded = showFontMenu, onDismissRequest = { showFontMenu = false }) {
                                listOf("Modern Sans", "Futuristic Tech", "Playful Serif", "Elegant Cursive").forEach { variant ->
                                    DropdownMenuItem(
                                        text = { Text(variant) },
                                        onClick = {
                                            viewModel.canvasFontName.value = variant
                                            showFontMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Background gradients and Layout Assistant Panel
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Canvas Backdrop Gradients & Filters", fontSize = 12.sp, fontWeight = FontWeight.Black)

                    // Bg list
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Velvet 🔴", "Cobalt 🔵", "Sunset 💛", "Obsidian 💜").forEachIndexed { index, name ->
                            val isSelected = bgIndex == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFF8E24AA) else if (isDark) Color(0xFF1F1B34) else Color(0xFFECE5F5))
                                    .clickable { viewModel.canvasBgIndex.value = index }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(name, fontSize = 9.sp, fontWeight = FontWeight.Black, color = if (isSelected) Color.White else if (isDark) Color.White else Color.Black)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Atmosphere Lens Filters", fontSize = 11.sp, fontWeight = FontWeight.Bold)

                    // Overlay Filter list
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("None ❌", "Sparkle ✨", "Bokeh 🔵", "Grid 🏁", "Flare ☀️").forEachIndexed { idx, name ->
                            val isSelected = overlayIndex == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFF00ACC1) else if (isDark) Color(0xFF1F1B34) else Color(0xFFECE5F5))
                                    .clickable { viewModel.canvasOverlayIndex.value = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(name, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else if (isDark) Color.White else Color.Black)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Canvas Side Decorations", fontSize = 11.sp, fontWeight = FontWeight.Bold)

                    // Side Accents list
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("None ❌", "Tech 🟦", "Cyber 🟪", "Painted 🟧").forEachIndexed { idx, name ->
                            val isSelected = sideAccentIndex == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFFE91E63) else if (isDark) Color(0xFF1F1B34) else Color(0xFFECE5F5))
                                    .clickable { viewModel.canvasSideAccentIndex.value = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(name, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else if (isDark) Color.White else Color.Black)
                            }
                        }
                    }
                }
            }
        }

        // Smart layout assist & export button trigger
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // AI suggest placements
                    Button(
                        onClick = {
                            viewModel.canvasFontSizeMultiplier.value = 1.2f
                            viewModel.canvasTextShadow.value = true
                            viewModel.canvasBgIndex.value = 2 // Warm sunset
                            viewModel.canvasOverlayIndex.value = 1 // Sparkles
                            Toast.makeText(context, "AI Optimizer applied optimal ratios and contrast presets! 🚀", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1))
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Layout Assist", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }

                    // Export HD/4K Pro
                    Button(
                        onClick = {
                            isExporting = true
                            exportProgress = 0f
                        },
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("export_hd_action_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA))
                    ) {
                        Icon(Icons.Default.DownloadForOffline, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("HD/4K Export", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }

    // Modal Sheet Export HD Simulator
    if (isExporting) {
        LaunchedEffect(isExporting) {
            for (i in 1..10) {
                delay(220)
                exportProgress = i / 10f
            }
            viewModel.saveThumbnailDraft() // Auto save into saves draft vault of ThumbnailViewModel
            delay(100)
            isExporting = false
            Toast.makeText(context, "SUCCESS 🔴 Project exported in UHD Ultra 4K and saved to Drafts Vault! 💮", Toast.LENGTH_LONG).show()
        }

        AlertDialog(
            onDismissRequest = { isExporting = false },
            confirmButton = {},
            title = { Text("Exporting Ultra HD 4K Asset 💎", fontWeight = FontWeight.Black, fontSize = 15.sp) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(10.dp)) {
                    Text("Designing canvas, rendering layers & compressing metadata for social algorithms. ⚡ Powering NepStudio Nepal...", fontSize = 11.sp, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = exportProgress,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF8E24AA)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${(exportProgress * 100).roundToInt()}% processed", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF8E24AA))
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = if (isDark) Color(0xFF1F1B34) else Color.White
        )
    }
}

// ==========================================
// SUB-TAB 3: AI CO-PILOT ASSISTANT (GEMINI INTEGRATED)
// ==========================================
@Composable
fun StudioAiToolsTab(viewModel: ThumbnailViewModel) {
    val context = LocalContext.current
    val isDark by viewModel.isDarkMode.collectAsState()
    val scope = rememberCoroutineScope()

    var activeAiIndex by remember { mutableStateOf(0) } // 0: Content Engine, 1: Prompt Compiler
    val contentTypesList = listOf(
        "YouTube Video Script / Ideas",
        "Facebook Social Status Campaign",
        "Instagram Reels Outline & Hook",
        "TikTok Caption and Tag Package",
        "LinkedIn Professional Brand Post"
    )

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // Toggle tabs
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("AI Copywriter Generator 🤖", "HD Canvas Prompt Compiler 🎨").forEachIndexed { idx, name ->
                val isActive = activeAiIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isActive) Color(0xFF8E24AA) else if (isDark) Color(0xFF141125) else Color(0xFFECE5F5))
                        .clickable { activeAiIndex = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(name, fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (isActive) Color.White else if (isDark) Color.White else Color.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (activeAiIndex == 0) {
            // Screen 1: Real AI Content generator
            val currentTitle by viewModel.songTitleInput.collectAsState()
            val currentMood by viewModel.songMoodInput.collectAsState()
            val contentChoice by viewModel.selectedContentType.collectAsState()
            val geminiResult by viewModel.geminiStatus.collectAsState()

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Selector
                item {
                    Column {
                        Text("Selelct Content Format Output:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        var showDropMenu by remember { mutableStateOf(false) }
                        Button(
                            onClick = { showDropMenu = true },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1).copy(0.1f))
                        ) {
                            Text(contentChoice, fontSize = 11.sp, color = Color(0xFF00ACC1), fontWeight = FontWeight.Black)
                        }
                        DropdownMenu(expanded = showDropMenu, onDismissRequest = { showDropMenu = false }) {
                            contentTypesList.forEach { variant ->
                                DropdownMenuItem(
                                    text = { Text(variant) },
                                    onClick = {
                                        viewModel.selectedContentType.value = variant
                                        showDropMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Title & Mood Fields
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = currentTitle,
                            onValueChange = { viewModel.songTitleInput.value = it },
                            label = { Text("Core Topic / Song / Project Title", fontSize = 11.sp) },
                            placeholder = { Text("e.g. Pokhara Motorcycle travel block", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = currentMood,
                            onValueChange = { viewModel.songMoodInput.value = it },
                            label = { Text("Desired Tone / Brand Vibe", fontSize = 11.sp) },
                            placeholder = { Text("e.g. Cinematic, informative, fast-pace", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Button(
                            onClick = {
                                viewModel.generateThumbnailAssets() // Calls real Gemini flow inside ViewModel
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA))
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Query AI Copilot Creator", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // Real Gemini output response mapping
                item {
                    when (val status = geminiResult) {
                        is GeminiStatus.Idle -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("AI Copilot Workspace Idle 🤖", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text("Enter your topic above and hit Query AI to trigger generation. Perfect optimization results.", fontSize = 10.sp, color = Color.Gray, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        is GeminiStatus.Loading -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1F1B34) else Color(0xFFECE5F5))
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF8E24AA))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Gemini AI is crafting copy campaign suggestions & visual prompts... 💡", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        is GeminiStatus.Success -> {
                            val data = status.result
                            val clipboard = LocalClipboardManager.current
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                                border = BorderStroke(1.dp, Color(0xFF8E24AA).copy(0.3f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("SUCCESS: Brand Campaign Package 💎 Ready", fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFF00ACC1))
                                        Button(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(data.description + "\n" + data.tags))
                                                Toast.makeText(context, "Copied campaign text details to clipboard! 📋", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray.copy(alpha = 0.2f)),
                                            contentPadding = PaddingValues(horizontal = 6.dp)
                                        ) {
                                            Text("Copy All", fontSize = 9.sp, color = if (isDark) Color.White else Color.Black)
                                        }
                                    }

                                    // Display titlesuggests
                                    Text("On-screen Graphics Title Suggestion:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    data.titles.forEach { title ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.Gray.copy(alpha = 0.1f))
                                                .clickable {
                                                    viewModel.manualTitle.value = title
                                                    Toast.makeText(context, "Applied to Live Canvas: $title 🚀", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowRight, null, tint = Color(0xFF8E24AA), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color.Black)
                                        }
                                    }

                                    Text("Copilot Caption & Campaign Outline Body:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Gray.copy(0.08f))
                                            .padding(10.dp)
                                    ) {
                                        Text(data.description, fontSize = 10.sp, color = if (isDark) Color.LightGray else Color.DarkGray)
                                    }

                                    Text("Tags & Search Keywords SEO:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(data.tags, fontSize = 9.sp, color = Color(0xFF00ACC1), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        is GeminiStatus.Error -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = status.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(12.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Screen 2: Prompt Compiler
            val compiledStr by viewModel.compiledPrompt.collectAsState()
            val outfitStyle by viewModel.sareeStyle.collectAsState()
            val outfitColor by viewModel.sareeColor.collectAsState()
            val accentDetails by viewModel.manOutfit.collectAsState()
            val backdropsVibe by viewModel.bgStyle.collectAsState()
            val moodFilter by viewModel.mood.collectAsState()

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("HD Generative Image Prompt setup helper", fontSize = 11.sp, fontWeight = FontWeight.Bold)

                        OutlinedTextField(
                            value = outfitStyle,
                            onValueChange = {
                                viewModel.sareeStyle.value = it
                                viewModel.compilePrompt()
                            },
                            label = { Text("Main subject description / outfits", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = outfitColor,
                            onValueChange = {
                                viewModel.sareeColor.value = it
                                viewModel.compilePrompt()
                            },
                            label = { Text("Color schemes & highlights", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = accentDetails,
                            onValueChange = {
                                viewModel.manOutfit.value = it
                                viewModel.compilePrompt()
                            },
                            label = { Text("Accessories & design accents props", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = backdropsVibe,
                            onValueChange = {
                                viewModel.bgStyle.value = it
                                viewModel.compilePrompt()
                            },
                            label = { Text("Scenic background backdrop", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = moodFilter,
                            onValueChange = {
                                viewModel.mood.value = it
                                viewModel.compilePrompt()
                            },
                            label = { Text("Rim glows & custom lens flare contrast", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                // Compiled prompt asset
                item {
                    val clipboard = LocalClipboardManager.current
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141125)),
                        border = BorderStroke(1.dp, Color(0xFF00ACC1).copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Compiled Graphic AI Prompts:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00ACC1))
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(compiledStr))
                                        Toast.makeText(context, "Copied compiled image prompt! 💮 Ready to use in Midjourney/DallE.", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1)),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("Copy Prompt", fontSize = 10.sp, color = Color.White)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.3f))
                                    .padding(8.dp)
                            ) {
                                Text(compiledStr, fontSize = 9.sp, color = Color.LightGray)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SUB-TAB 4: CREATOR GROWTH PROFILE & GROWTH HUB
// ==========================================
@Composable
fun StudioProfileTab(viewModel: ThumbnailViewModel) {
    val context = LocalContext.current
    val isDark by viewModel.isDarkMode.collectAsState()
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember { mutableStateOf(false) }
    var hasLocationPermission by remember { mutableStateOf(false) }
    var hasMicPermission by remember { mutableStateOf(false) }
    var hasContactsPermission by remember { mutableStateOf(false) }
    var hasGalleryPermission by remember { mutableStateOf(false) }

    fun checkAllPermissions() {
        hasCameraPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        hasContactsPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        
        hasGalleryPermission = if (android.os.Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    LaunchedEffect(Unit) {
        checkAllPermissions()
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        checkAllPermissions()
        val allGranted = results.values.all { it }
        if (allGranted) {
            Toast.makeText(context, "Hardware optimized and permissions configured! 🚀💯", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Some permissions were updated. Optimize anytime!", Toast.LENGTH_SHORT).show()
        }
    }

    val userName = viewModel.loggedInUser.collectAsState().value?.fullName ?: "NepStudio Pro Creator"
    val userEmail = viewModel.loggedInUser.collectAsState().value?.email ?: "udayarajkhanal21@gmail.com"

    var simulatedViews by remember { mutableStateOf(128450L) }
    var simulatedLikes by remember { mutableStateOf(34900L) }
    var scaleCount by remember { mutableStateOf(1) }
    
    val prefs = context.getSharedPreferences("nepstudio_socials", android.content.Context.MODE_PRIVATE)
    var ytLink by remember { mutableStateOf(prefs.getString("yt", "") ?: "") }
    var fbLink by remember { mutableStateOf(prefs.getString("fb", "") ?: "") }
    var igLink by remember { mutableStateOf(prefs.getString("ig", "") ?: "") }
    var ttLink by remember { mutableStateOf(prefs.getString("tt", "") ?: "") }
    
    fun saveLinks() {
        prefs.edit().putString("yt", ytLink).putString("fb", fbLink).putString("ig", igLink).putString("tt", ttLink).apply()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Creator Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(Color(0xFF8E24AA), Color(0xFF00ACC1))))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF8E24AA), Color(0xFF00ACC1)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(userName.firstOrNull()?.toString() ?: "U", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(userName, fontWeight = FontWeight.Black, fontSize = 15.sp, color = if (isDark) Color.White else Color.Black)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.Verified, contentDescription = "Verified Creator", tint = Color(0xFF00ACC1), modifier = Modifier.size(16.dp))
                        }
                        Text(userEmail, fontSize = 11.sp, color = Color.Gray)
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF8E24AA).copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("PRO MASTER ACCOUNT 💎", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF8E24AA))
                        }
                    }
                }
            }
        }

        // Live stats growth simulator
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Nepal Channels Growth Insights", fontSize = 12.sp, fontWeight = FontWeight.Black)
                            Text("Simulate live algorithmic push impact on impressions", fontSize = 9.sp, color = Color.Gray)
                        }

                        Button(
                            onClick = {
                                simulatedViews += (Math.random() * 450 + 200).toLong()
                                simulatedLikes += (Math.random() * 110 + 40).toLong()
                                scaleCount += 1
                                Toast.makeText(context, "Nepal Algorithm simulation updated impressions! 🚀", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1))
                        ) {
                            Text("Boost 🚀", fontSize = 10.sp, color = Color.White)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Stat 1
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1F1B34) else Color(0xFFECE5F5))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("PROJ. IMPRESSIONS", fontSize = 8.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                Text("$simulatedViews", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF8E24AA))
                            }
                        }

                        // Stat 2
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1F1B34) else Color(0xFFECE5F5))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("ENGAGEMENT LIKES", fontSize = 8.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                Text("$simulatedLikes", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF00ACC1))
                            }
                        }
                    }
                }
            }
        }

        // Creator resources list checklist
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Creator Pro Toolkit Resources", fontSize = 12.sp, fontWeight = FontWeight.Black)

                    val toolkits = listOf(
                        "UHD 4K Export Module Enabled (Free for Nepal creators)" to true,
                        "Safe Zone boundary limit overlay indicators configured" to true,
                        "Interactive multi-format sizing ratios compiler" to true,
                        "Gemini AI Copywriting statuses & keywords engine active" to true
                    )

                    toolkits.forEach { (label, done) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (done) Color(0xFF00ACC1) else Color.Gray,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, fontSize = 11.sp, color = if (isDark) Color.White else Color.Black)
                        }
                    }
                }
            }
        }

        // Mobile System & Hardware Permissions Optimizer Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Mobile Hardware & System Permissions Optimizer 📱🛠️", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF00ACC1))
                    Text("Allow access to hardware features to enable camera captures, voice commands, and direct templates export to photo gallery.", fontSize = 10.sp, color = Color.Gray)

                    val permissionItems = listOf(
                        com.example.PermissionItemInfo(
                            name = "Location Access 📍",
                            desc = "For geo-tagging and localized design campaigns",
                            granted = hasLocationPermission,
                            onRequest = {
                                requestPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        ),
                        com.example.PermissionItemInfo(
                            name = "Photo Gallery / Storage 🖼️",
                            desc = "To import photos and save exported Ultra-HD designs",
                            granted = hasGalleryPermission,
                            onRequest = {
                                val galleryPerms = if (android.os.Build.VERSION.SDK_INT >= 33) {
                                    arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
                                } else {
                                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                                }
                                requestPermissionLauncher.launch(galleryPerms)
                            }
                        ),
                        com.example.PermissionItemInfo(
                            name = "Contacts & Phone Info 📞",
                            desc = "To share creations and invite direct collaborators",
                            granted = hasContactsPermission,
                            onRequest = {
                                requestPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CONTACTS,
                                        Manifest.permission.READ_PHONE_STATE
                                    )
                                )
                            }
                        ),
                        com.example.PermissionItemInfo(
                            name = "Microphone (Mic) 🎙️",
                            desc = "For AI voice commands and speech overlays",
                            granted = hasMicPermission,
                            onRequest = {
                                requestPermissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            }
                        ),
                        com.example.PermissionItemInfo(
                            name = "Camera 📷",
                            desc = "To trigger direct snaps into background layout layers",
                            granted = hasCameraPermission,
                            onRequest = {
                                requestPermissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                            }
                        )
                    )

                    permissionItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDark) Color(0xFF1F1B34).copy(0.4f) else Color(0xFFF1EEF5))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color.Black)
                                Text(item.desc, fontSize = 8.5.sp, color = Color.Gray)
                            }
                            
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (item.granted) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(100))
                                            .background(Color(0xFF00ACC1).copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Granted ✅", fontSize = 9.sp, color = Color(0xFF00ACC1), fontWeight = FontWeight.Black)
                                    }
                                } else {
                                    Button(
                                        onClick = item.onRequest,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Text("Allow ⚠️", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = {
                            val allList = mutableListOf<String>()
                            allList.add(Manifest.permission.CAMERA)
                            allList.add(Manifest.permission.ACCESS_FINE_LOCATION)
                            allList.add(Manifest.permission.ACCESS_COARSE_LOCATION)
                            allList.add(Manifest.permission.RECORD_AUDIO)
                            allList.add(Manifest.permission.READ_CONTACTS)
                            allList.add(Manifest.permission.READ_PHONE_STATE)
                            if (android.os.Build.VERSION.SDK_INT >= 33) {
                                allList.add(Manifest.permission.READ_MEDIA_IMAGES)
                            } else {
                                allList.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                            }
                            requestPermissionLauncher.launch(allList.toTypedArray())
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1))
                    ) {
                        Text("Optimize & Enable All Hardware Features 🚀", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.1f))
                            .padding(vertical = 4.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0xFF231B39) else Color(0xFFF1EEF5))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "💡 Manage App Permissions Anytime / अनुमति व्यवस्थापन गर्नुहोस्",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color.White else Color.Black
                        )
                        Text(
                            text = "अनुमति (permission) बन्द वा चालू गर्न मोबाइलको settings मा गएर सजिलै परिवर्तन गर्न सक्नुहुन्छ।",
                            fontSize = 9.5.sp,
                            color = Color.LightGray
                        )
                        Text(
                            text = "To grant or revoke permissions manually: Go to Phone Settings -> Apps -> NepStudio -> Permissions.",
                            fontSize = 9.sp,
                            color = Color.Gray
                        )
                        
                        Button(
                            onClick = {
                                try {
                                    val intent = android.content.Intent(
                                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.fromParts("package", context.packageName, null)
                                    ).apply {
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                    Toast.makeText(context, "Opening mobile settings... Goto Permissions!", Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not open settings, please open manually.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA)),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings Icon",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("🔧 OPEN SYSTEM SETTINGS / मोबाइल सेटिङ खोल्नुहोस्", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }
            }
        }

        // Social Media Manager & Share
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("My Social Connect Links 🔗", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Text("Add your channel links below to share your unified creator profile.", fontSize = 9.sp, color = Color.Gray)
                    
                    androidx.compose.material3.OutlinedTextField(value = ytLink, onValueChange = { ytLink = it; saveLinks() }, placeholder = { Text("YouTube URL", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth().height(48.dp), singleLine = true, textStyle = TextStyle(fontSize = 12.sp))
                    androidx.compose.material3.OutlinedTextField(value = fbLink, onValueChange = { fbLink = it; saveLinks() }, placeholder = { Text("Facebook URL", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth().height(48.dp), singleLine = true, textStyle = TextStyle(fontSize = 12.sp))
                    androidx.compose.material3.OutlinedTextField(value = igLink, onValueChange = { igLink = it; saveLinks() }, placeholder = { Text("Instagram URL", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth().height(48.dp), singleLine = true, textStyle = TextStyle(fontSize = 12.sp))
                    androidx.compose.material3.OutlinedTextField(value = ttLink, onValueChange = { ttLink = it; saveLinks() }, placeholder = { Text("TikTok URL", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth().height(48.dp), singleLine = true, textStyle = TextStyle(fontSize = 12.sp))

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            var shareText = "🌟 Support my content journey on NepStudio! 🌟\n\nHey friends! Please show some love—make sure to Like, Comment, Share, and Subscribe/Follow me on my platforms!\n"
                            if (ytLink.isNotEmpty()) shareText += "\n📺 YouTube: $ytLink (▶️ Subscribe & Like my videos)"
                            if (fbLink.isNotEmpty()) shareText += "\n📘 Facebook: $fbLink (👍 Follow & Share my page)"
                            if (igLink.isNotEmpty()) shareText += "\n📸 Instagram: $igLink (❤️ Follow for updates & engage)"
                            if (ttLink.isNotEmpty()) shareText += "\n🎵 TikTok: $ttLink (✨ Follow for short clips)"
                            shareText += "\n\n#Creator #NepStudio #FollowMe"

                            val sendIntent: Intent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share Profile via")
                            context.startActivity(shareIntent)
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA))
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Complete Profile", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Signout info
        item {
            var inputPinText by remember { mutableStateOf("") }
            val sharedPrefs = remember { context.getSharedPreferences("nepstudio_auth_config", android.content.Context.MODE_PRIVATE) }
            var currentSavedPin by remember { mutableStateOf(sharedPrefs.getString("secure_pin", "1234") ?: "1234") }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("🔒 Biometric & PIN Lock Setup / सुरक्षा सेटिङ", fontSize = 12.sp, fontWeight = FontWeight.Black, color = if (isDark) Color.White else Color.Black)
                            Text("Setup quick Face Scan, Fingerprint and 4-Digit PIN bypasses", fontSize = 9.sp, color = Color.Gray)
                        }
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Security Status",
                            tint = Color(0xFF00ACC1),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // PIN Info Display
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF1F1B34).copy(0.4f) else Color(0xFFF1EEF5))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Current Security PIN Code", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color.Black)
                            Text("Use this code on the lock screen to instantly log in", fontSize = 8.5.sp, color = Color.Gray)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF00ACC1).copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(currentSavedPin, fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF00ACC1))
                        }
                    }

                    // Change PIN Form
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = inputPinText,
                            onValueChange = { 
                                if (it.length <= 4 && it.all { char -> char.isDigit() }) {
                                    inputPinText = it
                                }
                            },
                            placeholder = { Text("New 4-Digit PIN", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 12.sp),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                            )
                        )

                        Button(
                            onClick = {
                                if (inputPinText.length == 4) {
                                    sharedPrefs.edit().putString("secure_pin", inputPinText).apply()
                                    currentSavedPin = inputPinText
                                    inputPinText = ""
                                    Toast.makeText(context, "New Security PIN successfully saved! 🔒✅", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "PIN must be exactly 4 digits! ⚠️", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1)),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Text("Save PIN", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "🔒 Test Lock Feature / सुरक्षा जाँच गर्नुहोस्",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else Color.Black
                    )
                    Text(
                        text = "तपाईंको नयाँ सुरक्षा सुविधाहरू (Fingerprint, Face scan, PIN) परीक्षण गर्न 'Lock Session' थिच्नुहोस्।",
                        fontSize = 9.sp,
                        color = Color.Gray
                    )

                    Button(
                        onClick = {
                            viewModel.logoutUser()
                            Toast.makeText(context, "Session locked! Verify with your PIN or Biometrics. 🔒", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock Icon",
                            tint = Color.Red,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("LOCK SESSION NOW / लक गर्नुहोस्", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    viewModel.logoutUser()
                    Toast.makeText(context, "Logged out of NepStudio!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.15f))
            ) {
                Text("Logout Creator ID", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

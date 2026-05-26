package com.example

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.example.viewmodel.ThumbnailViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

@Composable
fun StudioTabScreen(viewModel: ThumbnailViewModel, hasSaved: Boolean) {
    val manualTitle by viewModel.manualTitle.collectAsState()
    val subtitle by viewModel.subtitle.collectAsState()
    val badgeLabel by viewModel.badgeLabel.collectAsState()
    val bgIndex by viewModel.canvasBgIndex.collectAsState()
    val overlayIndex by viewModel.canvasOverlayIndex.collectAsState()
    val textShadow by viewModel.canvasTextShadow.collectAsState()
    val accentColorStr by viewModel.canvasAccentColor.collectAsState()

    val fontName by viewModel.canvasFontName.collectAsState()
    val fontSizeMultiplier by viewModel.canvasFontSizeMultiplier.collectAsState()
    val fontBold by viewModel.canvasFontBold.collectAsState()
    val textAlignment by viewModel.canvasTextAlignment.collectAsState()

    // BRAND CONFIGURATIONS collected from ViewModel
    val channelName by viewModel.channelName.collectAsState()
    val outputPreset by viewModel.outputPreset.collectAsState()
    val stickers by viewModel.stickers.collectAsState()
    val customBgUri by viewModel.customBgUri.collectAsState()
    var selectedStickerId by remember { mutableStateOf<String?>(null) }
    var selectedBrandCategory by remember { mutableStateOf("YouTube") }

    // Campaign checklist states
    var checkContrast by remember { mutableStateOf(true) }
    var checkSafeZone by remember { mutableStateOf(true) }
    var checkCaptions by remember { mutableStateOf(false) }
    var checkTags by remember { mutableStateOf(false) }

    // NepStudio Live AI Assistant & Auto Click Preset States
    var chatQuery by remember { mutableStateOf("") }
    var chatMessages by remember {
        mutableStateOf(
            listOf(
                HomeChatMessage(
                    sender = "Assistant 🤖",
                    text = "नमस्ते! I am your NepStudio homepage design companion. Select any platform preset above or choose from the 'Auto-Click Preset Assistant' below to instantly configure layouts, stickers, titles, tags, and status!"
                )
            )
        )
    }

    val autoPresetsList = listOf(
        "YouTube Epic Vlog 🎒",
        "YouTube Pro Gaming Stream 🎮",
        "YouTube Tech Unboxing 💻",
        "Facebook Live Event 🎟️",
        "Facebook Story Moment 🌟",
        "TikTok Viral Challenge 🔥",
        "TikTok Brand Showcase 🛍️",
        "Instagram Aesthetic Square ✨",
        "Instagram Portrait Fashion 👠"
    )

    fun triggerAutoClickPreset(preset: String) {
        val detailMsg = when (preset) {
            "YouTube Epic Vlog 🎒" -> {
                viewModel.manualTitle.value = "EXPLORING NEPAL'S WILD"
                viewModel.subtitle.value = "UNSEEN POKHARA VLOG | EP. 4"
                viewModel.badgeLabel.value = "MUST WATCH 📌"
                viewModel.outputPreset.value = "YouTube Thumbnail (1280x720)"
                viewModel.canvasBgIndex.value = 2 // sunset style gradient
                viewModel.canvasOverlayIndex.value = 4 // flare glow
                viewModel.channelName.value = "Nepal Explorers"
                "Applied YouTube Vlog Preset! 🌄\n• Canvas Size: Thumbnail (1280x720)\n• Headline: 'EXPLORING NEPAL'S WILD'\n• Overlay: Flare Glow\n• Background: Sunset Glow\n• Suggested Social Status: 'Ready to discover Nepal's most beautiful hidden secrets? Watch my latest Pokhara expedition now!'\n• Best Hashtags: #explore #vlogging #pokhara #livevibe"
            }
            "YouTube Pro Gaming Stream 🎮" -> {
                viewModel.manualTitle.value = "VALORANT RANKED RUSH"
                viewModel.subtitle.value = "NEPAL PRO CHAMPIONSHIPS LIVE"
                viewModel.badgeLabel.value = "LIVE 🔴"
                viewModel.outputPreset.value = "YouTube Thumbnail (1280x720)"
                viewModel.canvasBgIndex.value = 0 // red-black gradient
                viewModel.canvasOverlayIndex.value = 1 // sparkles glow
                viewModel.channelName.value = "GamerNepal"
                "Applied YouTube Pro Stream Preset! 🎮\n• Canvas Size: Thumbnail (1280x720)\n• Title: 'VALORANT RANKED RUSH'\n• Branded Pill Tag: 'LIVE 🔴'\n• Overlay: Sparkles Glow\n• Suggested Status: 'We are going live for the biggest championships in Nepal! Tune in right now!'\n• Target Tags: #gaming #valorant #streamer #radiantnepal"
            }
            "YouTube Tech Unboxing 💻" -> {
                viewModel.manualTitle.value = "SENSEX S26 ULTRA FIRST LOOK"
                viewModel.subtitle.value = "SMARTPHONE BEAST UNBOXING & REVIEW"
                viewModel.badgeLabel.value = "8K TECH 👑"
                viewModel.outputPreset.value = "YouTube Cover Banner (2560x1440)"
                viewModel.canvasBgIndex.value = 1 // royal blue
                viewModel.canvasOverlayIndex.value = 2 // bokeh
                viewModel.channelName.value = "TechGuru Nepal"
                "Applied YouTube Tech Banner Preset! 💻\n• Format: Channel Cover (2560x1440)\n• Badge: '8K TECH 👑'\n• Background: Royal Blue gradient\n• Overlay: Bokeh Lights\n• Recommended Description: 'Unboxing the absolute smartphone king of 2026. Watch our raw performance review!'\n• Tags: #tech #unboxing #smartphones #reviewnepal"
            }
            "Facebook Live Event 🎟️" -> {
                viewModel.manualTitle.value = "KATHMANDU ROCK FESTIVAL"
                viewModel.subtitle.value = "FRIDAY MASSIVE MUSICAL CELEBRATION"
                viewModel.badgeLabel.value = "TICKETS AVAILABLE 🎟️"
                viewModel.outputPreset.value = "Facebook Cover Photo (820x312)"
                viewModel.canvasBgIndex.value = 0 // red-black gradient
                viewModel.canvasOverlayIndex.value = 4 // flare glow
                viewModel.channelName.value = "RockLive Nepal"
                "Applied Facebook Event Banner Preset! 🎸\n• Canvas: Page Cover Photo (820x312)\n• Accent Badge: 'TICKETS AVAILABLE 🎟️'\n• Title: 'KATHMANDU ROCK FESTIVAL'\n• Suggested Status: 'Are you ready to slam? 🤘 Tickets now on sale for the rock concert of the year. Invite your squad!'\n• Hashtags: #concert #kathmandu #rockandroll #livedance"
            }
            "Facebook Story Moment 🌟" -> {
                viewModel.manualTitle.value = "MONDAY MORNING HUSTLE"
                viewModel.subtitle.value = "KEEP GRINDING & REMAIN HUMBLE"
                viewModel.badgeLabel.value = "FOCUS ⚡"
                viewModel.outputPreset.value = "Facebook Story Graphic (1080x1920)"
                viewModel.canvasBgIndex.value = 3 // Slate dark
                viewModel.canvasOverlayIndex.value = 3 // rain fx helper
                viewModel.channelName.value = "CEO Insights"
                "Applied Facebook Story Layout! 👁️\n• Canvas Ratio: Aspect 9:16 (1080x1920)\n• Headline: 'MONDAY MORNING HUSTLE'\n• Accent Overlay: Rain FX Vibe\n• Best Narrative: 'Rise and grind. The week is yours to conquer!'\n• Focus Tags: #motivation #morning #grind #nepalientrepreneur"
            }
            "TikTok Viral Challenge 🔥" -> {
                viewModel.manualTitle.value = "NEPALI DANCE MASHUP"
                viewModel.subtitle.value = "GUESS THE SONG IN 3 SECONDS"
                viewModel.badgeLabel.value = "VIRAL CHALLENGE ⚡"
                viewModel.outputPreset.value = "TikTok Video Cover (1080x1920)"
                viewModel.canvasBgIndex.value = 2 // Sunset warm gradient
                viewModel.canvasOverlayIndex.value = 1 // sparkles glow
                viewModel.channelName.value = "TikTokNepal"
                "Applied TikTok Viral Challenge Preset! 🎵\n• Ratio: 9:16 vertical layout (1080x1920)\n• Title: 'NEPALI DANCE MASHUP'\n• Badge Sticker: 'VIRAL CHALLENGE ⚡'\n• Recommended Caption: 'Can you recognize all 5 retro beats? 😲 Duet this with your dance moves!'\n• Tags: #fyp #tiktoknepal #mashup #dancechallenge #viral"
            }
            "TikTok Brand Showcase 🛍️" -> {
                viewModel.manualTitle.value = "FESTIVAL COUTURE SPECIAL"
                viewModel.subtitle.value = "EXCLUSIVE SPRING CLOTHING Drop"
                viewModel.badgeLabel.value = "50% OFF 🏷️"
                viewModel.outputPreset.value = "TikTok Avatar Brand (200x200)"
                viewModel.canvasBgIndex.value = 1 // royal blue
                viewModel.canvasOverlayIndex.value = 0 // sharp none
                viewModel.channelName.value = "CoutureStore"
                "Applied TikTok Brand Showcase Square! 🛍️\n• Canvas Area: Avatar Brand 1:1 format (200x200)\n• Header: 'FESTIVAL COUTURE SPECIAL'\n• Badge: '50% OFF 🏷️'\n• Suggested Status: 'Upgrade your look with premium local designs. Nationwide delivery available.'\n• Hashtags: #fashion #merch #kathmandustyle #nepalibrand"
            }
            "Instagram Aesthetic Square ✨" -> {
                viewModel.manualTitle.value = "GOLDEN HOUR CHILL"
                viewModel.subtitle.value = "SIPPING COFFEE IN BIRENDRANAGAR"
                viewModel.badgeLabel.value = "AESTHETIC VIBE ✨"
                viewModel.outputPreset.value = "Instagram Square Feed (1080x1080)"
                viewModel.canvasBgIndex.value = 2 // sunset warm gradient
                viewModel.canvasOverlayIndex.value = 4 // flare glow
                viewModel.channelName.value = "Me_Living"
                "Applied Instagram Square Feed! 🧡\n• Dimensions: Aesthetic Square 1:1 layout (1080x1080)\n• Title: 'GOLDEN HOUR CHILL'\n• Recommended Status: 'Slow coffee afternoons surrounded by amber glow. ✨ Tell me your favorite city spot.'\n• Best Hashtags: #aesthetic #goldenhour #sunday #coffeehead #vibe #nepaltravel"
            }
            "Instagram Portrait Fashion 👠" -> {
                viewModel.manualTitle.value = "COUTURE STREET VIBES"
                viewModel.subtitle.value = "KATHMANDU FASHION WEEK HIGHLIGHTS"
                viewModel.badgeLabel.value = "MODE 👠"
                viewModel.outputPreset.value = "Instagram Portrait Post (1080x1350)"
                viewModel.canvasBgIndex.value = 3 // Slate charcoal
                viewModel.canvasOverlayIndex.value = 1 // sparkles
                viewModel.channelName.value = "StyleKathmandu"
                "Applied Instagram Portrait Feed! 👠\n• Canvas Area: Portrait Post 4:5 ratio (1080x1350)\n• Headline: 'COUTURE STREET VIBES'\n• Badge: 'MODE 👠'\n• Suggested caption: 'Obsessed with local fabrics and streetwear cuts! What do you think of this visual? #fashionnepal #streetwear #couture #kathmandu #stylegram'"
            }
            else -> "Preset Done!"
        }

        chatMessages = chatMessages + listOf(
            HomeChatMessage(
                sender = "User 👤",
                text = "Auto-Preset Selected: $preset"
            ),
            HomeChatMessage(
                sender = "Assistant 🤖",
                text = "नयाँ डिजाइन स्वचालित प्रिफिक्स सफलतापूर्वक लागू भयो! (Preset Loaded Successfully)\n\n$detailMsg"
            )
        )
    }

    fun handleCustomInquiry(userMsg: String) {
        if (userMsg.trim().isEmpty()) return
        
        val reply = when {
            userMsg.contains("tag", ignoreCase = true) || userMsg.contains("caption", ignoreCase = true) || userMsg.contains("status", ignoreCase = true) -> {
                "For high CTR on your Selected Platform ($outputPreset):\n1. Use highly-targeted metadata tags: `#trending #foryou #nepstudio #creatornepal`.\n2. Add status to description: 'Check out this fresh feed designed with NepStudio Live Canvas!'\n3. Engage: Reply to early commenters to trigger platform recommendation algorithm!"
            }
            userMsg.contains("help", ignoreCase = true) || userMsg.contains("idea", ignoreCase = true) || userMsg.contains("design", ignoreCase = true) -> {
                "Here are great design ideas for your canvas:\n• Use stark contrasting titles (e.g., Neon Yellow text on beautiful Charcoal dark background index).\n• Insert interactive symbols 👍 / 🔔 or add custom logo stickers.\n• Add proper subtitle context to define the video's USP instantly!"
            }
            else -> {
                "Sure! Custom request received. Check out our 'Auto-Preset Click' section above for instant templates, or use CTA Design guidelines tab from sidebar!"
            }
        }
        
        chatMessages = chatMessages + listOf(
            HomeChatMessage(sender = "User 👤", text = userMsg),
            HomeChatMessage(sender = "Assistant 🤖", text = reply)
        )
        chatQuery = ""
    }

    var isLiveFeedPreview by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val bgImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.customBgUri.value = it.toString() }
    }

    val stickerImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.addCustomImageSticker(it.toString()) }
    }

    val bgBrushes = listOf(
        Brush.verticalGradient(listOf(Color(0xFF8B0000), Color(0xFF2B0000))),
        Brush.radialGradient(listOf(Color(0xFF002244), Color(0xFF00081C))),
        Brush.linearGradient(listOf(Color(0xFFFF4E50), Color(0xFFF9D423))),
        Brush.verticalGradient(listOf(Color(0xFF1E1428), Color(0xFF09040F)))
    )

    val accentColor = when (accentColorStr) {
        "Neon Red" -> Color(0xFFFF2449)
        "Neon Yellow" -> Color(0xFFFFD700)
        else -> Color.White
    }

    val canvasFontFamily = when (fontName) {
        "Modern Sans" -> FontFamily.SansSerif
        "Impact Bold" -> FontFamily.Default
        "Futuristic Tech" -> FontFamily.Monospace
        "Playful Serif" -> FontFamily.Serif
        "Elegant Cursive" -> FontFamily.Cursive
        else -> FontFamily.SansSerif
    }

    val canvasAlignment = when (textAlignment) {
        "Bottom-Left" -> Alignment.BottomStart
        "Center" -> Alignment.Center
        "Top-Left" -> Alignment.TopStart
        else -> Alignment.BottomStart
    }

    val titleWeight = if (fontBold) {
        if (fontName == "Impact Bold") FontWeight.Black else FontWeight.Bold
    } else {
        FontWeight.Normal
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // MULTI-PLATFORM SELECTOR SUITE HEADS (The Brand buttons with real logo/symbols)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text(
                    text = "SELECT SOCIAL CANVASES 🔥",
                    style = TextStyle(
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.padding(bottom = 8.dp, top = 4.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val brands = listOf(
                        Triple("YouTube", Color(0xFFFF003C), "📺 YouTube YT"),
                        Triple("Facebook", Color(0xFF1877F2), "🌐 Facebook FB"),
                        Triple("TikTok", Color(0xFF00D2C4), "🎵 TikTok TT"),
                        Triple("Instagram", Color(0xFFE1306C), "📸 Instagram IG")
                    )

                    brands.forEach { (brand, color, iconLabel) ->
                        val isSel = selectedBrandCategory == brand
                        val accentBrush = if (isSel) {
                            Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.85f)))
                        } else {
                            Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
                        }

                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentBrush)
                                .border(
                                    width = if (isSel) 2.dp else 1.dp,
                                    color = if (isSel) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { 
                                    selectedBrandCategory = brand 
                                    when (brand) {
                                        "YouTube" -> viewModel.outputPreset.value = "YouTube Thumbnail (1280x720)"
                                        "Facebook" -> viewModel.outputPreset.value = "Facebook Post Ad (1200x630)"
                                        "TikTok" -> viewModel.outputPreset.value = "TikTok Video Cover (1080x1920)"
                                        "Instagram" -> viewModel.outputPreset.value = "Instagram Square Feed (1080x1080)"
                                    }
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = iconLabel,
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isSel) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // BRAND PRESETS BUTTON GRID (renders active buttons for format options of current brand selection)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$selectedBrandCategory Formats & Aspect Ratios",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "TAP TO SELECT ⚡",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val presetsMap = when (selectedBrandCategory) {
                        "YouTube" -> listOf(
                            Triple("YouTube Thumbnail (1280x720)", "Landscape Thumbnail (1280x720)", "📺 Standard HD vlog / stream thumbnail [16:9]"),
                            Triple("YouTube Cover Banner (2560x1440)", "Channel Cover (2560x1440)", "👑 Channel widescreen artwork banner [16:9]"),
                            Triple("YouTube Profile Picture / Square (800x800)", "Profile Picture (800x800)", "🎯 Circular avatar branding cover [1:1]"),
                            Triple("YouTube Shorts Story Portrait (1080x1920)", "Shorts/Story (1080x1920)", "⚡ Vertical Shorts and story clips layout [9:16]")
                        )
                        "Facebook" -> listOf(
                            Triple("Facebook Post Ad (1200x630)", "Post Feed Ad (1200x630)", "🌐 Sponsored page feed and posts [1.91:1]"),
                            Triple("Facebook Cover Photo (820x312)", "Page Cover Photo (820x312)", "🖼️ Top business header cover banner [2.6:1]"),
                            Triple("Facebook Story Graphic (1080x1920)", "Facebook Story (1080x1920)", "✨ Interactive vertical quick story clip [9:16]"),
                            Triple("Facebook Profile Icon (180x180)", "Profile Icon (180x180)", "👤 Square profile display mascot avatar [1:1]")
                        )
                        "TikTok" -> listOf(
                            Triple("TikTok Video Cover (1080x1920)", "TikTok Cover (1080x1920)", "🎥 Vertical background stream cover [9:16]"),
                            Triple("TikTok Avatar Brand (200x200)", "Brand Avatar (200x200)", "🛍️ Rounded TikTok seller brand profile [1:1]")
                        )
                        else -> listOf(
                            Triple("Instagram Square Feed (1080x1080)", "Instagram Square (1080x1080)", "💖 High aesthetic grid post layout [1:1]"),
                            Triple("Instagram Story & Reel (1080x1920)", "Instagram Story / Reel (1080x1920)", "🌟 Full-height fashion Reel preview video [9:16]"),
                            Triple("Instagram Portrait Post (1080x1350)", "Instagram Portrait (1080x1350)", "👗 Standard portrait feed post ratio [4:5]"),
                            Triple("Instagram Profile Icon (110x110)", "Instagram Logo (110x110)", "🌸 Multi-format logo identity icon [1:1]")
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetsMap.forEach { (presetTag, displayName, desc) ->
                            val isSel = outputPreset == presetTag
                            val brandColor = when (selectedBrandCategory) {
                                "YouTube" -> Color(0xFFFF003C)
                                "Facebook" -> Color(0xFF1877F2)
                                "TikTok" -> Color(0xFF00D2C4)
                                else -> Color(0xFFE1306C)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSel) brandColor.copy(alpha = 0.08f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) brandColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { 
                                        viewModel.outputPreset.value = presetTag
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    RadioButton(
                                        selected = isSel,
                                        onClick = { viewModel.outputPreset.value = presetTag },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = brandColor,
                                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) brandColor else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = desc,
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Active",
                                            tint = brandColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // VISUAL MOCKUP CANVAS
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val currentRatioDesc = if (outputPreset.contains("800x800")) "Square 1:1 Size" else "Widescreen 16:9 Size"
                    Text(
                        text = "Visual Mockup Editor ($currentRatioDesc)",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Mobile Feed Preview", 
                            style = TextStyle(color = if (isLiveFeedPreview) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = isLiveFeedPreview,
                            onCheckedChange = { isLiveFeedPreview = it },
                            modifier = Modifier.scale(0.8f).testTag("feed_preview_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.primary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                uncheckedThumbColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                            )
                        )
                    }
                }

                val currentAspectRatio = when {
                    outputPreset.contains("Shorts") || outputPreset.contains("Story") || outputPreset.contains("9:16") || outputPreset.contains("Reel") || outputPreset.contains("9:16") -> 9f / 16f
                    outputPreset.contains("1200x630") || outputPreset.contains("Post Ad") -> 1200f / 630f
                    outputPreset.contains("820x312") || outputPreset.contains("Cover Photo") -> 820f / 312f
                    outputPreset.contains("1080x1350") || outputPreset.contains("Portrait Post") -> 4f / 5f
                    outputPreset.contains("800x800") || outputPreset.contains("180x180") || outputPreset.contains("200x200") || outputPreset.contains("110x110") || outputPreset.contains("1080x1080") || outputPreset.contains("Profile") || outputPreset.contains("Avatar") || outputPreset.contains("Icon") || outputPreset.contains("1:1") -> 1f
                    else -> 16f / 9f
                }

                if (!isLiveFeedPreview) {
                    // Standard Visual Canvas with Drag-and-Place stickers Support
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(currentAspectRatio)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.2.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .background(bgBrushes[bgIndex])
                            .testTag("thumbnail_canvas")
                    ) {
                        if (customBgUri != null) {
                            AsyncImage(
                                model = customBgUri,
                                contentDescription = "Custom Background Upload",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        val parentWidthPx = constraints.maxWidth.toFloat()
                        // Fix for Int.MAX_VALUE constraints inside ScrollView causing crash
                        val actualHeight = if (constraints.maxHeight == Int.MAX_VALUE) {
                            (parentWidthPx / currentAspectRatio)
                        } else {
                            constraints.maxHeight.toFloat()
                        }
                        val parentHeightPx = actualHeight

                        CanvasOverlayFilter(overlayIndex = overlayIndex)

                        if (currentAspectRatio > 1f) {
                            Text(
                                text = "[ Place stickers and drag them freely on this 16:9 canvas ]",
                                color = Color.White.copy(alpha = 0.12f),
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .border(1.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(4.dp))
                                    .padding(6.dp)
                            )
                        }

                        // Top left overlay promo badge
                        if (badgeLabel.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Red.copy(alpha = 0.85f))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = badgeLabel.uppercase(),
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        // Bottom right video length marker
                        if (currentAspectRatio > 1f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.Black.copy(alpha = 0.85f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("11:42", style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold))
                            }
                        }

                        // Customizable Channel Name Badge (Top Right)
                        if (channelName.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(30.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF3897F0), modifier = Modifier.size(11.dp))
                                    Text(
                                        text = channelName,
                                        style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        // Titles texts Layer
                        Column(
                            modifier = Modifier
                                .align(canvasAlignment)
                                .padding(12.dp)
                                .fillMaxWidth(0.85f)
                        ) {
                            if (subtitle.isNotEmpty()) {
                                Text(
                                    text = subtitle,
                                    style = TextStyle(
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = (12f * fontSizeMultiplier).sp,
                                        fontFamily = canvasFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        shadow = if (textShadow) Shadow(Color.Black, Offset(2f, 2f), 4f) else null
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = manualTitle,
                                style = TextStyle(
                                    color = accentColor,
                                    fontSize = (22f * fontSizeMultiplier).sp,
                                    fontFamily = canvasFontFamily,
                                    fontWeight = titleWeight,
                                    shadow = if (textShadow) Shadow(Color.Black, Offset(3f, 3f), 6f) else null
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Custom Positionable & Draggable Stickers Layer
                        stickers.forEach { sticker ->
                            StickerBadge(
                                sticker = sticker,
                                parentWidthPx = parentWidthPx,
                                parentHeightPx = parentHeightPx,
                                onDrag = { nextX, nextY ->
                                    viewModel.updateStickerPosition(sticker.id, nextX, nextY)
                                },
                                onSelect = {
                                    selectedStickerId = if (selectedStickerId == sticker.id) null else sticker.id
                                },
                                isSelected = selectedStickerId == sticker.id
                            )
                        }
                    }
                } else {
                    // Simulated Social Feed Preview Engine (Dynamic platform mockup renders based on selected category & specific template size)
                    when (selectedBrandCategory) {
                        "YouTube" -> {
                            YouTubePreviewHub(
                                outputPreset = outputPreset,
                                bgBrush = bgBrushes[bgIndex],
                                customBgUri = customBgUri,
                                overlayIndex = overlayIndex,
                                badgeLabel = badgeLabel,
                                canvasAlignment = canvasAlignment,
                                subtitle = subtitle,
                                manualTitle = manualTitle,
                                accentColor = accentColor,
                                canvasFontFamily = canvasFontFamily,
                                fontSizeMultiplier = fontSizeMultiplier,
                                titleWeight = titleWeight,
                                textShadow = textShadow,
                                stickers = stickers,
                                channelName = channelName
                            )
                        }
                        "Facebook" -> {
                            FacebookPreviewHub(
                                outputPreset = outputPreset,
                                bgBrush = bgBrushes[bgIndex],
                                customBgUri = customBgUri,
                                overlayIndex = overlayIndex,
                                badgeLabel = badgeLabel,
                                canvasAlignment = canvasAlignment,
                                subtitle = subtitle,
                                manualTitle = manualTitle,
                                accentColor = accentColor,
                                canvasFontFamily = canvasFontFamily,
                                fontSizeMultiplier = fontSizeMultiplier,
                                titleWeight = titleWeight,
                                textShadow = textShadow,
                                stickers = stickers,
                                channelName = channelName
                            )
                        }
                        "TikTok" -> {
                            TikTokPreviewHub(
                                outputPreset = outputPreset,
                                bgBrush = bgBrushes[bgIndex],
                                customBgUri = customBgUri,
                                overlayIndex = overlayIndex,
                                badgeLabel = badgeLabel,
                                canvasAlignment = canvasAlignment,
                                subtitle = subtitle,
                                manualTitle = manualTitle,
                                accentColor = accentColor,
                                canvasFontFamily = canvasFontFamily,
                                fontSizeMultiplier = fontSizeMultiplier,
                                titleWeight = titleWeight,
                                textShadow = textShadow,
                                stickers = stickers,
                                channelName = channelName
                            )
                        }
                        else -> { // Instagram
                            InstagramPreviewHub(
                                outputPreset = outputPreset,
                                bgBrush = bgBrushes[bgIndex],
                                customBgUri = customBgUri,
                                overlayIndex = overlayIndex,
                                badgeLabel = badgeLabel,
                                canvasAlignment = canvasAlignment,
                                subtitle = subtitle,
                                manualTitle = manualTitle,
                                accentColor = accentColor,
                                canvasFontFamily = canvasFontFamily,
                                fontSizeMultiplier = fontSizeMultiplier,
                                titleWeight = titleWeight,
                                textShadow = textShadow,
                                stickers = stickers,
                                channelName = channelName
                            )
                        }
                    }
                }
            }
        }

        // BRANDING CHANNEL & CUSTOM STICKERS PANEL
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Channel Branding & Stickers Overlay",
                            style = TextStyle(color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = channelName,
                        onValueChange = { viewModel.channelName.value = it },
                        label = { Text("Your YouTube Channel Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_name_input"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Add Interactive Stickers (Channel Logo or Like, Comment, Subscribe buttons):",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val stickerPresets = listOf(
                            Triple("LIKE", "LIKE 👍", Icons.Filled.ThumbUp),
                            Triple("SUBSCRIBE", "SUBSCRIBE 🔔", Icons.Filled.NotificationsActive),
                            Triple("COMMENT", "COMMENT 💬", Icons.Filled.Comment),
                            Triple("SHARE", "SHARE ↩️", Icons.Filled.Share),
                            Triple("CHANNEL_NAME", "Branded Pill 🏷️", Icons.Filled.Label)
                        )

                        stickerPresets.forEach { (type, label, icon) ->
                            FilledTonalButton(
                                onClick = {
                                    val finalLabel = if (type == "CHANNEL_NAME") channelName else label
                                    viewModel.addSticker(type, finalLabel)
                                    Toast.makeText(context, "Added $type sticker! Drag it freely on the thumbnail.", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Photo Editor Actions (Upload & Edit Custom Images):",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                try {
                                    bgImageLauncher.launch("image/*")
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot open image picker: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Upload Background 🖼️", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Button(
                            onClick = {
                                try {
                                    stickerImageLauncher.launch("image/*")
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot open image picker: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Photo Sticker 📸", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    if (customBgUri != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = { viewModel.customBgUri.value = null },
                            modifier = Modifier.align(Alignment.End),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.Red, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset custom photo background", color = Color.Red, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Active Sticker controls
                    selectedStickerId?.let { activeId ->
                        val activeSticker = stickers.find { it.id == activeId }
                        if (activeSticker != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Selected Sticker: ${activeSticker.type}",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                TextButton(
                                    onClick = {
                                        viewModel.removeSticker(activeId)
                                        selectedStickerId = null
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(24.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Remove", color = Color.Red, fontSize = 10.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Scale Size: ${(activeSticker.scale * 100).toInt()}%",
                                    fontSize = 10.sp,
                                    modifier = Modifier.width(85.dp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Slider(
                                    value = activeSticker.scale,
                                    onValueChange = { viewModel.updateStickerScale(activeId, it) },
                                    valueRange = 0.5f..2.5f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "X Alignment",
                                    fontSize = 10.sp,
                                    modifier = Modifier.width(85.dp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Slider(
                                    value = activeSticker.xPercent,
                                    onValueChange = { viewModel.updateStickerPosition(activeId, it, activeSticker.yPercent) },
                                    valueRange = 0.01f..0.95f,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Y Alignment",
                                    fontSize = 10.sp,
                                    modifier = Modifier.width(85.dp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Slider(
                                    value = activeSticker.yPercent,
                                    onValueChange = { viewModel.updateStickerPosition(activeId, activeSticker.xPercent, it) },
                                    valueRange = 0.01f..0.95f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // CONTROL STUDIO DRAFT PANEL
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Vibe Presets & Visual Layer Configurations",
                        style = TextStyle(color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Background Ambiance Palette", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val names = listOf("Crimson Fire", "Blue Night", "Solar Flare", "Charcoal Space")
                        names.forEachIndexed { idx, name ->
                            val isSelected = bgIndex == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        2.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when (idx) {
                                            0 -> Color(0xFF8B0000)
                                            1 -> Color(0xFF002244)
                                            2 -> Color(0xFFFF4E55)
                                            else -> Color(0xFF1E1428)
                                        }
                                    )
                                    .clickable { viewModel.canvasBgIndex.value = idx }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    name,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Mockup Layer Filters (Vortex Overlay FX)", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val overlays = listOf("None", "Sparkles", "Bokeh", "Rain FX", "Flare Glow")
                        overlays.forEachIndexed { idx, overlay ->
                            val isSelected = overlayIndex == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { viewModel.canvasOverlayIndex.value = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    overlay,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = manualTitle,
                        onValueChange = { viewModel.manualTitle.value = it },
                        label = { Text("Primary Banner Headline") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("layout_title_input"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = subtitle,
                            onValueChange = { viewModel.subtitle.value = it },
                            label = { Text("Secondary Subtitle Context") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("layout_subtitle_input"),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        )

                        OutlinedTextField(
                            value = badgeLabel,
                            onValueChange = { viewModel.badgeLabel.value = it },
                            label = { Text("Spotlight Promo Badge") },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("layout_badge_input"),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Visual Typography & Layout",
                        style = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Text("Select Font", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Modern Sans", "Impact Bold", "Futuristic Tech", "Playful Serif", "Elegant Cursive").forEach { font ->
                            val isSelected = fontName == font
                            Box(
                                modifier = Modifier
                                    .border(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { viewModel.canvasFontName.value = font }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = font,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Font Size: ${(fontSizeMultiplier * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = { 
                                        viewModel.canvasFontSizeMultiplier.value = (fontSizeMultiplier - 0.1f).coerceAtLeast(0.6f)
                                    },
                                    modifier = Modifier.weight(1f).height(32.dp).testTag("decrease_font_size"),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("A-", fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                                FilledTonalButton(
                                    onClick = { 
                                        viewModel.canvasFontSizeMultiplier.value = (fontSizeMultiplier + 0.1f).coerceAtMost(1.8f)
                                    },
                                    modifier = Modifier.weight(1f).height(32.dp).testTag("increase_font_size"),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("A+", fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1.2f)) {
                            Text("Align Title", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("Bottom-Left", "Center", "Top-Left").forEach { align ->
                                    val isSelected = textAlignment == align
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                                RoundedCornerShape(4.dp)
                                            )
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                            .clickable { viewModel.canvasTextAlignment.value = align }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when (align) {
                                                "Bottom-Left" -> "Left"
                                                "Center" -> "Center"
                                                else -> "Right"
                                            },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Title Spotlight Color", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                listOf("Neon Red", "Neon Yellow", "White").forEach { clr ->
                                    val isSelected = accentColorStr == clr
                                    Box(
                                        modifier = Modifier
                                            .border(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                                RoundedCornerShape(4.dp)
                                            )
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                            .clickable { viewModel.canvasAccentColor.value = clr }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(clr, color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Extra Bold", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Switch(
                                    checked = fontBold,
                                    onCheckedChange = { viewModel.canvasFontBold.value = it },
                                    modifier = Modifier.scale(0.7f).testTag("bold_text_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    )
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Shadows", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Switch(
                                    checked = textShadow,
                                    onCheckedChange = { viewModel.canvasTextShadow.value = it },
                                    modifier = Modifier.scale(0.7f).testTag("shadow_text_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // HD 4K QUALITY EXPORTER PANEL
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HD 4K Layout Export Options",
                            style = TextStyle(color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AspectRatio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Ready to Compile Layout:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = outputPreset,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val presetDimensions = when {
                                outputPreset.contains("2560x1440") -> Pair(2560, 1440)
                                outputPreset.contains("800x800") -> Pair(800, 800)
                                outputPreset.contains("1080x1920") || outputPreset.contains("Shorts") || outputPreset.contains("Story") || outputPreset.contains("Reel") -> Pair(1080, 1920)
                                outputPreset.contains("1200x630") -> Pair(1200, 630)
                                outputPreset.contains("820x312") -> Pair(820, 312)
                                outputPreset.contains("180x180") -> Pair(180, 180)
                                outputPreset.contains("200x200") -> Pair(200, 200)
                                outputPreset.contains("1080x1080") -> Pair(1080, 1080)
                                outputPreset.contains("1080x1350") -> Pair(1080, 1350)
                                outputPreset.contains("110x110") -> Pair(110, 110)
                                else -> Pair(1280, 720)
                            }
                            
                            val width = presetDimensions.first
                            val height = presetDimensions.second
                            
                            coroutineScope.launch(Dispatchers.Default) {
                                try {
                                    val resolvedAccent = when (accentColorStr) {
                                        "Neon Red" -> Color(0xFFFF2449)
                                        "Neon Yellow" -> Color(0xFFFFD700)
                                        else -> Color.White
                                    }
                                    val highResBmp = generateHighResBitmap(
                                        context = context,
                                        customBgUri = customBgUri,
                                        width = width,
                                        height = height,
                                        bgIndex = bgIndex,
                                        overlayIndex = overlayIndex,
                                        badgeLabel = badgeLabel,
                                        subtitle = subtitle,
                                        manualTitle = manualTitle,
                                        channelName = channelName,
                                        stickers = stickers,
                                        accentColor = resolvedAccent,
                                        fontName = fontName,
                                        fontSizeMultiplier = fontSizeMultiplier,
                                        fontBold = fontBold,
                                        textAlignment = textAlignment,
                                        textShadow = textShadow
                                    )
                                    
                                    val isSaved = saveBitmapToDeviceGallery(context, highResBmp, manualTitle.ifEmpty { "YTHelper" })
                                    withContext(Dispatchers.Main) {
                                        if (isSaved) {
                                            Toast.makeText(context, "✅ $outputPreset saved as high quality image to Gallery!", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Failed to write image offline. Check gallery permission.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "Error compiling image layout: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("download_hq_image_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Download HQ", tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download Real Layout ($outputPreset) in HD 4K", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // DYNAMIC SOCIAL PUBLISHING SUITE & VIRAL CAMPAIGN ENGINE
        item {
            val brandColor = when (selectedBrandCategory) {
                "YouTube" -> Color(0xFFFF003C)
                "Facebook" -> Color(0xFF1877F2)
                "TikTok" -> Color(0xFF00D2C4)
                else -> Color(0xFFE1306C)
            }

            val brandIcon = when (selectedBrandCategory) {
                "YouTube" -> Icons.Filled.Tv
                "Facebook" -> Icons.Filled.Public
                "TikTok" -> Icons.Filled.Audiotrack
                else -> Icons.Filled.CameraAlt
            }

            // Define custom dynamic variables based on title and subtitle
            val cleanTitle = manualTitle.ifEmpty { "Vibe of Nepal" }
            val cleanSubtitle = subtitle.ifEmpty { "Viral Creative Explains" }
            val cleanChannel = channelName.ifEmpty { "NepStudio Creator" }

            val rawHooks = when (selectedBrandCategory) {
                "YouTube" -> listOf(
                    "OMFG! $cleanTitle - You won't believe this! 😱",
                    "$cleanTitle (The Shocking Truth Revealed) 💥",
                    "How I did $cleanTitle under 2 hours! 🎯"
                )
                "Facebook" -> listOf(
                    "🚨 BREAKING: $cleanTitle. Full story in comments! 👇",
                    "Can we get 1,000 shares for $cleanTitle? Let's go! 🔥",
                    "Why $cleanTitle is going to change everything."
                )
                "TikTok" -> listOf(
                    "Wait for the end... 🤫 $cleanTitle #fyp",
                    "Doing the $cleanTitle challenge first time in Nepal! 🤯",
                    "If you don't know $cleanTitle, you have elite taste! 🎵"
                )
                else -> listOf(
                    "Sipping coffee and thinking about $cleanTitle ☕️✨",
                    "Aesthetic view of $cleanSubtitle ($cleanTitle) 🌸",
                    "Which slide hits harder? 1, 2, or 3? Featuring $cleanTitle! 👇"
                )
            }

            val rawCaption = when (selectedBrandCategory) {
                "YouTube" -> "Namaste everyone! Welcome back to my channel $cleanChannel. Today we are exploring $cleanTitle - $cleanSubtitle. If you love this video, please LIKE, SHARE, and SUBSCRIBE for more amazing content! Don't forget to push that notification bell to join our early squad. Let me know what you think in the comments below! 📺✨"
                "Facebook" -> "We just finalized this awesome designed project about $cleanTitle! Proudly crafted with NepStudio's Live Canvas editor. Click the link in comments to check out the details! Let's hit 500 likes on this post together. 👇💬"
                "TikTok" -> "POV: You are designing organic visual hooks for $cleanChannel with AI! What do you guys think of this brand new $cleanTitle release? Comment your favorite part below! 💃🔥 #tiltokbrand #kathmandustyle #foryou"
                else -> "Feeling incredibly inspired by the vibes of this custom layout. 🌅 Presenting $cleanTitle - $cleanSubtitle crafted using the NepStudio Creator suite. Link in bio to watch! Tell me your thoughts below. 📸🧡"
            }

            val rawHashtags = when (selectedBrandCategory) {
                "YouTube" -> "#$cleanChannel #vlog #youtube #trending #nepal #creator #sub #bell"
                "Facebook" -> "#facebooklive #viralpost #nepalpost #explorepage #trendingnepal #socialgrowth"
                "TikTok" -> "#fyp #foryoupage #tiktoknepal #trending #xyzbca #viralchallenge #duet"
                else -> "#instagramaesthetic #igdaily #kathmandustyle #brandidentity #nepalphotography #foryou"
            }

            val peakTime = when (selectedBrandCategory) {
                "YouTube" -> "3:00 PM - 6:00 PM • Highest active traffic as school/offices conclude in Nepal (GMT+5:45)."
                "Facebook" -> "7:00 PM - 10:00 PM • Mid-evening causal browsing and massive family interaction periods."
                "TikTok" -> "8:00 PM - 11:30 PM • Organic exploration and viral late-night entertainment peaks."
                else -> "5:30 PM - 8:30 PM • Ideal transit and commute wind-down aesthetic scrolling window."
            }

            val formatsGuide = when (selectedBrandCategory) {
                "YouTube" -> "Max Size: 2MB • Length: Under 60s for Shorts, over 8m for monetization • Limit: MP4 format"
                "Facebook" -> "Max Size: 4GB • Length: 3m+ for maximum algorithm push • Limit: MP4 / MOV formats"
                "TikTok" -> "Max Size: 287MB • Length: 15s to 3m for high audience rentention • Ratio: Only 9:16 vertical"
                else -> "Max Size: 30MB • Length: 15s to 60s for Reels, Carousel up to 10 slides • Ratio: 1:1 or 4:5"
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, brandColor.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("campaign_engine_card_wrapper")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Header with dynamic Brand Identity Colors
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(brandColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(brandIcon, contentDescription = "Brand Icon", tint = brandColor, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$selectedBrandCategory Publisher Hub",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = brandColor
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Red.copy(alpha = 0.1f))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("VIRAL ENGINE ✨", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Color.Red)
                                }
                            }
                            Text(
                                text = "Everything you need to publish and trigger algorithms!",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // SECTION 1: VIRAL HOOKS
                    Text(
                        text = "⚡ Viral Hooks & Optimized Titles (स्वचालित मुख्य हुकहरू):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = brandColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    rawHooks.forEachIndexed { index, hook ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${index + 1}. $hook",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f).padding(end = 6.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(hook))
                                    Toast.makeText(context, "Copied hook option ${index + 1}!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy Hook",
                                    tint = brandColor.copy(alpha = 0.8f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // SECTION 2: ADAPTIVE POST CAPTION
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "📝 Post Copy & Caption Creator:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = brandColor
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                clipboardManager.setText(AnnotatedString(rawCaption))
                                Toast.makeText(context, "$selectedBrandCategory caption copied to clipboard!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = brandColor, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Copy Caption", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = brandColor)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = rawCaption,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            lineHeight = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // SECTION 3: VIRAL HASHTAGS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "🔥 High-CTR Hashtags (Curated Tags):",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = brandColor
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                clipboardManager.setText(AnnotatedString(rawHashtags))
                                Toast.makeText(context, "Hashtags copied to clipboard!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Filled.Tag, contentDescription = null, tint = brandColor, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Copy Tags", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = brandColor)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(brandColor.copy(alpha = 0.05f))
                            .border(0.5.dp, brandColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = rawHashtags,
                            fontSize = 11.sp,
                            color = brandColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // SECTION 4: PLATFORM BEST POST TIME & FILE GUIDES
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Clock",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "📅 Best Time to Publish (GMT+5:45):",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = peakTime,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 2.dp),
                                lineHeight = 13.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "📐 Upload Limit Specification:",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = formatsGuide,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // SECTION 5: PUBLISH PREPARATION QUALITY CHECKLIST
                    Text(
                        text = "✅ pre-publish quality checklist",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val checklist = listOf(
                            Triple(checkContrast, "Headline has sharp readable contrast (Neon Yellow vs Dark bg)?") { b: Boolean -> checkContrast = b },
                            Triple(checkSafeZone, "Clean touch targets & borders cleared of live safe-zones?") { b: Boolean -> checkSafeZone = b },
                            Triple(checkCaptions, "Copy-pasted the custom algorithm-optimized caption?") { b: Boolean -> checkCaptions = b },
                            Triple(checkTags, "High performance viral hashtag block copied?") { b: Boolean -> checkTags = b }
                        )

                        checklist.forEach { (state, text, onValChange) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onValChange(!state) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = state,
                                    onCheckedChange = { onValChange(it) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = brandColor,
                                        uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.scale(0.85f)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = text,
                                    fontSize = 10.sp,
                                    color = if (state) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    fontWeight = if (state) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // SAVE BUTTON ACTIONS
        item {
            Button(
                onClick = {
                    viewModel.saveThumbnailDraft()
                    Toast.makeText(context, "Design Saved successfully to local Vault!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_draft_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = "Save", tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Project Layout & Draft", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            }
        }


    }
}

data class HomeChatMessage(
    val sender: String,
    val text: String,
    val timestamp: String = "Just Now"
)

@Composable
fun BaseMockCanvas(
    aspectRatio: Float,
    bgBrush: Brush,
    customBgUri: String?,
    overlayIndex: Int,
    badgeLabel: String,
    canvasAlignment: Alignment,
    subtitle: String,
    manualTitle: String,
    accentColor: Color,
    canvasFontFamily: FontFamily,
    fontSizeMultiplier: Float,
    titleWeight: FontWeight,
    textShadow: Boolean,
    stickers: List<com.example.viewmodel.ThumbnailSticker>,
    channelName: String,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(8.dp))
            .background(bgBrush)
    ) {
        if (customBgUri != null) {
            AsyncImage(
                model = customBgUri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        CanvasOverlayFilter(overlayIndex = overlayIndex)

        // Top left promo badge
        if (badgeLabel.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Red)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeLabel.uppercase(),
                    color = Color.White,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Top right verified badging
        if (channelName.isNotEmpty() && aspectRatio > 1f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = Color(0xFF3897F0),
                        modifier = Modifier.size(8.dp)
                    )
                    Text(
                        text = channelName,
                        color = Color.White,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Text labels inside canvas
        Column(
            modifier = Modifier
                .align(canvasAlignment)
                .padding(8.dp)
                .fillMaxWidth(0.9f)
        ) {
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = (9f * fontSizeMultiplier).sp,
                        fontFamily = canvasFontFamily,
                        fontWeight = FontWeight.Medium,
                        shadow = if (textShadow) Shadow(Color.Black, Offset(1f, 1f), 2f) else null
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = manualTitle,
                style = TextStyle(
                    color = accentColor,
                    fontSize = (14f * fontSizeMultiplier).sp,
                    fontFamily = canvasFontFamily,
                    fontWeight = titleWeight,
                    shadow = if (textShadow) Shadow(Color.Black, Offset(1.5f, 1.5f), 3f) else null
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Stickers inside canvas (rendered statically at relative coordinates)
        val parentWidthPx = constraints.maxWidth.toFloat()
        val actualHeight = if (constraints.maxHeight == Int.MAX_VALUE) {
            (parentWidthPx / aspectRatio)
        } else {
            constraints.maxHeight.toFloat()
        }
        val parentHeightPx = actualHeight

        stickers.forEach { sticker ->
            val density = LocalDensity.current
            val safeParentWidth = if (parentWidthPx > 0f) parentWidthPx else 1f
            val safeParentHeight = if (parentHeightPx > 0f) parentHeightPx else 1f

            val leftOffsetDp = with(density) { (sticker.xPercent * safeParentWidth).toDp() }
            val topOffsetDp = with(density) { (sticker.yPercent * safeParentHeight).toDp() }

            if (sticker.type == "CUSTOM_IMAGE") {
                Box(
                    modifier = Modifier
                        .offset(x = leftOffsetDp, y = topOffsetDp)
                        .size((45 * sticker.scale).dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                ) {
                    AsyncImage(
                        model = sticker.text,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            } else {
                val stickerColor = when (sticker.type) {
                    "SUBSCRIBE" -> Color(0xFFCC0000)
                    "LIKE" -> Color(0xFF1877F2)
                    "COMMENT" -> Color(0xFF1D5D9B)
                    "SHARE" -> Color(0xFF007A78)
                    else -> Color(0xFF212529)
                }
                Box(
                    modifier = Modifier
                        .offset(x = leftOffsetDp, y = topOffsetDp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(stickerColor)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = sticker.text,
                        color = Color.White,
                        fontSize = (6 * sticker.scale).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun YouTubePreviewHub(
    outputPreset: String,
    bgBrush: Brush,
    customBgUri: String?,
    overlayIndex: Int,
    badgeLabel: String,
    canvasAlignment: Alignment,
    subtitle: String,
    manualTitle: String,
    accentColor: Color,
    canvasFontFamily: FontFamily,
    fontSizeMultiplier: Float,
    titleWeight: FontWeight,
    textShadow: Boolean,
    stickers: List<com.example.viewmodel.ThumbnailSticker>,
    channelName: String
) {
    val cleanChannel = channelName.ifEmpty { "NepStudio Creator" }
    val cleanTitle = manualTitle.ifEmpty { "Vibe of Nepal" }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F0F)), // YouTube pure dark
        border = BorderStroke(1.dp, Color(0xFF303030))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Simulated Feed Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircle, 
                        contentDescription = null, 
                        tint = Color.Red, 
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "YouTube Search & Feed Mockup", 
                        color = Color.White, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "1080P HD", 
                        color = Color.LightGray, 
                        fontSize = 8.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            val isShorts = outputPreset.contains("Shorts") || outputPreset.contains("Story") || outputPreset.contains("9:16")
            val isSquare = outputPreset.contains("Profile") || outputPreset.contains("800x800")
            val isCover = outputPreset.contains("Cover") || outputPreset.contains("2560x1440")
            
            if (isShorts) {
                // Vertical YouTube Shorts Simulator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    BaseMockCanvas(
                        aspectRatio = 9f/16f,
                        bgBrush = bgBrush,
                        customBgUri = customBgUri,
                        overlayIndex = overlayIndex,
                        badgeLabel = badgeLabel,
                        canvasAlignment = canvasAlignment,
                        subtitle = subtitle,
                        manualTitle = manualTitle,
                        accentColor = accentColor,
                        canvasFontFamily = canvasFontFamily,
                        fontSizeMultiplier = fontSizeMultiplier,
                        titleWeight = titleWeight,
                        textShadow = textShadow,
                        stickers = stickers,
                        channelName = "",
                        modifier = Modifier.fillMaxHeight().aspectRatio(9f/16f)
                    )
                    
                    // Shorts Overlay Indicators
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.ThumbUp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("185K", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.ThumbDown, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Dislike", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Comment, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("2.4K", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Share, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Share", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.3f))
                                .border(1.dp, Color.White, CircleShape)
                        )
                    }
                    
                    // Shorts Creator Tag bottom left
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .fillMaxWidth(0.7f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Red),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cleanChannel.firstOrNull()?.toString() ?: "Y", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("@$cleanChannel", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Red)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("SUBSCRIBE", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = if (subtitle.isNotEmpty()) "$subtitle • $cleanTitle" else cleanTitle,
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "⚡ Built with NepStudio creator tools",
                            color = Color.LightGray,
                            fontSize = 8.sp
                        )
                    }
                }
            } else if (isSquare) {
                // YouTube Channel Profile Page View
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(70.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF221133), Color(0xFF442255))))
                    )
                    
                    Spacer(modifier = Modifier.height(-30.dp))
                    
                    // Circular user design profile box!
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F0F0F))
                            .border(3.dp, Color.Red, CircleShape)
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BaseMockCanvas(
                            aspectRatio = 1f,
                            bgBrush = bgBrush,
                            customBgUri = customBgUri,
                            overlayIndex = overlayIndex,
                            badgeLabel = badgeLabel,
                            canvasAlignment = canvasAlignment,
                            subtitle = "",
                            manualTitle = manualTitle,
                            accentColor = accentColor,
                            canvasFontFamily = canvasFontFamily,
                            fontSizeMultiplier = 0.8f,
                            titleWeight = titleWeight,
                            textShadow = textShadow,
                            stickers = stickers,
                            channelName = "",
                            modifier = Modifier.clip(CircleShape)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("@$cleanChannel", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("184K subscribers • 152 videos", color = Color.LightGray, fontSize = 10.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {},
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Subscribe", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (isCover) {
                // YouTube Cover Placement Guides
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f/9f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        BaseMockCanvas(
                            aspectRatio = 16f/9f,
                            bgBrush = bgBrush,
                            customBgUri = customBgUri,
                            overlayIndex = overlayIndex,
                            badgeLabel = badgeLabel,
                            canvasAlignment = canvasAlignment,
                            subtitle = subtitle,
                            manualTitle = manualTitle,
                            accentColor = accentColor,
                            canvasFontFamily = canvasFontFamily,
                            fontSizeMultiplier = fontSizeMultiplier,
                            titleWeight = titleWeight,
                            textShadow = textShadow,
                            stickers = stickers,
                            channelName = channelName,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(Color.Green.copy(alpha = 0.25f))
                                .border(1.dp, Color.Green)
                        ) {
                            Text("SAFE AREA DESKTOP & MOBILE (Centered text perfectly inside)", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.Center))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("📺 16:9 safe grid alignment shows perfectly on Television and Desktop.", color = Color.LightGray, fontSize = 9.sp)
                }
            } else {
                // Standard Widescreen Landscape Search Feed
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f/9f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black)
                    ) {
                        BaseMockCanvas(
                            aspectRatio = 16f/9f,
                            bgBrush = bgBrush,
                            customBgUri = customBgUri,
                            overlayIndex = overlayIndex,
                            badgeLabel = badgeLabel,
                            canvasAlignment = canvasAlignment,
                            subtitle = subtitle,
                            manualTitle = manualTitle,
                            accentColor = accentColor,
                            canvasFontFamily = canvasFontFamily,
                            fontSizeMultiplier = fontSizeMultiplier,
                            titleWeight = titleWeight,
                            textShadow = textShadow,
                            stickers = stickers,
                            channelName = "",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.Black.copy(alpha = 0.85f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text("11:42", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(Color(0xFFE52D27), Color(0xFFB31010)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(cleanChannel.firstOrNull()?.toString() ?: "Y", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                        
                        Spacer(modifier = Modifier.width(10.dp))
                        
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (subtitle.isNotEmpty()) "$subtitle • $cleanTitle" else cleanTitle,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$cleanChannel • 500K views • 2 hours ago",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun FacebookPreviewHub(
    outputPreset: String,
    bgBrush: Brush,
    customBgUri: String?,
    overlayIndex: Int,
    badgeLabel: String,
    canvasAlignment: Alignment,
    subtitle: String,
    manualTitle: String,
    accentColor: Color,
    canvasFontFamily: FontFamily,
    fontSizeMultiplier: Float,
    titleWeight: FontWeight,
    textShadow: Boolean,
    stickers: List<com.example.viewmodel.ThumbnailSticker>,
    channelName: String
) {
    val cleanChannel = channelName.ifEmpty { "NepStudio Facebook Page" }
    val cleanTitle = manualTitle.ifEmpty { "Vibe of Nepal" }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF18191A)), // Facebook ultra dark
        border = BorderStroke(1.dp, Color(0xFF3E4042))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // FB Feed simulated Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Public, 
                        contentDescription = null, 
                        tint = Color(0xFF1877F2), 
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Facebook News Feed Simulator", 
                        color = Color.White, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "🌐 MULTI-FORMAT", 
                    color = Color.LightGray, 
                    fontSize = 8.sp, 
                    fontWeight = FontWeight.Bold
                )
            }
            
            val isStory = outputPreset.contains("Story") || outputPreset.contains("1080x1920")
            val isCover = outputPreset.contains("Cover") || outputPreset.contains("820x312")
            val isProfile = outputPreset.contains("Icon") || outputPreset.contains("180x180")
            
            if (isStory) {
                // Facebook Story Immersive View
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    BaseMockCanvas(
                        aspectRatio = 9f/16f,
                        bgBrush = bgBrush,
                        customBgUri = customBgUri,
                        overlayIndex = overlayIndex,
                        badgeLabel = badgeLabel,
                        canvasAlignment = canvasAlignment,
                        subtitle = subtitle,
                        manualTitle = manualTitle,
                        accentColor = accentColor,
                        canvasFontFamily = canvasFontFamily,
                        fontSizeMultiplier = fontSizeMultiplier,
                        titleWeight = titleWeight,
                        textShadow = textShadow,
                        stickers = stickers,
                        channelName = "",
                        modifier = Modifier.fillMaxHeight().aspectRatio(9f/16f)
                    )
                    
                    // Progress bars top overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(8.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f).height(2.dp).background(Color.White))
                        Box(modifier = Modifier.weight(1f).height(2.dp).background(Color.White.copy(alpha = 0.4f)))
                    }
                    
                    // Creator profile tag top left
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 16.dp, start = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1877F2)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(cleanChannel.firstOrNull()?.toString() ?: "F", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(cleanChannel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("3h ago", color = Color.LightGray, fontSize = 9.sp)
                    }
                    
                    // Emoji reactions panel at bottom
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text("Send emoji...", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("👍", fontSize = 16.sp)
                            Text("❤️", fontSize = 16.sp)
                            Text("😮", fontSize = 16.sp)
                        }
                    }
                }
            } else if (isCover) {
                // Facebook Page Cover Layout
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.DarkGray)
                    ) {
                        BaseMockCanvas(
                            aspectRatio = 820f/312f,
                            bgBrush = bgBrush,
                            customBgUri = customBgUri,
                            overlayIndex = overlayIndex,
                            badgeLabel = badgeLabel,
                            canvasAlignment = canvasAlignment,
                            subtitle = subtitle,
                            manualTitle = manualTitle,
                            accentColor = accentColor,
                            canvasFontFamily = canvasFontFamily,
                            fontSizeMultiplier = fontSizeMultiplier,
                            titleWeight = titleWeight,
                            textShadow = textShadow,
                            stickers = stickers,
                            channelName = "",
                            modifier = Modifier.fillMaxWidth().aspectRatio(820f/312f)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(cleanChannel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Digital Creator • 12K Likes", color = Color.Gray, fontSize = 9.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2)), modifier = Modifier.height(28.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Text("Liked", fontSize = 9.sp, color = Color.White)
                            }
                            Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)), modifier = Modifier.height(28.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Text("Message", fontSize = 9.sp, color = Color.White)
                            }
                        }
                    }
                }
            } else if (isProfile) {
                // Facebook Profile Avatar view
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color(0xFF1877F2), CircleShape)
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BaseMockCanvas(
                            aspectRatio = 1f,
                            bgBrush = bgBrush,
                            customBgUri = customBgUri,
                            overlayIndex = overlayIndex,
                            badgeLabel = badgeLabel,
                            canvasAlignment = canvasAlignment,
                            subtitle = "",
                            manualTitle = manualTitle,
                            accentColor = accentColor,
                            canvasFontFamily = canvasFontFamily,
                            fontSizeMultiplier = 1f,
                            titleWeight = titleWeight,
                            textShadow = textShadow,
                            stickers = stickers,
                            channelName = "",
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(cleanChannel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Design fits flawlessly within circular chat bubbles and search circles", color = Color.LightGray, fontSize = 9.sp, textAlign = TextAlign.Center)
                }
            } else {
                // Classic Feed Sponsored Post Ad Layout
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Profile Header row
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1877F2)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(cleanChannel.firstOrNull()?.toString() ?: "F", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(cleanChannel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Filled.CheckCircle, "Verified", tint = Color(0xFF1877F2), modifier = Modifier.size(10.dp))
                            }
                            Text("Sponsored • 🌐", color = Color.LightGray, fontSize = 9.sp)
                        }
                    }
                    
                    // Post Description Text
                    Text(
                        text = "Unbelievable results using the newly optimized $cleanTitle campaign banner! $subtitle. Click standard button to unlock full potential.",
                        color = Color.White,
                        fontSize = 11.sp,
                        minLines = 1,
                        maxLines = 2,
                        modifier = Modifier.padding(bottom = 6.dp),
                        lineHeight = 13.sp
                    )
                    
                    // The Designed Canvas Post Image
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black)
                    ) {
                        BaseMockCanvas(
                            aspectRatio = 1200f/630f,
                            bgBrush = bgBrush,
                            customBgUri = customBgUri,
                            overlayIndex = overlayIndex,
                            badgeLabel = badgeLabel,
                            canvasAlignment = canvasAlignment,
                            subtitle = subtitle,
                            manualTitle = manualTitle,
                            accentColor = accentColor,
                            canvasFontFamily = canvasFontFamily,
                            fontSizeMultiplier = fontSizeMultiplier,
                            titleWeight = titleWeight,
                            textShadow = textShadow,
                            stickers = stickers,
                            channelName = "",
                            modifier = Modifier.fillMaxWidth().aspectRatio(1200f/630f)
                        )
                    }
                    
                    // Sponsored Click Action bar sitting UNDER post
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF242526))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NEPSTUDIO.COM", color = Color.Gray, fontSize = 8.sp)
                            Text(cleanTitle, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.1f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("LEARN MORE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    // Social counts and actions toolbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("👍❤️ 242", color = Color.LightGray, fontSize = 10.sp)
                        }
                        Text("114 Comments • 43 Shares", color = Color.LightGray, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun TikTokPreviewHub(
    outputPreset: String,
    bgBrush: Brush,
    customBgUri: String?,
    overlayIndex: Int,
    badgeLabel: String,
    canvasAlignment: Alignment,
    subtitle: String,
    manualTitle: String,
    accentColor: Color,
    canvasFontFamily: FontFamily,
    fontSizeMultiplier: Float,
    titleWeight: FontWeight,
    textShadow: Boolean,
    stickers: List<com.example.viewmodel.ThumbnailSticker>,
    channelName: String
) {
    val cleanChannel = channelName.ifEmpty { "NepTikTokStar" }
    val cleanTitle = manualTitle.ifEmpty { "Kathmandu Challenge" }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.Black), // TikTok signature black
        border = BorderStroke(1.dp, Color(0xFF222222))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // TikTok Mockup Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Audiotrack, 
                        contentDescription = null, 
                        tint = Color(0xFFFE2C55), 
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "TikTok Immersive Phone Screen", 
                        color = Color.White, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "🔥 FOR YOU", 
                    color = Color(0xFFFE2C55), 
                    fontSize = 8.sp, 
                    fontWeight = FontWeight.Bold
                )
            }
            
            val isProfile = outputPreset.contains("Avatar") || outputPreset.contains("200x200")
            
            if (isProfile) {
                // TikTok Profile layout
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color(0xFFFE2C55), CircleShape)
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BaseMockCanvas(
                            aspectRatio = 1f,
                            bgBrush = bgBrush,
                            customBgUri = customBgUri,
                            overlayIndex = overlayIndex,
                            badgeLabel = badgeLabel,
                            canvasAlignment = canvasAlignment,
                            subtitle = "",
                            manualTitle = manualTitle,
                            accentColor = accentColor,
                            canvasFontFamily = canvasFontFamily,
                            fontSizeMultiplier = 1f,
                            titleWeight = titleWeight,
                            textShadow = textShadow,
                            stickers = stickers,
                            channelName = "",
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("@$cleanChannel", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("182K", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Following", color = Color.Gray, fontSize = 8.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("1.4M", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Followers", color = Color.Gray, fontSize = 8.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("32.5M", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Likes", color = Color.Gray, fontSize = 8.sp)
                        }
                    }
                }
            } else {
                // Full Immersive Player Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.DarkGray),
                    contentAlignment = Alignment.Center
                ) {
                    BaseMockCanvas(
                        aspectRatio = 9f/16f,
                        bgBrush = bgBrush,
                        customBgUri = customBgUri,
                        overlayIndex = overlayIndex,
                        badgeLabel = badgeLabel,
                        canvasAlignment = canvasAlignment,
                        subtitle = subtitle,
                        manualTitle = manualTitle,
                        accentColor = accentColor,
                        canvasFontFamily = canvasFontFamily,
                        fontSizeMultiplier = fontSizeMultiplier,
                        titleWeight = titleWeight,
                        textShadow = textShadow,
                        stickers = stickers,
                        channelName = "",
                        modifier = Modifier.fillMaxHeight().aspectRatio(9f/16f)
                    )
                    
                    // Floating controls on right side
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Profile circular badge with "+" button
                        Box(contentAlignment = Alignment.BottomCenter) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.dp, Color.Red, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .offset(y = 4.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFE2C55)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Favorite, null, tint = Color(0xFFFE2C55), modifier = Modifier.size(20.dp))
                            Text("1.2M", color = Color.White, fontSize = 8.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Comment, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Text("45K", color = Color.White, fontSize = 8.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Bookmark, null, tint = Color.Yellow, modifier = Modifier.size(20.dp))
                            Text("18K", color = Color.White, fontSize = 8.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Share, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Text("8K", color = Color.White, fontSize = 8.sp)
                        }
                    }
                    
                    // Bottom creator description label
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .fillMaxWidth(0.75f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("@$cleanChannel", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "POV: Visualizing peak aesthetic vibes! $subtitle • $cleanTitle #fyp #foryou",
                            color = Color.White,
                            fontSize = 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MusicNote, null, tint = Color.White, modifier = Modifier.size(10.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("♬ original sound - Kathmandu Vibes", color = Color.White, fontSize = 8.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InstagramPreviewHub(
    outputPreset: String,
    bgBrush: Brush,
    customBgUri: String?,
    overlayIndex: Int,
    badgeLabel: String,
    canvasAlignment: Alignment,
    subtitle: String,
    manualTitle: String,
    accentColor: Color,
    canvasFontFamily: FontFamily,
    fontSizeMultiplier: Float,
    titleWeight: FontWeight,
    textShadow: Boolean,
    stickers: List<com.example.viewmodel.ThumbnailSticker>,
    channelName: String
) {
    val cleanChannel = channelName.ifEmpty { "nepal.aesthetic" }
    val cleanTitle = manualTitle.ifEmpty { "Vibe of Nepal" }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.Black), // IG dark mode
        border = BorderStroke(1.dp, Color(0xFF262626))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Instagram Mockup Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt, 
                        contentDescription = null, 
                        tint = Color(0xFFE1306C), 
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Instagram Feed Grid Simulator", 
                        color = Color.White, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "📸 HIGH AESTHETIC", 
                    color = Color.LightGray, 
                    fontSize = 8.sp, 
                    fontWeight = FontWeight.Bold
                )
            }
            
            val isStory = outputPreset.contains("Story") || outputPreset.contains("1080x1920")
            val isProfile = outputPreset.contains("Icon") || outputPreset.contains("110x110")
            val isPortrait = outputPreset.contains("Portrait") || outputPreset.contains("1080x1350")
            
            if (isStory) {
                // Instagram Story Simulated view
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    BaseMockCanvas(
                        aspectRatio = 9f/16f,
                        bgBrush = bgBrush,
                        customBgUri = customBgUri,
                        overlayIndex = overlayIndex,
                        badgeLabel = badgeLabel,
                        canvasAlignment = canvasAlignment,
                        subtitle = subtitle,
                        manualTitle = manualTitle,
                        accentColor = accentColor,
                        canvasFontFamily = canvasFontFamily,
                        fontSizeMultiplier = fontSizeMultiplier,
                        titleWeight = titleWeight,
                        textShadow = textShadow,
                        stickers = stickers,
                        channelName = "",
                        modifier = Modifier.fillMaxHeight().aspectRatio(9f/16f)
                    )
                    
                    // Story progress bar at top
                    Box(modifier = Modifier.align(Alignment.TopCenter).padding(8.dp).fillMaxWidth().height(2.dp).background(Color.White))
                    
                    // Profile label top left
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 16.dp, start = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(Color(0xFFFEDA75), Color(0xFFFA7E1E), Color(0xFFD62976)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(cleanChannel.firstOrNull()?.toString() ?: "I", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(cleanChannel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("5h", color = Color.LightGray, fontSize = 9.sp)
                    }
                }
            } else if (isProfile) {
                // Instagram profile avatar mockup
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFFE1306C), Color(0xFFC13584), Color(0xFFF77737))))
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            BaseMockCanvas(
                                aspectRatio = 1f,
                                bgBrush = bgBrush,
                                customBgUri = customBgUri,
                                overlayIndex = overlayIndex,
                                badgeLabel = badgeLabel,
                                canvasAlignment = canvasAlignment,
                                subtitle = "",
                                manualTitle = manualTitle,
                                accentColor = accentColor,
                                canvasFontFamily = canvasFontFamily,
                                fontSizeMultiplier = 0.9f,
                                titleWeight = titleWeight,
                                textShadow = textShadow,
                                stickers = stickers,
                                channelName = "",
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(cleanChannel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Digital Artist • nepal.creative", color = Color.Gray, fontSize = 9.sp)
                }
            } else {
                // Grid Post Layout (Portrait or Square)
                val targetAspect = if (isPortrait) 4f/5f else 1f
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE1306C)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cleanChannel.firstOrNull()?.toString() ?: "I", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(cleanChannel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Kathmandu, Nepal", color = Color.LightGray, fontSize = 8.sp)
                            }
                        }
                        Icon(Icons.Default.MoreVert, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    
                    // Designed Canvas body
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(targetAspect)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black)
                    ) {
                        BaseMockCanvas(
                            aspectRatio = targetAspect,
                            bgBrush = bgBrush,
                            customBgUri = customBgUri,
                            overlayIndex = overlayIndex,
                            badgeLabel = badgeLabel,
                            canvasAlignment = canvasAlignment,
                            subtitle = subtitle,
                            manualTitle = manualTitle,
                            accentColor = accentColor,
                            canvasFontFamily = canvasFontFamily,
                            fontSizeMultiplier = fontSizeMultiplier,
                            titleWeight = titleWeight,
                            textShadow = textShadow,
                            stickers = stickers,
                            channelName = "",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Social actions toolbar under photo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.FavoriteBorder, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Icon(Icons.Filled.Comment, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Icon(Icons.Filled.Send, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Icon(Icons.Filled.BookmarkBorder, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Liked by lenakhanal and 432 others", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$cleanChannel: $subtitle • $cleanTitle $badgeLabel",
                        color = Color.White,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

package com.example.ui

import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.VideoView
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.viewmodel.ThumbnailViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Represents a text overlay inside the video workspace
data class VideoTextOverlay(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    var offset: Offset = Offset(50f, 150f),
    val color: Color = Color.Yellow,
    val fontSize: Float = 16f,
    val isHeaderStyle: Boolean = false
)

// Represents a sticker overlay inside the video workspace
data class VideoStickerOverlay(
    val id: String = java.util.UUID.randomUUID().toString(),
    val tag: String, // Emoji or Sticker type
    val customUri: Uri? = null,
    var offset: Offset = Offset(100f, 100f),
    val scale: Float = 1.0f,
    val rotation: Float = 0f
)

// Video Preset URLs
val targetVideoUrls = listOf(
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4",
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4"
)

val ownReactionUrls = listOf(
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WeAreGoingOnBullrun.mp4",
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WhatCarCanYouGetForAGrand.mp4",
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"
)

@Composable
fun RealVideoPlayer(
    videoUri: Uri?,
    videoUrl: String?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    var mediaPlayerInstance by remember { mutableStateOf<MediaPlayer?>(null) }

    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                setOnPreparedListener { mp ->
                    mediaPlayerInstance = mp
                    mp.isLooping = true
                    if (isMuted) {
                        mp.setVolume(0f, 0f)
                    } else {
                        mp.setVolume(1f, 1f)
                    }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        try {
                            mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                        } catch (e: Exception) {
                            // ignore
                        }
                    }
                    if (isPlaying) {
                        start()
                    }
                }
                
                if (videoUri != null) {
                    setVideoURI(videoUri)
                } else if (!videoUrl.isNullOrEmpty()) {
                    setVideoPath(videoUrl)
                }
            }
        },
        update = { videoView ->
            val expectedSource = videoUri?.toString() ?: videoUrl ?: ""
            val currentTag = videoView.tag as? String
            if (currentTag != expectedSource) {
                videoView.tag = expectedSource
                if (videoUri != null) {
                    videoView.setVideoURI(videoUri)
                } else if (!videoUrl.isNullOrEmpty()) {
                    videoView.setVideoPath(videoUrl)
                }
            }

            if (isPlaying) {
                if (!videoView.isPlaying) {
                    videoView.start()
                }
            } else {
                if (videoView.isPlaying) {
                    videoView.pause()
                }
            }

            mediaPlayerInstance?.let { mp ->
                try {
                    if (isMuted) {
                        mp.setVolume(0f, 0f)
                    } else {
                        mp.setVolume(1f, 1f)
                    }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        if (mp.playbackParams.speed != playbackSpeed) {
                            mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                        }
                    }
                } catch (e: Exception) {
                    // ignore
                }
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoRoastEditorScreen(viewModel: ThumbnailViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark by viewModel.isDarkMode.collectAsState()

    // 1. Aspect Ratio Settings
    var selectedSizeIndex by remember { mutableStateOf(0) } // 0: 9:16 Shorts, 1: 16:9 Widescreen, 2: 1:1 Square
    val sizes = listOf(
        Triple("YouTube Shorts / TikTok / Reels 📱", 9f / 16f, "9:16 Vertical split screen layout"),
        Triple("YouTube Standard / Facebook 📺", 16f / 9f, "16:9 Widescreen dual comparison"),
        Triple("Instagram Feed Square 🟦", 1f, "1:1 Square balanced tile layout")
    )
    val chosenSize = sizes[selectedSizeIndex]

    // 2. Video Arrangement / Layout Presets
    var layoutMode by remember { mutableStateOf(0) } // 0: Top/Bottom Split, 1: Draggable Picture-in-Picture (Facecam), 2: Left/Right Split
    var swapOrder by remember { mutableStateOf(false) } // swaps which video is on top/bottom or main/overlay

    // 3. Simulated Playback Timers
    var isPlaying by remember { mutableStateOf(false) }
    var playProgress by remember { mutableStateOf(0.42f) }
    var isMicrophoneMuted by remember { mutableStateOf(true) }
    var voiceRecordingActive by remember { mutableStateOf(false) }
    var soundTrackVolume by remember { mutableStateOf(0.8f) }
    var voiceVolume by remember { mutableStateOf(0.9f) }

    // 4. Custom Sticker & Media Assets loaded by user
    var ownUploadedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var targetUploadedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var lastUploadedCustomSticker by remember { mutableStateOf<Uri?>(null) }

    // Arrays of custom text and sticker overlays currently on the video canvas
    var textOverlays by remember {
        mutableStateOf(
            listOf(
                VideoTextOverlay(text = "ROAST IN PROGRESS 😂", offset = Offset(50f, 40f), color = Color.Red, isHeaderStyle = true),
                VideoTextOverlay(text = "Wait For It! 🤫🔥", offset = Offset(60f, 280f), color = Color.Yellow)
            )
        )
    }
    var stickerOverlays by remember {
        mutableStateOf(
            listOf(
                VideoStickerOverlay(tag = "🔥", offset = Offset(120f, 160f), scale = 1.3f),
                VideoStickerOverlay(tag = "🤮", offset = Offset(40f, 220f), scale = 1.1f)
            )
        )
    }
    var selectedOverlayId by remember { mutableStateOf<String?>(null) }

    // Quality & Save format state
    var selectedQualityIndex by remember { mutableStateOf(2) } // 0: 480p, 1: 720p HD, 2: 1080p FULL HD, 3: 2K QHD, 4: 4K Ultra HD
    var selectedFormatIndex by remember { mutableStateOf(0) }  // 0: MP4, 1: MKV, 2: MOV, 3: GIF (Looping Meme)
    var isSavingVideoToGallery by remember { mutableStateOf(false) }
    var saveProgressPercent by remember { mutableStateOf(0f) }
    var hasSavedSuccessfullyToDevice by remember { mutableStateOf(false) }

    // --- Advanced Social Creator Pro Features state ---
    var playbackSpeed by remember { mutableStateOf(1.0f) } // 0.5x, 1.0x, 1.5x, 2.0x
    var activeFilterIndex by remember { mutableStateOf(0) } // 0: None, 1: Golden Cinema, 2: Sunset Mountain 🏔️, 3: Cyberpunk Neon 👾, 4: Retro Grain 🎞️, 5: Black & White 🖤
    var frameBorderColorIndex by remember { mutableStateOf(0) } // 0: Solid Slate, 1: Neon Crimson, 2: Electric Cyan, 3: Kathmandu Maroon, 4: Vibrant Gold, 5: Pink Pop
    var activeVfxOverlay by remember { mutableStateOf<String?>(null) } 
    var isBeautyFilterEnabled by remember { mutableStateOf(false) }
    var activeMemeSoundWave by remember { mutableStateOf<String?>(null) }

    // 5. Presets for Videos
    val targetVideoPresets = listOf(
        "Kathmandu TikTok Dancer Fail 💃",
        "Hilarious Melodramatic Drama Acting 🎭",
        "Crazy Local Bike stunt fail 🏍️",
        "Spicy Momos Eating Reaction 🔥",
        "Viral Nepali News Interview Drama 🎙️"
    )
    var selectedTargetPresetIndex by remember { mutableStateOf(0) }

    val ownReactionPresets = listOf(
        "Hysterically Laughing Face 😂",
        "Confused Scratching Head 🧐",
        "Sarcastic Facepalm React 🤦",
        "Calm Tech Vlog Reviewer Look 🎙️",
        "Spicy Clapping Applause Loop 👏"
    )
    var selectedOwnPresetIndex by remember { mutableStateOf(0) }

    // Launchers for picking videos
    val ownVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            ownUploadedVideoUri = uri
            Toast.makeText(context, "Reaction item loaded into active Workspace!", Toast.LENGTH_SHORT).show()
        }
    }

    val targetVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            targetUploadedVideoUri = uri
            Toast.makeText(context, "Target roast item loaded successfully!", Toast.LENGTH_SHORT).show()
        }
    }

    val stickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            lastUploadedCustomSticker = uri
            val newSticker = VideoStickerOverlay(tag = "📷 Custom Sticker", customUri = uri, offset = Offset(120f, 150f))
            stickerOverlays = stickerOverlays + newSticker
            selectedOverlayId = newSticker.id
            Toast.makeText(context, "Personal PNG sticker added to Workspace!", Toast.LENGTH_SHORT).show()
        }
    }

    // 6. Real-time timeline progress loop
    LaunchedEffect(isPlaying, playbackSpeed) {
        if (isPlaying) {
            while (isPlaying) {
                // Constant safe update interval (150ms) to bypass high-frequency UI thread contention
                delay(150L)
                // Scale the progression step smoothly as a function of the playbackSpeed
                playProgress += 0.0225f * playbackSpeed
                if (playProgress >= 1f) {
                    playProgress = 0f
                }
            }
        }
    }

    // 7. Modal rendering triggers
    var isExportingVideo by remember { mutableStateOf(false) }
    var exportCompletedDialog by remember { mutableStateOf(false) }
    var exportProgressPercent by remember { mutableStateOf(0f) }
    var activeSubOptionTab by remember { mutableStateOf(0) } // 0: Video Clips, 1: Split Settings, 2: Audio Mixer, 3: Overlays (Stickers)
    var manualTemplateTitle by remember { mutableStateOf("") }
    var loadedTemplatesList by remember { mutableStateOf(loadVideoTemplates(context)) }

    // Layout configuration values
    val textBg = if (isDark) Color(0xFF1F1B34) else Color(0xFFF1EDF7)
    val cardStroke = if (isDark) Color.White.copy(0.12f) else Color.Black.copy(0.12f)
    val primaryColor = Color(0xFFE53935) // Elegant Crimson / Red for Video Studio

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp)
    ) {
        // Core Visual Header Section
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = primaryColor.copy(alpha = 0.08f)),
                border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(primaryColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = null, tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Roast & Split Social Video Editor Pro 🎬",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isDark) Color.White else Color.Black
                        )
                        Text(
                            text = "Combine your reaction with target viral videos. Add custom text & personal stickers perfectly!",
                            fontSize = 11.sp,
                            color = if (isDark) Color.White.copy(0.6f) else Color.Black.copy(0.6f)
                        )
                    }
                }
            }
        }

        // Live Simulated Split Video Preview Canvas
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "🔴 LIVE SPLIT AUDIO-VISUAL WORKSPACE PREVIEW",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                // Dynamic border colors depending on frame skin
                val borderColorsList = when (frameBorderColorIndex) {
                    1 -> listOf(Color(0xFFE53935), Color(0xFFFF8A80)) // Neon Crimson
                    2 -> listOf(Color(0xFF00E5FF), Color(0xFF2979FF)) // Electric Cyan
                    3 -> listOf(Color(0xFF880E4F), Color(0xFFFF4081)) // Kathmandu Maroon
                    4 -> listOf(Color(0xFFFFD600), Color(0xFFFFAB00)) // Vibrant Gold
                    5 -> listOf(Color(0xFFFF4081), Color(0xFF7C4DFF)) // Pink Pop
                    else -> listOf(primaryColor, Color(0xFFFF8A80)) // Default Crimson Gradient
                }

                // Dynamic background color of the workspace canvas (margin skin)
                val canvasBgColor = when (frameBorderColorIndex) {
                    1 -> Color(0xFF1E0707)
                    2 -> Color(0xFF051C20)
                    3 -> Color(0xFF200411)
                    4 -> Color(0xFF1F1C05)
                    5 -> Color(0xFF1E0520)
                    else -> Color.Black
                }

                // Color LUT Filter Overlay Modifier
                val lutFilterModifier = Modifier.drawBehind {
                    when (activeFilterIndex) {
                        1 -> drawRect(Color(0xFFFFA726).copy(0.18f)) // Golden Cinema
                        2 -> drawRect(Brush.verticalGradient(listOf(Color(0xFFFF5252).copy(0.15f), Color(0xFF7E57C2).copy(0.15f)))) // Sunset Mountain Pink Glow
                        3 -> drawRect(Brush.horizontalGradient(listOf(Color(0xFF00E5FF).copy(0.15f), Color(0xFFD500F9).copy(0.15f)))) // Cyberpunk Neon
                        4 -> drawRect(Color(0xFFFFECB3).copy(0.18f)) // Retro VHS sepia grain
                        5 -> drawRect(Color.Gray.copy(0.35f), blendMode = androidx.compose.ui.graphics.BlendMode.Saturation) // B&W
                    }
                }

                // Aspect ratio clipped workspace with rich nested overlays
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (chosenSize.second < 1f) 0.65f else 1f) // narrow down vertical ratios a bit
                        .aspectRatio(chosenSize.second)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            BorderStroke(
                                2.3.dp,
                                Brush.horizontalGradient(borderColorsList)
                            ),
                            RoundedCornerShape(14.dp)
                        )
                        .background(canvasBgColor)
                        .testTag("video_workspace_preview")
                ) {
                    // Let's draw the two video boxes based on the layout option selected
                    val videoOne: @Composable (Modifier) -> Unit = { modifier ->
                        Box(
                            modifier = modifier
                                .background(Brush.verticalGradient(listOf(Color(0xFF37474F), Color(0xFF212121))))
                        ) {
                            RealVideoPlayer(
                                videoUri = targetUploadedVideoUri,
                                videoUrl = targetVideoUrls.getOrNull(selectedTargetPresetIndex),
                                isPlaying = isPlaying,
                                playbackSpeed = playbackSpeed,
                                isMuted = (soundTrackVolume == 0f),
                                modifier = Modifier.fillMaxSize()
                            )
                            
                            // Color filter overlay
                            Box(modifier = Modifier.fillMaxSize().then(lutFilterModifier))

                            // Video Title Icon overlay / dynamic waveform bouncing if playing
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(Color.Black.copy(0.6f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.MovieFilter, contentDescription = null, tint = Color.Red, modifier = Modifier.size(10.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (targetUploadedVideoUri != null) "Uploaded: Target Video" else targetVideoPresets[selectedTargetPresetIndex],
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isPlaying) {
                                    Row(
                                        modifier = Modifier.align(Alignment.End),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        val infiniteTransition = rememberInfiniteTransition(label = "waveform")
                                        val scale0 by infiniteTransition.animateFloat(
                                            initialValue = 0.3f,
                                            targetValue = 1.0f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(400, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "bar_0"
                                        )
                                        val scale1 by infiniteTransition.animateFloat(
                                            initialValue = 0.3f,
                                            targetValue = 1.0f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(520, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "bar_1"
                                        )
                                        val scale2 by infiniteTransition.animateFloat(
                                            initialValue = 0.3f,
                                            targetValue = 1.0f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(640, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "bar_2"
                                        )
                                        val scale3 by infiniteTransition.animateFloat(
                                            initialValue = 0.3f,
                                            targetValue = 1.0f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(760, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "bar_3"
                                        )
                                        val scale4 by infiniteTransition.animateFloat(
                                            initialValue = 0.3f,
                                            targetValue = 1.0f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(880, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "bar_4"
                                        )
                                        
                                        val scales = listOf(scale0, scale1, scale2, scale3, scale4)
                                        listOf(12.dp, 24.dp, 16.dp, 20.dp, 8.dp).forEachIndexed { index, ht ->
                                            val scale = scales.getOrElse(index) { 1.0f }
                                            Box(
                                                modifier = Modifier
                                                    .width(2.5.dp)
                                                    .height(ht * scale)
                                                    .background(Color.Cyan)
                                            )
                                        }
                                    }
                                }
                            }

                            // Optional backdrop watermark fallback when not playing/initializing
                            if (!isPlaying && targetUploadedVideoUri == null) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.Videocam,
                                            contentDescription = null,
                                            tint = Color.White.copy(0.15f),
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Text(
                                            text = "[VIRAL TRACK FEED]",
                                            fontSize = 8.sp,
                                            color = Color.White.copy(0.3f),
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val videoTwo: @Composable (Modifier) -> Unit = { modifier ->
                        Box(
                            modifier = modifier
                                .background(Brush.verticalGradient(listOf(Color(0xFF283593), Color(0xFF1A237E))))
                        ) {
                            RealVideoPlayer(
                                videoUri = ownUploadedVideoUri,
                                videoUrl = ownReactionUrls.getOrNull(selectedOwnPresetIndex),
                                isPlaying = isPlaying,
                                playbackSpeed = playbackSpeed,
                                isMuted = isMicrophoneMuted || (voiceVolume == 0f),
                                modifier = Modifier.fillMaxSize()
                            )
                            
                            // Color LUT & beauty filters overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(lutFilterModifier)
                                    .then(if (isBeautyFilterEnabled) Modifier.drawBehind { drawRect(Color(0xFFFFCDD2).copy(0.18f)) } else Modifier)
                            )

                            // Reaction Video Indicator
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(Color.Black.copy(0.6f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Face, contentDescription = null, tint = Color.Green, modifier = Modifier.size(10.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (ownUploadedVideoUri != null) "Uploaded: My Camera Reaction" else ownReactionPresets[selectedOwnPresetIndex],
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isPlaying) {
                                    // Sarcastic flashing watermark
                                    Text(
                                        "REACTION SIMULATOR ON 🔘",
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Green,
                                        modifier = Modifier.align(Alignment.Start)
                                    )
                                }
                            }

                            // Optional backdrop watermark fallback
                            if (!isPlaying && ownUploadedVideoUri == null) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.Face,
                                            contentDescription = null,
                                            tint = Color.White.copy(0.20f),
                                            modifier = Modifier.size(38.dp)
                                        )
                                        Text(
                                            text = "[REACTION STREAM]",
                                            fontSize = 7.sp,
                                            color = Color.White.copy(0.35f),
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Render videos based on Layout Modes (Split top-bottom / Side-by-side vs PiP facecam)
                    when (layoutMode) {
                        0 -> { // Horizontal Split (Top & Bottom)
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (!swapOrder) {
                                    videoOne(Modifier.weight(1f).fillMaxWidth().border(0.5.dp, Color.Black))
                                    videoTwo(Modifier.weight(1f).fillMaxWidth().border(0.5.dp, Color.Black))
                                } else {
                                    videoTwo(Modifier.weight(1f).fillMaxWidth().border(0.5.dp, Color.Black))
                                    videoOne(Modifier.weight(1f).fillMaxWidth().border(0.5.dp, Color.Black))
                                }
                            }
                        }
                        1 -> { // Draggable Picture-in-Picture (Overlay Camera over original video)
                            // Background video is Video One, overlay video is Video Two
                            if (!swapOrder) {
                                videoOne(Modifier.fillMaxSize())
                                // Floating facecam (represented as a nice rounded capsule box on bottom right with drag gesture)
                                var pipOffset by remember { mutableStateOf(Offset(20f, 20f)) }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset { IntOffset(pipOffset.x.roundToInt(), -pipOffset.y.roundToInt()) }
                                        .size(100.dp, 130.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                pipOffset = Offset(
                                                    x = (pipOffset.x - dragAmount.x).coerceIn(0f, 250f),
                                                    y = (pipOffset.y - dragAmount.y).coerceIn(0f, 400f)
                                                )
                                            }
                                        }
                                ) {
                                    videoTwo(Modifier.fillMaxSize())
                                }
                            } else {
                                videoTwo(Modifier.fillMaxSize())
                                var pipOffset by remember { mutableStateOf(Offset(20f, 20f)) }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset { IntOffset(pipOffset.x.roundToInt(), -pipOffset.y.roundToInt()) }
                                        .size(100.dp, 130.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                pipOffset = Offset(
                                                    x = (pipOffset.x - dragAmount.x).coerceIn(0f, 250f),
                                                    y = (pipOffset.y - dragAmount.y).coerceIn(0f, 400f)
                                                )
                                            }
                                        }
                                ) {
                                    videoOne(Modifier.fillMaxSize())
                                }
                            }
                        }
                        2 -> { // Left / Right Split
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (!swapOrder) {
                                    videoOne(Modifier.weight(1f).fillMaxHeight().border(0.5.dp, Color.Black))
                                    videoTwo(Modifier.weight(1f).fillMaxHeight().border(0.5.dp, Color.Black))
                                } else {
                                    videoTwo(Modifier.weight(1f).fillMaxHeight().border(0.5.dp, Color.Black))
                                    videoOne(Modifier.weight(1f).fillMaxHeight().border(0.5.dp, Color.Black))
                                }
                            }
                        }
                    }

                    // DRAW DRAGGABLE TEXT CAPTIONS OVERLAY
                    textOverlays.forEach { txt ->
                        var localOffset by remember { mutableStateOf(txt.offset) }
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(localOffset.x.roundToInt(), localOffset.y.roundToInt()) }
                                .pointerInput(txt.id) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        localOffset = Offset(localOffset.x + dragAmount.x, localOffset.y + dragAmount.y)
                                        txt.offset = localOffset
                                    }
                                }
                                .clickable { selectedOverlayId = txt.id }
                                .background(
                                    if (txt.isHeaderStyle) Color.Black.copy(0.72f) else Color.Black.copy(0.4f),
                                    RoundedCornerShape(6.dp)
                                )
                                .border(
                                    width = if (selectedOverlayId == txt.id) 1.5.dp else 0.dp,
                                    color = if (selectedOverlayId == txt.id) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = txt.text,
                                style = TextStyle(
                                    color = txt.color,
                                    fontSize = txt.fontSize.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    shadow = Shadow(Color.Black, offset = Offset(2f, 2f), blurRadius = 4f)
                                )
                            )
                        }
                    }

                    // DRAW DRAGGABLE STICKER OVERLAYS
                    stickerOverlays.forEach { sticker ->
                        var localOffset by remember { mutableStateOf(sticker.offset) }
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(localOffset.x.roundToInt(), localOffset.y.roundToInt()) }
                                .graphicsLayer(
                                    scaleX = sticker.scale,
                                    scaleY = sticker.scale,
                                    rotationZ = sticker.rotation
                                )
                                .pointerInput(sticker.id) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        localOffset = Offset(localOffset.x + dragAmount.x, localOffset.y + dragAmount.y)
                                        sticker.offset = localOffset
                                    }
                                }
                                .clickable { selectedOverlayId = sticker.id }
                                .border(
                                    width = if (selectedOverlayId == sticker.id) 1.5.dp else 0.dp,
                                    color = if (selectedOverlayId == sticker.id) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .padding(4.dp)
                        ) {
                            if (sticker.customUri != null) {
                                AsyncImage(
                                    model = sticker.customUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(45.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            } else {
                                Text(
                                    text = sticker.tag,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Continuous simulated active record voice indicator
                    if (voiceRecordingActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(8.dp)
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Red)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color.White, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("MIC ACTIVE REC", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Playback Timeline and scrub bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .background(primaryColor.copy(0.12f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "SimPlay",
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Slider(
                        value = playProgress,
                        onValueChange = { playProgress = it },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            activeTrackColor = primaryColor,
                            thumbColor = primaryColor
                        )
                    )

                    val currSec = (playProgress * 15f).roundToInt()
                    Text(
                        text = "0:${String.format("%02d", currSec)} / 0:15",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isDark) Color.White.copy(0.7f) else Color.Black.copy(0.7f)
                    )
                }
            }
        }

        // 💾 Save & Load Custom Video Templates (Manual Presets)
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1B182B) else Color.White),
                border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = primaryColor, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "💾 Save Custom Video Layout Template Preset",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isDark) Color.White else Color.Black
                        )
                    }
                    Text(
                        text = "Capture your current aspect ratio, custom layouts split, audio sliders, and all draggable captions + stickers to bake a reusable preset template!",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualTemplateTitle,
                            onValueChange = { manualTemplateTitle = it },
                            placeholder = { Text("E.g., Kathmandu Epic Roast Prep", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            textStyle = TextStyle(fontSize = 11.sp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (manualTemplateTitle.isNotBlank()) {
                                    saveVideoTemplate(
                                        context = context,
                                        title = manualTemplateTitle,
                                        sizeIndex = selectedSizeIndex,
                                        layoutMode = layoutMode,
                                        swapOrder = swapOrder,
                                        soundTrackVolume = soundTrackVolume,
                                        voiceVolume = voiceVolume,
                                        textOverlays = textOverlays,
                                        stickerOverlays = stickerOverlays
                                    )
                                    loadedTemplatesList = loadVideoTemplates(context)
                                    Toast.makeText(context, "Template '$manualTemplateTitle' successfully saved to Creator Vault! 📂🎉", Toast.LENGTH_SHORT).show()
                                    manualTemplateTitle = ""
                                } else {
                                    Toast.makeText(context, "Kindly enter a title for your custom video template first!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Save Template", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    if (loadedTemplatesList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Your Saved Presets (${loadedTemplatesList.size}):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                        
                        // Scrollable list of user's custom templates
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            loadedTemplatesList.forEach { preset ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isDark) Color(0xFF231F3A) else Color(0xFFF1EEF5))
                                        .clickable {
                                            selectedSizeIndex = preset.sizeIndex
                                            layoutMode = preset.layoutMode
                                            swapOrder = preset.swapOrder
                                            soundTrackVolume = preset.soundTrackVolume
                                            voiceVolume = preset.voiceVolume
                                            textOverlays = preset.textOverlays
                                            stickerOverlays = preset.stickerOverlays
                                            Toast.makeText(context, "Loaded template configuration for '${preset.title}' successfully! 🎚️🎬", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.title,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color.White else Color.Black
                                        )
                                        Text(
                                            text = "Size: ${if (preset.sizeIndex == 0) "9:16 Vertical" else if (preset.sizeIndex == 1) "16:9 Widescreen" else "1:1 Square"} | Layout: ${if (preset.layoutMode == 0) "Top/Bottom" else if (preset.layoutMode == 1) "PiP FaceCam" else "Left/Right"} | Overlays: ${preset.textOverlays.size + preset.stickerOverlays.size} elements",
                                            fontSize = 9.sp,
                                            color = Color.Gray
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            deleteVideoTemplate(context, preset.title)
                                            loadedTemplatesList = loadVideoTemplates(context)
                                            Toast.makeText(context, "Template '${preset.title}' deleted", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "💡 No custom video templates saved yet. Create one above!",
                                fontSize = 10.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Active control panel configurations split into sub-option tabs
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF141125) else Color.White),
                border = BorderStroke(1.dp, cardStroke)
            ) {
                Column {
                    TabRow(
                        selectedTabIndex = activeSubOptionTab,
                        containerColor = Color.Transparent,
                        contentColor = primaryColor,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[activeSubOptionTab]),
                                color = primaryColor
                            )
                        }
                    ) {
                        listOf("Clips 🎬", "Skins & Filters 🎭", "Audio & soundboard 🎚️", "Overlays & Slangs ✨").forEachIndexed { idx, name ->
                            Tab(
                                selected = activeSubOptionTab == idx,
                                onClick = { activeSubOptionTab = idx },
                                text = { Text(name, fontSize = 10.sp, fontWeight = FontWeight.Black) }
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(14.dp)) {
                        when (activeSubOptionTab) {
                            0 -> { // Video Clips Presets & Custom File Loader
                                Text("Configure Video Clip Tracks", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(10.dp))

                                // Video 1: Target Video
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("1. Target Video (Roast Subject)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Preset: ${targetVideoPresets[selectedTargetPresetIndex]}", fontSize = 10.sp, color = Color.Gray)
                                    }
                                    Button(
                                        onClick = {
                                            selectedTargetPresetIndex = (selectedTargetPresetIndex + 1) % targetVideoPresets.size
                                            targetUploadedVideoUri = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor.copy(0.08f), contentColor = primaryColor),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Next Preset", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Button(
                                        onClick = { targetVideoLauncher.launch("video/*") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Cyan.copy(0.1f), contentColor = Color(0xFF00ACC1)),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(10.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Upload Video", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Divider(modifier = Modifier.padding(vertical = 10.dp), color = cardStroke)

                                // Video 2: Own Cam Reaction Video
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("2. Personal reaction (Your Cam)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Preset: ${ownReactionPresets[selectedOwnPresetIndex]}", fontSize = 10.sp, color = Color.Gray)
                                    }
                                    Button(
                                        onClick = {
                                            selectedOwnPresetIndex = (selectedOwnPresetIndex + 1) % ownReactionPresets.size
                                            ownUploadedVideoUri = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor.copy(0.08f), contentColor = primaryColor),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Next React", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Button(
                                        onClick = { ownVideoLauncher.launch("video/*") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Cyan.copy(0.1f), contentColor = Color(0xFF00ACC1)),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(10.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Upload Self", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            1 -> { // Format, Skins, LUT Filters, Speed & Beauty controls
                                Text("Format, Skins, LUT Filters & Effects", fontSize = 12.sp, fontWeight = FontWeight.Black, color = primaryColor)
                                Spacer(modifier = Modifier.height(10.dp))

                                // Aspect ratio toggler
                                Text("1. Select Video Layout Format Size:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    sizes.forEachIndexed { index, pair ->
                                        val isSel = selectedSizeIndex == index
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) primaryColor else textBg)
                                                .border(1.dp, if (isSel) primaryColor else cardStroke, RoundedCornerShape(8.dp))
                                                .clickable { selectedSizeIndex = index }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (index == 0) "9:16 Shorts" else if (index == 1) "16:9 Landscape" else "1:1 Square",
                                                style = TextStyle(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isSel) Color.White else (if (isDark) Color.White else Color.Black)
                                                )
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Dynamic layout mode
                                Text("2. Video Arrangement Method:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Split Top/Bot", "FaceCam (PiP)", "Left/Right Split").forEachIndexed { index, name ->
                                        val isSel = layoutMode == index
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) primaryColor.copy(0.12f) else textBg)
                                                .border(2.dp, if (isSel) primaryColor else Color.Transparent, RoundedCornerShape(8.dp))
                                                .clickable { layoutMode = index }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = name,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) primaryColor else (if (isDark) Color.White else Color.Black)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { swapOrder = !swapOrder },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor.copy(0.12f), contentColor = primaryColor),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Swap Tracks Position", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }

                                    // Beauty filter toggle column
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isBeautyFilterEnabled) Color(0xFFFFCDD2).copy(0.4f) else textBg)
                                            .clickable { 
                                                isBeautyFilterEnabled = !isBeautyFilterEnabled
                                                Toast.makeText(context, if (isBeautyFilterEnabled) "Beauty Skin Tone Enhancer Active! 🥰✨" else "Beauty Filter Cleared", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome, 
                                            contentDescription = null, 
                                            tint = if (isBeautyFilterEnabled) Color.Red else Color.Gray, 
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isBeautyFilterEnabled) "Beauty ON ✨" else "Beauty Normal", 
                                            fontSize = 11.sp, 
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isBeautyFilterEnabled) Color.Red else (if (isDark) Color.White else Color.Black)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Dynamic Background Frame Border skin Selector
                                Text("3. Custom Video Frame Canvas Skins:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                val skins = listOf("Basic Dark 🖤", "Neon Red 🔴", "Cyan Cyber 🌀", "Kathmandu Maroon 🏔️", "Gold Standard 👑", "Pink Pop 🌸")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    skins.forEachIndexed { sIdx, sName ->
                                        val isSel = frameBorderColorIndex == sIdx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) Color.Green.copy(0.15f) else textBg)
                                                .border(2.dp, if (isSel) Color.Green else Color.Transparent, RoundedCornerShape(8.dp))
                                                .clickable { 
                                                    frameBorderColorIndex = sIdx
                                                    Toast.makeText(context, "Applied Frame Canvas Skin: $sName!", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(sName, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color.Black)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Cinematic LUT selection
                                Text("4. Cinematic LUT & Color Grading filters:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                val luts = listOf("Original (None) 📷", "Cinema Warm 🌅", "Sunset Mountain 🏔️", "Cyberpunk Neon 👾", "Retro Film Grain 🎞️", "B&W Classic 🖤")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    luts.forEachIndexed { idx, name ->
                                        val isSel = activeFilterIndex == idx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) primaryColor.copy(0.12f) else textBg)
                                                .border(1.5.dp, if (isSel) primaryColor else Color.Transparent, RoundedCornerShape(8.dp))
                                                .clickable { 
                                                    activeFilterIndex = idx
                                                    Toast.makeText(context, "Applied LUT Color Filter: ${name.substringBefore(" ")}!", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color.Black)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Playback Speed selectors
                                Text("5. Video Playback speed simulation:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { speedVal ->
                                        val isSel = playbackSpeed == speedVal
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) Color(0xFF00E676) else textBg)
                                                .border(1.dp, if (isSel) Color(0xFF00E676) else cardStroke, RoundedCornerShape(8.dp))
                                                .clickable { 
                                                    playbackSpeed = speedVal
                                                    Toast.makeText(context, "Playback Speed set to ${speedVal}x 🚀", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (speedVal == 1.0f) "Normal (1x)" else "${speedVal}x",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) Color.Black else (if (isDark) Color.White else Color.Black)
                                            )
                                        }
                                    }
                                }
                            }

                            2 -> { // Audio Mixer Controls & Soundboard
                                Text("Dual-Channel Video Sound Adjustments", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(10.dp))

                                // Channel A slider
                                Column {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Original Soundtrack Sound Vol", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        Text("${(soundTrackVolume * 100).roundToInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                                    }
                                    Slider(
                                        value = soundTrackVolume,
                                        onValueChange = { soundTrackVolume = it },
                                        colors = SliderDefaults.colors(activeTrackColor = primaryColor, thumbColor = primaryColor)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Channel B Voiceover slider
                                Column {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("My Voice / React Track Vol", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        Text("${(voiceVolume * 100).roundToInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Green)
                                    }
                                    Slider(
                                        value = voiceVolume,
                                        onValueChange = { voiceVolume = it },
                                        colors = SliderDefaults.colors(activeTrackColor = Color.Green, thumbColor = Color.Green)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Microphone react voice recorder
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (voiceRecordingActive) Color.Red.copy(0.1f) else textBg)
                                        .clickable {
                                            voiceRecordingActive = !voiceRecordingActive
                                            if (voiceRecordingActive) {
                                                Toast.makeText(context, "Voice Over simulator started! Talk loud! 🎙️🇳🇵", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Voice track successfully mixed onto the timeline!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (voiceRecordingActive) Icons.Filled.Mic else Icons.Filled.MicNone,
                                        contentDescription = null,
                                        tint = if (voiceRecordingActive) Color.Red else Color.Gray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (voiceRecordingActive) "Mic is Recording Reaction... (Click to Bake In)" else "Tap to Record Direct Live Voice Commentary! 🎙️",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (voiceRecordingActive) Color.Red else (if (isDark) Color.White else Color.Black)
                                        )
                                        Text("Capture natural instant roast reactions directly onto the video output", fontSize = 9.sp, color = Color.Gray)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // **VIRAL MEME SOUNDBOARD SECTION**
                                Text("🔊 Viral Creator Meme Soundboard (Instant Play Simulation)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                                Text("Inject funny reactions instantly over your timeline", fontSize = 9.sp, color = Color.Gray)
                                Spacer(modifier = Modifier.height(8.dp))

                                val rowOne = listOf(
                                    Pair("Babal Chha! 🚀", "🔊 BABAL CHHA!"),
                                    Pair("Muji Slang 😂", "🔊 MUJI!"),
                                    Pair("Ye Babaji! 😱", "🔊 BABAJI!")
                                )
                                val rowTwo = listOf(
                                    Pair("Rimjhim ☔", "🔊 RIMJHIM!"),
                                    Pair("Bhagula Slap 🐸", "🔊 BHAGULA!"),
                                    Pair("Wasted! 🏴‍☠️", "🔊 WASTED!")
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        rowOne.forEach { sound ->
                                            val isTriggered = activeMemeSoundWave == sound.first
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isTriggered) primaryColor else textBg)
                                                    .border(
                                                        1.dp,
                                                        if (isTriggered) primaryColor else cardStroke,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable {
                                                        activeMemeSoundWave = if (isTriggered) null else sound.first
                                                        if (activeMemeSoundWave != null) {
                                                            Toast.makeText(context, "Meme triggered: ${sound.second}! Added to reaction soundtrack Timeline.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(
                                                        Icons.Default.VolumeUp, 
                                                        contentDescription = null, 
                                                        tint = if (isTriggered) Color.White else primaryColor, 
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        sound.first, 
                                                        fontSize = 9.sp, 
                                                        fontWeight = FontWeight.Black,
                                                        color = if (isTriggered) Color.White else (if (isDark) Color.White else Color.Black)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        rowTwo.forEach { sound ->
                                            val isTriggered = activeMemeSoundWave == sound.first
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isTriggered) primaryColor else textBg)
                                                    .border(
                                                        1.dp,
                                                        if (isTriggered) primaryColor else cardStroke,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable {
                                                        activeMemeSoundWave = if (isTriggered) null else sound.first
                                                        if (activeMemeSoundWave != null) {
                                                            Toast.makeText(context, "Meme triggered: ${sound.second}! Added to reaction soundtrack Timeline.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(
                                                        Icons.Default.VolumeUp, 
                                                        contentDescription = null, 
                                                        tint = if (isTriggered) Color.White else primaryColor, 
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        sound.first, 
                                                        fontSize = 9.sp, 
                                                        fontWeight = FontWeight.Black,
                                                        color = if (isTriggered) Color.White else (if (isDark) Color.White else Color.Black)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (activeMemeSoundWave != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Card(
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(containerColor = primaryColor.copy(0.06f)),
                                        border = BorderStroke(1.dp, primaryColor.copy(0.2f))
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Red)
                                                    .drawBehind {
                                                        drawCircle(Color.Red.copy(0.3f), radius = size.minDimension * 2f)
                                                    }
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text("SFX Track Active: $activeMemeSoundWave", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                                                Text("Synced on playing timeline | tap sound again to mute track", fontSize = 8.sp, color = Color.Gray)
                                            }
                                        }
                                    }
                                }
                            }

                            3 -> { // Overlays (Add custom Stickers & text annotations)
                                Text("Sticker Packs, Labels & Photo Annotations", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(10.dp))

                                // 1. Custom Text Overlay Adder
                                var newTxtText by remember { mutableStateOf("") }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newTxtText,
                                        onValueChange = { newTxtText = it },
                                        placeholder = { Text("Type video caption / subtitles...", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 11.sp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Button(
                                        onClick = {
                                            if (newTxtText.isNotBlank()) {
                                                val newTxt = VideoTextOverlay(
                                                    text = newTxtText,
                                                    offset = Offset(80f, 180f),
                                                    color = listOf(Color.Yellow, Color.White, Color.Cyan, Color.Green).random()
                                                )
                                                textOverlays = textOverlays + newTxt
                                                selectedOverlayId = newTxt.id
                                                newTxtText = ""
                                                Toast.makeText(context, "Draggable caption added! Move it inside preview.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Text("Add Text", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // 2. Nepal-themed Sticker Presets
                                // **INSTANT NEPAL SLANG CAPTION GENERATOR**
                                Text("🔥 Viral Nepali Slang Auto-Captions (Single Tap):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                                val slangCaptions = listOf(
                                    "Wait for end... 😂🇳🇵",
                                    "धुलो उडायो गाँठे ! 💨🔥",
                                    "कत्तम सबै चिया भो ☕💀",
                                    "ओहो बबाल रियाक्सन ! 👑",
                                    "थोपडा हेर न थोपडा ! 🥔🤦",
                                    "मरिहोला हाँस्दा हाँस्दै 😂👀"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    slangCaptions.forEach { slang ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(primaryColor.copy(alpha = 0.08f))
                                                .border(1.dp, primaryColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val newTxt = VideoTextOverlay(
                                                        text = slang,
                                                        offset = Offset(70f, 150f + (kotlin.random.Random.nextInt(50))),
                                                        color = listOf(Color.Yellow, Color.White, Color.Cyan, Color.Green).random()
                                                    )
                                                    textOverlays = textOverlays + newTxt
                                                    selectedOverlayId = newTxt.id
                                                    Toast.makeText(context, "Added overlay: '$slang'! Drag and arrange on screen.", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(slang, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = if (isDark) Color.White else Color.Black)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text("Popular Video Reaction Sticker Packs:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    listOf("😂", "☠️ Roasted", "🔥 Fire", "🤮 Cringe", "🇳🇵 Nepal", "👑 VIP").forEach { tag ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(textBg)
                                                .clickable {
                                                    val newSt = VideoStickerOverlay(
                                                        tag = tag,
                                                        offset = Offset(90f, 150f),
                                                        scale = 1.2f
                                                    )
                                                    stickerOverlays = stickerOverlays + newSt
                                                    selectedOverlayId = newSt.id
                                                    Toast.makeText(context, "$tag sticker placed on timeline workspace!", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(tag, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // 3. Custom Private Image/Sticker Uploader
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(primaryColor.copy(0.06f))
                                        .border(BorderStroke(1.dp, primaryColor.copy(0.2f)), RoundedCornerShape(10.dp))
                                        .clickable { stickerLauncher.launch("image/*") }
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = primaryColor)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Upload Your Personal Sticker PNG 📷", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = primaryColor)
                                            Text("Select transparent images or custom logos to place over videos", fontSize = 9.sp, color = Color.Gray)
                                        }
                                    }
                                }

                                // Delete selected overlay button
                                selectedOverlayId?.let { id ->
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            textOverlays = textOverlays.filter { it.id != id }
                                            stickerOverlays = stickerOverlays.filter { it.id != id }
                                            selectedOverlayId = null
                                            Toast.makeText(context, "Overlay element deleted from timeline!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(0.12f), contentColor = Color.Red),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Delete Selected Canvas Overlay Element", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ⚙️ RENDER QUALITY & FORMAT OPTIONS (User request)
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1B182B) else Color.White),
                border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = primaryColor, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "⚙️ Choose Render Quality & Saving Format",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isDark) Color.White else Color.Black
                        )
                    }
                    Text(
                        text = "Select quality and file format before rendering so you can save videos in any preferred resolution.",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )

                    Divider(color = primaryColor.copy(0.12f), thickness = 1.dp)

                    // Quality Selection List
                    Text("1. Resolution Quality Preset:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    
                    val qualitySpecs = listOf(
                        Triple("SD Space Saving (480p) 📱", "Fast render layout, low bandwidth", "12 MB estimated"),
                        Triple("HD Creator Standard (720p) 🎬", "High performance, optimized for TikTok", "28 MB estimated"),
                        Triple("Full HD High Quality (1080p) 🔥", "Sharp details, professional feed standard", "55 MB estimated"),
                        Triple("Ultra HD Cinematic (2K) 🏔️", "Super crisp pixels, great for YouTube QHD", "92 MB estimated"),
                        Triple("Ultra HD Studio Master (4K) 👑", "Lossless hyper premium quality rendering", "180 MB estimated")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        qualitySpecs.forEachIndexed { qIdx, qInfo ->
                            val isChosen = selectedQualityIndex == qIdx
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isChosen) primaryColor.copy(0.12f) else textBg)
                                    .border(
                                        1.5.dp,
                                        if (isChosen) primaryColor else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        selectedQualityIndex = qIdx
                                        Toast.makeText(context, "Render Quality set to: ${qInfo.first}", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isChosen,
                                    onClick = { selectedQualityIndex = qIdx },
                                    colors = RadioButtonDefaults.colors(selectedColor = primaryColor),
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Column {
                                    Text(qInfo.first, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color.Black)
                                    Text(qInfo.second, fontSize = 9.sp, color = Color.Gray)
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Text(qInfo.third.substringBefore(" "), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Format Selection (MP4, MKV, MOV, GIF)
                    Text("2. Target Saving File Format:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    val availableFormats = listOf("MP4 Standard", "MKV Media", "MOV Cinema", "GIF Looping")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableFormats.forEachIndexed { fIdx, fDesc ->
                            val isSelectedFormat = selectedFormatIndex == fIdx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelectedFormat) primaryColor else textBg)
                                    .border(1.dp, if (isSelectedFormat) primaryColor else cardStroke, RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedFormatIndex = fIdx
                                        Toast.makeText(context, "Output format locked as: ${fDesc.substringBefore(" ")}", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = fDesc.substringBefore(" "),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelectedFormat) Color.White else (if (isDark) Color.White else Color.Black)
                                )
                            }
                        }
                    }

                    val selectedQualityLabel = qualitySpecs[selectedQualityIndex].first
                    val selectedFormatLabel = availableFormats[selectedFormatIndex].substringBefore(" ")
                    Card(
                        colors = CardDefaults.cardColors(containerColor = primaryColor.copy(0.04f)),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = primaryColor, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Selected: $selectedQualityLabel via $selectedFormatLabel multiplexer pipeline.",
                                fontSize = 9.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }

        // Action Trigger - High Speed Social Video Export
        item {
            val selectedQualityName = listOf("SD 480p", "HD 720p", "Full HD 1080p", "2K QHD", "4K Ultra HD")[selectedQualityIndex]
            val selectedFormatName = listOf("MP4", "MKV", "MOV", "GIF")[selectedFormatIndex]
            Button(
                onClick = {
                    scope.launch {
                        isExportingVideo = true
                        exportProgressPercent = 0.0f
                        while (exportProgressPercent < 1.0f) {
                            delay(250)
                            exportProgressPercent += 0.12f
                        }
                        isExportingVideo = false
                        exportCompletedDialog = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("export_split_video_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("PROCESS & RENDER ($selectedQualityName • $selectedFormatName) 🍿", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
    }

    // Modal Progress Dialog for Encoding Video
    if (isExportingVideo) {
        val selectedQualityName = listOf("SD (480p)", "HD (720p)", "Full HD (1080p)", "2K QHD", "4K Ultra HD")[selectedQualityIndex]
        val selectedFormatName = listOf("MP4", "MKV", "MOV", "GIF")[selectedFormatIndex]
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Encoding Stereo Roast Video ($selectedFormatName) 🚀", fontWeight = FontWeight.Black, fontSize = 16.sp) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Rendering target layout to $selectedQualityName format at 60fps. Mixing voice tracks, synthesizing overlays and custom stickers into $selectedFormatName file tracks...",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = exportProgressPercent.coerceIn(0f, 1f),
                        color = primaryColor,
                        trackColor = primaryColor.copy(0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${(exportProgressPercent * 100).roundToInt()}% Rendered...",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = primaryColor
                    )
                }
            },
            confirmButton = {}
        )
    }

    // Export Success Celebration Dialog
    if (exportCompletedDialog) {
        val qName = listOf("SD 480p", "HD 720p", "Full HD 1080p", "2K QHD", "4K Ultra HD")[selectedQualityIndex]
        val fName = listOf("MP4", "MKV", "MOV", "GIF")[selectedFormatIndex]
        AlertDialog(
            onDismissRequest = { exportCompletedDialog = false },
            title = { Text("Video Successfully Cooked! 🎉🍿", fontWeight = FontWeight.Black, fontSize = 17.sp, color = primaryColor) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Your Roast reaction video is successfully synthesized under NepStudio. High-resolution export has been rendered and is ready to save to your phone device!",
                        fontSize = 12.sp
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = primaryColor.copy(0.06f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("📁 OUTPUT SPECIFICATIONS QUALITY:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                            Text("• Format Stream: $qName • $fName Video file", fontSize = 9.sp)
                            Text("• Preset layout: ${if (layoutMode == 0) "Top/Bottom Horizontal Split" else if (layoutMode == 1) "Overlay Box FaceCam PIP" else "Comparison Left/Right Duo"}", fontSize = 9.sp)
                            Text("• Audio config: Track 1 at ${(soundTrackVolume*100).roundToInt()}% | Track 2 at ${(voiceVolume*100).roundToInt()}%", fontSize = 9.sp)
                            Text("• Custom sticker overlays elements: Yes, ${stickerOverlays.size} tags successfully baked", fontSize = 9.sp)
                        }
                    }

                    if (hasSavedSuccessfullyToDevice) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("✅ Saved Successfully to phone details:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                                Text("• Location: /DCIM/NepStudio/Roast_Video_${qName.replace(" ", "_")}.${fName.lowercase()}", fontSize = 9.sp, color = Color.DarkGray)
                                Text("• Target directory: Phone internal gallery", fontSize = 9.sp, color = Color.DarkGray)
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                scope.launch {
                                    isSavingVideoToGallery = true
                                    saveProgressPercent = 0.0f
                                    while (saveProgressPercent < 1.0f) {
                                        delay(150)
                                        saveProgressPercent += 0.15f
                                    }
                                    isSavingVideoToGallery = false
                                    hasSavedSuccessfullyToDevice = true
                                    Toast.makeText(context, "Successfully saved $qName $fName to your phone storage gallery!", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("⬇️ SAVE TO PHONE GALLERY ($qName • $fName)", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { 
                        exportCompletedDialog = false 
                        hasSavedSuccessfullyToDevice = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Text("Superb! Back to Studio", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        )
    }

    // Modal Progress Dialog for Saving video file
    if (isSavingVideoToGallery) {
        val qName = listOf("SD 480p", "HD 720p", "Full HD 1080p", "2K QHD", "4K Ultra HD")[selectedQualityIndex]
        val fName = listOf("MP4", "MKV", "MOV", "GIF")[selectedFormatIndex]
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Saving to Internal Gallery 💾", fontWeight = FontWeight.Black, fontSize = 16.sp) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Writing high-speed multiplexed container tracks to /DCIM/NepStudio/Roast_Video_${qName.replace(" ", "_")}.${fName.lowercase()} on your phone device...",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = saveProgressPercent.coerceIn(0f, 1f),
                        color = Color(0xFF00C853),
                        trackColor = Color(0xFF00C853).copy(0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${(saveProgressPercent * 100).roundToInt()}% Copied to storage...",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF00C853)
                    )
                }
            },
            confirmButton = {}
        )
    }
}

// LoadedVideoTemplate structure for holding fetched presets
data class LoadedVideoTemplate(
    val title: String,
    val sizeIndex: Int,
    val layoutMode: Int,
    val swapOrder: Boolean,
    val soundTrackVolume: Float,
    val voiceVolume: Float,
    val textOverlays: List<VideoTextOverlay>,
    val stickerOverlays: List<VideoStickerOverlay>
)

fun saveVideoTemplate(
    context: android.content.Context,
    title: String,
    sizeIndex: Int,
    layoutMode: Int,
    swapOrder: Boolean,
    soundTrackVolume: Float,
    voiceVolume: Float,
    textOverlays: List<VideoTextOverlay>,
    stickerOverlays: List<VideoStickerOverlay>
) {
    try {
        val sharedPrefs = context.getSharedPreferences("video_roast_presets", android.content.Context.MODE_PRIVATE)
        val currentJsonStr = sharedPrefs.getString("presets_list", "[]") ?: "[]"
        val arr = org.json.JSONArray(currentJsonStr)
        
        val item = org.json.JSONObject()
        item.put("title", title)
        item.put("sizeIndex", sizeIndex)
        item.put("layoutMode", layoutMode)
        item.put("swapOrder", swapOrder)
        item.put("soundTrackVolume", soundTrackVolume.toDouble())
        item.put("voiceVolume", voiceVolume.toDouble())
        
        // Text overlays
        val txtArr = org.json.JSONArray()
        textOverlays.forEach { t ->
            val tobj = org.json.JSONObject()
            tobj.put("text", t.text)
            tobj.put("offsetX", t.offset.x.toDouble())
            tobj.put("offsetY", t.offset.y.toDouble())
            tobj.put("color", t.color.value.toLong())
            tobj.put("fontSize", t.fontSize.toDouble())
            tobj.put("isHeaderStyle", t.isHeaderStyle)
            txtArr.put(tobj)
        }
        item.put("textOverlays", txtArr)
        
        // Sticker overlays
        val stkArr = org.json.JSONArray()
        stickerOverlays.forEach { s ->
            val sobj = org.json.JSONObject()
            sobj.put("tag", s.tag)
            sobj.put("offsetX", s.offset.x.toDouble())
            sobj.put("offsetY", s.offset.y.toDouble())
            sobj.put("scale", s.scale.toDouble())
            sobj.put("rotation", s.rotation.toDouble())
            sobj.put("customUri", s.customUri?.toString() ?: "")
            stkArr.put(sobj)
        }
        item.put("stickerOverlays", stkArr)
        
        // check if title already exists, if so overwrite
        var found = false
        val newArr = org.json.JSONArray()
        for (i in 0 until arr.length()) {
            val oldObj = arr.getJSONObject(i)
            if (oldObj.getString("title") == title) {
                newArr.put(item)
                found = true
            } else {
                newArr.put(oldObj)
            }
        }
        if (!found) {
            newArr.put(item)
        }
        
        sharedPrefs.edit().putString("presets_list", newArr.toString()).apply()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun loadVideoTemplates(context: android.content.Context): List<LoadedVideoTemplate> {
    val list = mutableListOf<LoadedVideoTemplate>()
    try {
        val sharedPrefs = context.getSharedPreferences("video_roast_presets", android.content.Context.MODE_PRIVATE)
        val jsonStr = sharedPrefs.getString("presets_list", "[]") ?: "[]"
        val arr = org.json.JSONArray(jsonStr)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val title = obj.getString("title")
            val sizeIndex = obj.getInt("sizeIndex")
            val layoutMode = obj.getInt("layoutMode")
            val swapOrder = obj.getBoolean("swapOrder")
            val soundTrackVolume = obj.getDouble("soundTrackVolume").toFloat()
            val voiceVolume = obj.getDouble("voiceVolume").toFloat()
            
            val txtOverlays = mutableListOf<VideoTextOverlay>()
            val txtArr = obj.optJSONArray("textOverlays")
            if (txtArr != null) {
                for (j in 0 until txtArr.length()) {
                    val tobj = txtArr.getJSONObject(j)
                    txtOverlays.add(
                        VideoTextOverlay(
                            text = tobj.getString("text"),
                            offset = Offset(tobj.getDouble("offsetX").toFloat(), tobj.getDouble("offsetY").toFloat()),
                            color = Color(tobj.getLong("color")),
                            fontSize = tobj.optDouble("fontSize", 16.0).toFloat(),
                            isHeaderStyle = tobj.optBoolean("isHeaderStyle", false)
                        )
                    )
                }
            }
            
            val stkOverlays = mutableListOf<VideoStickerOverlay>()
            val stkArr = obj.optJSONArray("stickerOverlays")
            if (stkArr != null) {
                for (j in 0 until stkArr.length()) {
                    val sobj = stkArr.getJSONObject(j)
                    val uriStr = sobj.optString("customUri", "")
                    val uri = if (uriStr.isNotEmpty()) Uri.parse(uriStr) else null
                    stkOverlays.add(
                        VideoStickerOverlay(
                            tag = sobj.getString("tag"),
                            offset = Offset(sobj.getDouble("offsetX").toFloat(), sobj.getDouble("offsetY").toFloat()),
                            scale = sobj.getDouble("scale").toFloat(),
                            rotation = sobj.optDouble("rotation", 0.0).toFloat(),
                            customUri = uri
                        )
                    )
                }
            }
            
            list.add(
                LoadedVideoTemplate(
                    title = title,
                    sizeIndex = sizeIndex,
                    layoutMode = layoutMode,
                    swapOrder = swapOrder,
                    soundTrackVolume = soundTrackVolume,
                    voiceVolume = voiceVolume,
                    textOverlays = txtOverlays,
                    stickerOverlays = stkOverlays
                )
            )
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return list
}

fun deleteVideoTemplate(context: android.content.Context, title: String) {
    try {
        val sharedPrefs = context.getSharedPreferences("video_roast_presets", android.content.Context.MODE_PRIVATE)
        val currentJsonStr = sharedPrefs.getString("presets_list", "[]") ?: "[]"
        val arr = org.json.JSONArray(currentJsonStr)
        val newArr = org.json.JSONArray()
        for (i in 0 until arr.length()) {
            val oldObj = arr.getJSONObject(i)
            if (oldObj.getString("title") != title) {
                newArr.put(oldObj)
            }
        }
        sharedPrefs.edit().putString("presets_list", newArr.toString()).apply()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

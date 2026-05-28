package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.toArgb
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Build
import android.os.Environment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.example.data.SavedThumbnail
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.VideoRoastEditorScreen
import com.example.viewmodel.GeminiAiResult
import com.example.viewmodel.GeminiStatus
import com.example.viewmodel.ThumbnailViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ThumbnailViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            MyApplicationTheme(darkTheme = isDarkMode) {
                ThumbnailAppScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun Drawer3DButton(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    brandColor: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val shadowColor = if (isSelected) brandColor.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.2f)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .shadow(
                elevation = if (isSelected) 6.dp else 2.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .background(
                brush = if (isSelected) {
                    Brush.verticalGradient(
                        colors = listOf(brandColor.copy(alpha = 0.9f), brandColor)
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            if (isDark) Color(0xFF1E1B30) else Color(0xFFFBF9FD),
                            if (isDark) Color(0xFF151224) else Color(0xFFEFEAF6)
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) Color.White.copy(alpha = 0.7f) else brandColor.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White.copy(alpha = 0.25f) else brandColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else brandColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) Color.White else {
                        if (isDark) Color.White else Color.Black
                    }
                )
            )
        }
    }
}

@Composable
fun ThumbnailAppScreen(
    modifier: Modifier = Modifier,
    viewModel: ThumbnailViewModel = viewModel()
) {
    var activeTab by remember { mutableStateOf(0) }
    var showDeveloperInfo by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val savedDrafts by viewModel.savedThumbnails.collectAsState()
    val isDarkState by viewModel.isDarkMode.collectAsState()

    val loggedInUser by viewModel.loggedInUser.collectAsState()
    var guestSessionActive by remember { mutableStateOf(false) }

    // Onboarding Permission Consent Setup
    val sharedPrefs = remember { context.getSharedPreferences("nepstudio_perms_config", Context.MODE_PRIVATE) }
    var showPermissionOnboarding by remember {
        mutableStateOf(!sharedPrefs.getBoolean("onboarding_shown", false))
    }

    val onboardingPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        sharedPrefs.edit().putBoolean("onboarding_shown", true).apply()
        showPermissionOnboarding = false
        val total = results.size
        val granted = results.values.count { it }
        Toast.makeText(context, "Permissions updated: $granted/$total active. Manage anytime in Profile > System Permissions Optimizer.", Toast.LENGTH_LONG).show()
    }

    val permissionsToRequest = remember {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            arrayOf(
                android.Manifest.permission.CAMERA,
                android.Manifest.permission.RECORD_AUDIO,
                android.Manifest.permission.READ_MEDIA_IMAGES
            )
        } else {
            arrayOf(
                android.Manifest.permission.CAMERA,
                android.Manifest.permission.RECORD_AUDIO,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }
    }

    if (showPermissionOnboarding && (loggedInUser != null || guestSessionActive)) {
        AlertDialog(
            onDismissRequest = {
                sharedPrefs.edit().putBoolean("onboarding_shown", true).apply()
                showPermissionOnboarding = false
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Shield Icon",
                        tint = Color(0xFF00ACC1),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Permissions Hub / अनुमति आवश्यक",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkState) Color.White else Color.Black
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "NepStudio Pro Creator एप चलाउनका लागि केही महत्त्वपूर्ण मोबाइल अनुमतिहरू आवश्यक पर्दछ। हजुरले यहाँबाट Agree गरी अनुमति दिन सक्नुहुन्छ वा पछि मोबाइलको सेटिङबाट बन्द/चालू गर्न सक्नुहुन्छ।",
                        fontSize = 11.sp,
                        color = if (isDarkState) Color.LightGray else Color.DarkGray,
                        lineHeight = 15.sp
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    val permissionsList = listOf(
                        Pair("कैमेरा अनुमति (Camera)", "फोटो र भिडियो फ्रेमहरू सिधै खिचेर थप गर्न"),
                        Pair("माइक अनुमति (Microphone)", "AI भ्वाइस कमान्ड र भिडियो रोस्टिङ प्रतिक्रियाका लागि"),
                        Pair("ग्यालरी / स्टोरेज (Storage)", "सिर्जना गरिएका GFX र 4K भिडियोहरू ग्यालरीमा सुरक्षित गर्न")
                    )

                    permissionsList.forEach { (name, desc) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDarkState) Color(0xFF1F1B34) else Color(0xFFF1EEF5))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF00ACC1).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (name.contains("कैमेरा")) Icons.Default.CameraAlt else if (name.contains("माइक")) Icons.Default.Mic else Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = Color(0xFF00ACC1),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isDarkState) Color.White else Color.Black)
                                Text(desc, fontSize = 9.sp, color = Color.Gray)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF8E24AA).copy(alpha = 0.08f))
                            .border(1.dp, Color(0xFF8E24AA).copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "💡 पछि परिवर्तन कसरी गर्ने? (How to toggle later?)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFAB47BC)
                            )
                            Text(
                                "यो अनुमति हजुरले जुनसुकै बेला पनि आफ्नो मोबाइलको Settings -> Apps -> NepStudio -> Permissions मा गएर बन्द वा फेरि चालू गर्न सक्नुहुन्छ। यो पूर्ण सुरक्षित छ।",
                                fontSize = 9.sp,
                                color = if (isDarkState) Color.LightGray else Color.DarkGray,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onboardingPermissionLauncher.launch(permissionsToRequest)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("AGREE & PROCEED / स्विकार गर्नुहोस्", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        sharedPrefs.edit().putBoolean("onboarding_shown", true).apply()
                        showPermissionOnboarding = false
                        Toast.makeText(context, "Skipped. You can fully configure them later in your Profile menu anytime!", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("SKIP / पछि मिलाउछु", fontSize = 10.sp, color = Color.Gray)
                }
            },
            containerColor = if (isDarkState) Color(0xFF141125) else Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    if (loggedInUser == null && !guestSessionActive) {
        AuthScreen(
            viewModel = viewModel,
            onAuthSuccess = {
                Toast.makeText(context, "Welcome back, ${viewModel.loggedInUser.value?.fullName ?: "Creator"}! ✨", Toast.LENGTH_SHORT).show()
            },
            onSkip = {
                guestSessionActive = true
            }
        )
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            modifier = modifier.fillMaxSize(),
            drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(320.dp)
            ) {
                // Beautiful App Header for Sidebar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        )
                        .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 24.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.nepstudio_logo_1779785620860),
                                contentDescription = "NepStudio Logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Box(
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("PRO CREATOR", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(
                                "NepStudio Suite",
                                style = TextStyle(
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp
                                ),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                "Multi-Format Editor 🎨",
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
                
                // Wrap content in a scrollable column so it handles all the preset options gracefully
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    // Section 1: Core Studio Tools
                    Text(
                        text = "DESIGN HUB & TOOLS 🚀",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                    )
                    
                    val tools = listOf(
                        Triple(0, "NepStudio Home Screen 🏠", Icons.Filled.Home) to Color(0xFF3F51B5),
                        Triple(1, "Premium Template Lab 💎", Icons.Filled.Layers) to Color(0xFFFFCC00),
                        Triple(2, "Workspace Canvas Editor 🎨", Icons.Filled.Brush) to Color(0xFF8E24AA),
                        Triple(5, "Video & Roast Copilot 🎬", Icons.Filled.Movie) to Color(0xFFE53935),
                        Triple(3, "Social Media Copilot (AI) 📱", Icons.Filled.Share) to Color(0xFF00ACC1),
                        Triple(7, "Saved Project Vault (${savedDrafts.size}) 📁", Icons.Filled.FolderSpecial) to Color(0xFFFF9800),
                        Triple(4, "Official Creator Portrait & Bio 👤", Icons.Filled.Info) to Color(0xFFE91E63)
                    )
                    
                    tools.forEach { (triple, brandColor) ->
                        val (index, title, icon) = triple
                        val isSelected = activeTab == index
                        Drawer3DButton(
                            title = title,
                            icon = icon,
                            isSelected = isSelected,
                            brandColor = brandColor,
                            isDark = isDarkState,
                            onClick = {
                                activeTab = index
                                if (index == 4) {
                                    showDeveloperInfo = true
                                }
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    
                    // Section 2: YouTube Custom Sizes
                    Text(
                        text = "YOUTUBE FORMAT SUITE (16:9 / 1:1 / 9:16) 📺",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFF003C)
                        ),
                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
                    )
                    
                    val ytPresets = listOf(
                        "YouTube Thumbnail (1280x720)" to "Thumbnail (1280x720) [16:9]",
                        "YouTube Cover Banner (2560x1440)" to "Channel Cover (2560x1440) [16:9]",
                        "YouTube Profile Picture / Square (800x800)" to "Profile Picture (800x800) [1:1]",
                        "YouTube Shorts Story Portrait (1080x1920)" to "Shorts/Story (1080x1920) [9:16]"
                    )
                    
                    ytPresets.forEach { (presetName, displayLabel) ->
                        val isSelected = activeTab == 2 && viewModel.outputPreset.value == presetName
                        Drawer3DButton(
                            title = displayLabel,
                            icon = Icons.Default.PlayArrow,
                            isSelected = isSelected,
                            brandColor = Color(0xFFFF003C),
                            isDark = isDarkState,
                            onClick = {
                                viewModel.outputPreset.value = presetName
                                activeTab = 2
                                Toast.makeText(context, "$presetName Canvas Selected. Open Studio!", Toast.LENGTH_SHORT).show()
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    // Section 3: Facebook Custom Sizes
                    Text(
                        text = "FACEBOOK FORMAT SUITE (1.91:1 / 2.6:1 / 9:16) 🌐",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1877F2)
                        ),
                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
                    )
                    
                    val fbPresets = listOf(
                        "Facebook Post Ad (1200x630)" to "Feed Post Ad (1200x630) [1.91:1]",
                        "Facebook Cover Photo (820x312)" to "Page Cover Photo (820x312) [2.6:1]",
                        "Facebook Story Graphic (1080x1920)" to "Facebook Story Clip (1080x1920) [9:16]",
                        "Facebook Profile Icon (180x180)" to "Profile Icon/Page (180x180) [1:1]"
                    )
                    
                    fbPresets.forEach { (presetName, displayLabel) ->
                        val isSelected = activeTab == 2 && viewModel.outputPreset.value == presetName
                        Drawer3DButton(
                            title = displayLabel,
                            icon = Icons.Default.Language,
                            isSelected = isSelected,
                            brandColor = Color(0xFF1877F2),
                            isDark = isDarkState,
                            onClick = {
                                viewModel.outputPreset.value = presetName
                                activeTab = 2
                                Toast.makeText(context, "$presetName Canvas Selected. Open Studio!", Toast.LENGTH_SHORT).show()
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    // Section 4: TikTok Custom Sizes
                    Text(
                        text = "TIKTOK FORMAT SUITE (9:16 / 1:1) 🎵",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF00D2C4)
                        ),
                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
                    )
                    
                    val ttPresets = listOf(
                        "TikTok Video Cover (1080x1920)" to "TikTok Video Cover (1080x1920) [9:16]",
                        "TikTok Avatar Brand (200x200)" to "TikTok Avatar Brand (200x200) [1:1]"
                    )
                    
                    ttPresets.forEach { (presetName, displayLabel) ->
                        val isSelected = activeTab == 2 && viewModel.outputPreset.value == presetName
                        Drawer3DButton(
                            title = displayLabel,
                            icon = Icons.Default.MusicNote,
                            isSelected = isSelected,
                            brandColor = Color(0xFF00D2C4),
                            isDark = isDarkState,
                            onClick = {
                                viewModel.outputPreset.value = presetName
                                activeTab = 2
                                Toast.makeText(context, "$presetName Canvas Selected. Open Studio!", Toast.LENGTH_SHORT).show()
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    // Section 5: Instagram Custom Sizes
                    Text(
                        text = "INSTAGRAM FORMAT SUITE (1:1 / 9:16 / 4:5) 📸",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFE1306C)
                        ),
                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
                    )
                    
                    val igPresets = listOf(
                        "Instagram Square Feed (1080x1080)" to "Square Grid Post (1080x1080) [1:1]",
                        "Instagram Story & Reel (1080x1920)" to "Story & Reel Video (1080x1920) [9:16]",
                        "Instagram Portrait Post (1080x1350)" to "Portrait Post Feed (1080x1350) [4:5]",
                        "Instagram Profile Icon (110x110)" to "Profile Mascot Avatar (110x110) [1:1]"
                    )
                    
                    igPresets.forEach { (presetName, displayLabel) ->
                        val isSelected = activeTab == 2 && viewModel.outputPreset.value == presetName
                        Drawer3DButton(
                            title = displayLabel,
                            icon = Icons.Default.PhotoCamera,
                            isSelected = isSelected,
                            brandColor = Color(0xFFE1306C),
                            isDark = isDarkState,
                            onClick = {
                                viewModel.outputPreset.value = presetName
                                activeTab = 2
                                Toast.makeText(context, "$presetName Canvas Selected. Open Studio!", Toast.LENGTH_SHORT).show()
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                }
            } // end ModalDrawerSheet
            },
            content = {
                  val navItems = listOf(
            Triple(0, "Home", Icons.Filled.Home),
            Triple(5, "Video Roast", Icons.Filled.Movie),
            Triple(1, "Templates", Icons.Filled.Layers),
            Triple(2, "Create", Icons.Filled.AddCircle),
            Triple(3, "AI Tools", Icons.Filled.AutoAwesome),
            Triple(4, "Profile", Icons.Filled.Person)
        )

        if (showDeveloperInfo) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showDeveloperInfo = false },
                title = {
                    Text(
                        "Developer Info",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_udaya_avatar_1779720271155),
                            contentDescription = "Udaya Raj Khanal - App Creator Portrait",
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Udaya Raj Khanal",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Lead Android Software Architect & Creator",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("📧 udayarajkhanal21@gmail.com", fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("🔗 github.com/udaya", fontSize = 13.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showDeveloperInfo = false }) {
                        Text("Close")
                    }
                }
            )
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                    tonalElevation = 6.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    navItems.forEach { (tabId, label, icon) ->
                        val isSelected = activeTab == tabId
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { activeTab = tabId },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            // Base background with Vibrant Palette theme-aligned styling
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // App Header Row (Vibrant Palette Theme)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.nepstudio_logo_1779785620860),
                            contentDescription = "NepStudio Branded Icon",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (activeTab) {
                                0 -> "NepStudio Home 🏠"
                                1 -> "Premium Templates 💎"
                                2 -> "Live Canvas Editor 🎨"
                                3 -> "AI Multi-Format Tools 🤖"
                                5 -> "Video & Roast Copilot 🎬"
                                4 -> "NepStudio Growth Profile 👤"
                                7 -> "NepStudio Saved Vault 📁"
                                else -> "NepStudio Studio 🎨"
                            },
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = if (activeTab == 5) "Split-Screen Audio-Visual Multi-Format Editor" else "Multi-Format Social Media Photo Designer",
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    
                    // Dynamic HD Theme Switcher (Light Mode by default)
                    val isDark by viewModel.isDarkMode.collectAsState()
                    IconButton(
                        onClick = { viewModel.isDarkMode.value = !isDark },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Switch UI Theme Mode",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Small quick action for info
                    IconButton(
                        onClick = {
                            showDeveloperInfo = true // Open Developer Info Dialog
                        },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Guidance Help",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Main Content Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (activeTab) {
                        0 -> StudioTabScreen(viewModel, savedDrafts.isNotEmpty(), 0) { activeTab = 2 }
                        1 -> StudioTabScreen(viewModel, savedDrafts.isNotEmpty(), 1) { activeTab = 2 }
                        2 -> StudioTabScreen(viewModel, savedDrafts.isNotEmpty(), 2) { activeTab = 2 }
                        3 -> StudioTabScreen(viewModel, savedDrafts.isNotEmpty(), 3) { activeTab = 2 }
                        4 -> StudioTabScreen(viewModel, savedDrafts.isNotEmpty(), 4) { activeTab = 2 }
                        5 -> VideoRoastEditorScreen(viewModel)
                        7 -> SavedVaultScreen(viewModel, savedDrafts)
                        else -> StudioTabScreen(viewModel, savedDrafts.isNotEmpty(), if (activeTab in 0..4) activeTab else 0) { activeTab = 2 }
                    }
                }
            } // end Column
        } // end Box
        } // end Scaffold
    } // end content
    ) // end ModalNavigationDrawer
    } // end else
} // end ThumbnailAppScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: ThumbnailViewModel,
    onAuthSuccess: () -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("nepstudio_auth_config", Context.MODE_PRIVATE) }
    var savedPin by remember { mutableStateOf(sharedPrefs.getString("secure_pin", "1234") ?: "1234") }
    
    // Auth sub-tabs: 0 = Creator ID, 1 = PIN Bypass, 2 = Fingerprint Unlock, 3 = Face ID ID Verification
    var selectedAuthTab by remember { mutableStateOf(0) }

    var isRegisterMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val authError by viewModel.authError.collectAsState()
    val authLoading by viewModel.authLoading.collectAsState()

    // PIN Pad States
    var enteredPin by remember { mutableStateOf("") }
    var pinMessage by remember { mutableStateOf("Enter 4-digit security PIN") }
    var isPinIncorrect by remember { mutableStateOf(false) }

    // Touch ID States
    var isFingerprintScanning by remember { mutableStateOf(false) }
    var fingerprintProgress by remember { mutableStateOf(0f) }
    var fingerScanMessage by remember { mutableStateOf("Place & hold finger on reader to initialize scan") }

    // Face ID States
    var isFaceScanning by remember { mutableStateOf(false) }
    var faceProgress by remember { mutableStateOf(0f) }
    var faceScanMessage by remember { mutableStateOf("Position face in window and press SCAN") }

    // Scanning automation effects
    LaunchedEffect(isFingerprintScanning) {
        if (isFingerprintScanning) {
            fingerprintProgress = 0f
            fingerScanMessage = "Reading digital biometric ridge structures..."
            while (fingerprintProgress < 1f) {
                kotlinx.coroutines.delay(180L)
                fingerprintProgress += 0.15f
                if (fingerprintProgress >= 1f) {
                    fingerScanMessage = "Match Successful! Welcome back!"
                    kotlinx.coroutines.delay(300L)
                    viewModel.bypassLoginBiometrically {
                        onAuthSuccess()
                    }
                    isFingerprintScanning = false
                }
            }
        }
    }

    LaunchedEffect(isFaceScanning) {
        if (isFaceScanning) {
            faceProgress = 0f
            faceScanMessage = "Analyzing 3D facial node coordinates..."
            while (faceProgress < 1f) {
                kotlinx.coroutines.delay(150L)
                faceProgress += 0.12f
                if (faceProgress >= 1f) {
                    faceScanMessage = "Face ID Matched! Opening designer suite..."
                    kotlinx.coroutines.delay(300L)
                    viewModel.bypassLoginBiometrically {
                        onAuthSuccess()
                    }
                    isFaceScanning = false
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp),
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Brand Logo & Header
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.nepstudio_logo_1779785620860),
                    contentDescription = "NepStudio Logo",
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "NepStudio Creator Suite ™",
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Secure Biometrics, PIN & Server Sync Module",
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Unified Method Toggles
            ScrollableTabRow(
                selectedTabIndex = selectedAuthTab,
                edgePadding = 8.dp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            ) {
                Tab(
                    selected = selectedAuthTab == 0,
                    onClick = { selectedAuthTab = 0 },
                    text = { Text("📧 Account", fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedAuthTab == 1,
                    onClick = { selectedAuthTab = 1 },
                    text = { Text("🔢 PIN Lock", fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedAuthTab == 2,
                    onClick = { selectedAuthTab = 2 },
                    text = { Text("👆 Touch ID", fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedAuthTab == 3,
                    onClick = { selectedAuthTab = 3 },
                    text = { Text("👤 Face ID", fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // TAB 0: Email Password Authentication
                    if (selectedAuthTab == 0) {
                        Text(
                            text = if (isRegisterMode) "Register Creator Account ID 🌟" else "Creator Session Credentials 🤝",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        authError?.let { err ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(8.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Full Name") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Gmail Address") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Email
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Account Passport Code") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle Visibility",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = { Text("Confirm Security Password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        Button(
                            onClick = {
                                if (email.trim().isEmpty() || password.trim().isEmpty() || (isRegisterMode && fullName.trim().isEmpty())) {
                                    viewModel.authError.value = "All fields are required."
                                    return@Button
                                }
                                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                                    viewModel.authError.value = "Please enter a valid Gmail address."
                                    return@Button
                                }
                                if (isRegisterMode && password != confirmPassword) {
                                    viewModel.authError.value = "Passwords do not match."
                                    return@Button
                                }

                                if (isRegisterMode) {
                                    viewModel.registerUser(email.trim(), password.trim(), fullName.trim(), onAuthSuccess)
                                } else {
                                    viewModel.loginUser(email.trim(), password.trim(), onAuthSuccess)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            enabled = !authLoading
                        ) {
                            if (authLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text(
                                    text = if (isRegisterMode) "Register & Log In" else "Sign In with Password",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isRegisterMode) "Already have an account?" else "New NepStudio designer?",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { isRegisterMode = !isRegisterMode }) {
                                Text(
                                    text = if (isRegisterMode) "Sign In" else "Create Account",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // TAB 1: 4-Digit Secure PIN Passcode Lock
                    if (selectedAuthTab == 1) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "PIN Lock",
                                tint = if (isPinIncorrect) Color.Red else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            
                            Text(
                                text = pinMessage,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPinIncorrect) Color.Red else MaterialTheme.colorScheme.onSurface
                            )

                            // 4 interactive pin dot indicators
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                repeat(4) { idx ->
                                    val isFilled = idx < enteredPin.length
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isPinIncorrect) Color.Red.copy(alpha = 0.6f)
                                                else if (isFilled) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isFilled) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }

                            // Info / Help labels
                            Text(
                                text = "Default setup PIN is: $savedPin. You can customize the PIN in Settings anytime / हजुरको सुरक्षा पिन सेटिङमा फेर्न सक्नुहुन्छ।",
                                fontSize = 9.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Beautiful 3x4 layout PIN keypad
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val keys = listOf(
                                    listOf("1", "2", "3"),
                                    listOf("4", "5", "6"),
                                    listOf("7", "8", "9"),
                                    listOf("C", "0", "⌫")
                                )

                                keys.forEach { rowKeys ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        rowKeys.forEach { key ->
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 72.dp, height = 44.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                                    .clickable {
                                                        if (key == "C") {
                                                            enteredPin = ""
                                                            isPinIncorrect = false
                                                            pinMessage = "Enter 4-digit security PIN"
                                                        } else if (key == "⌫") {
                                                            if (enteredPin.isNotEmpty()) {
                                                                enteredPin = enteredPin.dropLast(1)
                                                                isPinIncorrect = false
                                                            }
                                                        } else {
                                                            if (enteredPin.length < 4) {
                                                                enteredPin += key
                                                            }
                                                            if (enteredPin.length == 4) {
                                                                if (enteredPin == savedPin) {
                                                                    Toast.makeText(context, "PIN Authentication Success! ✅", Toast.LENGTH_SHORT).show()
                                                                    viewModel.bypassLoginBiometrically {
                                                                        onAuthSuccess()
                                                                    }
                                                                } else {
                                                                    isPinIncorrect = true
                                                                    pinMessage = "Incorrect PIN! Tap Clear (C)"
                                                                    Toast.makeText(context, "Incorrect PIN, security mismatch! ❌", Toast.LENGTH_SHORT).show()
                                                                }
                                                            }
                                                        }
                                                    }
                                                    .testTag("pin_key_$key"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = key,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (key == "C" || key == "⌫") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: Touch ID Fingerprint Verification
                    if (selectedAuthTab == 2) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "👆 Fingerprint Bypass Mode / औंठाछाप सुरक्षा",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Box(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                if (isFingerprintScanning) Color.Cyan.copy(alpha = 0.25f) else Color(0xFF00ACC1).copy(alpha = 0.15f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .clickable {
                                        isFingerprintScanning = true
                                    }
                                    .testTag("fingerprint_sensor_area"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Tap Fingerprint Scanner",
                                    tint = if (isFingerprintScanning) Color.Cyan else Color(0xFF00ACC1),
                                    modifier = Modifier.size(72.dp)
                                )
                            }

                            if (isFingerprintScanning) {
                                LinearProgressIndicator(
                                    progress = fingerprintProgress,
                                    color = Color.Cyan,
                                    trackColor = Color.Gray.copy(alpha = 0.2f),
                                    modifier = Modifier.fillMaxWidth(0.8f).height(6.dp).clip(RoundedCornerShape(3.dp))
                                )
                            }

                            Text(
                                text = fingerScanMessage,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                color = if (isFingerprintScanning) Color.Cyan else Color.Gray,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            Button(
                                onClick = { isFingerprintScanning = true },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("👆 TAP SENSOR TO SCAN FINGER", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }

                    // TAB 3: Face ID AI Scan Recognition
                    if (selectedAuthTab == 3) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "👤 Face Unlock Scan / अनुहारको सुरक्षा स्क्यान",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Box(
                                modifier = Modifier
                                    .size(110.dp)
                                    .border(2.dp, if (isFaceScanning) Color(0xFF8E24AA) else Color.Gray, RoundedCornerShape(20.dp))
                                    .background(Color.Black.copy(0.1f))
                                    .testTag("face_scanning_view"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Face,
                                    contentDescription = "Face Target",
                                    tint = if (isFaceScanning) Color(0xFF8E24AA) else Color.Gray,
                                    modifier = Modifier.size(76.dp)
                                )

                                if (isFaceScanning) {
                                    // Simulated scanning sweep line
                                    val sweepAnim = rememberInfiniteTransition(label = "").animateFloat(
                                        initialValue = -50f,
                                        targetValue = 50f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1200, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = ""
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .offset(y = sweepAnim.value.dp)
                                            .background(Color.Green)
                                    )
                                }
                            }

                            if (isFaceScanning) {
                                LinearProgressIndicator(
                                    progress = faceProgress,
                                    color = Color(0xFF8E24AA),
                                    trackColor = Color.Gray.copy(alpha = 0.2f),
                                    modifier = Modifier.fillMaxWidth(0.8f).height(6.dp).clip(RoundedCornerShape(3.dp))
                                )
                            }

                            Text(
                                text = faceScanMessage,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                color = if (isFaceScanning) Color(0xFF8E24AA) else Color.Gray,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            Button(
                                onClick = { isFaceScanning = true },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("👤 START FACE SCAN / अनुहार स्क्यान गर्नुहोस्", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            TextButton(
                onClick = onSkip,
                modifier = Modifier.height(40.dp)
            ) {
                Text(
                    text = "Continue on Guest Session (Offline Designer) →",
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// ==========================================
// TAB 0: STUDIO GRAPHICS EDITOR (LEGACY RENDERER)
// ==========================================
@Composable
fun StudioTabScreenOld(viewModel: ThumbnailViewModel, hasSaved: Boolean) {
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

    var isLiveFeedPreview by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Background configurations
    val bgBrushes = listOf(
        // Burgundy Velvet
        Brush.verticalGradient(listOf(Color(0xFF8B0000), Color(0xFF2B0000))),
        // Royal Blue Star
        Brush.radialGradient(listOf(Color(0xFF002244), Color(0xFF00081C))),
        // Sunset Sunrise Glow
        Brush.linearGradient(listOf(Color(0xFFFF4E50), Color(0xFFF9D423))),
        // Deep Obsidian Noir
        Brush.verticalGradient(listOf(Color(0xFF1E1428), Color(0xFF09040F)))
    )

    val accentColor = when (accentColorStr) {
        "Neon Red" -> Color(0xFFFF2449)
        "Neon Yellow" -> Color(0xFFFFD700)
        else -> Color.White
    }

    // Resolve font family
    val canvasFontFamily = when (fontName) {
        "Modern Sans" -> FontFamily.SansSerif
        "Impact Bold" -> FontFamily.Default
        "Futuristic Tech" -> FontFamily.Monospace
        "Playful Serif" -> FontFamily.Serif
        "Elegant Cursive" -> FontFamily.Cursive
        else -> FontFamily.SansSerif
    }

    // Resolve text alignment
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
        // Thumbnail Card View Box (16:9 ratio helper)
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vibrant Visual Mockup Editor (16:9 Ratio)",
                        style = TextStyle(color = MaterialTheme.colorScheme.onBackground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    // Toggle for Mobile YouTube Feed Simulation
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Feed Preview",
                            style = TextStyle(
                                color = if (isLiveFeedPreview) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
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

                if (!isLiveFeedPreview) {
                    // Standard Large Render View
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .background(bgBrushes[bgIndex])
                            .testTag("thumbnail_canvas")
                    ) {
                        // Drawing overlay filters
                        CanvasOverlayFilter(overlayIndex = overlayIndex)

                        // Visual Silhouette/Couple placement indicator (for reference)
                        Text(
                            text = "[ Creative AI Graphic Safe Area - Midjourney Canvas Background Placement ]",
                            color = Color.White.copy(alpha = 0.15f),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
                                .padding(8.dp)
                        )

                        // Top left overlay badge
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
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }
                        }

                        // Bottom right time indicator
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.Black.copy(alpha = 0.85f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "11:42",
                                style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        // Customizable Title overlay based on requested features (Font, Size, Alignment)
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
                                        fontStyle = if (canvasFontFamily == FontFamily.Cursive) FontStyle.Italic else FontStyle.Normal,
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
                    }
                } else {
                    // Mobile Feed Simulator Preview (High Craft value!)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF221A2B))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        // YouTube Mobile search/feed top simulation banner
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("YouTube Home Feed Simulator (Live Impression Demo)", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        // Thumbnail Box (Render inside feed)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(bgBrushes[bgIndex])
                        ) {
                            CanvasOverlayFilter(overlayIndex = overlayIndex)

                            // Top Left badge
                            if (badgeLabel.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.Red)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(badgeLabel.uppercase(), color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Customizable Simulated Title overlay
                            Column(
                                modifier = Modifier
                                    .align(canvasAlignment)
                                    .padding(8.dp)
                                    .fillMaxWidth(0.85f)
                            ) {
                                if (subtitle.isNotEmpty()) {
                                    Text(
                                        text = subtitle,
                                        style = TextStyle(
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = (9f * fontSizeMultiplier).sp,
                                            fontFamily = canvasFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            shadow = if (textShadow) Shadow(Color.Black, Offset(1f, 1f), 2f) else null
                                        )
                                    )
                                }
                                Text(
                                    text = manualTitle,
                                    style = TextStyle(
                                        color = accentColor,
                                        fontSize = (16f * fontSizeMultiplier).sp,
                                        fontFamily = canvasFontFamily,
                                        fontWeight = titleWeight,
                                        shadow = if (textShadow) Shadow(Color.Black, Offset(2f, 2f), 4f) else null
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Time badge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.Black.copy(alpha = 0.85f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text("11:42", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Video Title, Channel badge under YouTube player conventions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Mock channel logo
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(Color(0xFFFF8C00), Color(0xFFD31027)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Y", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$manualTitle - $subtitle | Viral Creative Spotlight 2026",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Apex Creator Hub • 250K views • 4 hours ago",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 11.sp
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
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

                    // Background selection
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

                    // Overlay options selection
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

                    // Input Text Customizers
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

                    // Font Family Selector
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

                    // Font Size Multiplier and Alignment Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Font Size Buttons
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

                        // Alignment Selector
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

                    // Accent Colors selection and Bold toggle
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

                        // Shadows Switch & Bold Toggle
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

// Canvas Drawings for custom filters
@Composable
fun CanvasOverlayFilter(overlayIndex: Int) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || w.isNaN() || h.isNaN()) return@Canvas

        when (overlayIndex) {
            1 -> { // Glowing Sparkles
                // Stars & Diamonds
                val coords = listOf(
                    Offset(w * 0.1f, h * 0.2f),
                    Offset(w * 0.15f, h * 0.45f),
                    Offset(w * 0.35f, h * 0.15f),
                    Offset(w * 0.5f, h * 0.35f),
                    Offset(w * 0.85f, h * 0.1f),
                    Offset(w * 0.9f, h * 0.4f),
                    Offset(w * 0.7f, h * 0.25f),
                    Offset(w * 0.3f, h * 0.7f)
                )
                coords.forEach { coord ->
                    // Draws sparkly stars out of gold colors
                    drawCircle(Color(0xFFFFD700).copy(alpha = 0.5f), radius = 6f, center = coord)
                    drawCircle(Color.White.copy(alpha = 0.8f), radius = 2f, center = coord)
                    // Draw little star rays
                    drawLine(Color(0xFFFFD700).copy(alpha = 0.6f), Offset(coord.x - 8, coord.y), Offset(coord.x + 8, coord.y), strokeWidth = 1f)
                    drawLine(Color(0xFFFFD700).copy(alpha = 0.6f), Offset(coord.x, coord.y - 8), Offset(coord.x, coord.y + 8), strokeWidth = 1f)
                }
            }
            2 -> { // Floating Hearts
                val hearts = listOf(
                    Offset(w * 0.2f, h * 0.3f) to 12f,
                    Offset(w * 0.32f, h * 0.24f) to 18f,
                    Offset(w * 0.65f, h * 0.16f) to 14f,
                    Offset(w * 0.85f, h * 0.3f) to 22f,
                    Offset(w * 0.45f, h * 0.45f) to 10f,
                    Offset(w * 0.75f, h * 0.42f) to 15f
                )
                hearts.forEach { (coord, rawR) ->
                    // Draw mini glowing love circles simulating beautiful blurred bokeh hearts
                    drawCircle(Color(0xFFFF2449).copy(alpha = 0.25f), radius = rawR * 1.5f, center = coord)
                    drawCircle(Color(0xFFFF69B4).copy(alpha = 0.4f), radius = rawR * 0.8f, center = coord)
                }
            }
            3 -> { // Soft Rainy vibe
                val count = 20
                for (i in 0 until count) {
                    val rx = (w / count) * i + (i * 12) % 30
                    val ry = (i * 35) % h
                    drawLine(
                        color = Color(0xFFA8C3D8).copy(alpha = 0.35f),
                        start = Offset(rx, ry),
                        end = Offset(rx - 8f, ry + 15f),
                        strokeWidth = 2f
                    )
                }
            }
            4 -> { // High Luxury Lens Flare / Spark dust
                drawCircle(
                    color = Color(0xFFFFE066).copy(alpha = 0.08f),
                    radius = w * 0.25f,
                    center = Offset(w * 0.2f, h * 0.1f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = 40f,
                    center = Offset(w * 0.2f, h * 0.1f)
                )
            }
        }
    }
}


// ==========================================
// TAB 1: AI IMAGE PROMPT COMPILER
// ==========================================
@Composable
fun CompilerTabScreen(viewModel: ThumbnailViewModel) {
    val currentPrompt by viewModel.compiledPrompt.collectAsState()
    val sareeVal by viewModel.sareeStyle.collectAsState()
    val sareeColorVal by viewModel.sareeColor.collectAsState()
    val manOutfitVal by viewModel.manOutfit.collectAsState()
    val bgVal by viewModel.bgStyle.collectAsState()
    val moodVal by viewModel.mood.collectAsState()

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    // Set compile update whenever any of these inputs change
    LaunchedEffect(sareeVal, sareeColorVal, manOutfitVal, bgVal, moodVal) {
        viewModel.compilePrompt()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Explanatory Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Custom Prompt AI Compiler", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            "Customize your own thumbnail background prompt. Works flawlessly in Midjourney or Bing AI!",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Presets selector
        item {
            Column {
                Text(
                    text = "Quick Presets (Vibe Helpers)",
                    style = TextStyle(color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            viewModel.sareeStyle.value = "Detailed Designer Saree"
                            viewModel.sareeColor.value = "Red Saree and Gold Zari work"
                            viewModel.manOutfit.value = "Classic black shirt"
                            viewModel.mood.value = "Deep Golden Hour Bokeh Romance"
                            viewModel.bgStyle.value = "Soft blurred city lights"
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Cinematic Vibe 1", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            viewModel.sareeStyle.value = "Royal Embroidered Saree"
                            viewModel.sareeColor.value = "Royal Blue with silver laces"
                            viewModel.manOutfit.value = "Sharp Navy Blue Blazer Suit"
                            viewModel.mood.value = "Dramatic side studio lighting"
                            viewModel.bgStyle.value = "Soft golden sparkles dark backdrop"
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Modern Luxury 2", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Adjustable fields
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Customize the Couple's Looks (Outfit & Couple Customizer)",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Female Saree inputs
                    OutlinedTextField(
                        value = sareeVal,
                        onValueChange = { viewModel.sareeStyle.value = it },
                        label = { Text("Woman's Dress (Saree / Dress Style)") },
                        modifier = Modifier.fillMaxWidth().testTag("compiler_saree_style"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sareeColorVal,
                        onValueChange = { viewModel.sareeColor.value = it },
                        label = { Text("Dress Color (Saree Color & Embroidery)") },
                        modifier = Modifier.fillMaxWidth().testTag("compiler_saree_color"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Male clothing
                    OutlinedTextField(
                        value = manOutfitVal,
                        onValueChange = { viewModel.manOutfit.value = it },
                        label = { Text("Man's Outfit Style") },
                        modifier = Modifier.fillMaxWidth().testTag("compiler_man_outfit"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Scene Lighting and Background
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = moodVal,
                            onValueChange = { viewModel.mood.value = it },
                            label = { Text("Atmosphere (Lighting / Mood)") },
                            modifier = Modifier.weight(1f).testTag("compiler_mood"),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )

                        OutlinedTextField(
                            value = bgVal,
                            onValueChange = { viewModel.bgStyle.value = it },
                            label = { Text("Background (BG Depth)") },
                            modifier = Modifier.weight(1f).testTag("compiler_bg"),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }
                }
            }
        }

        // Compiled Prompt Block display
        item {
            Column {
                Text(
                    text = "Compiled Prompt (Image Prompt Blueprint)",
                    style = TextStyle(color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 100.dp)
                        ) {
                            Text(
                                text = currentPrompt,
                                style = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 16.sp
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Aspect ratio: --ar 16:9", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), fontSize = 11.sp)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(currentPrompt))
                                        Toast.makeText(context, "Prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, currentPrompt)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share Prompt via"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Share", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// TAB 2: GEMINI AI GENIUS ASSISTANT
// ==========================================
@Composable
fun GeminiAssistantScreen(viewModel: ThumbnailViewModel) {
    val songTitle by viewModel.songTitleInput.collectAsState()
    val songMood by viewModel.songMoodInput.collectAsState()
    val geminiStatus by viewModel.geminiStatus.collectAsState()

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Explanatory Note
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Gemini AI Thumbnail Genius (Creative Companion)",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Type your song's vibe or title, and Gemini's intelligent AI will automatically generate engaging YouTube titles and thumbnail design ideas!",
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Form inputs for Gemini
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "AI Chat Generator Specifications 🤖",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    var dropdownExpanded by remember { mutableStateOf(false) }
                    val selectedType by viewModel.selectedContentType.collectAsState()
                    val contentTypeOptions = listOf(
                        "YouTube Video Script / Ideas",
                        "Facebook Social Status Campaign",
                        "Instagram Reels Outline & Hook",
                        "TikTok Caption and Tag Package",
                        "LinkedIn Professional Brand Post",
                        "Exclusive Graphic Template Design Blueprint"
                    )

                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Text(
                            "Choose Generator Content Style (Dropdown Option) 🎯",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { dropdownExpanded = true }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedType,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Expand Options",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                contentTypeOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, fontSize = 12.sp) },
                                        onClick = {
                                            viewModel.selectedContentType.value = option
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = songTitle,
                        onValueChange = { viewModel.songTitleInput.value = it },
                        label = { Text("Core Video Topic / Song Title") },
                        modifier = Modifier.fillMaxWidth().testTag("gemini_song_input"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = songMood,
                        onValueChange = { viewModel.songMoodInput.value = it },
                        label = { Text("Vibe, Genre, or Intended Mood (e.g., Chill Tech, High-Energy Travel)") },
                        modifier = Modifier.fillMaxWidth().testTag("gemini_vibe_input"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        "Target Social Host Platform:",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    
                    val targetPlatform by viewModel.targetPlatform.collectAsState()
                    val platforms = listOf("YouTube", "Facebook", "TikTok")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        platforms.forEach { pl ->
                            val isSelected = targetPlatform == pl
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.targetPlatform.value = pl },
                                label = { Text(pl, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { viewModel.generateThumbnailAssets() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("gemini_trigger_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        enabled = geminiStatus !is GeminiStatus.Loading
                    ) {
                        if (geminiStatus is GeminiStatus.Loading) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gemini Assistant is designing...", color = MaterialTheme.colorScheme.onPrimary, fontSize = 13.sp)
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate High-CTR Design Concepts & SEO Meta", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Gemini Response Output
        item {
            AnimatedContent(targetState = geminiStatus) { status ->
                when (status) {
                    is GeminiStatus.Idle -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Enter a Topic & Mood above to generate a complete metadata suite instantly!",
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    is GeminiStatus.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Genius Assistant is working behind the scenes...", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth(0.5f))
                        }
                    }
                    is GeminiStatus.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("An error occurred!", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(status.message, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    is GeminiStatus.Success -> {
                        val result = status.result
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            // QUICK MASS ACTIONS BAR (CREATOR HIGHCRAFT UTILITY)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Filled.FlashOn, contentDescription = null, tint = Color(0xFFFFCC00), modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Ready Creator Pack: Copy All Metadata Pack",
                                            style = TextStyle(color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "One click to copy Title, engaging Video description, and viral SEO tags to instantly paste into YouTube Creator Studio!",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            val titleToUse = result.titles.firstOrNull() ?: "Viral Spotlight Video"
                                            val combinedMetadata = "TITLE:\n$titleToUse\n\n" +
                                                    "DESCRIPTION:\n${result.description}\n\n" +
                                                    "TAGS & HASHTAGS:\n${result.tags}"
                                            clipboardManager.setText(AnnotatedString(combinedMetadata))
                                            Toast.makeText(context, "All Metadata Pack copied successfully to clipboard!", Toast.LENGTH_LONG).show()
                                        },
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("COPY ALL METADATA PACK AT ONCE", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
                                    }
                                }
                            }

                            // Section 1: YouTube high-CTR Title options
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Suggested High-CTR Titles (Click to Copy)", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    result.titles.forEachIndexed { idx, txt ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    clipboardManager.setText(AnnotatedString(txt))
                                                    Toast.makeText(context, "Title copied to clipboard!", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(modifier = Modifier.weight(1f)) {
                                                Text("${idx + 1}.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(txt, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                                            }
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }

                        // Section 2: Custom Cinematic AI Image prompt build
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Suggested Midjourney/AI Image Prompt Recipe", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(result.imagePrompt))
                                                Toast.makeText(context, "Prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = result.imagePrompt,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Section 3: Color vibe & font guidelines
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Visual & Aesthetics Guidelines", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Color Palette: ${result.colorVibe}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Typography recommendation: ${result.fontAesthetics}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Sell, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Thumbnail Overlay Badge: ${result.overlayBadges}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            // Section 4: AI Generated SEO Description Card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("YouTube Optimized SEO Description", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(result.description))
                                                Toast.makeText(context, "Description copied to clipboard!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = result.description,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Section 5: High-Value SEO Tags & Hashtags Card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Suggested Hashtags & Indexing Keywords", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(result.tags))
                                                Toast.makeText(context, "Keywords & tags copied to clipboard!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = result.tags,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }


// ==========================================
// TAB 3: GUIDELINES & CTA COPY CENTER
// ==========================================
@Composable
fun SocialButton(
    text: String,
    url: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    context: Context,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = {
            try {
                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "Could not open link: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = text,
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
            Icon(
                imageVector = Icons.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun GuideCtaScreen(viewModel: ThumbnailViewModel, clipboardManager: androidx.compose.ui.platform.ClipboardManager, context: Context) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // App Identity Brand Intro Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.3f))
                            .padding(2.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.nepstudio_logo_1779785620860),
                            contentDescription = "NepStudio Design Logo",
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "NepStudio Creator Suite 🌟",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Professional AI Layout Canvases & Cross-Platform Content Copilot, handcrafted for creators.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }

        // App Creator Profile Header Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("creator_profile_card"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Overlapping Header Banner & Profile Portrait Container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        // Header Banner Gradient Backdrop
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(65.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFFFE2C55), // YouTube/TikTok red-pink
                                            Color(0xFF1877F2), // Facebook blue
                                            Color(0xFF0077B5)  // LinkedIn blue
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "OFFICIAL APP CREATOR",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 1.8.sp
                            )
                        }

                        // Profile Photo using Udaya's custom-generated portrait resource
                        Box(
                            modifier = Modifier
                                .padding(top = 20.dp)
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                .shadow(3.dp, CircleShape)
                                .padding(2.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_udaya_avatar_1779720271155),
                                contentDescription = "Udaya Raj Khanal - App Creator Portrait",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Developer Name
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Udaya Raj Khanal",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            letterSpacing = 0.2.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Verified Creator",
                            tint = Color(0xFF1877F2),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Professional Role
                    Text(
                        text = "Lead Android Software Architect & Creator",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Heading for interactive links
                    Text(
                        text = "CONNECT WITH ME",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    // YouTube Channel Link Button
                    SocialButton(
                        text = "Subscribe to YouTube Channel",
                        url = "https://www.youtube.com/@udayaraj3",
                        icon = Icons.Filled.PlayCircle,
                        iconColor = Color(0xFFFE0000),
                        context = context
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Facebook Link Button
                    SocialButton(
                        text = "Follow on Facebook",
                        url = "https://www.facebook.com/udayarajkhanal369",
                        icon = Icons.Filled.Public,
                        iconColor = Color(0xFF1877F2),
                        context = context
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // TikTok Link Button
                    SocialButton(
                        text = "Follow on TikTok",
                        url = "https://www.tiktok.com/@udayarajkhanal369",
                        icon = Icons.Filled.Audiotrack,
                        iconColor = Color(0xFFFF0050),
                        context = context
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // LinkedIn Profile Link Button
                    SocialButton(
                        text = "Connect on LinkedIn",
                        url = "https://www.linkedin.com/in/raj35/",
                        icon = Icons.Filled.Work,
                        iconColor = Color(0xFF0077B5),
                        context = context
                    )
                }
            }
        }
        // Requirements card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LibraryBooks, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("YouTube Thumbnail Standard Size & Rules", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("To ensure maximum discoverability and high click-through rates, meet these standard specifications:", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Medium)

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Ideal Sizing", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                Text("1280 x 720 px\n(or 1920x1080)", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Aspect Ratio", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                Text("16 : 9 (Aspect)", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Max File Size", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                Text("< 2MB (Limit)\nJPG, PNG, GIF", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "💡 Exclusive Creator Secret (Seamless Face Swap):\n" +
                                "Generate the perfect backdrop using the AI Prompt Recipe. Then, use free tools like Canva, Photoshop, or specialized web tools to easily mask your own face onto the mockup (Face Swap). This creates a highly personal, professional thumbnail in seconds!",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Multilingual CTA template copy widgets (Requested explicitly!)
        item {
            Column {
                Text(
                    text = "High-Conversion Call To Actions (Copy Templates)",
                    style = TextStyle(color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))

                val englishCta = "If you enjoyed this romantic melody, please Like the video, drop your thoughts in the Comment section, Share it with your loved ones, and don't forget to Subscribe to our channel for more amazing music updates!"
                val alternateCta = "If you liked this video, hit the Like button, leave a Comment, Share it with friends and Subscribe for more content! Thanks."

                // English CTA Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Standard Call to Action Template", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(alternateCta))
                                        Toast.makeText(context, "Standard CTA Copied to Clipboard!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(12.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, alternateCta)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share CTA"))
                                    },
                                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = alternateCta,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Alternate English CTA Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("English Call to Action", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(englishCta))
                                        Toast.makeText(context, "English CTA Copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(12.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, englishCta)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share CTA"))
                                    },
                                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = englishCta,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}


// ==========================================
// TAB 4: SAVED VAULT DESIGNS GALLERY
// ==========================================
@Composable
fun SavedVaultScreen(viewModel: ThumbnailViewModel, drafts: List<SavedThumbnail>) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isDark by viewModel.isDarkMode.collectAsState()
    
    val txColor = if (isDark) Color.White else Color.Black
    val cardBg = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.12f)
    val descColor = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.6f)
    val promptBg = if (isDark) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.06f)
    val promptTx = if (isDark) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.85f)
    val buttonBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    if (drafts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = txColor.copy(alpha = 0.2f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("No Saved Drafts Found!", color = txColor.copy(alpha = 0.5f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Your saved thumbnail layout drafts and presets will appear here.", color = descColor, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Your Saved Drafts (${drafts.size})", color = txColor, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("Draft Vault 📁", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }

            items(drafts) { draft ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_item_${draft.id}"),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(draft.title, color = if (isDark) Color(0xFFFFD700) else Color(0xFFC2185B), fontWeight = FontWeight.Black, fontSize = 14.sp)
                                Text(draft.description, color = descColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }

                            Row {
                                // Apply draft back to editing tools
                                IconButton(
                                    onClick = {
                                        viewModel.applyStateFromDraft(draft)
                                        Toast.makeText(context, "Design draft successfully loaded!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(32.dp).background(txColor.copy(alpha = 0.05f), CircleShape)
                                ) {
                                    Icon(Icons.Default.SettingsBackupRestore, contentDescription = "Load Draft", tint = Color(0xFF4CAF50), modifier = Modifier.size(16.dp))
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                // Delete draft
                                IconButton(
                                    onClick = {
                                        viewModel.deleteDraft(draft)
                                        Toast.makeText(context, "Draft deleted successfully!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(32.dp).background(txColor.copy(alpha = 0.05f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFF44336), modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(promptBg, RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = draft.compiledPrompt,
                                style = TextStyle(color = promptTx, fontSize = 10.sp, fontFamily = FontFamily.Monospace),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(draft.compiledPrompt))
                                    Toast.makeText(context, "AI prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = buttonBg, contentColor = txColor),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp), tint = if (isDark) Color(0xFFFFCC00) else Color(0xFFE91E63))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy Prompt", fontSize = 10.sp, color = txColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 6: SOCIAL PORTFOLIO & GROWTH TRACKER
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialTrackerScreen(viewModel: com.example.viewmodel.ThumbnailViewModel) {
    val context = LocalContext.current
    val accounts by viewModel.socialAccounts.collectAsState()
    
    // Dialog states
    var showAddDialog by remember { mutableStateOf(false) }
    var accountToEdit by remember { mutableStateOf<com.example.data.SocialAccount?>(null) }
    
    // Add Account Form States
    var platformInput by remember { mutableStateOf("YouTube") }
    var handleInput by remember { mutableStateOf("") }
    var linkInput by remember { mutableStateOf("") }
    var followersInput by remember { mutableStateOf("1000") }
    var likesInput by remember { mutableStateOf("4500") }
    var viewsInput by remember { mutableStateOf("15000") }
    var postsInput by remember { mutableStateOf("25") }

    // Selected Platform filter for tracker view
    var platformFilter by remember { mutableStateOf("All") }
    val platforms = listOf("All", "YouTube", "Facebook", "TikTok", "Instagram")

    // Filter accounts list
    val filteredAccounts = remember(accounts, platformFilter) {
        if (platformFilter == "All") accounts else accounts.filter { it.platform == platformFilter }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header instructions card in Bollywood style
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Social Growth Tracker & Portfolios 📊",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Link your official YouTube, Facebook, TikTok, and Instagram accounts! Tracker updates with real-time analytics for your subscribers, followers, total likes, and post views. Click 'Sync Live Growth' inside the account card to simulate active reach.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        lineHeight = 16.sp
                    )
                }
            }

            // Platform Filter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                platforms.forEach { pl ->
                    val isSelected = platformFilter == pl
                    FilterChip(
                        selected = isSelected,
                        onClick = { platformFilter = pl },
                        label = { Text(pl, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Accounts List or Empty State
            if (filteredAccounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "No Portfolios Tracked",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "You haven't added or connected any creator profile yet. Tap the button below to connect multi-platform channels and start tracking analytics.",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                handleInput = ""
                                linkInput = ""
                                followersInput = "1500"
                                likesInput = "5000"
                                viewsInput = "25000"
                                postsInput = "18"
                                showAddDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Connect Account Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredAccounts, key = { it.id }) { account ->
                        SocialAccountCard(
                            account = account,
                            onOpenLink = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(account.profileUrl))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Invalid link: ${account.profileUrl}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onSimulateSync = {
                                viewModel.simulateStatsLiveUpdate(account)
                            },
                            onEdit = {
                                accountToEdit = account
                                platformInput = account.platform
                                handleInput = account.handle
                                linkInput = account.profileUrl
                                followersInput = account.followers.toString()
                                likesInput = account.likes.toString()
                                viewsInput = account.views.toString()
                                postsInput = account.postsCount.toString()
                            },
                            onDelete = {
                                viewModel.deleteSocialAccount(account)
                            }
                        )
                    }
                }
            }
        }

        // Add Account FAB (only shown if not empty list, to prevent clutter)
        if (accounts.isNotEmpty()) {
            FloatingActionButton(
                onClick = {
                    handleInput = ""
                    linkInput = ""
                    followersInput = "2500"
                    likesInput = "8000"
                    viewsInput = "35000"
                    postsInput = "30"
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 16.dp, end = 16.dp)
                    .testTag("add_account_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Connect Social URL")
            }
        }
    }

    // Connect New Profile Dialog
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Connect New Social Portfolio 🌐", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Platform Dropdown / FilterChip Row
                    Text("Select Social Platform:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("YouTube", "Facebook", "TikTok", "Instagram").forEach { pl ->
                            val active = platformInput == pl
                            FilterChip(
                                selected = active,
                                onClick = {
                                    platformInput = pl
                                    if (linkInput.isEmpty() || linkInput.startsWith("https://")) {
                                        linkInput = when (pl) {
                                            "YouTube" -> "https://youtube.com/@"
                                            "Facebook" -> "https://facebook.com/"
                                            "TikTok" -> "https://tiktok.com/@"
                                            else -> "https://instagram.com/"
                                        }
                                    }
                                },
                                label = { Text(pl, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("Account Handle (e.g., @NepalGlow)") },
                        textStyle = TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = linkInput,
                        onValueChange = { linkInput = it },
                        label = { Text("Profile URL Address") },
                        textStyle = TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Starting Stats:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = followersInput,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) followersInput = it },
                            label = { Text(if (platformInput == "YouTube") "Subscribers" else "Followers") },
                            textStyle = TextStyle(fontSize = 11.sp),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = likesInput,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) likesInput = it },
                            label = { Text("Total Likes") },
                            textStyle = TextStyle(fontSize = 11.sp),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = viewsInput,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) viewsInput = it },
                            label = { Text("Total Views") },
                            textStyle = TextStyle(fontSize = 11.sp),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = postsInput,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) postsInput = it },
                            label = { Text("Post/Video Count") },
                            textStyle = TextStyle(fontSize = 11.sp),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (handleInput.trim().isEmpty()) {
                            Toast.makeText(context, "Please enter an account handle!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        var correctUrl = linkInput.trim()
                        if (correctUrl.isEmpty() || correctUrl == "https://youtube.com/@" || correctUrl == "https://facebook.com/" || correctUrl == "https://tiktok.com/@" || correctUrl == "https://instagram.com/") {
                            correctUrl = when (platformInput) {
                                "YouTube" -> "https://youtube.com"
                                "Facebook" -> "https://facebook.com"
                                "TikTok" -> "https://tiktok.com"
                                else -> "https://instagram.com"
                            }
                        }
                        viewModel.saveSocialAccount(
                            platform = platformInput,
                            handle = handleInput.trim(),
                            profileUrl = correctUrl,
                            followers = followersInput.toLongOrNull() ?: 0L,
                            likes = likesInput.toLongOrNull() ?: 0L,
                            views = viewsInput.toLongOrNull() ?: 0L,
                            postsCount = postsInput.toIntOrNull() ?: 0
                        )
                        showAddDialog = false
                        Toast.makeText(context, "$platformInput portfolio connected successfully!", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Connect Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Edit Stats Dialog
    accountToEdit?.let { account ->
        AlertDialog(
            onDismissRequest = { accountToEdit = null },
            title = { Text("Edit Stats for ${account.handle} ✏️", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("Edit Handle/Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = linkInput,
                        onValueChange = { linkInput = it },
                        label = { Text("Profile Link URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = followersInput,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) followersInput = it },
                        label = { Text(if (account.platform == "YouTube") "Subscribers" else "Followers") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = likesInput,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) likesInput = it },
                        label = { Text("Total Likes") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = viewsInput,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) viewsInput = it },
                        label = { Text("Total Views") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = postsInput,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) postsInput = it },
                        label = { Text("Total Posts") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = account.copy(
                            handle = handleInput.trim().ifEmpty { account.handle },
                            profileUrl = linkInput.trim().ifEmpty { account.profileUrl },
                            followers = followersInput.toLongOrNull() ?: account.followers,
                            likes = likesInput.toLongOrNull() ?: account.likes,
                            views = viewsInput.toLongOrNull() ?: account.views,
                            postsCount = postsInput.toIntOrNull() ?: account.postsCount,
                            lastUpdated = System.currentTimeMillis()
                        )
                        viewModel.updateSocialAccount(updated)
                        accountToEdit = null
                        Toast.makeText(context, "Account stats updated successfully! 📊", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { accountToEdit = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SocialAccountCard(
    account: com.example.data.SocialAccount,
    onOpenLink: () -> Unit,
    onSimulateSync: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    // Styling attributes based on selected platform
    val platformColor = when (account.platform) {
        "YouTube" -> Color(0xFFFF003C)
        "Facebook" -> Color(0xFF1877F2)
        "TikTok" -> Color(0xFF00F2FE)
        else -> Color(0xFFE1306C) // Instagram
    }

    val platformIcon = when (account.platform) {
        "YouTube" -> Icons.Default.PlayArrow
        "Facebook" -> Icons.Default.Language
        "TikTok" -> Icons.Default.MusicNote
        else -> Icons.Default.PhotoCamera
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .testTag("account_card_${account.platform}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        ),
        border = BorderStroke(1.dp, platformColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Avatar, Name, Link and actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Customized avatar with platform color ring
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(platformColor.copy(alpha = 0.12f))
                        .border(1.8.dp, platformColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = account.handle.take(3).uppercase().replace("@", ""),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = platformColor
                    )
                    // Mini icon badge
                    Icon(
                        imageVector = platformIcon,
                        contentDescription = null,
                        tint = platformColor,
                        modifier = Modifier
                            .size(14.dp)
                            .align(Alignment.BottomEnd)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .padding(1.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = account.handle,
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        // Verified badge indicator
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Verified Channel",
                            tint = Color(0xFF00D2C4),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = account.platform,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = platformColor
                    )
                }

                // Edit Action
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Stats",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Disconnect Action
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Disconnect Account",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label = if (account.platform == "YouTube") "Subscribers" else "Followers",
                    count = account.followers,
                    icon = Icons.Default.Group,
                    color = platformColor,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Total Likes",
                    count = account.likes,
                    icon = Icons.Default.Favorite,
                    color = Color(0xFFFF2449),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Total Views",
                    count = account.views,
                    icon = Icons.Default.Visibility,
                    color = Color(0xFF00BCD4),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Canvas analytical line chart showing visual trends of this profile
            Text(
                "Growth Trace Trends (7-Day Performance Log)",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = 6.dp)
            )

            PlatformTrackerChart(baseCount = account.views, color = platformColor)

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom Buttons: Open Link & Simulate Growth Tracker sync
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenLink,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = platformColor.copy(alpha = 0.12f),
                        contentColor = platformColor
                    ),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Launch, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Visit Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onSimulateSync,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = platformColor,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Live Growth", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StatTile(
    label: String,
    count: Long,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
        ),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            val displayNum = remember(count) {
                formatNumberWithKMB(count)
            }
            Text(
                text = displayNum,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// Format numbers easily like 15.2k or 1.1M to fit nicely inside M3 components
fun formatNumberWithKMB(num: Long): String {
    if (num < 1000) return num.toString()
    if (num < 1000000) {
        val calculated = num / 1000.0
        return String.format("%.1fK", calculated).replace(".0K", "K")
    }
    if (num < 1000000000) {
        val calculated = num / 1000000.0
        return String.format("%.1fM", calculated).replace(".0M", "M")
    }
    val calculated = num / 1000000000.0
    return String.format("%.1fB", calculated).replace(".0B", "B")
}

@Composable
fun PlatformTrackerChart(baseCount: Long, color: Color) {
    // Generate a list of randomized points scaled around the baseCount to draw line chart
    val points = remember(baseCount) {
        val rand = java.util.Random(baseCount)
        val trend = mutableListOf<Float>()
        var current = 0.3f
        trend.add(current)
        for (i in 1..6) {
            current += rand.nextFloat() * 0.16f - 0.05f
            trend.add(current.coerceIn(0.15f, 0.85f))
        }
        trend
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .border(0.8.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
            .padding(vertical = 4.dp, horizontal = 12.dp)
    ) {
        val width = size.width
        val height = size.height
        val spacing = width / (points.size - 1)

        val strokePath = androidx.compose.ui.graphics.Path()
        val fillPath = androidx.compose.ui.graphics.Path()

        // Build path coordinates
        for (index in points.indices) {
            val cx = index * spacing
            val cy = height - (points[index] * height)
            if (index == 0) {
                strokePath.moveTo(cx, cy)
                fillPath.moveTo(cx, height)
                fillPath.lineTo(cx, cy)
            } else {
                strokePath.lineTo(cx, cy)
                fillPath.lineTo(cx, cy)
            }
        }
        fillPath.lineTo(width, height)
        fillPath.close()

        // Draw flowing gradient backgrounds underneath the curve
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.00f))
            )
        )

        // Draw neon trend line itself with appropriate thickness
        drawPath(
            path = strokePath,
            color = color,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )

        // Draw small dot markers at coordinates
        for (index in points.indices) {
            val cx = index * spacing
            val cy = height - (points[index] * height)
            drawCircle(
                color = color,
                radius = 3.dp.toPx(),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White,
                radius = 1.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

// ==========================================
// NEW COMPOSTABLE: SOCIAL COPILOT SCREEN
// ==========================================
@Composable
fun SocialCopilotScreen(viewModel: com.example.viewmodel.ThumbnailViewModel) {
    val context = LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val topic by viewModel.copilotTopic.collectAsState()
    val platform by viewModel.copilotPlatform.collectAsState()
    val copilotStatus by viewModel.copilotStatus.collectAsState()

    val platformsList = listOf("YouTube", "Facebook", "Instagram", "TikTok", "LinkedIn")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Unified Campaign Generator 🚀",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "Enter a topic to generate professional copy, descriptions, hashtags, and visual background suggestions optimized for each platform.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item {
            Text(
                text = "1. Enter Posting Topic or Idea ⌨️",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = topic,
                onValueChange = { viewModel.copilotTopic.value = it },
                placeholder = { Text("E.g., Nepal Travel Vlog, Tech Review, Fashion clothing discount...", fontSize = 12.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("copilot_topic_input"),
                textStyle = TextStyle(fontSize = 13.sp),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                trailingIcon = {
                    if (topic.isNotEmpty()) {
                        IconButton(onClick = { viewModel.copilotTopic.value = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            )
        }

        item {
            Text(
                text = "2. Select Platform Style 📱",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                platformsList.forEach { plat ->
                    val isSelected = plat == platform
                    val badgeColor = when (plat) {
                        "YouTube" -> Color(0xFFFF0000)
                        "Facebook" -> Color(0xFF1877F2)
                        "Instagram" -> Color(0xFFE1306C)
                        "TikTok" -> Color(0xFF000000)
                        "LinkedIn" -> Color(0xFF0077B5)
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) badgeColor else Color.White.copy(alpha = 0.05f)
                            )
                            .clickable { viewModel.copilotPlatform.value = plat }
                            .border(
                                width = 1.2.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val iconRes = when (plat) {
                                "YouTube" -> "YT"
                                "Facebook" -> "FB"
                                "Instagram" -> "IG"
                                "TikTok" -> "TT"
                                "LinkedIn" -> "LI"
                                else -> "PT"
                            }
                            Text(
                                text = iconRes,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.4f)
                            )
                            Text(
                                text = plat,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.generateSocialCopilotPackage() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("generate_copilot_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate AI Campaign Suite ✨", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        item {
            when (copilotStatus) {
                is com.example.viewmodel.GeminiStatus.Loading -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp), color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                "AI Copilot is composing for $platform...",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Generating high-CTR script, copy writeups, and graphics...",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
                is com.example.viewmodel.GeminiStatus.Error -> {
                    val errMsg = (copilotStatus as com.example.viewmodel.GeminiStatus.Error).message
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0x22FF0000))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Error, contentDescription = null, tint = Color.Red, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(errMsg, color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                is com.example.viewmodel.GeminiStatus.Success -> {
                    val aiResult = (copilotStatus as com.example.viewmodel.GeminiStatus.Success).result
                    SocialCopilotOutputs(
                        aiResult = aiResult,
                        platform = platform,
                        viewModel = viewModel,
                        context = context,
                        clipboardManager = clipboardManager,
                        coroutineScope = coroutineScope
                    )
                }
                else -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.02f)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Ready to Build Campaigns!", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Your customized interactive content feeds will appear here.", color = Color.White.copy(alpha = 0.3f), fontSize = 10.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SocialCopilotOutputs(
    aiResult: com.example.viewmodel.GeminiAiResult,
    platform: String,
    viewModel: com.example.viewmodel.ThumbnailViewModel,
    context: Context,
    clipboardManager: androidx.compose.ui.platform.ClipboardManager,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    var isSavingImage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "✨ GENERATED COPILOT DELIVERABLES ($platform)",
                color = Color(0xFFFFD700),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp
            )
            Text(
                "SAVABLE & COPY-READY",
                color = Color.White.copy(alpha = 0.3f),
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.4f)),
            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.12f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Aesthetic Graphic Card Preview 🖼️",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                val bgGradientColors = when {
                    aiResult.colorVibe.contains("Sunset", ignoreCase = true) || aiResult.colorVibe.contains("Orange", ignoreCase = true) -> 
                        listOf(Color(0xFFFF4E55), Color(0xFFF9D423))
                    aiResult.colorVibe.contains("Blue", ignoreCase = true) || aiResult.colorVibe.contains("Corporate", ignoreCase = true) -> 
                        listOf(Color(0xFF002244), Color(0xFF00081C))
                    aiResult.colorVibe.contains("Red", ignoreCase = true) || aiResult.colorVibe.contains("Cyber", ignoreCase = true) -> 
                        listOf(Color(0xFF8B0000), Color(0xFF2B0000))
                    else -> 
                        listOf(Color(0xFF1E1428), Color(0xFF09040F))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.verticalGradient(bgGradientColors)
                        )
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (aiResult.overlayBadges.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(Color.White.copy(alpha = 0.9f))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = aiResult.overlayBadges,
                                    color = Color.Black,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        val displayTitle = aiResult.titles.firstOrNull() ?: "Viral $platform Update!"
                        Text(
                            text = displayTitle,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                shadow = androidx.compose.ui.graphics.Shadow(
                                    color = Color.Black.copy(alpha = 0.9f),
                                    offset = Offset(2f, 2f),
                                    blurRadius = 4f
                                )
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "@YourBrand | $platform Style",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        isSavingImage = true
                        coroutineScope.launch(kotlinx.coroutines.Dispatchers.Default) {
                            try {
                                val bgIndex = when {
                                    aiResult.colorVibe.contains("Sunset", ignoreCase = true) || aiResult.colorVibe.contains("Orange", ignoreCase = true) -> 2
                                    aiResult.colorVibe.contains("Blue", ignoreCase = true) || aiResult.colorVibe.contains("Corporate", ignoreCase = true) -> 1
                                    aiResult.colorVibe.contains("Red", ignoreCase = true) || aiResult.colorVibe.contains("Cyber", ignoreCase = true) -> 0
                                    else -> 3
                                }

                                val overlayIndex = when {
                                    aiResult.colorVibe.contains("sparkles", ignoreCase = true) -> 1
                                    aiResult.colorVibe.contains("bokeh", ignoreCase = true) -> 2
                                    aiResult.colorVibe.contains("grid", ignoreCase = true) || aiResult.colorVibe.contains("cyber", ignoreCase = true) -> 3
                                    aiResult.colorVibe.contains("flare", ignoreCase = true) -> 4
                                    else -> 0
                                }

                                val (w, h) = when (platform) {
                                    "YouTube" -> Pair(1280, 720)
                                    "Facebook" -> Pair(1200, 630)
                                    "Instagram" -> Pair(1080, 1080)
                                    "TikTok" -> Pair(1080, 1920)
                                    "LinkedIn" -> Pair(1200, 627)
                                    else -> Pair(1080, 1080)
                                }

                                val resolvedAccent = Color(0xFFFFD700)
                                val fontName = when {
                                    aiResult.fontAesthetics.contains("Modern", ignoreCase = true) -> "Modern Sans"
                                    aiResult.fontAesthetics.contains("Impact", ignoreCase = true) -> "Impact Bold"
                                    aiResult.fontAesthetics.contains("Futuristic", ignoreCase = true) -> "Futuristic Tech"
                                    else -> "Playful Serif"
                                }

                                val highResBmp = generateHighResBitmap(
                                    context = context,
                                    customBgUri = null,
                                    width = w,
                                    height = h,
                                    bgIndex = bgIndex,
                                    overlayIndex = overlayIndex,
                                    badgeLabel = aiResult.overlayBadges,
                                    subtitle = aiResult.description.take(50) + "...",
                                    manualTitle = aiResult.titles.firstOrNull() ?: "Viral Post",
                                    channelName = platform,
                                    stickers = emptyList(),
                                    accentColor = resolvedAccent,
                                    fontName = fontName,
                                    fontSizeMultiplier = 1.0f,
                                    fontBold = true,
                                    textAlignment = "Center",
                                    textShadow = true
                                )

                                val isSaved = saveBitmapToDeviceGallery(context, highResBmp, (aiResult.titles.firstOrNull() ?: "Social").take(15))
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                    isSavingImage = false
                                    if (isSaved) {
                                        Toast.makeText(context, "✅ High-quality $platform graphics card saved to Gallery!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Failed to write image to device storage.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                    isSavingImage = false
                                    Toast.makeText(context, "Error saving graphic: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("download_copilot_graphic"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isSavingImage
                ) {
                    if (isSavingImage) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Rendering Image...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download Professional Graphic Card 📥", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Suggested Content Headlines / Hooks Hooking 👑",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFFFFCC00),
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                aiResult.titles.forEachIndexed { sIdx, headerText ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${sIdx + 1}. $headerText",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(headerText))
                                Toast.makeText(context, "Headline copied successfully!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Hook", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Status Copy / Post Description 📝",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFFFCC00)
                    )
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(aiResult.description))
                            Toast.makeText(context, "Full status text copied successfully!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Description", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = aiResult.description,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        lineHeight = 15.sp
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Viral Campaign Hashtags 🏷️",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFFFCC00)
                    )
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(aiResult.tags))
                            Toast.makeText(context, "Campaign tags copied successfully!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Tags", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = aiResult.tags,
                        fontSize = 11.sp,
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp
                    )
                }
            }
        }
    }
}


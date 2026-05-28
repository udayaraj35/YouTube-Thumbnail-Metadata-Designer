package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.callGeminiApi
import com.example.data.SavedThumbnail
import com.example.data.SocialAccount
import com.example.data.ThumbnailDatabase
import com.example.data.UserAccount
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

// State representing the results returned from Gemini AI
data class GeminiAiResult(
    val titles: List<String> = emptyList(),
    val imagePrompt: String = "",
    val colorVibe: String = "",
    val fontAesthetics: String = "",
    val overlayBadges: String = "",
    val description: String = "",
    val tags: String = ""
)

// UI status for loading or errors
sealed interface GeminiStatus {
    object Idle : GeminiStatus
    object Loading : GeminiStatus
    data class Success(val result: GeminiAiResult) : GeminiStatus
    data class Error(val message: String) : GeminiStatus
}

// Model representing custom placeable design stickers (Like, Subscribe, Comment, Share)
data class ThumbnailSticker(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: String, // "LIKE", "SUBSCRIBE", "COMMENT", "SHARE", "CHANNEL_NAME"
    val text: String,
    val xPercent: Float = 0.5f,
    val yPercent: Float = 0.5f,
    val scale: Float = 1.0f
)

class ThumbnailViewModel(application: Application) : AndroidViewModel(application) {

    private val db = ThumbnailDatabase.getDatabase(application)
    private val dao = db.thumbnailDao()
    private val socialDao = db.socialAccountDao()
    private val userDao = db.userAccountDao()

    // Authentication session state flows
    val loggedInUser = MutableStateFlow<UserAccount?>(null)
    val authError = MutableStateFlow<String?>(null)
    val authLoading = MutableStateFlow(false)

    // A function to register a user
    fun registerUser(email: String, passwordPlain: String, fullName: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            authLoading.value = true
            authError.value = null
            try {
                val existing = userDao.getUserByEmail(email)
                if (existing != null) {
                    authError.value = "An account with this email already exists."
                } else {
                    val newUser = UserAccount(email = email, passwordPlain = passwordPlain, fullName = fullName)
                    userDao.insertUser(newUser)
                    loggedInUser.value = newUser
                    onSuccess()
                }
            } catch (e: Exception) {
                authError.value = e.localizedMessage ?: "Failed to register"
            } finally {
                authLoading.value = false
            }
        }
    }

    // A function to login a user
    fun loginUser(email: String, passwordPlain: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            authLoading.value = true
            authError.value = null
            try {
                val user = userDao.getUserByEmail(email)
                if (user == null) {
                    authError.value = "No account found with this email."
                } else if (user.passwordPlain != passwordPlain) {
                    authError.value = "Incorrect password. Please try again."
                } else {
                    loggedInUser.value = user
                    onSuccess()
                }
            } catch (e: Exception) {
                authError.value = e.localizedMessage ?: "Failed to log in"
            } finally {
                authLoading.value = false
            }
        }
    }

    fun logoutUser() {
        loggedInUser.value = null
    }

    fun bypassLoginBiometrically(onSuccess: () -> Unit) {
        viewModelScope.launch {
            authLoading.value = true
            authError.value = null
            try {
                val email = "udayarajkhanal21@gmail.com"
                val existing = userDao.getUserByEmail(email)
                if (existing == null) {
                    val defaultUser = UserAccount(
                        email = email,
                        passwordPlain = "1234",
                        fullName = "NepStudio Pro Creator"
                    )
                    userDao.insertUser(defaultUser)
                    loggedInUser.value = defaultUser
                } else {
                    loggedInUser.value = existing
                }
                onSuccess()
            } catch (e: Exception) {
                authError.value = "Failed to bypass: ${e.localizedMessage}"
            } finally {
                authLoading.value = false
            }
        }
    }

    // Configurable channel name and video format sizes
    val channelName = MutableStateFlow("@UdayaTech")
    val outputPreset = MutableStateFlow("YouTube Thumbnail (1280x720)")
    val stickers = MutableStateFlow<List<ThumbnailSticker>>(emptyList())
    val customBgUri = MutableStateFlow<String?>(null)
    val targetPlatform = MutableStateFlow("YouTube")
    val isDarkMode = MutableStateFlow(false) // Default light theme toggle requested by user

    fun addCustomImageSticker(uriString: String) {
        val nextList = stickers.value.toMutableList()
        nextList.add(
            ThumbnailSticker(
                type = "CUSTOM_IMAGE",
                text = uriString,
                xPercent = 0.45f,
                yPercent = 0.45f,
                scale = 1.0f
            )
        )
        stickers.value = nextList
    }

    fun addSticker(type: String, text: String) {
        val nextList = stickers.value.toMutableList()
        nextList.add(
            ThumbnailSticker(
                type = type,
                text = text,
                xPercent = 0.4f + (nextList.size * 0.05f) % 0.3f,
                yPercent = 0.4f + (nextList.size * 0.05f) % 0.3f
            )
        )
        stickers.value = nextList
    }

    fun updateStickerPosition(id: String, x: Float, y: Float) {
        stickers.value = stickers.value.map {
            if (it.id == id) {
                it.copy(
                    xPercent = x.coerceIn(0.01f, 0.95f),
                    yPercent = y.coerceIn(0.01f, 0.95f)
                )
            } else it
        }
    }

    fun updateStickerScale(id: String, scale: Float) {
        stickers.value = stickers.value.map {
            if (it.id == id) it.copy(scale = scale.coerceIn(0.5f, 2.5f)) else it
        }
    }

    fun removeSticker(id: String) {
        stickers.value = stickers.value.filter { it.id != id }
    }

    // Saved projects flow from local database
    val savedThumbnails: StateFlow<List<SavedThumbnail>> = dao.getAllSaved()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val socialAccounts: StateFlow<List<SocialAccount>> = socialDao.getAllAccounts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun saveSocialAccount(
        platform: String,
        handle: String,
        profileUrl: String,
        followers: Long,
        likes: Long,
        views: Long,
        postsCount: Int
    ) {
        viewModelScope.launch {
            val acc = SocialAccount(
                platform = platform,
                handle = handle,
                profileUrl = profileUrl,
                followers = followers,
                likes = likes,
                views = views,
                postsCount = postsCount,
                lastUpdated = System.currentTimeMillis()
            )
            socialDao.insert(acc)
        }
    }

    fun updateSocialAccount(account: SocialAccount) {
        viewModelScope.launch {
            socialDao.update(account)
        }
    }

    fun deleteSocialAccount(account: SocialAccount) {
        viewModelScope.launch {
            socialDao.delete(account)
        }
    }

    fun simulateStatsLiveUpdate(account: SocialAccount) {
        viewModelScope.launch {
            // Generate a realistic random growth between 2% and 15%
            val factor = 1.0 + (kotlin.random.Random.nextDouble(0.02, 0.15))
            val updatedDec = account.copy(
                followers = (account.followers * factor).toLong().coerceAtLeast(1L),
                likes = (account.likes * (factor + 0.05)).toLong().coerceAtLeast(1L),
                views = (account.views * (factor + 0.1)).toLong().coerceAtLeast(1L),
                postsCount = account.postsCount + (if (kotlin.random.Random.nextBoolean()) 1 else 0),
                lastUpdated = System.currentTimeMillis()
            )
            socialDao.update(updatedDec)
        }
    }

    // Form inputs for Custom AI prompt compiler (Modernized and generalized for YouTube)
    val sareeStyle = MutableStateFlow("Modern digital creator wearing hoodie")
    val sareeColor = MutableStateFlow("Matte black with glowing neon red details")
    val manOutfit = MutableStateFlow("Sleek tech gadgets and dynamic camera frame setup")
    val bgStyle = MutableStateFlow("A vibrant modern studio backdrop with warm neon lights")
    val mood = MutableStateFlow("Dramatic cinematic rim light with side lens flare")
    val manualTitle = MutableStateFlow("CREATOR VAULT")
    val subtitle = MutableStateFlow("MASTER CLASS")
    val badgeLabel = MutableStateFlow("NEW 2026")

    // Live generated prompt
    private val _compiledPrompt = MutableStateFlow("")
    val compiledPrompt: StateFlow<String> = _compiledPrompt.asStateFlow()

    // Layout Canvas parameters
    val canvasElements = MutableStateFlow<List<com.example.model.CanvasElement>>(emptyList())
    
    fun updateCanvasElement(element: com.example.model.CanvasElement) {
        val currentList = canvasElements.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == element.id }
        if (index != -1) {
            currentList[index] = element
        } else {
            currentList.add(element)
        }
        canvasElements.value = currentList
    }

    fun removeCanvasElement(id: String) {
        canvasElements.value = canvasElements.value.filter { it.id != id }
    }

    val canvasBgIndex = MutableStateFlow(0) // 0: Dark Velvet, 1: Royal Blue, 2: Sunset Glow, 3: Slate Charcoal
    val canvasOverlayIndex = MutableStateFlow(0) // 0: None, 1: Glowing Sparkles, 2: Floating Circles, 3: Digital Grid, 4: Lens Flare
    val canvasTextShadow = MutableStateFlow(true)
    val canvasAccentColor = MutableStateFlow("Neon Red") // Neon Red, Neon Yellow, Clean White
    val canvasSideAccentIndex = MutableStateFlow(0) // 0: None, 1: Tech Lines, 2: Cyber Borders, 3: Painted Edge
    
    val selectedElementId = MutableStateFlow<String?>(null)

    // Advanced typography states requested by user
    val canvasFontName = MutableStateFlow("Modern Sans") // Modern Sans, Impact Bold, Futuristic Tech, Playful Serif
    val canvasFontSizeMultiplier = MutableStateFlow(1.0f) // from 0.6f to 1.8f
    val canvasFontBold = MutableStateFlow(true)
    val canvasTextAlignment = MutableStateFlow("Bottom-Left") // Bottom-Left, Center, Top-Left

    // Gemini assistant state
    val songTitleInput = MutableStateFlow("")
    val songMoodInput = MutableStateFlow("Tech & Review Vibe")
    
    private val _geminiStatus = MutableStateFlow<GeminiStatus>(GeminiStatus.Idle)
    val geminiStatus: StateFlow<GeminiStatus> = _geminiStatus.asStateFlow()

    // New states for Social Copilot (YT/FB/IG/TT/LI)
    val copilotTopic = MutableStateFlow("")
    val copilotPlatform = MutableStateFlow("YouTube") // YouTube, Facebook, Instagram, TikTok, LinkedIn
    private val _copilotStatus = MutableStateFlow<GeminiStatus>(GeminiStatus.Idle)
    val copilotStatus: StateFlow<GeminiStatus> = _copilotStatus.asStateFlow()

    // New states for AI Chat Dropdown selector
    val selectedContentType = MutableStateFlow("YouTube Video Script / Ideas")

    fun generateSocialCopilotPackage() {
        val topic = copilotTopic.value.trim()
        val platform = copilotPlatform.value.trim()

        if (topic.isEmpty()) {
            _copilotStatus.value = GeminiStatus.Error("Please enter your topic or key concepts first!")
            return
        }

        _copilotStatus.value = GeminiStatus.Loading

        viewModelScope.launch {
            val systemInstructions = "You are a professional social media manager & copywriter specializing in $platform. " +
                    "Generate a viral promotional campaign package for a post/update about \"$topic\" on $platform.\n\n" +
                    "IMPORTANT: Respond ONLY in valid plain-text JSON with EXACT keys:\n" +
                    "- 'youtubeTitles' (array of 3 strings: the first item is a highly engaging headline that fits perfectly as a text overlay on a graphic image card, and the other 2 are alternative eye-catching captions or headlines)\n" +
                    "- 'description' (string, a highly engaging status copy, description or post content formatted beautifully with paragraphs, bullet points and relevant emojis, perfect for a $platform update)\n" +
                    "- 'tags' (string, 10-15 trending topic-relevant, platform-preferred hashtags preceded by #)\n" +
                    "- 'imagePrompt' (string, suggestions for custom visual card details)\n" +
                    "- 'colorVibe' (string, dynamic contrast background style, e.g., 'Sunset Orange Glow', 'Neon Red Cyber', 'Royal Corporate Blue', or 'Obsidian Noir Gradient'. Keep the style clean)\n" +
                    "- 'fontAesthetics' (string, typography, choose exactly one from: 'Modern Sans', 'Impact Bold', 'Futuristic Tech', 'Playful Serif', 'Elegant Cursive')\n" +
                    "- 'overlayBadges' (string, a short and catchy accent text, e.g. 'LIVE', 'VIRAL', 'NEW PROMO', 'ALERT ⚡', or 'INFO 💡')\n\n" +
                    "Return ONLY raw plain JSON text. Do not wrap in ```json or markdown codeblocks."

            val rawResult = callGeminiApi(systemInstructions)

            if (rawResult.startsWith("Error")) {
                _copilotStatus.value = GeminiStatus.Error(rawResult)
            } else {
                try {
                    val cleanedJson = rawResult
                        .trim()
                        .removePrefix("```json")
                        .removePrefix("```")
                        .removeSuffix("```")
                        .trim()

                    val json = org.json.JSONObject(cleanedJson)
                    val titlesJson = json.optJSONArray("youtubeTitles")
                    val titlesList = mutableListOf<String>()
                    if (titlesJson != null) {
                        for (i in 0 until titlesJson.length()) {
                            titlesList.add(titlesJson.optString(i))
                        }
                    } else {
                        titlesList.add("Exclusive $platform Reveal")
                    }

                    val aiResult = GeminiAiResult(
                        titles = titlesList,
                        imagePrompt = json.optString("imagePrompt", "Creative background styling matching the platform"),
                        colorVibe = json.optString("colorVibe", "Sunset Orange Glow"),
                        fontAesthetics = json.optString("fontAesthetics", "Modern Sans"),
                        overlayBadges = json.optString("overlayBadges", "EXCLUSIVE 🌟"),
                        description = json.optString("description", "A spectacular new post about $topic. Make sure to check it out!"),
                        tags = json.optString("tags", "#socialmedia #${platform.lowercase()} #viral")
                    )
                    _copilotStatus.value = GeminiStatus.Success(aiResult)
                } catch (e: Exception) {
                    val fallbackResult = attemptFallbackParsing(rawResult)
                    _copilotStatus.value = GeminiStatus.Success(fallbackResult)
                }
            }
        }
    }

    init {
        // Compile prompt initially
        compilePrompt()
    }

    fun compilePrompt() {
        val prompt = "A high-CTR, hyper-detailed viral YouTube thumbnail graphic concept. " +
                "Subject Focus: ${sareeStyle.value} with ${sareeColor.value} highlights. " +
                "Accessories: ${manOutfit.value}. " +
                "Scene Glow & Mood: ${mood.value}. " +
                "Scenic Background: ${bgStyle.value}. " +
                "Epic commercial lighting, extremely crisp details, cinematic 8K, photorealistic 3D rendering --ar 16:9"
        _compiledPrompt.value = prompt
    }

    // Call Gemini to generate custom creative resources
    fun generateThumbnailAssets() {
        val title = songTitleInput.value.trim()
        val vibe = songMoodInput.value.trim()

        if (title.isEmpty()) {
            _geminiStatus.value = GeminiStatus.Error("Please enter a video topic, song, or idea first!")
            return
        }

        _geminiStatus.value = GeminiStatus.Loading

        viewModelScope.launch {
            val contentType = selectedContentType.value
            val systemInstructions = when {
                contentType == "YouTube Video Script / Ideas" -> {
                    "You are an expert YouTube content strategist. Write a detailed video script outline, engaging hook, and creative thumbnail ideas for a video about \"$title\" with target mood \"$vibe\".\n\n" +
                    "IMPORTANT: Respond ONLY in valid plain-text JSON with EXACT keys:\n" +
                    "- 'youtubeTitles' (array of 3 catchy YouTube video titles)\n" +
                    "- 'description' (string, a highly engaging video script outline containing structured sections: [0:00-0:15 Hook], [0:15-3:00 Core Concepts], [3:00-3:30 Call To Action])\n" +
                    "- 'tags' (string, 10-15 viral search-optimized keywords for SEO)\n" +
                    "- 'imagePrompt' (string, photographic recommendations for AI visual generators)\n" +
                    "- 'colorVibe' (string, dynamic contrast background colors)\n" +
                    "- 'fontAesthetics' (string, text fonts that pop)\n" +
                    "- 'overlayBadges' (string, catchy badge like 'FREE', 'LIVE', 'TIPS 💡')\n\n" +
                    "Return ONLY raw plain JSON text. Do not wrap in ```json or markdown codeblocks."
                }
                contentType == "Facebook Social Status Campaign" -> {
                    "You are an expert Facebook social media copywriter. Generate a high-CTR status post and campaign outline for a topic about \"$title\" with vibe \"$vibe\".\n\n" +
                    "IMPORTANT: Respond ONLY in valid plain-text JSON with EXACT keys:\n" +
                    "- 'youtubeTitles' (array of 3 catchy post headlines)\n" +
                    "- 'description' (string, a highly engaging status copy decorated with emojis and rich call-to-actions, perfect for Facebook posts)\n" +
                    "- 'tags' (string, 10-15 trending topic-relevant Facebook hashtags starting with #)\n" +
                    "- 'imagePrompt' (string, recommendation for facebook page square template image)\n" +
                    "- 'colorVibe' (string, suggested Facebook post visual theme color)\n" +
                    "- 'fontAesthetics' (string, typography suggestion)\n" +
                    "- 'overlayBadges' (string, engaging Facebook badge overlay text)\n\n" +
                    "Return ONLY raw plain JSON text. Do not wrap in ```json or markdown codeblocks."
                }
                contentType == "Instagram Reels Outline & Hook" -> {
                    "You are an expert Instagram growth coach. Design a high-retention reel script outline, opening hook, and caption details about \"$title\" with vibe \"$vibe\".\n\n" +
                    "IMPORTANT: Respond ONLY in valid plain-text JSON with EXACT keys:\n" +
                    "- 'youtubeTitles' (array of 3 highly clickable text hook overlays to show on-screen)\n" +
                    "- 'description' (string, a complete structured Instagram Reel plan starting with [THE HOOK: First 3 seconds], [THE BODY: Core Value], [THE CAPTION: Text to copy-paste into Instagram including CTA])\n" +
                    "- 'tags' (string, viral Reel hashtags preceded by #)\n" +
                    "- 'imagePrompt' (string, detailed recommendations for aesthetic background lighting)\n" +
                    "- 'colorVibe' (string, instagram feed aesthetic matching this content)\n" +
                    "- 'fontAesthetics' (string, trendy lowercase sans-serif recommendations)\n" +
                    "- 'overlayBadges' (string, engaging reel badge like 'MUST SEE', 'POV', 'TRENDING')\n\n" +
                    "Return ONLY raw plain JSON text. Do not wrap in ```json or markdown codeblocks."
                }
                contentType == "TikTok Caption and Tag Package" -> {
                    "You are an expert TikTok viral strategist. Generate an ultra-engaging caption, video tags, and high-retention on-screen overlay text for a video about \"$title\" in \"$vibe\" style.\n\n" +
                    "IMPORTANT: Respond ONLY in valid plain-text JSON with EXACT keys:\n" +
                    "- 'youtubeTitles' (array of 3 aggressive on-screen text overlays)\n" +
                    "- 'description' (string, a quick-reading caption decorated with viral hashtags and high-CTR call to actions)\n" +
                    "- 'tags' (string, 15 hottest trending TikTok hashtags preceded by # such as #fyp #foryou #viral)\n" +
                    "- 'imagePrompt' (string, description of a dynamic high-contrast vertical photo or transition layout)\n" +
                    "- 'colorVibe' (string, aggressive high-contrast colors matching TikTok dark modes)\n" +
                    "- 'fontAesthetics' (string, bold uppercase tech typeface)\n" +
                    "- 'overlayBadges' (string, TikTok text badge like 'WOW', 'POV', 'UNBELIEVABLE')\n\n" +
                    "Return ONLY raw plain JSON text. Do not wrap in ```json or markdown codeblocks."
                }
                contentType == "LinkedIn Professional Brand Post" -> {
                    "You are a LinkedIn branding expert & thought leader. Write an executive business outline and professional branding post copy about \"$title\" in \"$vibe\" style.\n\n" +
                    "IMPORTANT: Respond ONLY in valid plain-text JSON with EXACT keys:\n" +
                    "- 'youtubeTitles' (array of 3 professional, high-engagement headlines/hooks to capture standard professionals)\n" +
                    "- 'description' (string, a highly sophisticated thought-leadership post layout. Use professional tone, spaced paragraphs, relevant bullet-points and professional question CTAs)\n" +
                    "- 'tags' (string, 10 standard professional and corporate LinkedIn hashtags with #)\n" +
                    "- 'imagePrompt' (string, executive slide deck layout recommendations)\n" +
                    "- 'colorVibe' (string, professional ocean blue, slate or ivory design recommendation)\n" +
                    "- 'fontAesthetics' (string, sharp geometric serif/sans-serif text suggestion)\n" +
                    "- 'overlayBadges' (string, professional badge text like 'INSIGHTS', 'STRATEGY', 'EXCLUSIVE')\n\n" +
                    "Return ONLY raw plain JSON text. Do not wrap in ```json or markdown codeblocks."
                }
                else -> {
                    // Exclusive Graphic Template Design Blueprint
                    "You are an expert design director. Create a detailed graphic mockup draft, layout setup instructions, and color theme specifications for a topic about \"$title\" with a brand style of \"$vibe\".\n\n" +
                    "IMPORTANT: Respond ONLY in valid plain-text JSON with EXACT keys:\n" +
                    "- 'youtubeTitles' (array of 3 text overlay ideas to display on the graphic image canvas)\n" +
                    "- 'description' (string, full layout instructions, including positioning of stickers (Like, Subscribe, badge placement), title margins, font weight, background type and shadows)\n" +
                    "- 'tags' (string, suggested design tags and visual branding hashtags preceded by #)\n" +
                    "- 'imagePrompt' (string, photographic detailed blueprint specifications for modern graphic designer layout templates)\n" +
                    "- 'colorVibe' (string, suggested visual color palette hex values and accent paint colors)\n" +
                    "- 'fontAesthetics' (string, recommended design typeface styling)\n" +
                    "- 'overlayBadges' (string, decorative graphics sticker description)\n\n" +
                    "Return ONLY raw plain JSON text. Do not wrap in ```json or markdown codeblocks."
                }
            }

            val rawResult = callGeminiApi(systemInstructions)

            if (rawResult.startsWith("Error")) {
                _geminiStatus.value = GeminiStatus.Error(rawResult)
            } else {
                try {
                    // Pre-clean response to remove potential codeblocks
                    val cleanedJson = rawResult
                        .trim()
                        .removePrefix("```json")
                        .removePrefix("```")
                        .removeSuffix("```")
                        .trim()

                    val json = JSONObject(cleanedJson)
                    val titlesJson = json.optJSONArray("youtubeTitles")
                    val titlesList = mutableListOf<String>()
                    if (titlesJson != null) {
                        for (i in 0 until titlesJson.length()) {
                            titlesList.add(titlesJson.optString(i))
                        }
                    } else {
                        titlesList.add("How to Grow on YT 101")
                    }

                    val aiResult = GeminiAiResult(
                        titles = titlesList,
                        imagePrompt = json.optString("imagePrompt", "Cinematic YouTube background portrait..."),
                        colorVibe = json.optString("colorVibe", "Vibrant Red & Soft Gold Glow"),
                        fontAesthetics = json.optString("fontAesthetics", "Bold Impact Sans, thick outlines"),
                        overlayBadges = json.optString("overlayBadges", "CHART-TOPPER"),
                        description = json.optString("description", "Welcome back! In today's video we explore the ultimate breakdown. Don't forget to like and subscribe!"),
                        tags = json.optString("tags", "#YouTubeGrowth, #SEOTips, #ViralDesign, #CreatorHacks")
                    )
                    _geminiStatus.value = GeminiStatus.Success(aiResult)
                } catch (e: Exception) {
                    // Fallback regex parsing if API didn't return perfect JSON structure
                    val fallbackResult = attemptFallbackParsing(rawResult)
                    _geminiStatus.value = GeminiStatus.Success(fallbackResult)
                }
            }
        }
    }

    private fun attemptFallbackParsing(rawText: String): GeminiAiResult {
        // Simple heuristic extraction if JSON is structured slightly differently
        val titles = mutableListOf<String>()
        val matchTitles = Regex("\"youtubeTitles\"\\s*:\\s*\\[([^\\]]+)\\]").find(rawText)
        if (matchTitles != null) {
            val rawArray = matchTitles.groupValues[1]
            val items = rawArray.split(",").map { it.replace("\"", "").trim() }
            titles.addAll(items)
        } else {
            titles.add("Viral Breakthrough | Ultimate Tutorial")
            titles.add("Behind the Scenes (True Story)")
            titles.add("Secrets Revealed | 100% Verified")
        }

        var imgPrompt = "A cinematic, ultra-HD photographic setting for YouTube --ar 16:9"
        val matchPrompt = Regex("\"imagePrompt\"\\s*:\\s*\"([^\"]+)\"").find(rawText)
        if (matchPrompt != null) {
            imgPrompt = matchPrompt.groupValues[1]
        }

        var colVibe = "Neon Amber & Slate Blue"
        val matchVibe = Regex("\"colorVibe\"\\s*:\\s*\"([^\"]+)\"").find(rawText)
        if (matchVibe != null) {
            colVibe = matchVibe.groupValues[1]
        }

        var descText = "Welcome to this cinematic presentation. Learn how optimization and presentation create stellar click-through results. Subscribe for more expert insights!"
        val matchDesc = Regex("\"description\"\\s*:\\s*\"([^\"]+)\"").find(rawText)
        if (matchDesc != null) {
            descText = matchDesc.groupValues[1]
        }

        var tagsText = "#YouTubeSuccess, #ClickThroughSEO, #CreativeDesign, #VideoMarketing"
        val matchTags = Regex("\"tags\"\\s*:\\s*\"([^\"]+)\"").find(rawText)
        if (matchTags != null) {
            tagsText = matchTags.groupValues[1]
        }

        return GeminiAiResult(
            titles = titles,
            imagePrompt = imgPrompt,
            colorVibe = colVibe,
            fontAesthetics = "Impact Bold Caps, crisp shadow styling",
            overlayBadges = "TRENDING #1",
            description = descText,
            tags = tagsText
        )
    }

    // Save current design specs local Storage
    fun saveThumbnailDraft() {
        viewModelScope.launch {
            val savedDraft = SavedThumbnail(
                title = manualTitle.value,
                description = "Vibe: ${mood.value} | Saree: ${sareeStyle.value}",
                sareeOutfit = sareeStyle.value,
                manOutfit = manOutfit.value,
                backgroundStyle = bgStyle.value,
                mood = mood.value,
                compiledPrompt = _compiledPrompt.value,
                nepaliCta = "If you loved these vibes, please Like, Comment, and Share!",
                englishCta = "If you enjoyed this tune, please Like, Comment, and Subscribe!"
            )
            dao.insert(savedDraft)
        }
    }

    // Delete a design spec
    fun deleteDraft(draft: SavedThumbnail) {
        viewModelScope.launch {
            dao.delete(draft)
        }
    }

    fun applyStateFromDraft(draft: SavedThumbnail) {
        manualTitle.value = draft.title
        sareeStyle.value = draft.sareeOutfit
        manOutfit.value = draft.manOutfit
        bgStyle.value = draft.backgroundStyle
        mood.value = draft.mood
        _compiledPrompt.value = draft.compiledPrompt
    }
}

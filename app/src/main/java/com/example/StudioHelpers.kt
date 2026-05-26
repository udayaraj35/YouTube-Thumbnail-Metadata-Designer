package com.example

import android.content.Context
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.provider.MediaStore
import android.os.Build
import android.os.Environment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.text.font.FontWeight
import com.example.viewmodel.ThumbnailSticker
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

@Composable
fun StickerBadge(
    sticker: ThumbnailSticker,
    parentWidthPx: Float,
    parentHeightPx: Float,
    onDrag: (Float, Float) -> Unit,
    onSelect: () -> Unit,
    isSelected: Boolean
) {
    val density = LocalDensity.current
    
    val safeParentWidth = if (parentWidthPx > 0f) parentWidthPx else 1f
    val safeParentHeight = if (parentHeightPx > 0f) parentHeightPx else 1f

    val leftOffsetDp = with(density) { (sticker.xPercent * safeParentWidth).toDp() }
    val topOffsetDp = with(density) { (sticker.yPercent * safeParentHeight).toDp() }

    if (sticker.type == "CUSTOM_IMAGE") {
        Box(
            modifier = Modifier
                .offset(x = leftOffsetDp, y = topOffsetDp)
                .pointerInput(sticker.id) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val pX = ((sticker.xPercent * safeParentWidth) + dragAmount.x) / safeParentWidth
                        val pY = ((sticker.yPercent * safeParentHeight) + dragAmount.y) / safeParentHeight
                        onDrag(pX, pY)
                    }
                }
                .clickable(onClick = onSelect)
                .size((90 * sticker.scale).dp)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    2.dp, 
                    if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f),
                    RoundedCornerShape(8.dp)
                )
        ) {
            AsyncImage(
                model = sticker.text,
                contentDescription = "Custom Image Sticker",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        return
    }
    
    val containerColor = when (sticker.type) {
        "SUBSCRIBE" -> Color(0xFFCC0000)
        "LIKE" -> Color(0xFF333333)
        "COMMENT" -> Color(0xFF1D5D9B)
        "SHARE" -> Color(0xFF007A78)
        else -> Color(0xFF212529)
    }
    
    Box(
        modifier = Modifier
            .offset(x = leftOffsetDp, y = topOffsetDp)
            .pointerInput(sticker.id) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val pX = ((sticker.xPercent * safeParentWidth) + dragAmount.x) / safeParentWidth
                    val pY = ((sticker.yPercent * safeParentHeight) + dragAmount.y) / safeParentHeight
                    onDrag(pX, pY)
                }
            }
            .clickable(onClick = onSelect)
            .clip(RoundedCornerShape((18 * sticker.scale).dp))
            .background(containerColor)
            .border(
                1.5.dp, 
                if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.4f),
                RoundedCornerShape((18 * sticker.scale).dp)
            )
            .padding(horizontal = (10 * sticker.scale).dp, vertical = (6 * sticker.scale).dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((4 * sticker.scale).dp)
        ) {
            val icon = when (sticker.type) {
                "LIKE" -> Icons.Filled.ThumbUp
                "COMMENT" -> Icons.Filled.Comment
                "SHARE" -> Icons.Filled.Share
                "SUBSCRIBE" -> Icons.Filled.NotificationsActive
                else -> Icons.Filled.Label
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size((14 * sticker.scale).dp)
            )
            Text(
                text = sticker.text,
                color = Color.White,
                fontSize = (11 * sticker.scale).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun loadUriBitmap(context: Context, uriStr: String): Bitmap? {
    return try {
        val uri = android.net.Uri.parse(uriStr)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
            android.graphics.ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun generateHighResBitmap(
    context: Context? = null,
    customBgUri: String? = null,
    width: Int,
    height: Int,
    bgIndex: Int,
    overlayIndex: Int,
    badgeLabel: String,
    subtitle: String,
    manualTitle: String,
    channelName: String,
    stickers: List<ThumbnailSticker>,
    accentColor: Color,
    fontName: String,
    fontSizeMultiplier: Float,
    fontBold: Boolean,
    textAlignment: String,
    textShadow: Boolean
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    
    // 1. Draw Background Gradient or Custom Image
    var bgDrawn = false
    if (context != null && !customBgUri.isNullOrEmpty()) {
        val bgBmp = loadUriBitmap(context, customBgUri)
        if (bgBmp != null) {
            val src = android.graphics.Rect(0, 0, bgBmp.width, bgBmp.height)
            val dst = android.graphics.Rect(0, 0, width, height)
            canvas.drawBitmap(bgBmp, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            bgDrawn = true
        }
    }
    
    if (!bgDrawn) {
        val bgPaint = Paint()
        val colors = when (bgIndex) {
            0 -> intArrayOf(0xFF8B0000.toInt(), 0xFF2B0000.toInt())
            1 -> intArrayOf(0xFF002244.toInt(), 0xFF00081C.toInt())
            2 -> intArrayOf(0xFFFF4E55.toInt(), 0xFFF9D423.toInt())
            else -> intArrayOf(0xFF1E1428.toInt(), 0xFF09040F.toInt())
        }
        
        val lShader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            colors[0], colors[1],
            Shader.TileMode.CLAMP
        )
        bgPaint.shader = lShader
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
    }
    
    // 2. Draw Overlay Filters
    val overlayPaint = Paint().apply {
        isAntiAlias = true
    }
    when (overlayIndex) {
        1 -> { // Sparkles
            overlayPaint.color = 0xFFFFD700.toInt()
            val seedCount = 15
            for (i in 0 until seedCount) {
                val rx = (width * 0.05f) + (width * 0.9f) * (i.toFloat() / seedCount) + (i * 123) % 40
                val ry = (height * 0.1f) + (height * 0.8f) * ((i * 3 + 2) % seedCount) / seedCount
                canvas.drawCircle(rx, ry, width * 0.005f, overlayPaint)
                overlayPaint.strokeWidth = width * 0.001f
                canvas.drawLine(rx - width * 0.012f, ry, rx + width * 0.012f, ry, overlayPaint)
                canvas.drawLine(rx, ry - width * 0.012f, rx, ry + width * 0.012f, overlayPaint)
            }
        }
        2 -> { // Soft Bokeh or Circles
            val seedCount = 10
            for (i in 0 until seedCount) {
                val rx = width * ((i * 7 + 3) % 11) / 11f
                val ry = height * ((i * 4 + 2) % 11) / 11f
                val rRadius = width * (0.02f + 0.03f * (i % 4))
                overlayPaint.color = if (i % 2 == 0) 0x44FF2449.toInt() else 0x55FF69B4.toInt()
                canvas.drawCircle(rx, ry, rRadius, overlayPaint)
            }
        }
        3 -> { // Digital Grid / Cyber style
            overlayPaint.color = 0x33A8C3D8.toInt()
            overlayPaint.strokeWidth = width * 0.0015f
            val spacing = width / 16f
            var cx = 0f
            while (cx < width) {
                canvas.drawLine(cx, 0f, cx, height.toFloat(), overlayPaint)
                cx += spacing
            }
            var cy = 0f
            while (cy < height) {
                canvas.drawLine(0f, cy, width.toFloat(), cy, overlayPaint)
                cy += spacing
            }
        }
        4 -> { // Flare Glow
            val flarePaint = Paint().apply {
                isAntiAlias = true
                shader = RadialGradient(
                    width * 0.2f, height * 0.15f, width * 0.3f,
                    intArrayOf(0x33FFFFFF.toInt(), 0x00FFFFFF.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(width * 0.2f, height * 0.15f, width * 0.3f, flarePaint)
        }
    }
    
    // 3. Draw Channel Name pill badge if selected and non-empty
    if (channelName.isNotEmpty()) {
        val channelPaint = Paint().apply {
            color = 0xAA000000.toInt()
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = height * 0.045f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val textWidth = textPaint.measureText(channelName)
        val textHeight = textPaint.fontMetrics.descent - textPaint.fontMetrics.ascent
        
        val padX = width * 0.03f
        val padY = height * 0.015f
        
        val rectLeft = width - textWidth - padX * 2f - width * 0.04f
        val rectTop = height * 0.04f
        val rectRight = width - width * 0.04f
        val rectBottom = rectTop + textHeight + padY * 2f
        
        val rxRound = height * 0.02f
        val rectF = RectF(rectLeft, rectTop, rectRight, rectBottom)
        canvas.drawRoundRect(rectF, rxRound, rxRound, channelPaint)
        
        canvas.drawText(
            channelName,
            rectLeft + padX,
            rectTop + padY - textPaint.fontMetrics.ascent,
            textPaint
        )
    }

    // 4. Draw Title overlay elements
    val textPaint = Paint().apply {
        isAntiAlias = true
        color = accentColor.toArgb()
        textSize = height * 0.09f * fontSizeMultiplier
        typeface = when (fontName) {
            "Modern Sans" -> Typeface.create(Typeface.SANS_SERIF, if (fontBold) Typeface.BOLD else Typeface.NORMAL)
            "Impact Bold" -> Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            "Futuristic Tech" -> Typeface.create(Typeface.MONOSPACE, if (fontBold) Typeface.BOLD else Typeface.NORMAL)
            "Playful Serif" -> Typeface.create(Typeface.SERIF, if (fontBold) Typeface.BOLD else Typeface.NORMAL)
            "Elegant Cursive" -> Typeface.create("serif", Typeface.ITALIC)
            else -> Typeface.create(Typeface.SANS_SERIF, if (fontBold) Typeface.BOLD else Typeface.NORMAL)
        }
        if (textShadow) {
            setShadowLayer(8f, 3f, 3f, 0xFF000000.toInt())
        }
    }
    
    val subPaint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.WHITE
        textSize = height * 0.05f * fontSizeMultiplier
        typeface = textPaint.typeface
        if (textShadow) {
            setShadowLayer(6f, 2f, 2f, 0xFF000000.toInt())
        }
    }
    
    var startX = width * 0.06f
    var startY = height * 0.82f
    
    when (textAlignment) {
        "Center" -> {
            textPaint.textAlign = Paint.Align.CENTER
            subPaint.textAlign = Paint.Align.CENTER
            startX = width * 0.5f
            startY = height * 0.55f
        }
        "Top-Left" -> {
            textPaint.textAlign = Paint.Align.LEFT
            subPaint.textAlign = Paint.Align.LEFT
            startX = width * 0.06f
            startY = height * 0.28f
        }
        else -> {
            textPaint.textAlign = Paint.Align.LEFT
            subPaint.textAlign = Paint.Align.LEFT
            startX = width * 0.06f
            startY = height * 0.82f
        }
    }
    
    if (subtitle.isNotEmpty()) {
        val subLineY = if (textAlignment == "Top-Left") startY - height * 0.08f else startY - height * 0.11f
        canvas.drawText(subtitle, startX, subLineY, subPaint)
    }
    canvas.drawText(manualTitle, startX, startY, textPaint)
    
    // 5. Draw Top-Left Spotlight Promo Badge
    if (badgeLabel.isNotEmpty()) {
        val badgePaint = Paint().apply {
            color = 0xFFCC0000.toInt()
            isAntiAlias = true
        }
        val badgeTextPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = height * 0.038f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val txt = badgeLabel.uppercase()
        val tw = badgeTextPaint.measureText(txt)
        val th = badgeTextPaint.fontMetrics.descent - badgeTextPaint.fontMetrics.ascent
        
        val bx = width * 0.04f
        val by = height * 0.04f
        val pad = width * 0.015f
        
        val rectF = RectF(bx, by, bx + tw + pad * 2f, by + th + pad)
        canvas.drawRoundRect(rectF, height * 0.01f, height * 0.01f, badgePaint)
        canvas.drawText(txt, bx + pad, by + pad - badgeTextPaint.fontMetrics.ascent * 0.85f, badgeTextPaint)
    }

    // 6. Draw Stickers (LIKE, SUBSCRIBE, COMMENT, SHARE, Custom Badge)
    stickers.forEach { sticker ->
        val sx = sticker.xPercent * width
        val sy = sticker.yPercent * height
        val scaleMultiplier = sticker.scale
        
        if (sticker.type == "CUSTOM_IMAGE") {
            if (context != null) {
                val sBmp = loadUriBitmap(context, sticker.text)
                if (sBmp != null && sBmp.width > 0) {
                    val targetW = width * 0.22f * scaleMultiplier
                    val targetH = targetW * (sBmp.height.toFloat() / sBmp.width.toFloat())
                    val sLeft = sx
                    val sTop = sy
                    val sRight = sx + targetW
                    val sBottom = sy + targetH
                    
                    val destRect = RectF(sLeft, sTop, sRight, sBottom)
                    canvas.drawBitmap(sBmp, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
                }
            }
            return@forEach
        }
        
        val stickerBgPaint = Paint().apply {
            color = when (sticker.type) {
                "SUBSCRIBE" -> 0xFFCC0000.toInt()
                "LIKE" -> 0xFF333333.toInt()
                "COMMENT" -> 0xFF1D5D9B.toInt()
                "SHARE" -> 0xFF007A78.toInt()
                else -> 0xFF212529.toInt()
            }
            isAntiAlias = true
            setShadowLayer(10f * scaleMultiplier, 3f * scaleMultiplier, 3f * scaleMultiplier, 0x88000000.toInt())
        }
        
        val stickerTextPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = height * 0.04f * scaleMultiplier
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        
        val label = sticker.text
        val stW = stickerTextPaint.measureText(label)
        val stH = stickerTextPaint.fontMetrics.descent - stickerTextPaint.fontMetrics.ascent
        
        val innerPadX = width * 0.035f * scaleMultiplier
        val innerPadY = height * 0.015f * scaleMultiplier
        
        val sLeft = sx - innerPadX
        val sTop = sy - innerPadY
        val sRight = sx + stW + innerPadX
        val sBottom = sy + stH + innerPadY
        
        val rCapsule = (sBottom - sTop) / 2f
        canvas.drawRoundRect(RectF(sLeft, sTop, sRight, sBottom), rCapsule, rCapsule, stickerBgPaint)
        
        canvas.drawText(label, sx, sy - stickerTextPaint.fontMetrics.ascent, stickerTextPaint)
    }
    
    return bitmap
}

fun saveBitmapToDeviceGallery(context: Context, bitmap: Bitmap, title: String): Boolean {
    val filename = "${title.replace("[^a-zA-Z0-9]".toRegex(), "_")}_${System.currentTimeMillis()}.png"
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/YouTubeThumbnails")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }
    
    val resolver = context.contentResolver
    val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        ?: return false
        
    try {
        resolver.openOutputStream(imageUri).use { outStream ->
            if (outStream == null) return false
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outStream)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(imageUri, contentValues, null, null)
        }
        return true
    } catch (e: Exception) {
        e.printStackTrace()
        resolver.delete(imageUri, null, null)
        return false
    }
}

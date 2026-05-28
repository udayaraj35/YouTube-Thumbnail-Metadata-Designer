package com.example.model

import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import java.util.UUID

sealed class CanvasElement {
    abstract val id: String
    abstract var offset: Offset
    abstract var scale: Float
    abstract var widthScale: Float
    abstract var heightScale: Float
    abstract var rotation: Float
    abstract var zIndex: Int

    data class TextElement(
        override val id: String = UUID.randomUUID().toString(),
        var text: String,
        override var offset: Offset = Offset.Zero,
        override var scale: Float = 1f,
        override var widthScale: Float = 1f,
        override var heightScale: Float = 1f,
        override var rotation: Float = 0f,
        override var zIndex: Int = 0,
        var color: Color = Color.White,
        var fontSize: Float = 20f,
        var isBold: Boolean = true,
        var isBadge: Boolean = false
    ) : CanvasElement()

    data class ImageElement(
        override val id: String = UUID.randomUUID().toString(),
        val uri: Uri,
        override var offset: Offset = Offset.Zero,
        override var scale: Float = 1f,
        override var widthScale: Float = 1f,
        override var heightScale: Float = 1f,
        override var rotation: Float = 0f,
        override var zIndex: Int = 0,
        var isCircleCrop: Boolean = false
    ) : CanvasElement()
}

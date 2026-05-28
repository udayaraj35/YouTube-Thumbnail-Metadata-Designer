package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.CanvasElement
import com.example.viewmodel.ThumbnailViewModel
import kotlin.math.roundToInt

@Composable
fun AdvancedCanvasEditorTools(viewModel: ThumbnailViewModel, modifier: Modifier = Modifier) {
    val elements by viewModel.canvasElements.collectAsState()
    val selectedElementId by viewModel.selectedElementId.collectAsState()
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val element = CanvasElement.ImageElement(
                uri = uri,
                offset = Offset(0f, 0f)
            )
            viewModel.updateCanvasElement(element)
            viewModel.selectedElementId.value = element.id
        }
    }

    val context = LocalContext.current
    var manualTemplateTitle by remember { mutableStateOf("") }

    Column(modifier = modifier) {
        // Main Addition Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(
                onClick = {
                    val element = CanvasElement.TextElement(
                        text = "Double Tap to Edit",
                        offset = Offset(0f, 0f)
                    )
                    viewModel.updateCanvasElement(element)
                    viewModel.selectedElementId.value = element.id
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Text", fontSize = 11.sp)
            }
            
            Button(
                onClick = { launcher.launch("image/*") },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Icon(Icons.Default.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Own Sticker PNG / Photo", fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Popular Creative Sticker Shelf & Badges
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🇳🇵 NepStudio Creative Sticker & Stamp Packs:", fontSize = 11.sp, fontWeight = FontWeight.Black)
                
                // Emoji Stickers Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("🇳🇵", "🔥", "😂", "💥", "🤮", "🍿", "💬", "🎯").forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable {
                                    val sticker = CanvasElement.TextElement(
                                        text = emoji,
                                        fontSize = 50f,
                                        offset = Offset(50f, 50f)
                                    )
                                    viewModel.updateCanvasElement(sticker)
                                    viewModel.selectedElementId.value = sticker.id
                                    Toast.makeText(context, "Emoji sticker '$emoji' added! Drag to place", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 18.sp)
                        }
                    }
                }

                // Nepal Dynamic Text Badges Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("बबाल ! 🚀", "ROAST 🎙️", "TRENDING 🔥", "NEW 2026 💎").forEach { label ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (label.contains("बबाल")) Color(0xFFE53935) else MaterialTheme.colorScheme.primaryContainer)
                                .clickable {
                                    val stamp = CanvasElement.TextElement(
                                        text = label,
                                        isBadge = true,
                                        fontSize = 15f,
                                        offset = Offset(80f, 80f)
                                    )
                                    viewModel.updateCanvasElement(stamp)
                                    viewModel.selectedElementId.value = stamp.id
                                    Toast.makeText(context, "'$label' badge stamp added successfully!", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (label.contains("बबाल")) Color.White else MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Create Manual Custom Presets Template Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("💾 Save Custom manual Template Preset", fontSize = 11.sp, fontWeight = FontWeight.Black)
                Text("Configure your elements above, then save them as a custom template to load anytime!", fontSize = 9.sp, color = Color.Gray)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualTemplateTitle,
                        onValueChange = { manualTemplateTitle = it },
                        placeholder = { Text("E.g., Roast Layout 1", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = TextStyle(fontSize = 11.sp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (manualTemplateTitle.isNotBlank()) {
                                viewModel.manualTitle.value = manualTemplateTitle
                                viewModel.saveThumbnailDraft()
                                Toast.makeText(context, "Template '$manualTemplateTitle' successfully baked & saved to Vault! 🎉📁", Toast.LENGTH_LONG).show()
                                manualTemplateTitle = ""
                            } else {
                                Toast.makeText(context, "Please write a name for your custom template!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Save Template", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
        
        selectedElementId?.let { id ->
            val element = elements.find { it.id == id }
            if (element != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Edit Selected Element", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { 
                                viewModel.removeCanvasElement(id)
                                viewModel.selectedElementId.value = null
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Layer", tint = Color.Red)
                            }
                        }
                        
                        // Text Edit
                        if (element is CanvasElement.TextElement) {
                            OutlinedTextField(
                                value = element.text,
                                onValueChange = { viewModel.updateCanvasElement(element.copy(text = it)) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Text Content") }
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Size:")
                                Slider(
                                    value = element.scale,
                                    onValueChange = { viewModel.updateCanvasElement(element.copy(scale = it)) },
                                    valueRange = 0.1f..5f,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                            }
                        }
                        
                        // Image Edit
                        if (element is CanvasElement.ImageElement) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("General Scale:")
                                Slider(
                                    value = element.scale,
                                    onValueChange = { viewModel.updateCanvasElement(element.copy(scale = it)) },
                                    valueRange = 0.1f..5f,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Width (Stretch):")
                                Slider(
                                    value = element.widthScale,
                                    onValueChange = { viewModel.updateCanvasElement(element.copy(widthScale = it)) },
                                    valueRange = 0.1f..5f,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Height (Stretch):")
                                Slider(
                                    value = element.heightScale,
                                    onValueChange = { viewModel.updateCanvasElement(element.copy(heightScale = it)) },
                                    valueRange = 0.1f..5f,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Circle Crop:")
                                Switch(
                                    checked = element.isCircleCrop,
                                    onCheckedChange = { viewModel.updateCanvasElement(element.copy(isCircleCrop = it)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdvancedCanvasRenderer(
    viewModel: ThumbnailViewModel,
    modifier: Modifier = Modifier,
    onSelectElement: (String?) -> Unit
) {
    val elements by viewModel.canvasElements.collectAsState()
    val fontName by viewModel.canvasFontName.collectAsState()
    val canvasFont = when (fontName) {
        "Futuristic Tech" -> androidx.compose.ui.text.font.FontFamily.Monospace
        "Playful Serif" -> androidx.compose.ui.text.font.FontFamily.Serif
        "Elegant Cursive" -> androidx.compose.ui.text.font.FontFamily.Cursive
        else -> androidx.compose.ui.text.font.FontFamily.SansSerif
    }
    
    Box(modifier = modifier.pointerInput(Unit) {
        detectDragGestures { _, _ -> 
            onSelectElement(null) // Deselect on background touch
        }
    }) {
        elements.sortedBy { it.zIndex }.forEach { element ->
            Box(
                modifier = Modifier
                    .offset { IntOffset(element.offset.x.roundToInt(), element.offset.y.roundToInt()) }
                    .graphicsLayer(
                        scaleX = element.scale * element.widthScale,
                        scaleY = element.scale * element.heightScale,
                        rotationZ = element.rotation
                    )
                    .pointerInput(element.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val currentElement = viewModel.canvasElements.value.find { it.id == element.id }
                            if (currentElement != null) {
                                val newX = currentElement.offset.x + dragAmount.x
                                val newY = currentElement.offset.y + dragAmount.y
                                if (currentElement is CanvasElement.TextElement) {
                                    viewModel.updateCanvasElement(currentElement.copy(offset = Offset(newX, newY)))
                                } else if (currentElement is CanvasElement.ImageElement) {
                                    viewModel.updateCanvasElement(currentElement.copy(offset = Offset(newX, newY)))
                                }
                            }
                            onSelectElement(element.id)
                        }
                    }
                    .clickable { onSelectElement(element.id) }
            ) {
                when (element) {
                    is CanvasElement.TextElement -> {
                        if (element.isBadge) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF00ACC1))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = element.text,
                                    fontSize = element.fontSize.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        } else {
                            Text(
                                text = element.text,
                                fontSize = element.fontSize.sp,
                                fontFamily = canvasFont,
                                fontWeight = if (element.isBold) FontWeight.Black else FontWeight.Normal,
                                color = element.color,
                                textAlign = TextAlign.Center,
                                style = TextStyle(
                                    shadow = Shadow(color = Color.Black, offset = Offset(4f, 4f), blurRadius = 8f)
                                )
                            )
                        }
                    }
                    is CanvasElement.ImageElement -> {
                        AsyncImage(
                            model = element.uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(150.dp) // Base size
                                .then(if (element.isCircleCrop) Modifier.clip(CircleShape) else Modifier)
                        )
                    }
                }
            }
        }
    }
}

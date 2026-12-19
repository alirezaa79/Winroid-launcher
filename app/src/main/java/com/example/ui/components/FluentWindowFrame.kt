package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.SemanticDanger
import com.example.ui.viewmodel.FloatingWindowState
import com.example.ui.viewmodel.SnapLayout
import kotlin.math.roundToInt

@Composable
fun FluentWindowFrame(
    window: FloatingWindowState,
    isFocused: Boolean,
    onFocus: () -> Unit,
    onMove: (dxDp: Float, dyDp: Float) -> Unit,
    onResize: (dwDp: Float, dhDp: Float) -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onSnap: (SnapLayout) -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    val density = LocalDensity.current
    var showSnapMenu by remember { mutableStateOf(false) }

    val corner = if (window.isMaximized) 0.dp else tokens.windowCornerRadius
    val shape = RoundedCornerShape(corner)
    val borderColor = if (isFocused) tokens.borderFocused else tokens.borderSubtle

    Box(
        modifier = Modifier
            .zIndex(window.zIndex.toFloat())
            .offset {
                IntOffset(
                    x = with(density) { window.xDp.dp.roundToPx() },
                    y = with(density) { window.yDp.dp.roundToPx() }
                )
            }
            .size(width = window.widthDp.dp, height = window.heightDp.dp)
            .shadow(
                elevation = if (isFocused) 24.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(shape)
            .background(tokens.micaSurface)
            .border(width = if (isFocused) 1.2.dp else 1.dp, color = borderColor, shape = shape)
            .pointerInput(window.id) {
                detectTapGestures(onPress = {
                    onFocus()
                })
            }
            .testTag("floating_window_${window.appId.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Title Bar — Draggable + Double-tap maximize + Snap Layouts + Minimize/Max/Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                if (isFocused) tokens.micaElevated else tokens.micaSurface,
                                tokens.micaSurface
                            )
                        )
                    )
                    .pointerInput(window.id) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                with(density) {
                                    onMove(dragAmount.x.toDp().value, dragAmount.y.toDp().value)
                                }
                            }
                        )
                    }
                    .pointerInput(window.id) {
                        detectTapGestures(
                            onTap = { onFocus() },
                            onDoubleTap = { onToggleMaximize() }
                        )
                    }
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BuiltInAppBadge(
                    appId = window.appId,
                    size = 22.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = window.title,
                    color = if (isFocused) tokens.textPrimary else tokens.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Aero Snap Layouts Picker Button
                Box {
                    IconButton(
                        onClick = {
                            onFocus()
                            showSnapMenu = true
                        },
                        modifier = Modifier.testTag("window_snap_${window.appId.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Dashboard,
                            contentDescription = "Snap window layout",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showSnapMenu,
                        onDismissRequest = { showSnapMenu = false },
                        modifier = Modifier
                            .background(tokens.micaElevated)
                            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(10.dp))
                    ) {
                        SnapLayoutMenuContent(
                            onSelect = { layout ->
                                showSnapMenu = false
                                onSnap(layout)
                            }
                        )
                    }
                }

                // Minimize
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.testTag("window_minimize_${window.appId.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Minimize,
                        contentDescription = "Minimize window",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Maximize / Restore
                IconButton(
                    onClick = onToggleMaximize,
                    modifier = Modifier.testTag("window_maximize_${window.appId.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = if (window.isMaximized) Icons.Default.FilterNone else Icons.Default.CropSquare,
                        contentDescription = if (window.isMaximized) "Restore window" else "Maximize window",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Close
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("window_close_${window.appId.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close window",
                        tint = SemanticDanger,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Hairline divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(tokens.borderSubtle)
            )

            // Window Body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                content()
            }
        }

        // Bottom-right corner resize grip (when not maximized)
        if (!window.isMaximized) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(32.dp)
                    .pointerInput(window.id) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                with(density) {
                                    onResize(dragAmount.x.toDp().value, dragAmount.y.toDp().value)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.BottomEnd
            ) {
                // Subtle diagonal grip dots
                Column(
                    modifier = Modifier.padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Box(Modifier.size(3.dp).clip(CircleShape).background(tokens.textMuted.copy(alpha = 0.6f)))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.size(3.dp).clip(CircleShape).background(tokens.textMuted.copy(alpha = 0.6f)))
                        Box(Modifier.size(3.dp).clip(CircleShape).background(tokens.accent.copy(alpha = 0.8f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapLayoutMenuContent(onSelect: (SnapLayout) -> Unit) {
    val tokens = LocalWinDeckTokens.current
    Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Snap Layouts",
            color = tokens.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SnapOptionTile("Left Half", { onSelect(SnapLayout.LEFT_HALF) }) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.accent))
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.micaCard))
                }
            }
            SnapOptionTile("Right Half", { onSelect(SnapLayout.RIGHT_HALF) }) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.micaCard))
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.accent))
                }
            }
            SnapOptionTile("Full", { onSelect(SnapLayout.MAXIMIZE) }) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(2.dp)).background(tokens.accent))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SnapOptionTile("Top-L", { onSelect(SnapLayout.TOP_LEFT) }) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.accent))
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.micaCard))
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(2.dp)).background(tokens.micaCard))
                }
            }
            SnapOptionTile("Top-R", { onSelect(SnapLayout.TOP_RIGHT) }) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.micaCard))
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.accent))
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(2.dp)).background(tokens.micaCard))
                }
            }
            SnapOptionTile("Bottom-R", { onSelect(SnapLayout.BOTTOM_RIGHT) }) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(2.dp)).background(tokens.micaCard))
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.micaCard))
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(tokens.accent))
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapOptionTile(
    label: String,
    onClick: () -> Unit,
    preview: @Composable () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 38.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(4.dp))
                .padding(3.dp)
        ) {
            preview()
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = tokens.textSecondary, fontSize = 10.sp)
    }
}

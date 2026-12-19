package com.example.launcher

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.data.DesktopItemEntity
import com.example.data.DesktopItemType
import com.example.data.DesktopRepository
import com.example.data.WinDeckDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Intercepts Android 8+ PinItemRequest intents sent by emulators (Winlator, Bannerlator, Mobox,
 * RetroArch) and browsers when adding a game or web shortcut to the desktop.
 */
class PinShortcutActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            finish()
            return
        }

        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val pinRequest = launcherApps?.getPinItemRequest(intent)
        val shortcutInfo = pinRequest?.shortcutInfo

        if (pinRequest == null || shortcutInfo == null || !pinRequest.isValid) {
            finish()
            return
        }

        val label = (shortcutInfo.shortLabel ?: shortcutInfo.longLabel ?: shortcutInfo.id).toString()
        val hostPkg = shortcutInfo.`package`
        val iconDrawable = runCatching { launcherApps.getShortcutIconDrawable(shortcutInfo, 0) }.getOrNull()
        val iconBitmap = iconDrawable?.let { IconStorageHelper.drawableToBitmap(it, 128) }

        setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x8804070D))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xF01C212C))
                        .border(1.dp, Color(0x3360CDFF), RoundedCornerShape(14.dp))
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AddToHomeScreen,
                                contentDescription = "Pin shortcut",
                                tint = Color(0xFF60CDFF),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Pin Shortcut to Desktop",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(
                            onClick = { finish() },
                            modifier = Modifier.testTag("pin_dialog_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFFB4BED0),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF252B38))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val imgBitmap = remember(iconBitmap) { iconBitmap?.asImageBitmap() }
                        if (imgBitmap != null) {
                            Image(
                                bitmap = imgBitmap,
                                contentDescription = label,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0078D4)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label.take(2).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Source: $hostPkg",
                                color = Color(0xFF9AA6BC),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { finish() },
                            modifier = Modifier.testTag("pin_dialog_cancel_button")
                        ) {
                            Text("Cancel", color = Color(0xFFD6DEEC))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                lifecycleScope.launch {
                                    val accepted = runCatching { pinRequest.accept() }.getOrDefault(false)
                                    if (accepted) {
                                        withContext(Dispatchers.IO) {
                                            val savedIcon = iconBitmap?.let {
                                                IconStorageHelper.saveBitmapToInternal(applicationContext, it, "pin")
                                            }
                                            val repo = DesktopRepository(
                                                WinDeckDatabase.getInstance(applicationContext).desktopDao()
                                            )
                                            repo.addDesktopItem(
                                                DesktopItemEntity(
                                                    title = label,
                                                    type = DesktopItemType.PINNED_SHORTCUT.name,
                                                    gridCol = -1,
                                                    gridRow = -1,
                                                    packageName = hostPkg,
                                                    shortcutId = shortcutInfo.id,
                                                    iconPath = savedIcon
                                                )
                                            )
                                        }
                                        Toast.makeText(
                                            applicationContext,
                                            "Added \"$label\" to WinDeck Desktop",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    finish()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF60CDFF),
                                contentColor = Color(0xFF06131F)
                            ),
                            modifier = Modifier.testTag("pin_dialog_confirm_button")
                        ) {
                            Text("Pin to Desktop", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

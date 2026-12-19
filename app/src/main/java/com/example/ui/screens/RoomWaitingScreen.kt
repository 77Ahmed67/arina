package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameCatalog
import com.example.data.model.GameRoom
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.LegendaryGold
import com.example.ui.theme.TeamAlphaColor
import com.example.ui.theme.TeamBetaColor
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoltLime

@Composable
fun RoomWaitingScreen(
    room: GameRoom,
    currentUserId: String,
    onSwitchTeam: (String) -> Unit,
    onStartMatch: () -> Unit,
    onEnterArena: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isHost = room.hostUid == currentUserId

    BackHandler { onLeave() }

    LaunchedEffect(room.status) {
        if (room.status == "playing") {
            onEnterArena()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onLeave, modifier = Modifier.testTag("room_leave_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "مغادرة الغرفة", tint = Color.White)
                }
                Text(
                    text = if (room.mode == "teams") "غرفة فرق 3 ضد 3" else "غرفة الكل ضد الكل",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            // Room Code Showcase
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ArenaCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, LaserCyan.copy(alpha = 0.7f), RoundedCornerShape(22.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "شارك هذا الكود مع أصدقائك في نفس المكان",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = room.id,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 44.sp,
                        letterSpacing = 10.sp,
                        color = LaserCyan,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("RoomCode", room.id))
                            Toast.makeText(context, "تم نسخ الكود ${room.id}", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("copy_room_code_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("نسخ الكود")
                    }
                }
            }

            // Team switcher for 3v3
            if (room.mode == "teams") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val myTeam = room.playerTeams[currentUserId] ?: "alpha"
                    Button(
                        onClick = { onSwitchTeam("alpha") },
                        modifier = Modifier.weight(1f).testTag("team_alpha_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (myTeam == "alpha") TeamAlphaColor else ArenaCard,
                            contentColor = if (myTeam == "alpha") ArenaVoid else TeamAlphaColor,
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فريق ألفا")
                    }
                    Button(
                        onClick = { onSwitchTeam("beta") },
                        modifier = Modifier.weight(1f).testTag("team_beta_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (myTeam == "beta") TeamBetaColor else ArenaCard,
                            contentColor = if (myTeam == "beta") Color.White else TeamBetaColor,
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فريق بيتا")
                    }
                }
            }

            Text(
                text = "اللاعبون المتصلون (${room.memberUids.size}/${room.maxPlayers})",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(room.memberUids) { uid ->
                    val name = room.playerNames[uid] ?: "مقاتل"
                    val team = room.playerTeams[uid] ?: "ffa"
                    val weaponName = GameCatalog.weaponById(room.playerWeapons[uid] ?: "viper").name
                    val accent = when (team) {
                        "alpha" -> TeamAlphaColor
                        "beta" -> TeamBetaColor
                        else -> VoltLime
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArenaCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ArenaOutline, RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent),
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        if (uid == room.hostUid) {
                                            Icon(
                                                Icons.Rounded.Star,
                                                contentDescription = "المضيف",
                                                tint = LegendaryGold,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = when (team) {
                                            "alpha" -> "فريق ألفا"
                                            "beta" -> "فريق بيتا"
                                            else -> "مقاتل مستقل"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                    )
                                }
                            }
                            Text(
                                text = weaponName,
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            if (isHost) {
                Button(
                    onClick = onStartMatch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_room_match_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltLime,
                        contentColor = ArenaVoid,
                    ),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ابدأ المعركة الآن!", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ArenaCard,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "بانتظار قائد الغرفة لبدء المباراة...",
                        style = MaterialTheme.typography.titleMedium,
                        color = LaserCyan,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.GameRoom
import com.example.data.model.PowerUpType
import com.example.data.model.UserProfile
import com.example.data.model.WeaponConfig
import com.example.ui.components.StatBadge
import com.example.ui.components.WeaponSilhouetteCanvas
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaCardHigh
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.LegendaryGold
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoltLime

@Composable
fun LobbyScreen(
    profile: UserProfile,
    weaponConfigs: Map<String, WeaponConfig>,
    myActiveRooms: List<GameRoom>,
    onStartSolo: () -> Unit,
    onCreateRoom: (GameMode) -> Unit,
    onJoinRoom: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onClaimDaily: () -> Unit,
    onOpenArsenal: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSafetyForAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var roomCodeInput by remember { mutableStateOf("") }

    val todayEpoch = System.currentTimeMillis() / 86_400_000L
    val dailyAvailable = profile.dailyClaimDay < todayEpoch
    val primaryWeapon = GameCatalog.weaponById(profile.primaryWeaponId)
    val secondaryWeapon = GameCatalog.weaponById(profile.secondaryWeaponId)
    val powerUp = PowerUpType.fromId(profile.selectedPowerUp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Player Rank Header
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ArenaCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ArenaOutline, RoundedCornerShape(20.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(LaserCyan, PlasmaCoral))
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${profile.level}",
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = ArenaVoid,
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                }
                                Column {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${profile.rankName} • مستوى ${profile.level}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LaserCyan,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatBadge(
                                    icon = Icons.Rounded.MonetizationOn,
                                    label = "${profile.coins}",
                                    accent = LegendaryGold,
                                )
                                IconButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.testTag("sign_out_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = stringResource(R.string.sign_out),
                                        tint = TextSecondary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        val xpProgress = GameCatalog.xpIntoCurrentLevel(profile.xp)
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = LaserCyan,
                            trackColor = ArenaVoid,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatBadge(Icons.Rounded.EmojiEvents, "${profile.wins} فوز", VoltLime, Modifier.weight(1f))
                            StatBadge(Icons.Rounded.Whatshot, "${profile.kills} إصابة", PlasmaCoral, Modifier.weight(1f))
                            StatBadge(Icons.Rounded.SmartToy, "موجة ${profile.soloBestWave}", LaserCyan, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Daily Login Reward Banner
            if (dailyAvailable) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF281F05),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, LegendaryGold.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                            .clickable { onClaimDaily() }
                            .testTag("claim_daily_reward_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = LegendaryGold,
                                    modifier = Modifier.size(32.dp),
                                )
                                Column {
                                    Text(
                                        text = "مكافأة الدخول اليومي جاهزة!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = LegendaryGold,
                                    )
                                    Text(
                                        text = "180 عملة + صندوق غنائم (فرصة صندوق نادر)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                    )
                                }
                            }
                            Button(
                                onClick = onClaimDaily,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LegendaryGold,
                                    contentColor = ArenaVoid,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("استلام")
                            }
                        }
                    }
                }
            }

            // Active Loadout Preview
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArenaCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ArenaOutline, RoundedCornerShape(18.dp))
                        .clickable { onOpenArsenal() }
                        .testTag("loadout_preview_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WeaponSilhouetteCanvas(
                            weaponId = primaryWeapon.id,
                            config = weaponConfigs[primaryWeapon.id],
                            modifier = Modifier
                                .size(width = 128.dp, height = 74.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ArenaVoid),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "العتاد الجاهز للمعركة",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                            Text(
                                text = "${primaryWeapon.name} / ${secondaryWeapon.name}",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = powerUp.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = powerUp.titleAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = powerUp.accent,
                                )
                            }
                        }
                    }
                }
            }

            // Active Rooms Quick Rejoin
            if (myActiveRooms.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "غرفك النشطة",
                            style = MaterialTheme.typography.titleMedium,
                            color = LaserCyan,
                        )
                        myActiveRooms.forEach { room ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ArenaCardHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, LaserCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .clickable { onOpenRoom(room.id) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = "كود الغرفة: ${room.id}",
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = LaserCyan,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = "${if (room.mode == "teams") "فرق 3 ضد 3" else "الكل ضد الكل"} • ${room.memberUids.size}/${room.maxPlayers} لاعبين",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                    Text(
                                        text = if (room.status == "playing") "متابعة" else "دخول",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VoltLime,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Game Modes Section
            item {
                Text(
                    text = "أوضاع اللعب",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
            }

            // Solo Mode Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, PlasmaCoral.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                        .clickable { showSafetyForAction = onStartSolo }
                        .testTag("mode_solo_card"),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_drone_boss),
                        contentDescription = "الوضع الفردي ضد الدرونز والزعماء",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ArenaVoid.copy(alpha = 0.92f), ArenaVoid.copy(alpha = 0.30f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                            .fillMaxWidth(0.72f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "الوضع الفردي • SOLO",
                            style = MaterialTheme.typography.labelMedium,
                            color = PlasmaCoral,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "غزو الدرونز والزعماء",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "واجه موجات طائرات مسيّرة داخل غرفتك وزعماء أقوياء كل 3 موجات.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = VoltLime, modifier = Modifier.size(18.dp))
                            Text("ابدأ فوراً", style = MaterialTheme.typography.labelLarge, color = VoltLime)
                        }
                    }
                }
            }

            // Multiplayer Mode Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MultiplayerModeCard(
                        title = GameMode.FFA.titleAr,
                        subtitle = "حتى 4 لاعبين\nآخر صامد يفوز",
                        icon = Icons.Rounded.Person,
                        accent = LaserCyan,
                        tag = "mode_ffa_card",
                        onClick = { showSafetyForAction = { onCreateRoom(GameMode.FFA) } },
                        modifier = Modifier.weight(1f),
                    )
                    MultiplayerModeCard(
                        title = GameMode.TEAMS.titleAr,
                        subtitle = "3 ضد 3 (6 لاعبين)\nعمل جماعي تكتيكي",
                        icon = Icons.Rounded.Groups,
                        accent = VoltLime,
                        tag = "mode_teams_card",
                        onClick = { showSafetyForAction = { onCreateRoom(GameMode.TEAMS) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Join Private Room by 4-char code
            item {
                OutlinedButton(
                    onClick = { showJoinDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("join_room_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "انضم إلى غرفة خاصة بكود 4 أحرف",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            item {
                Text(
                    text = stringResource(R.string.studio_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }

    // Safety warning dialog before launching AR combat
    if (showSafetyForAction != null) {
        AlertDialog(
            onDismissRequest = { showSafetyForAction = null },
            containerColor = ArenaCard,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = LegendaryGold,
                    modifier = Modifier.size(36.dp),
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.safety_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = LegendaryGold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.safety_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val action = showSafetyForAction
                        showSafetyForAction = null
                        action?.invoke()
                    },
                    modifier = Modifier.testTag("safety_confirm_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LaserCyan,
                        contentColor = ArenaVoid,
                    ),
                ) {
                    Text(stringResource(R.string.safety_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSafetyForAction = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Join room code dialog
    if (showJoinDialog) {
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            containerColor = ArenaCard,
            title = { Text("دخول غرفة خاصة", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أدخل الكود المكون من 4 أحرف أو أرقام الذي شاركه صديقك:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = roomCodeInput,
                        onValueChange = { roomCodeInput = it.uppercase().take(4) },
                        label = { Text("كود الغرفة (مثال: A7K9)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_code_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = roomCodeInput.trim().uppercase()
                        showJoinDialog = false
                        showSafetyForAction = { onJoinRoom(code) }
                    },
                    enabled = roomCodeInput.trim().length == 4,
                    modifier = Modifier.testTag("join_room_confirm_button"),
                ) {
                    Text("دخول")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun MultiplayerModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArenaCard,
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(
                text = "إنشاء غرفة ←",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
        }
    }
}

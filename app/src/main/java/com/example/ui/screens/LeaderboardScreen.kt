package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCatalog
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MatchRecord
import com.example.ui.components.RarityChip
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaCardHigh
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CommonSlate
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.LegendaryGold
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoltLime
import com.example.ui.viewmodel.UiState

@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<LeaderboardEntry>>,
    matchHistory: List<MatchRecord>,
    currentUserId: String,
    modifier: Modifier = Modifier,
) {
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = LegendaryGold, modifier = Modifier.size(30.dp))
                    Column {
                        Text("لوحة المتصدرين العالمية", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("الترتيب العالمي المباشر في الوقت الفعلي", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }

            when (leaderboardState) {
                UiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LaserCyan)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(leaderboardState.message, color = PlasmaCoral, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                is UiState.Success -> {
                    val entries = leaderboardState.data
                    if (entries.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ArenaCard,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "كن أول من يتصدر اللوحة العالمية! العب مباراة الآن لتسجيل نتيجتك.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(20.dp),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(entries, key = { _, item -> item.userId }) { index, entry ->
                            val rank = index + 1
                            val isMe = entry.userId == currentUserId
                            val rankColor = when (rank) {
                                1 -> LegendaryGold
                                2 -> Color(0xFFCBD5E1)
                                3 -> Color(0xFFCD7F32)
                                else -> LaserCyan
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isMe) ArenaCardHigh else ArenaCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        if (isMe) 1.5.dp else 1.dp,
                                        if (isMe) LaserCyan else ArenaOutline,
                                        RoundedCornerShape(16.dp),
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(rankColor.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "#$rank",
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = rankColor,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(entry.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                            if (isMe) RarityChip("أنت", LaserCyan)
                                        }
                                        Text(
                                            text = "${entry.rankName} • ${entry.wins} فوز • ${entry.kills} إصابة • ${GameCatalog.weaponById(entry.favoriteWeapon).name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${entry.score}",
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = LegendaryGold,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text("نقطة", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Match History
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = LaserCyan)
                    Text("سجل مبارياتك الأخيرة", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
            }

            if (matchHistory.isEmpty()) {
                item {
                    Text("لا توجد مباريات مسجلة بعد.", style = MaterialTheme.typography.bodyMedium, color = CommonSlate)
                }
            } else {
                items(matchHistory) { rec ->
                    val badgeColor = when (rec.result) {
                        "win" -> VoltLime
                        "loss" -> PlasmaCoral
                        else -> LaserCyan
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArenaCard,
                        modifier = Modifier.fillMaxWidth().border(1.dp, ArenaOutline, RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = when (rec.mode) {
                                        "solo" -> "الوضع الفردي (موجة ${rec.waveReached})"
                                        "teams" -> "معركة فرق (${rec.roomCode})"
                                        else -> "الكل ضد الكل (${rec.roomCode})"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = "${rec.kills} إصابة • +${rec.xpEarned} XP • +${rec.coinsEarned} عملة",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                            RarityChip(
                                label = when (rec.result) {
                                    "win" -> "فوز"
                                    "loss" -> "خسارة"
                                    else -> "مكتملة"
                                },
                                color = badgeColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

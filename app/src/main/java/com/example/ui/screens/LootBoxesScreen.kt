package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LootRarity
import com.example.data.model.LootReward
import com.example.data.model.UserProfile
import com.example.ui.components.RarityChip
import com.example.ui.components.StatBadge
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.LegendaryGold
import com.example.ui.theme.TextSecondary

@Composable
fun LootBoxesScreen(
    profile: UserProfile,
    revealedLoot: LootReward?,
    onBuyBox: (LootRarity) -> Unit,
    onOpenBox: (LootRarity) -> Unit,
    onDismissReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    fun countFor(rarity: LootRarity): Long = when (rarity) {
        LootRarity.COMMON -> profile.lootBoxesCommon
        LootRarity.RARE -> profile.lootBoxesRare
        LootRarity.EPIC -> profile.lootBoxesEpic
        LootRarity.LEGENDARY -> profile.lootBoxesLegendary
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("خزنة صناديق الغنائم", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("4 درجات ندرة لفتح الأسلحة والتطويرات", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    StatBadge(Icons.Rounded.MonetizationOn, "${profile.coins}", LegendaryGold)
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.5.dp, LegendaryGold.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_loot_crate),
                        contentDescription = "صناديق غنائم ليزر أرينا",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, ArenaVoid.copy(alpha = 0.88f)))
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        Text("افتح الصناديق واحصل على ترقيات فورية", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("اكسب صناديق إضافية بالفوز، التقدم في الرتبة، والدخول اليومي.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }

            items(LootRarity.entries) { rarity ->
                val count = countFor(rarity)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ArenaCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, rarity.color.copy(alpha = 0.65f), RoundedCornerShape(20.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(rarity.color.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = rarity.color, modifier = Modifier.size(30.dp))
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("صندوق ${rarity.titleAr}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                RarityChip("لديك $count", rarity.color)
                            }
                            Text(
                                text = when (rarity) {
                                    LootRarity.COMMON -> "فرصة جيدة للعملات والترقيات الأساسية"
                                    LootRarity.RARE -> "فرصة عالية لفتح سلاح جديد أو ترقية"
                                    LootRarity.EPIC -> "60% لفتح سلاح غير مملوك + عملات وفيرة"
                                    LootRarity.LEGENDARY -> "88% لفتح سلاح نادر + أكبر مكافأة عملات"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                            if (count > 0) {
                                Button(
                                    onClick = { onOpenBox(rarity) },
                                    colors = ButtonDefaults.buttonColors(containerColor = rarity.color, contentColor = ArenaVoid),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("open_box_${rarity.id}"),
                                ) {
                                    Text("افتح", fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = { onBuyBox(rarity) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("buy_box_${rarity.id}"),
                            ) {
                                Text("${rarity.coinPrice}")
                            }
                        }
                    }
                }
            }
        }
    }

    if (revealedLoot != null) {
        AlertDialog(
            onDismissRequest = onDismissReveal,
            containerColor = ArenaCard,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = revealedLoot.rarity.color,
                    modifier = Modifier.size(48.dp),
                )
            },
            title = {
                Text(
                    text = revealedLoot.titleAr,
                    color = revealedLoot.rarity.color,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    RarityChip("ندرة: ${revealedLoot.rarity.titleAr}", revealedLoot.rarity.color)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = revealedLoot.subtitleAr,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissReveal,
                    colors = ButtonDefaults.buttonColors(containerColor = revealedLoot.rarity.color, contentColor = ArenaVoid),
                    modifier = Modifier.testTag("dismiss_loot_dialog"),
                ) {
                    Text("رائع!")
                }
            },
        )
    }
}

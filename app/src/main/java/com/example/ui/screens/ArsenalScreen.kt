package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttachmentOption
import com.example.data.model.GameCatalog
import com.example.data.model.PowerUpType
import com.example.data.model.UserProfile
import com.example.data.model.WeaponConfig
import com.example.ui.components.RarityChip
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArsenalScreen(
    profile: UserProfile,
    weaponConfigs: Map<String, WeaponConfig>,
    onEquipWeapon: (weaponId: String, isPrimary: Boolean) -> Unit,
    onUnlockWeapon: (weaponId: String) -> Unit,
    onSaveGunsmith: (weaponId: String, config: WeaponConfig, costCoins: Long) -> Unit,
    onSelectPowerUp: (PowerUpType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingWeaponId by remember { mutableStateOf<String?>(null) }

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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("الترسانة وتخصيص الأسلحة", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("Gunsmith • مناظير، كاتم صوت، ليزر، وألوان", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    StatBadge(Icons.Rounded.MonetizationOn, "${profile.coins}", LegendaryGold)
                }
            }

            // Weapons list
            items(GameCatalog.weapons, key = { it.id }) { weapon ->
                val isOwned = weapon.id in profile.ownedWeapons
                val isPrimary = profile.primaryWeaponId == weapon.id
                val isSecondary = profile.secondaryWeaponId == weapon.id
                val cfg = weaponConfigs[weapon.id] ?: WeaponConfig(weaponId = weapon.id)

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ArenaCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.5.dp,
                            when {
                                isPrimary -> LaserCyan
                                isSecondary -> VoltLime
                                else -> ArenaOutline
                            },
                            RoundedCornerShape(20.dp),
                        ),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = weapon.name,
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                    )
                                    RarityChip("Lv.${cfg.upgradeLevel}", weapon.beamColor)
                                }
                                Text(weapon.categoryAr, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            if (isPrimary) RarityChip("أساسي", LaserCyan)
                            else if (isSecondary) RarityChip("ثانوي", VoltLime)
                        }

                        WeaponSilhouetteCanvas(
                            weaponId = weapon.id,
                            config = cfg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ArenaVoid),
                        )

                        // Stats bars
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            WeaponStatBar("الضرر", (weapon.damage + (cfg.upgradeLevel - 1) * 5) / 120f, PlasmaCoral, Modifier.weight(1f))
                            WeaponStatBar("السرعة", (1f - (weapon.fireRateMs / 800f)).coerceIn(0.15f, 1f), LaserCyan, Modifier.weight(1f))
                            WeaponStatBar("الدقة", weapon.accuracy / 100f, VoltLime, Modifier.weight(1f))
                        }

                        if (isOwned) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onEquipWeapon(weapon.id, true) },
                                    modifier = Modifier.weight(1f).testTag("equip_primary_${weapon.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(if (isPrimary) "مجهز كأساسي" else "أساسي", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onEquipWeapon(weapon.id, false) },
                                    modifier = Modifier.weight(1f).testTag("equip_secondary_${weapon.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(if (isSecondary) "مجهز كثانوي" else "ثانوي", maxLines = 1)
                                }
                                Button(
                                    onClick = { editingWeaponId = weapon.id },
                                    modifier = Modifier.weight(1.1f).testTag("gunsmith_${weapon.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = LaserCyan, contentColor = ArenaVoid),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.Build, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تخصيص", maxLines = 1)
                                }
                            }
                        } else {
                            Button(
                                onClick = { onUnlockWeapon(weapon.id) },
                                modifier = Modifier.fillMaxWidth().testTag("unlock_${weapon.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = LegendaryGold, contentColor = ArenaVoid),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("فتح مقابل ${weapon.priceCoins} عملة")
                            }
                        }
                    }
                }
            }

            // Tactical Power-ups Section
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("التعزيزات التكتيكية (اختر واحدة للمباراة)", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }

            items(PowerUpType.entries) { powerUp ->
                val selected = profile.selectedPowerUp == powerUp.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) ArenaCardHigh else ArenaCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) powerUp.accent else ArenaOutline,
                            RoundedCornerShape(16.dp),
                        )
                        .clickable { onSelectPowerUp(powerUp) }
                        .testTag("powerup_${powerUp.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(powerUp.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Bolt, null, tint = powerUp.accent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(powerUp.titleAr, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(powerUp.descriptionAr, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, "مختار", tint = powerUp.accent)
                        }
                    }
                }
            }
        }
    }

    // Gunsmith Customization Sheet
    if (editingWeaponId != null) {
        val weaponId = editingWeaponId!!
        val spec = GameCatalog.weaponById(weaponId)
        val initialCfg = weaponConfigs[weaponId] ?: WeaponConfig(weaponId = weaponId)
        var draft by remember(weaponId) { mutableStateOf(initialCfg) }
        val upgradeCost = (draft.upgradeLevel * 140L)

        ModalBottomSheet(
            onDismissRequest = { editingWeaponId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ArenaCard,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Gunsmith • ${spec.name}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineMedium,
                        color = LaserCyan,
                    )
                    RarityChip("Lv.${draft.upgradeLevel}", LegendaryGold)
                }

                WeaponSilhouetteCanvas(
                    weaponId = weaponId,
                    config = draft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ArenaVoid),
                )

                AttachmentSelectorRow("المنظار", GameCatalog.scopes, draft.scopeId) {
                    draft = draft.copy(scopeId = it)
                }
                AttachmentSelectorRow("السبطانة / كاتم", GameCatalog.muzzles, draft.muzzleId) {
                    draft = draft.copy(muzzleId = it)
                }
                AttachmentSelectorRow("الليزر", GameCatalog.lasers, draft.laserId) {
                    draft = draft.copy(laserId = it)
                }

                Text("اللون والمؤثر البصري", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GameCatalog.skins) { skin ->
                        val active = draft.skinId == skin.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = skin.bodyColor,
                            modifier = Modifier
                                .border(if (active) 2.dp else 1.dp, if (active) skin.accentColor else ArenaOutline, RoundedCornerShape(12.dp))
                                .clickable { draft = draft.copy(skinId = skin.id) },
                        ) {
                            Text(
                                text = skin.nameAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (draft.upgradeLevel < 10L) {
                        OutlinedButton(
                            onClick = {
                                val next = draft.copy(upgradeLevel = draft.upgradeLevel + 1L)
                                onSaveGunsmith(weaponId, next, upgradeCost)
                                draft = next
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Upgrade, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ترقية ($upgradeCost)")
                        }
                    }
                    Button(
                        onClick = {
                            onSaveGunsmith(weaponId, draft, 0L)
                            editingWeaponId = null
                        },
                        modifier = Modifier.weight(1f).testTag("gunsmith_save_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = VoltLime, contentColor = ArenaVoid),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("حفظ التخصيص")
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponStatBar(label: String, progress: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        LinearProgressIndicator(
            progress = { progress.coerceIn(0.1f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = ArenaVoid,
        )
    }
}

@Composable
private fun AttachmentSelectorRow(
    title: String,
    options: List<AttachmentOption>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { opt ->
                val active = opt.id == selectedId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) LaserCyan.copy(alpha = 0.2f) else ArenaVoid,
                    modifier = Modifier
                        .border(1.dp, if (active) LaserCyan else ArenaOutline, RoundedCornerShape(12.dp))
                        .clickable { onSelect(opt.id) },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(opt.nameAr, style = MaterialTheme.typography.labelMedium, color = if (active) LaserCyan else Color.White)
                        Text(opt.bonusAr, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CommonSlate
import com.example.ui.theme.EpicViolet
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.LegendaryGold
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.RareSky
import com.example.ui.theme.VoltLime
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "مقاتل الليزر",
    val rankName: String = "مبتدئ",
    val xp: Long = 0L,
    val level: Long = 1L,
    val coins: Long = 250L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val kills: Long = 0L,
    val soloBestWave: Long = 0L,
    val primaryWeaponId: String = "viper",
    val secondaryWeaponId: String = "hornet",
    val selectedPowerUp: String = "cooldown",
    val ownedWeapons: List<String> = listOf("viper", "hornet"),
    val dailyClaimDay: Long = 0L,
    val lootBoxesCommon: Long = 1L,
    val lootBoxesRare: Long = 0L,
    val lootBoxesEpic: Long = 0L,
    val lootBoxesLegendary: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WeaponConfig(
    @DocumentId val id: String = "",
    val weaponId: String = "viper",
    val upgradeLevel: Long = 1L,
    val scopeId: String = "none",
    val muzzleId: String = "none",
    val laserId: String = "none",
    val skinId: String = "obsidian",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "solo",
    val result: String = "completed",
    val kills: Long = 0L,
    val score: Long = 0L,
    val waveReached: Long = 0L,
    val xpEarned: Long = 0L,
    val coinsEarned: Long = 0L,
    val weaponUsed: String = "viper",
    val roomCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "مقاتل الليزر",
    val rankName: String = "مبتدئ",
    val score: Long = 0L,
    val wins: Long = 0L,
    val kills: Long = 0L,
    val soloBestWave: Long = 0L,
    val level: Long = 1L,
    val favoriteWeapon: String = "viper",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val mode: String = "ffa",
    val status: String = "waiting",
    val maxPlayers: Long = 4L,
    val memberUids: List<String> = emptyList(),
    val playerNames: Map<String, String> = emptyMap(),
    val playerTeams: Map<String, String> = emptyMap(),
    val playerWeapons: Map<String, String> = emptyMap(),
    val playerScores: Map<String, Long> = emptyMap(),
    val playerHp: Map<String, Long> = emptyMap(),
    val playerKills: Map<String, Long> = emptyMap(),
    val winnerUid: String = "",
    val winnerTeam: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class GameMode(val id: String, val titleAr: String, val subtitleAr: String, val maxPlayers: Int) {
    SOLO("solo", "الوضع الفردي", "موجات طائرات مسيّرة وزعماء", 1),
    FFA("ffa", "الكل ضد الكل", "معركة مفتوحة حتى 4 لاعبين", 4),
    TEAMS("teams", "معارك الفرق", "مواجهة جماعية 3 ضد 3", 6),
}

enum class PowerUpType(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val cooldownSeconds: Int,
    val accent: Color,
) {
    COOLDOWN("cooldown", "جهاز التبريد", "يبرد السلاح فوراً لإطلاق متواصل", 12, LaserCyan),
    FLASHBANG("flashbang", "قنبلة الوميض", "تشوش رؤية الخصوم وتشل الدرونز 4 ثوانٍ", 16, LegendaryGold),
    SMOKE("smoke", "قنبلة الدخان", "سحابة تمويه تمنع إصابات العدو لمدة 5 ثوانٍ", 18, CommonSlate),
    REGEN_SHIELD("regen_shield", "درع وتجديد الصحة", "يستعيد الطاقة سريعاً ويفعل درع حماية", 20, VoltLime);

    companion object {
        fun fromId(id: String): PowerUpType = entries.firstOrNull { it.id == id } ?: COOLDOWN
    }
}

enum class LootRarity(
    val id: String,
    val titleAr: String,
    val color: Color,
    val coinPrice: Long,
) {
    COMMON("common", "عادي", CommonSlate, 120L),
    RARE("rare", "نادر", RareSky, 260L),
    EPIC("epic", "ملحمي", EpicViolet, 520L),
    LEGENDARY("legendary", "أسطوري", LegendaryGold, 950L);

    companion object {
        fun fromId(id: String): LootRarity = entries.firstOrNull { it.id == id } ?: COMMON
    }
}

data class WeaponSpec(
    val id: String,
    val name: String,
    val categoryAr: String,
    val damage: Int,
    val fireRateMs: Long,
    val heatPerShot: Float,
    val recoilKick: Float,
    val accuracy: Int,
    val baseFreqHz: Float,
    val priceCoins: Long,
    val beamColor: Color,
)

data class AttachmentOption(
    val id: String,
    val nameAr: String,
    val bonusAr: String,
    val costCoins: Long,
)

data class SkinOption(
    val id: String,
    val nameAr: String,
    val bodyColor: Color,
    val accentColor: Color,
    val costCoins: Long,
)

object GameCatalog {
    val weapons = listOf(
        WeaponSpec(
            id = "viper",
            name = "Viper",
            categoryAr = "رشاش خفيف سريع",
            damage = 22,
            fireRateMs = 150L,
            heatPerShot = 0.08f,
            recoilKick = 6f,
            accuracy = 82,
            baseFreqHz = 880f,
            priceCoins = 0L,
            beamColor = LaserCyan,
        ),
        WeaponSpec(
            id = "hornet",
            name = "Hornet",
            categoryAr = "مسدس ليزر تكتيكي",
            damage = 30,
            fireRateMs = 260L,
            heatPerShot = 0.11f,
            recoilKick = 9f,
            accuracy = 88,
            baseFreqHz = 1120f,
            priceCoins = 0L,
            beamColor = VoltLime,
        ),
        WeaponSpec(
            id = "kodiak",
            name = "Kodiak",
            categoryAr = "مدفع نبضات ثقيل",
            damage = 54,
            fireRateMs = 460L,
            heatPerShot = 0.22f,
            recoilKick = 20f,
            accuracy = 74,
            baseFreqHz = 320f,
            priceCoins = 420L,
            beamColor = PlasmaCoral,
        ),
        WeaponSpec(
            id = "stingray",
            name = "Stingray",
            categoryAr = "بندقية قناص حرارية",
            damage = 82,
            fireRateMs = 700L,
            heatPerShot = 0.30f,
            recoilKick = 26f,
            accuracy = 97,
            baseFreqHz = 640f,
            priceCoins = 680L,
            beamColor = EpicViolet,
        ),
        WeaponSpec(
            id = "piranha",
            name = "Piranha",
            categoryAr = "شوزن بلازما قريب المدى",
            damage = 64,
            fireRateMs = 520L,
            heatPerShot = 0.25f,
            recoilKick = 23f,
            accuracy = 68,
            baseFreqHz = 240f,
            priceCoins = 540L,
            beamColor = LegendaryGold,
        ),
    )

    val scopes = listOf(
        AttachmentOption("none", "بدون منظار", "تصويب قياسي", 0L),
        AttachmentOption("red_dot", "نقطة حمراء", "+6% دقة", 120L),
        AttachmentOption("holo_x2", "هولو 2x", "تكبير +12% دقة", 240L),
        AttachmentOption("thermal_x4", "حراري 4x", "كشف نقاط الضعف", 420L),
    )

    val muzzles = listOf(
        AttachmentOption("none", "قياسي", "بدون تعديل", 0L),
        AttachmentOption("suppressor", "كاتم صوت", "-25% ارتداد", 180L),
        AttachmentOption("compensator", "معوّض نبض", "-18% حرارة", 220L),
    )

    val lasers = listOf(
        AttachmentOption("none", "بدون ليزر", "قياسي", 0L),
        AttachmentOption("cyan_dot", "ليزر سيان", "توجيه سريع", 150L),
        AttachmentOption("pulse_beam", "شعاع نبضي", "+10% ضرر", 320L),
    )

    val skins = listOf(
        SkinOption("obsidian", "أوبسيديان", Color(0xFF1F2937), LaserCyan, 0L),
        SkinOption("cyan_pulse", "نبض سيان", Color(0xFF0A4D68), LaserCyan, 140L),
        SkinOption("crimson_viper", "قرمزي ناري", Color(0xFF5A1128), PlasmaCoral, 220L),
        SkinOption("lime_volt", "فولت لايم", Color(0xFF2B4110), VoltLime, 220L),
        SkinOption("gold_apex", "ذهبي أسطوري", Color(0xFF5E4300), LegendaryGold, 480L),
    )

    fun weaponById(id: String): WeaponSpec = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun skinById(id: String): SkinOption = skins.firstOrNull { it.id == id } ?: skins.first()

    fun rankForLevel(level: Long): String = when {
        level >= 20 -> "أسطورة الأرينا"
        level >= 15 -> "قائد نخبة"
        level >= 10 -> "قناص محترف"
        level >= 6 -> "صياد متقدم"
        level >= 3 -> "مقاتل"
        else -> "مبتدئ"
    }

    fun levelFromXp(xp: Long): Long = (1L + (xp / 350L)).coerceIn(1L, 999L)
    fun xpIntoCurrentLevel(xp: Long): Float = ((xp % 350L).toFloat() / 350f).coerceIn(0f, 1f)
}

data class LootReward(
    val rarity: LootRarity,
    val titleAr: String,
    val subtitleAr: String,
    val coinsAdded: Long = 0L,
    val unlockedWeaponId: String? = null,
    val upgradedWeaponId: String? = null,
)

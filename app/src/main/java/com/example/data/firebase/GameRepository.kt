package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.GameRoom
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LootRarity
import com.example.data.model.LootReward
import com.example.data.model.MatchRecord
import com.example.data.model.PowerUpType
import com.example.data.model.UserProfile
import com.example.data.model.WeaponConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(4) { append(chars[Random.nextInt(chars.length)]) }
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observeWeaponConfigs(userId: String): Flow<Map<String, WeaponConfig>> =
        db.collection("users").document(userId).collection("weapons")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WeaponConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .associateBy { it.weaponId }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/weapons")
                }
                throw error
            }

    fun observeMatchHistory(userId: String): Flow<List<MatchRecord>> =
        db.collection("users").document(userId).collection("matches")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/matches")
                }
                throw error
            }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "leaderboard")
                }
                throw error
            }

    fun observeRoom(roomCode: String): Flow<GameRoom?> =
        db.collection("rooms").document(roomCode)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "rooms/$roomCode")
                }
                throw error
            }

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> =
        db.collection("rooms")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status != "finished" }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "rooms")
                }
                throw error
            }

    suspend fun ensureProfileExists(userId: String, displayNameRaw: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Mismatching authenticated user." }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = (displayNameRaw?.trim()?.take(40)).takeUnless { it.isNullOrBlank() }
                    ?: "مقاتل #${uid.takeLast(4).uppercase()}"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "rankName" to GameCatalog.rankForLevel(1L),
                    "xp" to 0L,
                    "level" to 1L,
                    "coins" to 300L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "kills" to 0L,
                    "soloBestWave" to 0L,
                    "primaryWeaponId" to "viper",
                    "secondaryWeaponId" to "hornet",
                    "selectedPowerUp" to "cooldown",
                    "ownedWeapons" to listOf("viper", "hornet"),
                    "dailyClaimDay" to 0L,
                    "lootBoxesCommon" to 1L,
                    "lootBoxesRare" to 0L,
                    "lootBoxesEpic" to 0L,
                    "lootBoxesLegendary" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.set(payload).await()
                ensureWeaponConfig(uid, "viper")
                ensureWeaponConfig(uid, "hornet")
                syncLeaderboardEntry(
                    uid = uid,
                    displayName = safeName,
                    rankName = GameCatalog.rankForLevel(1L),
                    score = 0L,
                    wins = 0L,
                    kills = 0L,
                    soloBestWave = 0L,
                    level = 1L,
                    favoriteWeapon = "viper",
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureWeaponConfig(userId: String, weaponId: String) {
        val wRef = db.collection("users").document(userId).collection("weapons").document(weaponId)
        val snap = wRef.get().await()
        if (!snap.exists()) {
            wRef.set(
                mapOf(
                    "weaponId" to weaponId,
                    "upgradeLevel" to 1L,
                    "scopeId" to "none",
                    "muzzleId" to "none",
                    "laserId" to "none",
                    "skinId" to "obsidian",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    private suspend fun syncLeaderboardEntry(
        uid: String,
        displayName: String,
        rankName: String,
        score: Long,
        wins: Long,
        kills: Long,
        soloBestWave: Long,
        level: Long,
        favoriteWeapon: String,
    ) {
        val ref = db.collection("leaderboard").document(uid)
        val snap = ref.get().await()
        val payload = mapOf(
            "userId" to uid,
            "displayName" to displayName.take(40).ifBlank { "مقاتل" },
            "rankName" to rankName.take(30).ifBlank { "مبتدئ" },
            "score" to score.coerceAtLeast(0L),
            "wins" to wins.coerceAtLeast(0L),
            "kills" to kills.coerceAtLeast(0L),
            "soloBestWave" to soloBestWave.coerceAtLeast(0L),
            "level" to level.coerceIn(1L, 999L),
            "favoriteWeapon" to favoriteWeapon.take(20).ifBlank { "viper" },
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (snap.exists()) {
            ref.update(payload.filterKeys { it != "userId" }).await()
        } else {
            ref.set(payload).await()
        }
    }

    suspend fun claimDailyReward(profile: UserProfile): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val today = currentEpochDay()
            if (profile.dailyClaimDay >= today) {
                return Result.failure(IllegalStateException("لقد استلمت مكافأتك اليومية بالفعل اليوم."))
            }
            val bonusRare = Random.nextInt(100) < 35
            val updates = mutableMapOf<String, Any>(
                "dailyClaimDay" to today,
                "coins" to profile.coins + 180L,
                "lootBoxesCommon" to profile.lootBoxesCommon + 1L,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (bonusRare) {
                updates["lootBoxesRare"] = profile.lootBoxesRare + 1L
            }
            db.collection("users").document(uid).update(updates).await()
            val msg = if (bonusRare) {
                "حصلت على 180 عملة + صندوق عادي + صندوق نادر!"
            } else {
                "حصلت على 180 عملة + صندوق غنائم عادي!"
            }
            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun selectWeaponSlot(weaponId: String, isPrimary: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val field = if (isPrimary) "primaryWeaponId" else "secondaryWeaponId"
        return try {
            require(GameCatalog.weapons.any { it.id == weaponId }) { "سلاح غير صالح" }
            db.collection("users").document(uid).update(
                mapOf(field to weaponId, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun selectPowerUp(powerUp: PowerUpType): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid).update(
                mapOf("selectedPowerUp" to powerUp.id, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun unlockWeapon(profile: UserProfile, weaponId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val spec = GameCatalog.weaponById(weaponId)
        return try {
            if (weaponId in profile.ownedWeapons) return Result.success(Unit)
            if (profile.coins < spec.priceCoins) {
                return Result.failure(IllegalStateException("لا تملك عملات كافية لفتح ${spec.name}"))
            }
            val updatedOwned = (profile.ownedWeapons + weaponId).distinct().take(10)
            db.collection("users").document(uid).update(
                mapOf(
                    "ownedWeapons" to updatedOwned,
                    "coins" to (profile.coins - spec.priceCoins).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ensureWeaponConfig(uid, weaponId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateWeaponConfig(
        profile: UserProfile,
        weaponId: String,
        newConfig: WeaponConfig,
        costCoins: Long,
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/weapons/$weaponId"
        return try {
            if (costCoins > 0 && profile.coins < costCoins) {
                return Result.failure(IllegalStateException("عملات غير كافية لهذا التطوير"))
            }
            val wRef = db.collection("users").document(uid).collection("weapons").document(weaponId)
            val snap = wRef.get().await()
            val payload = mapOf(
                "weaponId" to weaponId,
                "upgradeLevel" to newConfig.upgradeLevel.coerceIn(1L, 10L),
                "scopeId" to newConfig.scopeId,
                "muzzleId" to newConfig.muzzleId,
                "laserId" to newConfig.laserId,
                "skinId" to newConfig.skinId,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (snap.exists()) {
                wRef.update(payload.filterKeys { it != "weaponId" }).await()
            } else {
                wRef.set(payload).await()
            }
            if (costCoins > 0) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "coins" to (profile.coins - costCoins).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun buyLootBox(profile: UserProfile, rarity: LootRarity): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            if (profile.coins < rarity.coinPrice) {
                return Result.failure(IllegalStateException("لا تملك عملات كافية لشراء صندوق ${rarity.titleAr}"))
            }
            val field = boxFieldFor(rarity)
            val current = boxCountFor(profile, rarity)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to (profile.coins - rarity.coinPrice).coerceAtLeast(0L),
                    field to current + 1L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun openLootBox(
        profile: UserProfile,
        rarity: LootRarity,
        weaponConfigs: Map<String, WeaponConfig>,
    ): Result<LootReward> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val field = boxFieldFor(rarity)
            val current = boxCountFor(profile, rarity)
            if (current <= 0L) {
                return Result.failure(IllegalStateException("لا يوجد لديك صندوق ${rarity.titleAr} حالياً"))
            }
            val locked = GameCatalog.weapons.filter { it.id !in profile.ownedWeapons }
            val unlockChance = when (rarity) {
                LootRarity.COMMON -> 12
                LootRarity.RARE -> 32
                LootRarity.EPIC -> 60
                LootRarity.LEGENDARY -> 88
            }
            val coinsRange = when (rarity) {
                LootRarity.COMMON -> 90L..170L
                LootRarity.RARE -> 210L..340L
                LootRarity.EPIC -> 380L..620L
                LootRarity.LEGENDARY -> 700L..1200L
            }

            val updates = mutableMapOf<String, Any>(
                field to (current - 1L).coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val reward: LootReward
            if (locked.isNotEmpty() && Random.nextInt(100) < unlockChance) {
                val unlocked = locked.random()
                val bonusCoins = Random.nextLong(coinsRange.first / 2, coinsRange.last / 2 + 1)
                updates["ownedWeapons"] = (profile.ownedWeapons + unlocked.id).distinct().take(10)
                updates["coins"] = profile.coins + bonusCoins
                ensureWeaponConfig(uid, unlocked.id)
                reward = LootReward(
                    rarity = rarity,
                    titleAr = "سلاح جديد: ${unlocked.name}!",
                    subtitleAr = "${unlocked.categoryAr} + $bonusCoins عملة إضافية",
                    coinsAdded = bonusCoins,
                    unlockedWeaponId = unlocked.id,
                )
            } else if (profile.ownedWeapons.isNotEmpty() && Random.nextInt(100) < 55) {
                val targetId = profile.ownedWeapons.random()
                val currentCfg = weaponConfigs[targetId] ?: WeaponConfig(weaponId = targetId)
                val nextLevel = (currentCfg.upgradeLevel + 1L).coerceAtMost(10L)
                val spec = GameCatalog.weaponById(targetId)
                val bonusCoins = Random.nextLong(coinsRange.first / 2, coinsRange.last / 2 + 1)
                updates["coins"] = profile.coins + bonusCoins
                val wRef = db.collection("users").document(uid).collection("weapons").document(targetId)
                val wSnap = wRef.get().await()
                val wMap = mapOf(
                    "weaponId" to targetId,
                    "upgradeLevel" to nextLevel,
                    "scopeId" to currentCfg.scopeId,
                    "muzzleId" to currentCfg.muzzleId,
                    "laserId" to currentCfg.laserId,
                    "skinId" to currentCfg.skinId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (wSnap.exists()) wRef.update(wMap.filterKeys { it != "weaponId" }).await()
                else wRef.set(wMap).await()
                reward = LootReward(
                    rarity = rarity,
                    titleAr = "ترقية ${spec.name} إلى Lv.$nextLevel",
                    subtitleAr = "قوة نيران أعلى + $bonusCoins عملة",
                    coinsAdded = bonusCoins,
                    upgradedWeaponId = targetId,
                )
            } else {
                val coins = Random.nextLong(coinsRange.first, coinsRange.last + 1)
                updates["coins"] = profile.coins + coins
                reward = LootReward(
                    rarity = rarity,
                    titleAr = "+$coins عملة أرينا!",
                    subtitleAr = "جاهزة لفتح أسلحة وتعديلات Gunsmith",
                    coinsAdded = coins,
                )
            }

            db.collection("users").document(uid).update(updates).await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        profile: UserProfile,
        mode: GameMode,
        won: Boolean,
        kills: Int,
        score: Int,
        waveReached: Int,
        weaponUsed: String,
        roomCode: String = "",
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val xpEarned = (80L + kills * 28L + waveReached * 40L + if (won) 120L else 0L)
            val coinsEarned = (50L + kills * 14L + waveReached * 25L + if (won) 90L else 0L)
            val newXp = profile.xp + xpEarned
            val oldLevel = profile.level
            val newLevel = GameCatalog.levelFromXp(newXp)
            val newRank = GameCatalog.rankForLevel(newLevel)
            val newWins = profile.wins + if (won) 1L else 0L
            val newLosses = profile.losses + if (!won && mode != GameMode.SOLO) 1L else 0L
            val newKills = profile.kills + kills.toLong().coerceAtLeast(0L)
            val newBestWave = maxOf(profile.soloBestWave, waveReached.toLong())

            val updates = mutableMapOf<String, Any>(
                "xp" to newXp,
                "level" to newLevel,
                "rankName" to newRank,
                "coins" to profile.coins + coinsEarned,
                "wins" to newWins,
                "losses" to newLosses,
                "kills" to newKills,
                "soloBestWave" to newBestWave,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            var boxNote = ""
            if (won || newLevel > oldLevel) {
                when {
                    waveReached >= 6 || newLevel % 5L == 0L -> {
                        updates["lootBoxesEpic"] = profile.lootBoxesEpic + 1L
                        boxNote = " + صندوق ملحمي!"
                    }
                    won || newLevel > oldLevel -> {
                        updates["lootBoxesRare"] = profile.lootBoxesRare + 1L
                        boxNote = " + صندوق نادر!"
                    }
                }
            } else if (kills >= 5) {
                updates["lootBoxesCommon"] = profile.lootBoxesCommon + 1L
                boxNote = " + صندوق عادي!"
            }

            db.collection("users").document(uid).update(updates).await()

            val matchRef = db.collection("users").document(uid).collection("matches").document()
            matchRef.set(
                mapOf(
                    "userId" to uid,
                    "mode" to mode.id,
                    "result" to when {
                        won -> "win"
                        mode == GameMode.SOLO -> "completed"
                        else -> "loss"
                    },
                    "kills" to kills.toLong().coerceAtLeast(0L),
                    "score" to score.toLong().coerceAtLeast(0L),
                    "waveReached" to waveReached.toLong().coerceAtLeast(0L),
                    "xpEarned" to xpEarned,
                    "coinsEarned" to coinsEarned,
                    "weaponUsed" to weaponUsed.take(20),
                    "roomCode" to roomCode.take(4),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val leaderboardScore = (newXp + newWins * 250L + newBestWave * 180L + newKills * 35L)
            syncLeaderboardEntry(
                uid = uid,
                displayName = profile.displayName,
                rankName = newRank,
                score = leaderboardScore,
                wins = newWins,
                kills = newKills,
                soloBestWave = newBestWave,
                level = newLevel,
                favoriteWeapon = weaponUsed,
            )

            Result.success("+$xpEarned XP • +$coinsEarned عملة$boxNote")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/matches")
            Result.failure(e)
        }
    }

    suspend fun createRoom(profile: UserProfile, mode: GameMode): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(mode == GameMode.FFA || mode == GameMode.TEAMS) { "وضع الغرفة غير صالح" }
            val code = generateRoomCode()
            val maxPlayers = if (mode == GameMode.TEAMS) 6L else 4L
            val team = if (mode == GameMode.TEAMS) "alpha" else "ffa"
            val roomRef = db.collection("rooms").document(code)
            val payload = mapOf(
                "hostUid" to uid,
                "mode" to mode.id,
                "status" to "waiting",
                "maxPlayers" to maxPlayers,
                "memberUids" to listOf(uid),
                "playerNames" to mapOf(uid to profile.displayName),
                "playerTeams" to mapOf(uid to team),
                "playerWeapons" to mapOf(uid to profile.primaryWeaponId),
                "playerScores" to mapOf(uid to 0L),
                "playerHp" to mapOf(uid to 100L),
                "playerKills" to mapOf(uid to 0L),
                "winnerUid" to "",
                "winnerTeam" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            roomRef.set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms")
            Result.failure(e)
        }
    }

    suspend fun joinRoom(profile: UserProfile, rawCode: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = rawCode.trim().uppercase()
        return try {
            if (!code.matches(Regex("^[A-Z0-9]{4}$"))) {
                return Result.failure(IllegalArgumentException("كود الغرفة يجب أن يتكون من 4 أحرف أو أرقام"))
            }
            val roomRef = db.collection("rooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("لم يتم العثور على غرفة بالكود $code"))
            }
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("تعذر قراءة بيانات الغرفة"))
            if (uid in room.memberUids) {
                return Result.success(code)
            }
            if (room.status != "waiting") {
                return Result.failure(IllegalStateException("المباراة بدأت بالفعل في هذه الغرفة"))
            }
            if (room.memberUids.size >= room.maxPlayers.toInt()) {
                return Result.failure(IllegalStateException("الغرفة ممتلئة"))
            }
            val alphaCount = room.playerTeams.values.count { it == "alpha" }
            val betaCount = room.playerTeams.values.count { it == "beta" }
            val assignedTeam = when (room.mode) {
                "teams" -> if (alphaCount <= betaCount) "alpha" else "beta"
                else -> "ffa"
            }
            val updatedMembers = room.memberUids + uid
            val updates = mapOf(
                "memberUids" to updatedMembers,
                "playerNames" to (room.playerNames + (uid to profile.displayName)),
                "playerTeams" to (room.playerTeams + (uid to assignedTeam)),
                "playerWeapons" to (room.playerWeapons + (uid to profile.primaryWeaponId)),
                "playerScores" to (room.playerScores + (uid to 0L)),
                "playerHp" to (room.playerHp + (uid to 100L)),
                "playerKills" to (room.playerKills + (uid to 0L)),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            roomRef.update(updates).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$code")
            Result.failure(e)
        }
    }

    suspend fun switchTeam(room: GameRoom, team: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "playerTeams" to (room.playerTeams + (uid to team)),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(roomCode: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to "playing",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun leaveOrCloseRoom(room: GameRoom): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val ref = db.collection("rooms").document(room.id)
            if (room.hostUid == uid) {
                ref.delete().await()
            } else if (room.status == "waiting" && uid in room.memberUids) {
                ref.update(
                    mapOf(
                        "memberUids" to room.memberUids.filter { it != uid },
                        "playerNames" to (room.playerNames - uid),
                        "playerTeams" to (room.playerTeams - uid),
                        "playerWeapons" to (room.playerWeapons - uid),
                        "playerScores" to (room.playerScores - uid),
                        "playerHp" to (room.playerHp - uid),
                        "playerKills" to (room.playerKills - uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun reportRoomHit(
        room: GameRoom,
        targetUid: String,
        damage: Long,
        scoreAdd: Long,
        isElimination: Boolean,
    ): Result<Unit> {
        val shooterUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (room.status != "playing") return Result.success(Unit)
        return try {
            val currentTargetHp = room.playerHp[targetUid] ?: 100L
            val newHp = (currentTargetHp - damage).coerceAtLeast(0L)
            val newScores = room.playerScores + (shooterUid to ((room.playerScores[shooterUid] ?: 0L) + scoreAdd))
            val newHpMap = room.playerHp + (targetUid to newHp)
            val newKills = if (isElimination) {
                room.playerKills + (shooterUid to ((room.playerKills[shooterUid] ?: 0L) + 1L))
            } else {
                room.playerKills
            }
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "playerHp" to newHpMap,
                    "playerScores" to newScores,
                    "playerKills" to newKills,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun finishRoomMatch(
        room: GameRoom,
        winnerUid: String,
        winnerTeam: String,
    ): Result<Unit> {
        if (room.status == "finished") return Result.success(Unit)
        return try {
            requireUserId()
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "status" to "finished",
                    "winnerUid" to winnerUid,
                    "winnerTeam" to winnerTeam,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    private fun boxFieldFor(rarity: LootRarity): String = when (rarity) {
        LootRarity.COMMON -> "lootBoxesCommon"
        LootRarity.RARE -> "lootBoxesRare"
        LootRarity.EPIC -> "lootBoxesEpic"
        LootRarity.LEGENDARY -> "lootBoxesLegendary"
    }

    private fun boxCountFor(profile: UserProfile, rarity: LootRarity): Long = when (rarity) {
        LootRarity.COMMON -> profile.lootBoxesCommon
        LootRarity.RARE -> profile.lootBoxesRare
        LootRarity.EPIC -> profile.lootBoxesEpic
        LootRarity.LEGENDARY -> profile.lootBoxesLegendary
    }
}

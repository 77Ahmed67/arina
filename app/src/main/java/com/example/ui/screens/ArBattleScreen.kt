package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ar.ArCameraBackdrop
import com.example.ar.rememberArMotionOrientation
import com.example.audio.LaserAudioEngine
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.GameRoom
import com.example.data.model.PowerUpType
import com.example.data.model.UserProfile
import com.example.data.model.WeaponConfig
import com.example.ui.components.WeaponSilhouetteCanvas
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.LegendaryGold
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.TeamAlphaColor
import com.example.ui.theme.TeamBetaColor
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoltLime
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class ArTarget(
    val id: String,
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val hp: Int,
    val maxHp: Int,
    val isBoss: Boolean = false,
    val isHuman: Boolean = false,
    val accent: Color = PlasmaCoral,
    val driftPhase: Float = 0f,
    val hitFlashMs: Long = 0L,
)

@Composable
fun ArBattleScreen(
    mode: GameMode,
    profile: UserProfile,
    weaponConfigs: Map<String, WeaponConfig>,
    activeRoom: GameRoom?,
    currentUserId: String,
    audioEngine: LaserAudioEngine,
    onReportRoomHit: (targetUid: String, damage: Long, scoreAdd: Long, isElimination: Boolean) -> Unit,
    onFinishRoomMatch: (winnerUid: String, winnerTeam: String) -> Unit,
    onMatchFinished: (won: Boolean, kills: Int, score: Int, waveReached: Int, weaponUsed: String) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    BackHandler { onExit() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val motionOrientation by rememberArMotionOrientation()
    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }
    val aimYaw = motionOrientation.yawDeg + dragYaw
    val aimPitch = (motionOrientation.pitchDeg + dragPitch).coerceIn(-42f, 42f)

    var usingPrimary by remember { mutableStateOf(true) }
    val activeWeaponId = if (usingPrimary) profile.primaryWeaponId else profile.secondaryWeaponId
    val activeWeapon = GameCatalog.weaponById(activeWeaponId)
    val activeConfig = weaponConfigs[activeWeaponId]
    val equippedPowerUp = PowerUpType.fromId(profile.selectedPowerUp)

    var playerHp by remember { mutableIntStateOf(100) }
    var shieldHp by remember { mutableIntStateOf(0) }
    var weaponHeat by remember { mutableFloatStateOf(0f) }
    var overheated by remember { mutableStateOf(false) }
    var wave by remember { mutableIntStateOf(1) }
    var kills by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var matchOver by remember { mutableStateOf(false) }
    var didWin by remember { mutableStateOf(false) }
    var recordedResult by remember { mutableStateOf(false) }

    var lastShotMs by remember { mutableLongStateOf(0L) }
    var laserBeamAlpha by remember { mutableFloatStateOf(0f) }
    var recoilOffset by remember { mutableFloatStateOf(0f) }
    var hitMarkerText by remember { mutableStateOf<String?>(null) }
    var damageFlash by remember { mutableFloatStateOf(0f) }
    var powerUpBanner by remember { mutableStateOf<String?>(null) }
    var flashbangAlpha by remember { mutableFloatStateOf(0f) }
    var smokeAlpha by remember { mutableFloatStateOf(0f) }
    var enemiesStunnedUntilMs by remember { mutableLongStateOf(0L) }
    var smokeActiveUntilMs by remember { mutableLongStateOf(0L) }
    var powerUpReadyAtMs by remember { mutableLongStateOf(0L) }
    var tickSec by remember { mutableFloatStateOf(0f) }
    var scopeActive by remember { mutableStateOf(false) }

    val soloTargets = remember { mutableStateListOf<ArTarget>() }

    // Spawn Solo wave targets
    fun spawnSoloWave(waveNum: Int) {
        soloTargets.clear()
        val isBossWave = waveNum % 3 == 0
        if (isBossWave) {
            soloTargets.add(
                ArTarget(
                    id = "boss_$waveNum",
                    label = "زعيم الدرونز MK-$waveNum",
                    yawDeg = Random.nextFloat() * 24f - 12f,
                    pitchDeg = -4f,
                    hp = 260 + waveNum * 45,
                    maxHp = 260 + waveNum * 45,
                    isBoss = true,
                    accent = PlasmaCoral,
                    driftPhase = 0f,
                )
            )
            soloTargets.add(
                ArTarget(
                    id = "escort_${waveNum}_a",
                    label = "درون مرافق",
                    yawDeg = -28f,
                    pitchDeg = 8f,
                    hp = 60 + waveNum * 12,
                    maxHp = 60 + waveNum * 12,
                    accent = LegendaryGold,
                    driftPhase = 1.6f,
                )
            )
        } else {
            val count = (2 + waveNum).coerceAtMost(6)
            for (i in 0 until count) {
                val spreadYaw = -36f + (72f / count.coerceAtLeast(1)) * i + Random.nextFloat() * 12f
                soloTargets.add(
                    ArTarget(
                        id = "drone_${waveNum}_$i",
                        label = "درون #${i + 1}",
                        yawDeg = spreadYaw,
                        pitchDeg = Random.nextFloat() * 24f - 12f,
                        hp = 55 + waveNum * 16,
                        maxHp = 55 + waveNum * 16,
                        accent = if (i % 2 == 0) PlasmaCoral else LaserCyan,
                        driftPhase = i * 1.3f,
                    )
                )
            }
        }
    }

    LaunchedEffect(mode) {
        if (mode == GameMode.SOLO) spawnSoloWave(1)
    }

    // Multiplayer sync: update local HP or finish state when Firestore room changes
    LaunchedEffect(activeRoom) {
        if (mode != GameMode.SOLO && activeRoom != null) {
            val myServerHp = activeRoom.playerHp[currentUserId]?.toInt()
            if (myServerHp != null && myServerHp < playerHp) {
                audioEngine.playDamageTaken()
                damageFlash = 0.7f
            }
            if (myServerHp != null) playerHp = myServerHp.coerceIn(0, 100)
            if (activeRoom.status == "finished" && !matchOver) {
                val myTeam = activeRoom.playerTeams[currentUserId] ?: "ffa"
                didWin = if (activeRoom.mode == "teams") {
                    activeRoom.winnerTeam == myTeam
                } else {
                    activeRoom.winnerUid == currentUserId
                }
                matchOver = true
            }
        }
    }

    // Build live targets list for rendering (Solo drones OR Multiplayer opponents)
    val visibleTargets: List<ArTarget> = if (mode == GameMode.SOLO) {
        soloTargets.toList()
    } else {
        val room = activeRoom
        val myTeam = room?.playerTeams?.get(currentUserId) ?: "ffa"
        room?.memberUids
            ?.filter { it != currentUserId }
            ?.filter { mode != GameMode.TEAMS || (room.playerTeams[it] ?: "ffa") != myTeam }
            ?.mapIndexed { idx, uid ->
                val hp = (room.playerHp[uid] ?: 100L).toInt()
                val slotYaw = -28f + idx * 24f
                ArTarget(
                    id = uid,
                    label = room.playerNames[uid] ?: "خصم",
                    yawDeg = slotYaw,
                    pitchDeg = -2f + (idx % 2) * 10f,
                    hp = hp,
                    maxHp = 100,
                    isHuman = true,
                    accent = when (room.playerTeams[uid]) {
                        "alpha" -> TeamAlphaColor
                        "beta" -> TeamBetaColor
                        else -> PlasmaCoral
                    },
                    driftPhase = idx * 1.8f,
                )
            }?.filter { it.hp > 0 } ?: emptyList()
    }

    // Core game loop: cooling, drift animation, enemy counter-fire, wave advancement
    LaunchedEffect(matchOver, mode) {
        while (!matchOver) {
            delay(60L)
            tickSec += 0.06f
            weaponHeat = (weaponHeat - if (overheated) 0.032f else 0.022f).coerceAtLeast(0f)
            if (overheated && weaponHeat <= 0.15f) overheated = false
            laserBeamAlpha = (laserBeamAlpha - 0.18f).coerceAtLeast(0f)
            recoilOffset = (recoilOffset - 4.5f).coerceAtLeast(0f)
            damageFlash = (damageFlash - 0.08f).coerceAtLeast(0f)
            flashbangAlpha = (flashbangAlpha - 0.05f).coerceAtLeast(0f)
            smokeAlpha = if (System.currentTimeMillis() < smokeActiveUntilMs) 0.45f else (smokeAlpha - 0.04f).coerceAtLeast(0f)

            val now = System.currentTimeMillis()
            if (mode == GameMode.SOLO && now > enemiesStunnedUntilMs && now > smokeActiveUntilMs) {
                // Enemy drones fire occasionally
                val fireProb = (0.012f + wave * 0.004f).coerceAtMost(0.045f)
                if (soloTargets.isNotEmpty() && Random.nextFloat() < fireProb) {
                    val dmg = if (soloTargets.any { it.isBoss }) 10 else 6
                    audioEngine.playDamageTaken()
                    damageFlash = 0.65f
                    if (shieldHp > 0) {
                        shieldHp = (shieldHp - dmg).coerceAtLeast(0)
                    } else {
                        playerHp = (playerHp - dmg).coerceAtLeast(0)
                    }
                    if (playerHp <= 0) {
                        didWin = false
                        matchOver = true
                    }
                }
            }
        }
    }

    // Record match result once on end
    LaunchedEffect(matchOver) {
        if (matchOver && !recordedResult) {
            recordedResult = true
            onMatchFinished(didWin, kills, score, if (mode == GameMode.SOLO) wave else 0, activeWeaponId)
        }
    }

    // Smooth animated weapon recoil
    val recoilPx by animateFloatAsState(
        targetValue = recoilOffset,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.6f),
        label = "recoil",
    )

    // Power-up activation
    fun triggerPowerUp() {
        val now = System.currentTimeMillis()
        if (now < powerUpReadyAtMs || matchOver) return
        audioEngine.playPowerUp()
        powerUpReadyAtMs = now + equippedPowerUp.cooldownSeconds * 1000L
        powerUpBanner = equippedPowerUp.titleAr
        when (equippedPowerUp) {
            PowerUpType.COOLDOWN -> {
                weaponHeat = 0f
                overheated = false
            }
            PowerUpType.FLASHBANG -> {
                flashbangAlpha = 0.85f
                enemiesStunnedUntilMs = now + 4000L
            }
            PowerUpType.SMOKE -> {
                smokeActiveUntilMs = now + 5000L
                smokeAlpha = 0.55f
            }
            PowerUpType.REGEN_SHIELD -> {
                playerHp = (playerHp + 40).coerceAtMost(100)
                shieldHp = (shieldHp + 45).coerceAtMost(60)
            }
        }
    }

    // Clear banners after a short moment
    LaunchedEffect(hitMarkerText) {
        if (hitMarkerText != null) {
            delay(650L)
            hitMarkerText = null
        }
    }
    LaunchedEffect(powerUpBanner) {
        if (powerUpBanner != null) {
            delay(1800L)
            powerUpBanner = null
        }
    }

    // Fire shot logic with Gunsmith stat bonuses & body weak-point hit check
    fun fireShot() {
        val now = System.currentTimeMillis()
        if (matchOver || overheated || now - lastShotMs < activeWeapon.fireRateMs) return
        lastShotMs = now

        val upgradeLv = activeConfig?.upgradeLevel ?: 1L
        val hasSuppressor = activeConfig?.muzzleId == "suppressor"
        val hasComp = activeConfig?.muzzleId == "compensator"
        val hasPulseLaser = activeConfig?.laserId == "pulse_beam"
        val hasScopeBonus = activeConfig?.scopeId != null && activeConfig.scopeId != "none"

        val heatMult = if (hasComp) 0.82f else 1f
        val recoilMult = if (hasSuppressor) 0.75f else 1f
        val baseDmg = activeWeapon.damage + (upgradeLv - 1).toInt() * 5 + if (hasPulseLaser) 8 else 0

        weaponHeat = (weaponHeat + activeWeapon.heatPerShot * heatMult).coerceAtMost(1f)
        if (weaponHeat >= 1f) overheated = true
        recoilOffset = activeWeapon.recoilKick * recoilMult
        laserBeamAlpha = 1f
        audioEngine.playLaserShot(activeWeapon.baseFreqHz, hasSuppressor)

        val aimToleranceDeg = when {
            activeConfig?.scopeId == "thermal_x4" -> 16f
            hasScopeBonus -> 14f
            else -> 12f
        }

        // Check nearest target inside crosshair cone
        val hitTarget = visibleTargets.minByOrNull { t ->
            val currentYaw = t.yawDeg + sin(tickSec * 1.1f + t.driftPhase) * if (t.isBoss) 9f else 12f
            val currentPitch = t.pitchDeg + cos(tickSec * 1.3f + t.driftPhase) * 6f
            val dy = abs(currentYaw - aimYaw)
            val dp = abs(currentPitch - aimPitch)
            if (dy <= aimToleranceDeg && dp <= aimToleranceDeg + 3f) dy + dp else 999f
        }

        if (hitTarget != null) {
            val currentYaw = hitTarget.yawDeg + sin(tickSec * 1.1f + hitTarget.driftPhase) * if (hitTarget.isBoss) 9f else 12f
            val currentPitch = hitTarget.pitchDeg + cos(tickSec * 1.3f + hitTarget.driftPhase) * 6f
            val dist = abs(currentYaw - aimYaw) + abs(currentPitch - aimPitch)
            if (dist <= aimToleranceDeg * 1.5f) {
                val isCritical = dist <= 5.5f
                val dmg = if (isCritical) (baseDmg * 1.5f).roundToInt() else baseDmg
                combo += 1
                val pts = (if (isCritical) 45 else 25) + combo * 5

                if (mode == GameMode.SOLO) {
                    val idx = soloTargets.indexOfFirst { it.id == hitTarget.id }
                    if (idx >= 0) {
                        val newHp = (soloTargets[idx].hp - dmg).coerceAtLeast(0)
                        if (newHp <= 0) {
                            soloTargets.removeAt(idx)
                            kills += 1
                            score += pts + if (hitTarget.isBoss) 300 else 60
                            audioEngine.playElimination()
                            hitMarkerText = if (hitTarget.isBoss) "تم تدمير الزعيم! +300" else "إصابة قاضية!"
                            if (soloTargets.isEmpty()) {
                                wave += 1
                                playerHp = (playerHp + 18).coerceAtMost(100)
                                spawnSoloWave(wave)
                                powerUpBanner = if (wave % 3 == 0) "موجة زعيم $wave!" else "الموجة $wave"
                            }
                        } else {
                            soloTargets[idx] = soloTargets[idx].copy(hp = newHp, hitFlashMs = now)
                            score += pts
                            audioEngine.playHitConfirm()
                            hitMarkerText = if (isCritical) "إصابة حرجة! -$dmg" else "-$dmg"
                        }
                    }
                } else {
                    val eliminated = hitTarget.hp - dmg <= 0
                    score += pts + if (eliminated) 120 else 0
                    if (eliminated) {
                        kills += 1
                        audioEngine.playElimination()
                        hitMarkerText = "تم إقصاء ${hitTarget.label}!"
                    } else {
                        audioEngine.playHitConfirm()
                        hitMarkerText = if (isCritical) "حرجة! -$dmg" else "-$dmg"
                    }
                    onReportRoomHit(hitTarget.id, dmg.toLong(), pts.toLong(), eliminated)
                    if (eliminated && visibleTargets.size <= 1) {
                        val myTeam = activeRoom?.playerTeams?.get(currentUserId) ?: ""
                        onFinishRoomMatch(currentUserId, if (mode == GameMode.TEAMS) myTeam else "")
                        didWin = true
                        matchOver = true
                    }
                }
            } else {
                combo = 0
            }
        } else {
            combo = 0
        }
    }

    val cooldownRemainingSec = ((powerUpReadyAtMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L).toInt()
    val hasScope = activeConfig?.scopeId != null && activeConfig.scopeId != "none"

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid)
            .pointerInput(Unit) {
                detectDragGestures { _, dragAmount ->
                    dragYaw = (dragYaw - dragAmount.x * 0.14f).coerceIn(-65f, 65f)
                    dragPitch = (dragPitch - dragAmount.y * 0.10f).coerceIn(-38f, 38f)
                }
            },
    ) {
        val viewW = constraints.maxWidth.toFloat()
        val viewH = constraints.maxHeight.toFloat()

        // AR Camera Backdrop or Tactical Parallax Grid
        ArCameraBackdrop(
            hasCameraPermission = hasCameraPermission,
            yawOffset = aimYaw,
            pitchOffset = aimPitch,
            modifier = Modifier.fillMaxSize(),
        )

        // Render Holographic AR Drones / Bosses / Opponents
        val nowMs = System.currentTimeMillis()
        visibleTargets.forEach { target ->
            val currentYaw = target.yawDeg + sin(tickSec * 1.1f + target.driftPhase) * if (target.isBoss) 9f else 12f
            val currentPitch = target.pitchDeg + cos(tickSec * 1.3f + target.driftPhase) * 6f
            val normX = ((currentYaw - aimYaw) / 55f) * (viewW * 0.48f)
            val normY = ((currentPitch - aimPitch) / 42f) * (viewH * 0.36f)
            val targetSizeDp = if (target.isBoss) 168.dp else if (target.isHuman) 118.dp else 96.dp
            val isFlashing = nowMs - target.hitFlashMs < 140L

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(normX.roundToInt(), normY.roundToInt() - 40) }
                    .size(targetSizeDp),
                contentAlignment = Alignment.Center,
            ) {
                // Skeletal body / weakpoint tracking brackets
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = if (isFlashing) Color.White else target.accent
                    val bw = size.width
                    val bh = size.height
                    // Corner lock brackets
                    val seg = 18f
                    val st = 4f
                    drawLine(c, Offset(0f, 0f), Offset(seg, 0f), st)
                    drawLine(c, Offset(0f, 0f), Offset(0f, seg), st)
                    drawLine(c, Offset(bw, 0f), Offset(bw - seg, 0f), st)
                    drawLine(c, Offset(bw, 0f), Offset(bw, seg), st)
                    drawLine(c, Offset(0f, bh), Offset(seg, bh), st)
                    drawLine(c, Offset(0f, bh), Offset(0f, bh - seg), st)
                    drawLine(c, Offset(bw, bh), Offset(bw - seg, bh), st)
                    drawLine(c, Offset(bw, bh), Offset(bw, bh - seg), st)

                    if (target.isHuman) {
                        // Body tracking skeleton indicator (shoulders + torso)
                        drawCircle(c.copy(alpha = 0.25f), radius = bw * 0.13f, center = Offset(bw / 2f, bh * 0.24f))
                        drawLine(c, Offset(bw * 0.25f, bh * 0.42f), Offset(bw * 0.75f, bh * 0.42f), 5f)
                        drawLine(c, Offset(bw / 2f, bh * 0.36f), Offset(bw / 2f, bh * 0.76f), 5f)
                        drawCircle(c, radius = 9f, center = Offset(bw / 2f, bh * 0.50f))
                    } else if (!target.isBoss) {
                        // Standard hovering tactical drone
                        drawCircle(
                            brush = Brush.radialGradient(listOf(c.copy(alpha = 0.5f), Color.Transparent)),
                            radius = bw * 0.42f,
                        )
                        drawOval(
                            color = Color(0xFF111827),
                            topLeft = Offset(bw * 0.22f, bh * 0.30f),
                            size = Size(bw * 0.56f, bh * 0.38f),
                        )
                        drawOval(
                            color = c,
                            topLeft = Offset(bw * 0.22f, bh * 0.30f),
                            size = Size(bw * 0.56f, bh * 0.38f),
                            style = Stroke(4f),
                        )
                        drawCircle(c, radius = bw * 0.11f, center = Offset(bw / 2f, bh * 0.49f))
                        drawCircle(Color.White, radius = bw * 0.045f, center = Offset(bw / 2f, bh * 0.49f))
                    }
                }

                if (target.isBoss) {
                    Image(
                        painter = painterResource(R.drawable.img_drone_boss),
                        contentDescription = target.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(134.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .alpha(if (isFlashing) 0.65f else 0.96f),
                    )
                }

                // Target HP & Label above bracket
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-24).dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    LinearProgressIndicator(
                        progress = { (target.hp.toFloat() / target.maxHp.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .width(if (target.isBoss) 118.dp else 70.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = target.accent,
                        trackColor = ArenaVoid.copy(alpha = 0.8f),
                    )
                }
            }
        }

        // Laser Beam & Scope Crosshair Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 40f

            if (laserBeamAlpha > 0.02f) {
                drawLine(
                    color = activeWeapon.beamColor.copy(alpha = laserBeamAlpha * 0.45f),
                    start = Offset(cx + 80f, size.height - 90f),
                    end = Offset(cx, cy),
                    strokeWidth = 24f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = laserBeamAlpha),
                    start = Offset(cx + 80f, size.height - 90f),
                    end = Offset(cx, cy),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round,
                )
            }

            // Thermal or Holo Scope lens
            if (scopeActive && hasScope) {
                val r = size.minDimension * 0.36f
                drawCircle(
                    color = if (activeConfig?.scopeId == "thermal_x4") LegendaryGold.copy(alpha = 0.14f) else LaserCyan.copy(alpha = 0.1f),
                    radius = r,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = activeWeapon.beamColor,
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 5f),
                )
            }

            // Center Crosshair
            val crossColor = if (overheated) PlasmaCoral else activeWeapon.beamColor
            val gap = if (scopeActive) 12f else 18f
            val len = 24f
            drawCircle(crossColor.copy(alpha = 0.85f), radius = gap + 14f, center = Offset(cx, cy), style = Stroke(2.5f))
            drawLine(crossColor, Offset(cx - gap - len, cy), Offset(cx - gap, cy), 3.5f)
            drawLine(crossColor, Offset(cx + gap, cy), Offset(cx + gap + len, cy), 3.5f)
            drawLine(crossColor, Offset(cx, cy - gap - len), Offset(cx, cy - gap), 3.5f)
            drawLine(crossColor, Offset(cx, cy + gap), Offset(cx, cy + gap + len), 3.5f)
            drawCircle(crossColor, radius = 4f, center = Offset(cx, cy))
        }

        // First-Person Weapon Silhouette with Recoil
        WeaponSilhouetteCanvas(
            weaponId = activeWeapon.id,
            config = activeConfig,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (recoilPx).dp - 18.dp, x = 22.dp)
                .size(width = 230.dp, height = 112.dp)
                .alpha(0.92f),
        )

        // Screen edge damage / flashbang / smoke FX
        if (damageFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlasmaCoral.copy(alpha = damageFlash * 0.42f))
            )
        }
        if (smokeAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF94A3B8).copy(alpha = smokeAlpha))
            )
        }
        if (flashbangAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashbangAlpha))
            )
        }

        // Hit Marker / Power-up Banner
        if (hitMarkerText != null) {
            Text(
                text = hitMarkerText ?: "",
                style = MaterialTheme.typography.titleLarge,
                color = LegendaryGold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-118).dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ArenaVoid.copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        if (powerUpBanner != null) {
            Text(
                text = powerUpBanner ?: "",
                style = MaterialTheme.typography.headlineMedium,
                color = VoltLime,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArenaVoid.copy(alpha = 0.80f))
                    .padding(horizontal = 18.dp, vertical = 6.dp),
            )
        }

        // Top Tactical HUD Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Exit button
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ArenaVoid.copy(alpha = 0.7f))
                        .testTag("arena_exit_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "خروج من الساحة", tint = Color.White)
                }

                // Score & Wave Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ArenaVoid.copy(alpha = 0.78f),
                    modifier = Modifier.border(1.dp, LaserCyan.copy(alpha = 0.5f), RoundedCornerShape(999.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (mode == GameMode.SOLO) "موجة $wave" else "غرفة ${activeRoom?.id ?: ""}",
                            color = LaserCyan,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "$score PTS",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = LegendaryGold,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "$kills إقصاء",
                            color = VoltLime,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                // Camera Mode Indicator
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ArenaVoid.copy(alpha = 0.7f))
                        .clickable {
                            if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (hasCameraPermission) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = if (hasCameraPermission) "كاميرا AR نشطة" else "وضع المحاكاة",
                        tint = if (hasCameraPermission) VoltLime else LegendaryGold,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Health, Shield & Simulation indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ArenaVoid.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Favorite, null, tint = PlasmaCoral, modifier = Modifier.size(16.dp))
                    LinearProgressIndicator(
                        progress = { playerHp / 100f },
                        modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(999.dp)),
                        color = if (playerHp > 35) VoltLime else PlasmaCoral,
                        trackColor = Color(0xFF1F2937),
                    )
                    Text(
                        text = "$playerHp",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                if (shieldHp > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(LaserCyan.copy(alpha = 0.22f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = LaserCyan, modifier = Modifier.size(16.dp))
                        Text("$shieldHp", color = LaserCyan, fontWeight = FontWeight.Bold)
                    }
                }
                if (!hasCameraPermission || !motionOrientation.hasHardwareSensor) {
                    Text(
                        text = if (!hasCameraPermission) "وضع المحاكاة" else "سحب للتصويب",
                        style = MaterialTheme.typography.labelSmall,
                        color = LegendaryGold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ArenaVoid.copy(alpha = 0.78f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Bottom Controls Dock
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Power-Up & Weapon Swap
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = CircleShape,
                    color = if (cooldownRemainingSec == 0) equippedPowerUp.accent.copy(alpha = 0.25f) else ArenaVoid.copy(alpha = 0.75f),
                    modifier = Modifier
                        .size(62.dp)
                        .border(
                            2.dp,
                            if (cooldownRemainingSec == 0) equippedPowerUp.accent else TextSecondary,
                            CircleShape,
                        )
                        .clickable(enabled = cooldownRemainingSec == 0) { triggerPowerUp() }
                        .testTag("powerup_trigger_button"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Bolt, equippedPowerUp.titleAr, tint = equippedPowerUp.accent, modifier = Modifier.size(22.dp))
                        Text(
                            text = if (cooldownRemainingSec == 0) "جاهز" else "${cooldownRemainingSec}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArenaVoid.copy(alpha = 0.80f),
                    modifier = Modifier
                        .border(1.dp, LaserCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .clickable { usingPrimary = !usingPrimary }
                        .testTag("swap_weapon_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, null, tint = LaserCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = activeWeapon.name,
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // Right: Scope Toggle, Heat Gauge & Fire Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (hasScope) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (scopeActive) LaserCyan else ArenaVoid.copy(alpha = 0.78f),
                        modifier = Modifier
                            .clickable { scopeActive = !scopeActive }
                            .testTag("scope_toggle_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.MyLocation,
                                contentDescription = "منظار",
                                tint = if (scopeActive) ArenaVoid else LaserCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "منظار",
                                color = if (scopeActive) ArenaVoid else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                // Weapon heat indicator
                LinearProgressIndicator(
                    progress = { weaponHeat },
                    modifier = Modifier
                        .width(86.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (overheated) PlasmaCoral else activeWeapon.beamColor,
                    trackColor = ArenaVoid.copy(alpha = 0.85f),
                )

                // Big Fire Trigger
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(
                            if (overheated) Brush.radialGradient(listOf(PlasmaCoral.copy(alpha = 0.55f), PlasmaCoral.copy(alpha = 0.25f)))
                            else Brush.radialGradient(listOf(activeWeapon.beamColor, LaserCyan.copy(alpha = 0.35f)))
                        )
                        .border(3.dp, if (overheated) PlasmaCoral else Color.White, CircleShape)
                        .clickable { fireShot() }
                        .testTag("fire_laser_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (overheated) "سخونة!" else "إطلاق",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (overheated) Color.White else ArenaVoid,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // End-of-Match Summary Overlay
        if (matchOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArenaVoid.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ArenaCard,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .border(
                            2.dp,
                            if (didWin || mode == GameMode.SOLO) VoltLime else PlasmaCoral,
                            RoundedCornerShape(24.dp),
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = when {
                                mode == GameMode.SOLO -> "انتهت معركة الدرونز"
                                didWin -> "انتصار ساحق!"
                                else -> "انتهت المباراة"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (didWin) VoltLime else PlasmaCoral,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "$score PTS",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            color = LegendaryGold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$kills", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 22.sp)
                                Text("إقصاء", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                            if (mode == GameMode.SOLO) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$wave", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, color = LaserCyan, fontSize = 22.sp)
                                    Text("موجة", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onExit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("match_return_lobby_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LaserCyan,
                                contentColor = ArenaVoid,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("العودة إلى الساحة", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}

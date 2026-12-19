package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.audio.LaserAudioEngine
import com.example.data.firebase.GameRepository
import com.example.data.firebase.signOut
import com.example.data.model.GameMode
import com.example.data.model.UserProfile
import com.example.ui.screens.ArBattleScreen
import com.example.ui.screens.ArsenalScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.LootBoxesScreen
import com.example.ui.screens.RoomWaitingScreen
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore

private enum class HomeTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    LOBBY("lobby", R.string.nav_lobby, Icons.Outlined.MyLocation, Icons.Rounded.MyLocation),
    ARSENAL("arsenal", R.string.nav_arsenal, Icons.Outlined.Tune, Icons.Rounded.Tune),
    LOOT("loot", R.string.nav_loot, Icons.Outlined.Inventory2, Icons.Rounded.Inventory2),
    LEADERBOARD("leaderboard", R.string.nav_leaderboard, Icons.Outlined.EmojiEvents, Icons.Rounded.EmojiEvents),
}

private sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object RoomWaiting : ActiveOverlay
    data class Battle(val mode: GameMode) : ActiveOverlay
}

@Composable
fun MainAppShell(
    currentUserId: String,
    displayName: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val audioEngine = remember(context) { LaserAudioEngine(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                GameViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val weaponConfigs by viewModel.weaponConfigs.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val matchHistory by viewModel.matchHistory.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val myActiveRooms by viewModel.myActiveRooms.collectAsStateWithLifecycle()
    val revealedLoot by viewModel.revealedLoot.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(HomeTab.LOBBY) }
    var overlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    LaunchedEffect(revealedLoot) {
        if (revealedLoot != null) audioEngine.playLootOpen()
    }

    val profile: UserProfile? = (profileState as? UiState.Success)?.data

    if (profile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArenaVoid),
            contentAlignment = Alignment.Center,
        ) {
            when (val s = profileState) {
                is UiState.Error -> Text(s.message, color = LaserCyan)
                else -> CircularProgressIndicator(color = LaserCyan)
            }
        }
        return
    }

    when (val active = overlay) {
        is ActiveOverlay.Battle -> {
            ArBattleScreen(
                mode = active.mode,
                profile = profile,
                weaponConfigs = weaponConfigs,
                activeRoom = activeRoom,
                currentUserId = currentUserId,
                audioEngine = audioEngine,
                onReportRoomHit = viewModel::reportRoomHit,
                onFinishRoomMatch = viewModel::finishRoomMatch,
                onMatchFinished = { won, kills, score, wave, weaponUsed ->
                    viewModel.recordMatchResult(
                        mode = active.mode,
                        won = won,
                        kills = kills,
                        score = score,
                        waveReached = wave,
                        weaponUsed = weaponUsed,
                        roomCode = activeRoom?.id ?: "",
                    )
                },
                onExit = {
                    if (active.mode != GameMode.SOLO) {
                        viewModel.clearActiveRoom()
                    }
                    overlay = ActiveOverlay.None
                },
            )
        }

        ActiveOverlay.RoomWaiting -> {
            val room = activeRoom
            if (room == null) {
                Box(
                    modifier = Modifier.fillMaxSize().background(ArenaVoid),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = LaserCyan)
                }
            } else {
                RoomWaitingScreen(
                    room = room,
                    currentUserId = currentUserId,
                    onSwitchTeam = viewModel::switchTeam,
                    onStartMatch = viewModel::startRoomMatch,
                    onEnterArena = {
                        val mode = if (room.mode == "teams") GameMode.TEAMS else GameMode.FFA
                        overlay = ActiveOverlay.Battle(mode)
                    },
                    onLeave = {
                        viewModel.leaveOrCloseRoom {
                            overlay = ActiveOverlay.None
                        }
                    },
                )
            }
        }

        ActiveOverlay.None -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isCompact = maxWidth < 600.dp
                Scaffold(
                    containerColor = ArenaVoid,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.navigationBars,
                    bottomBar = {
                        if (isCompact) {
                        NavigationBar(
                            containerColor = ArenaSurface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            HomeTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag("nav_${tab.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ArenaVoid,
                                        selectedTextColor = LaserCyan,
                                        indicatorColor = LaserCyan,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (!isCompact) {
                        NavigationRail(
                            containerColor = ArenaSurface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            HomeTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentTab) {
                            HomeTab.LOBBY -> LobbyScreen(
                                profile = profile,
                                weaponConfigs = weaponConfigs,
                                myActiveRooms = myActiveRooms,
                                onStartSolo = { overlay = ActiveOverlay.Battle(GameMode.SOLO) },
                                onCreateRoom = { mode ->
                                    viewModel.createRoom(mode) {
                                        overlay = ActiveOverlay.RoomWaiting
                                    }
                                },
                                onJoinRoom = { code ->
                                    viewModel.joinRoom(code) {
                                        overlay = ActiveOverlay.RoomWaiting
                                    }
                                },
                                onOpenRoom = { code ->
                                    viewModel.openExistingRoom(code)
                                    overlay = ActiveOverlay.RoomWaiting
                                },
                                onClaimDaily = viewModel::claimDailyReward,
                                onOpenArsenal = { currentTab = HomeTab.ARSENAL },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                            )

                            HomeTab.ARSENAL -> ArsenalScreen(
                                profile = profile,
                                weaponConfigs = weaponConfigs,
                                onEquipWeapon = viewModel::equipWeapon,
                                onUnlockWeapon = viewModel::unlockWeapon,
                                onSaveGunsmith = viewModel::saveGunsmithConfig,
                                onSelectPowerUp = viewModel::selectPowerUp,
                            )

                            HomeTab.LOOT -> LootBoxesScreen(
                                profile = profile,
                                revealedLoot = revealedLoot,
                                onBuyBox = viewModel::buyLootBox,
                                onOpenBox = viewModel::openLootBox,
                                onDismissReveal = viewModel::dismissLootReveal,
                            )

                            HomeTab.LEADERBOARD -> LeaderboardScreen(
                                leaderboardState = leaderboardState,
                                matchHistory = matchHistory,
                                currentUserId = currentUserId,
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

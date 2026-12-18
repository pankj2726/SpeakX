package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.signOutUser
import com.example.data.SpeakXLocalCache
import com.example.data.configureAppCheck
import com.example.ui.components.AnthropicSparkMark
import com.example.ui.components.ProfileAvatarArt
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioErrorBanner
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChapterLearnScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlacementTestScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpeakScreen
import com.example.ui.screens.ToolkitScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.SpeakXTheme
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel
import com.example.voice.LiveConnectionState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private data class NavTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val SpeakXTabs = listOf(
    NavTab("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_learn"),
    NavTab("Learn", Icons.Filled.AutoStories, Icons.Outlined.AutoStories, "nav_toolkit"),
    NavTab("Speak", Icons.Filled.Mic, Icons.Outlined.Mic, "nav_live"),
    NavTab("Games", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
    NavTab("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SpeakXAppRoot()
        }
    }
}

/**
 * Material 3 compact -> medium window size class boundary, in dp.
 */
internal const val WindowWidthSizeClassMediumDp = 600

@Composable
private fun SpeakXAppRoot() {
    val context = LocalContext.current
    val initialTheme = remember(context) {
        AppThemeMode.fromStorage(SpeakXLocalCache.fromContext(context).getThemeMode())
    }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        SpeakXTheme(themeMode = initialTheme) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedSpeakXShell(currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedSpeakXShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SpeakXViewModel = viewModel(
        key = currentUserId,
        factory = remember(context) { SpeakXViewModel.provideFactory(context) }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val reducedMotionOverride by viewModel.reducedMotionOverride.collectAsStateWithLifecycle()
    val liveState by viewModel.voiceController.liveState.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeakingClip by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showPlacementOverlay by remember { mutableStateOf(false) }

    val profileData = (profileState as? DataState.Success)?.data
    val isLiveCallFullscreen = selectedTab == 2 &&
        (liveState is LiveConnectionState.Connected || liveState is LiveConnectionState.Connecting)

    SpeakXTheme(
        themeMode = themeMode,
        immersive = isLiveCallFullscreen,
        reducedMotion = (profileData?.reducedMotion == true) || reducedMotionOverride
    ) {
        val c = MaterialTheme.speakX
        when (val pState = profileState) {
            is DataState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(c.canvas)
                        .safeDrawingPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    StudioCard(
                        modifier = Modifier.widthIn(max = 280.dp),
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = c.accentInk,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                "Loading SpeakX...",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink
                            )
                        }
                    }
                }
            }

            is DataState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(c.canvas)
                        .safeDrawingPadding()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StudioErrorBanner(message = pState.message)
                        TextButton(onClick = { signOutUser(credentialManager, scope) }) {
                            Text("Sign Out", color = c.accentInk)
                        }
                    }
                }
            }

            is DataState.Success -> {
                val profile = pState.data
                if (profile == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(c.canvas)
                            .safeDrawingPadding(),
                        contentAlignment = Alignment.Center
                    ) {
                        StudioCard(modifier = Modifier.widthIn(max = 300.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = c.accentInk,
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    "Preparing your workspace...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.ink
                                )
                            }
                        }
                    }
                } else if (!profile.onboardingCompleted) {
                    OnboardingScreen(
                        defaultNickname = profile.displayName.takeUnless { it == "Learner" }.orEmpty(),
                        defaultAvatarId = profile.avatarId,
                        themeMode = themeMode,
                        onThemeChanged = { mode -> viewModel.setThemeMode(mode, persistToCloud = false) },
                        activeAudioTag = activeAudioTag,
                        isSynthesizingAudio = isSynthesizing,
                        isSpeakingAudio = isSpeakingClip,
                        onPreviewVoice = { viewModel.previewVoiceOption(it) },
                        onFinishOnboarding = { nickname, avatarId, goal, cefr, mins, lang, voiceId, modelId, chosenTheme, accent, storeT, analytics, age, launchPlacement ->
                            viewModel.completeOnboarding(
                                displayName = nickname,
                                avatarId = avatarId,
                                goal = goal,
                                cefrLevel = cefr,
                                dailyMinutes = mins,
                                explanationLanguage = lang,
                                voiceId = voiceId,
                                preferredAiModel = modelId,
                                themeMode = chosenTheme,
                                accentTarget = accent,
                                storeTranscripts = storeT,
                                analyticsOptIn = analytics,
                                ageConfirmed = age
                            )
                            if (launchPlacement) {
                                showPlacementOverlay = true
                            }
                        }
                    )
                } else if (showPlacementOverlay) {
                    PlacementTestScreen(
                        viewModel = viewModel,
                        onClose = { showPlacementOverlay = false }
                    )
                } else {
                    val canvasBg by animateColorAsState(
                        targetValue = c.canvas,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "shellCanvasBg"
                    )
                    val navBarBg by animateColorAsState(
                        targetValue = c.card,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "shellNavBarBg"
                    )
                    val navDivider by animateColorAsState(
                        targetValue = c.hairline,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "shellNavDivider"
                    )

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(canvasBg)
                    ) {
                        val useNavRail = maxWidth >= WindowWidthSizeClassMediumDp.dp

                        val contentBody: @Composable (Modifier) -> Unit = { mod ->
                            Column(
                                modifier = mod
                                    .fillMaxSize()
                                    .background(canvasBg),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Clean Editorial Top Brand Bar (hidden during focused Live Tutor Session)
                                if (!isLiveCallFullscreen) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .windowInsetsPadding(WindowInsets.statusBars),
                                        color = canvasBg
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                                ) {
                                                    AnthropicSparkMark(
                                                        sizeDp = 24.dp,
                                                        tint = c.accentInk
                                                    )
                                                    Text(
                                                        text = "SpeakX",
                                                        style = MaterialTheme.typography.titleLarge,
                                                        color = c.ink
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(SpeakXShape.pill)
                                                        .clickable(
                                                            role = Role.Button,
                                                            onClickLabel = "Open profile",
                                                            onClick = { selectedTab = 4 }
                                                        )
                                                        .semantics { contentDescription = "Open profile" },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    ProfileAvatarArt(
                                                        avatarId = profile.avatarId,
                                                        displayName = profile.displayName,
                                                        sizeDp = 34.dp
                                                    )
                                                }
                                            }
                                            HorizontalDivider(thickness = 1.dp, color = navDivider)
                                        }
                                    }
                                }

                                // Subtle Dismissible Status Toast Pill
                                AnimatedVisibility(
                                    visible = !statusBanner.isNullOrBlank(),
                                    enter = fadeIn(),
                                    exit = fadeOut()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 640.dp)
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 4.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(SpeakXShape.chip)
                                                .clickable { viewModel.dismissBanner() },
                                            shape = SpeakXShape.chip,
                                            color = c.primaryActionBg,
                                            border = BorderStroke(1.dp, c.hairline)
                                        ) {
                                            Text(
                                                text = statusBanner.orEmpty(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.primaryActionFg,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 680.dp)
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                                slideInVertically(tween(210, easing = FastOutSlowInEasing)) { it / 40 })
                                                .togetherWith(fadeOut(tween(150)))
                                        },
                                        label = "mainTabTransition"
                                    ) { tabIndex ->
                                        when (tabIndex) {
                                            0 -> ChapterLearnScreen(
                                                profile = profile,
                                                viewModel = viewModel,
                                                onOpenPlacementTest = { showPlacementOverlay = true },
                                                onNavigateToLiveTab = { selectedTab = 2 },
                                                onNavigateToToolkitModule = { moduleIdx ->
                                                    viewModel.selectToolkitModule(moduleIdx)
                                                    selectedTab = 1
                                                },
                                                onNavigateToProfile = { selectedTab = 4 }
                                            )
                                            1 -> ToolkitScreen(
                                                profile = profile,
                                                viewModel = viewModel
                                            )
                                            2 -> SpeakScreen(
                                                profile = profile,
                                                viewModel = viewModel
                                            )
                                            3 -> GamesScreen(
                                                viewModel = viewModel
                                            )
                                            else -> ProfileScreen(
                                                profile = profile,
                                                viewModel = viewModel,
                                                onOpenPlacementTest = { showPlacementOverlay = true },
                                                onSignOut = { signOutUser(credentialManager, scope) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (useNavRail) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (!isLiveCallFullscreen) {
                                    NavigationRail(
                                        containerColor = navBarBg,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .windowInsetsPadding(WindowInsets.statusBars)
                                    ) {
                                        Spacer(Modifier.height(14.dp))
                                        SpeakXTabs.forEachIndexed { idx, tab ->
                                            val selected = selectedTab == idx
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { selectedTab = idx },
                                                icon = {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.title
                                                    )
                                                },
                                                label = { Text(tab.title, style = MaterialTheme.typography.labelSmall) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = c.ink,
                                                    selectedTextColor = c.ink,
                                                    indicatorColor = c.accentFill.copy(alpha = 0.34f),
                                                    unselectedIconColor = c.inkMuted,
                                                    unselectedTextColor = c.inkMuted
                                                ),
                                                modifier = Modifier.testTag(tab.testTag)
                                            )
                                        }
                                    }
                                }
                                contentBody(Modifier.weight(1f))
                            }
                        } else {
                            Scaffold(
                                containerColor = canvasBg,
                                bottomBar = {
                                    if (!isLiveCallFullscreen) {
                                        Column {
                                            HorizontalDivider(thickness = 1.dp, color = navDivider)
                                            NavigationBar(
                                                containerColor = navBarBg,
                                                tonalElevation = 0.dp,
                                                windowInsets = WindowInsets.navigationBars
                                            ) {
                                                SpeakXTabs.forEachIndexed { idx, tab ->
                                                    val selected = selectedTab == idx
                                                    NavigationBarItem(
                                                        selected = selected,
                                                        onClick = { selectedTab = idx },
                                                        icon = {
                                                            Icon(
                                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = tab.title
                                                            )
                                                        },
                                                        label = { Text(tab.title, style = MaterialTheme.typography.labelSmall) },
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = c.ink,
                                                            selectedTextColor = c.ink,
                                                            indicatorColor = c.accentFill.copy(alpha = 0.34f),
                                                            unselectedIconColor = c.inkMuted,
                                                            unselectedTextColor = c.inkMuted
                                                        ),
                                                        modifier = Modifier.testTag(tab.testTag)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                contentBody(Modifier.padding(bottom = innerPadding.calculateBottomPadding()))
                            }
                        }
                    }
                }
            }
        }
    }
}

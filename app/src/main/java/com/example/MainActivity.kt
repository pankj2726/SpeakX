package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.signOutUser
import com.example.data.SpeakXLocalCache
import com.example.data.configureAppCheck
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.updates.AppUpdateCheckResult
import com.example.updates.AppUpdateChecker
import com.example.updates.AppUpdateInfo
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChapterLearnScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlacementTestScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpeakScreen
import com.example.ui.screens.ToolkitScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.SpeakXTheme
import com.example.ui.theme.prefersReducedMotion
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
    NavTab("Home", SpeakXIcons.NavHome, SpeakXIcons.NavHome, "nav_learn"),
    NavTab("Learn", SpeakXIcons.NavLearn, SpeakXIcons.NavLearn, "nav_toolkit"),
    NavTab("Speak", SpeakXIcons.Mic, SpeakXIcons.Mic, "nav_live"),
    NavTab("Practice", SpeakXIcons.NavPractice, SpeakXIcons.NavPractice, "nav_games"),
    NavTab("Profile", SpeakXIcons.NavProfile, SpeakXIcons.NavProfile, "nav_profile")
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
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    val initialTheme = remember(context, currentUser == null) {
        when (SpeakXLocalCache.fromContext(context).getThemeMode().lowercase()) {
            "dark" -> AppThemeMode.DARK
            "system" -> AppThemeMode.SYSTEM
            else -> AppThemeMode.LIGHT
        }
    }

    LaunchedEffect(Unit) {
        val result = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
        if (result is AppUpdateCheckResult.UpdateAvailable) {
            val skipped = AppUpdateChecker.getSkippedVersion(context)
            if (skipped != result.info.tagName) {
                availableUpdate = result.info
            }
        }
    }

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
            availableUpdate?.let { update ->
                AppUpdateDialog(
                    update = update,
                    currentVersion = BuildConfig.VERSION_NAME,
                    onUpdateNow = {
                        AppUpdateChecker.openUpdateLink(context, update)
                    },
                    onLater = { availableUpdate = null },
                    onSkipVersion = {
                        AppUpdateChecker.skipVersion(context, update.tagName)
                        availableUpdate = null
                    }
                )
            }
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedSpeakXShell(
                currentUserId = uid,
                availableUpdate = availableUpdate,
                onDismissUpdate = { availableUpdate = null },
                onSkipUpdate = { tag ->
                    AppUpdateChecker.skipVersion(context, tag)
                    availableUpdate = null
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedSpeakXShell(
    currentUserId: String,
    availableUpdate: AppUpdateInfo? = null,
    onDismissUpdate: () -> Unit = {},
    onSkipUpdate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SpeakXViewModel = viewModel(
        key = currentUserId,
        factory = remember(context) { SpeakXViewModel.provideFactory(context) }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val bootstrapError by viewModel.bootstrapError.collectAsStateWithLifecycle()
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

    BackHandler(enabled = selectedTab != 0 && !isLiveCallFullscreen && !showPlacementOverlay) {
        selectedTab = 0
    }

    SpeakXTheme(
        themeMode = if (isLiveCallFullscreen) AppThemeMode.DARK else themeMode,
        immersive = isLiveCallFullscreen,
        reducedMotion = (profileData?.reducedMotion == true) || reducedMotionOverride
    ) {
        val c = MaterialTheme.speakX
        if (availableUpdate != null && !isLiveCallFullscreen) {
            AppUpdateDialog(
                update = availableUpdate,
                currentVersion = BuildConfig.VERSION_NAME,
                onUpdateNow = {
                    AppUpdateChecker.openUpdateLink(context, availableUpdate)
                },
                onLater = onDismissUpdate,
                onSkipVersion = { onSkipUpdate(availableUpdate.tagName) }
            )
        }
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
                ProfileRecoveryView(
                    message = pState.message,
                    onRetry = { viewModel.retryProfileBootstrap() },
                    onSignOut = {
                        viewModel.clearPersonalLocalCacheOnSignOut()
                        signOutUser(credentialManager, scope)
                    }
                )
            }

            is DataState.Success -> {
                val profile = pState.data
                if (profile == null) {
                    val bError = bootstrapError
                    if (bError != null) {
                        ProfileRecoveryView(
                            message = bError,
                            onRetry = { viewModel.retryProfileBootstrap() },
                            onSignOut = {
                                viewModel.clearPersonalLocalCacheOnSignOut()
                                signOutUser(credentialManager, scope)
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(c.canvas)
                                .safeDrawingPadding()
                                .padding(20.dp),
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
                    }
                } else if (!profile.onboardingCompleted) {
                    OnboardingScreen(
                        defaultNickname = profile.displayName.takeUnless { it == "Learner" }.orEmpty(),
                        defaultAvatarId = profile.avatarId,
                        defaultGender = profile.gender,
                        themeMode = themeMode,
                        onThemeChanged = { mode -> viewModel.setThemeMode(mode, persistToCloud = false) },
                        activeAudioTag = activeAudioTag,
                        isSynthesizingAudio = isSynthesizing,
                        isSpeakingAudio = isSpeakingClip,
                        onPreviewVoice = { viewModel.previewVoiceOption(it) },
                        onSignOut = {
                            viewModel.clearPersonalLocalCacheOnSignOut()
                            signOutUser(credentialManager, scope)
                        },
                        onFinishOnboarding = { nickname, avatarId, gender, goal, cefr, mins, lang, voiceId, modelId, chosenTheme, accent, storeT, analytics, age, launchPlacement ->
                            viewModel.completeOnboarding(
                                displayName = nickname,
                                avatarId = avatarId,
                                gender = gender,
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
                                    .background(canvasBg)
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .imePadding(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {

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
                                    val reducedMotion = prefersReducedMotion()
                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            if (reducedMotion) {
                                                fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                                            } else {
                                                val dir = if (targetState > initialState) 1 else -1
                                                (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                                    slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { dir * (it / 8) })
                                                    .togetherWith(
                                                        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                                            slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -dir * (it / 10) }
                                                    )
                                            }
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
                                                viewModel = viewModel,
                                                onNavigateToToolkitModule = { moduleIdx ->
                                                    viewModel.selectToolkitModule(moduleIdx)
                                                    selectedTab = 1
                                                },
                                                onOpenSrsReview = {
                                                    viewModel.openSrsReviewOverlay()
                                                    selectedTab = 0
                                                }
                                            )
                                            else -> ProfileScreen(
                                                profile = profile,
                                                viewModel = viewModel,
                                                onOpenPlacementTest = { showPlacementOverlay = true },
                                                onSignOut = {
                                                    viewModel.clearPersonalLocalCacheOnSignOut()
                                                    signOutUser(credentialManager, scope)
                                                }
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
                                        SpeakXBottomNavBar(
                                            selectedTab = selectedTab,
                                            onSelectTab = { selectedTab = it },
                                            navBarBg = navBarBg,
                                            navDivider = navDivider
                                        )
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

@Composable
private fun SpeakXBottomNavBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    navBarBg: androidx.compose.ui.graphics.Color,
    navDivider: androidx.compose.ui.graphics.Color
) {
    val c = MaterialTheme.speakX
    val reducedMotion = prefersReducedMotion()

    Surface(
        color = navBarBg,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = navDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpeakXTabs.forEachIndexed { idx, tab ->
                    val isSelected = selectedTab == idx
                    val pillWidth by animateDpAsState(
                        targetValue = if (isSelected) 58.dp else 0.dp,
                        animationSpec = if (reducedMotion) snap() else spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navPillW_$idx"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) c.accentSoft else navBarBg,
                        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                        label = "navPillC_$idx"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) c.ink else c.inkMuted,
                        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 200),
                        label = "navIconTint_$idx"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 0.96f,
                        animationSpec = if (reducedMotion) snap() else spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navIconScale_$idx"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(SpeakXShape.chip)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelectTab(idx) }
                            )
                            .semantics { selected = isSelected }
                            .padding(vertical = 6.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier.height(30.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(pillWidth)
                                    .height(30.dp)
                                    .clip(SpeakXShape.pill)
                                    .background(pillColor)
                            )
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        }
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = iconTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileRecoveryView(
    message: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit
) {
    val c = MaterialTheme.speakX
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        StudioCard(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
            containerColor = c.card,
            borderColor = c.hairline,
            borderWidth = 1.dp,
            cornerRadius = 21.dp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = c.roseSoft,
                    border = BorderStroke(1.dp, c.hairline),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = SpeakXIcons.ErrorOutline,
                            contentDescription = "Profile load notice",
                            tint = c.roseInk,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Couldn't load your profile",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = LoraFontFamily,
                            fontStyle = FontStyle.Normal
                        ),
                        color = c.ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.inkMuted,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(4.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioButton(
                        text = "Retry",
                        onClick = onRetry,
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        cornerRadius = 999.dp,
                        testTagName = "profile_recovery_retry_button"
                    )
                    StudioButton(
                        text = "Sign Out",
                        onClick = onSignOut,
                        containerColor = c.card,
                        contentColor = c.ink,
                        borderColor = c.controlBorder,
                        cornerRadius = 999.dp,
                        testTagName = "profile_recovery_sign_out_button"
                    )
                }
            }
        }
    }
}


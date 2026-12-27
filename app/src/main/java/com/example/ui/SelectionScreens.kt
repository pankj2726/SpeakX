package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AvatarShadeLabels
import com.example.data.SpeakXAvatars
import com.example.data.UserProfile
import com.example.data.VoiceCoach
import com.example.data.VoiceCoaches
import com.example.data.avatarOption
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoAvatar
import com.example.ui.components.ProtoChoiceCard
import com.example.ui.components.ProtoTextField
import com.example.ui.components.ProtoTutorAvatar
import com.example.ui.components.RadioDot
import com.example.ui.components.SxCard
import com.example.ui.components.SxTopBar
import com.example.ui.components.avatarBgColor
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

/**
 * Exact `SpeakX_Profile (2).html` Choose Tutor screen:
 *  - Circular illustrated tutor portraits (`tutor_<voice>_ready.webp`)
 *  - `.choice` cards with `#E3EFF7` wash & 2.dp `#292722` shadow when selected
 *  - Inline `▷ Preview voice` trigger
 *  - Optional collapsed personal Gemini API key card kept strictly on-device
 */
@Composable
fun TutorSelectionScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    onBack: () -> Unit,
    onDone: () -> Unit = onBack
) {
    val activeCoach by vm.selectedCoach.collectAsStateWithLifecycle()
    var showKeyPanel by rememberSaveable { mutableStateOf(false) }
    var keyDraft by rememberSaveable { mutableStateOf(vm.voice.localGeminiApiKey()) }

    Sheet(
        header = { SxTopBar(onBack) { Text("Choose Tutor", style = SxType.TopBar) } },
        footer = {
            Column {
                Hairline()
                Actions { PrimaryButton("Continue with ${activeCoach.name}", onDone) }
            }
        }
    ) {
        Gap(6)
        VoiceCoaches.all.forEach { coach: VoiceCoach ->
            val isSelected = coach.id == activeCoach.id
            ProtoChoiceCard(
                selected = isSelected,
                onClick = { vm.selectVoiceCoach(coach) }
            ) {
                ProtoTutorAvatar(voiceId = coach.id, size = 50.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        coach.name,
                        style = SxType.Title.copy(fontFamily = Serif, fontSize = 20.sp, fontStyle = FontStyle.Italic),
                        color = Sx.Ink
                    )
                    Text(
                        coach.roleTag,
                        style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Sx.BlueInk
                    )
                    Text(coach.description, style = SxType.BodySmall, color = Sx.Muted)
                    Gap(2)
                    Text(
                        "▷ Preview voice",
                        style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Sx.BlueInk,
                        modifier = Modifier
                            .clickable {
                                vm.voice.speak(
                                    "Hello! Let us practise English together.",
                                    coach.geminiVoice,
                                    p.slowSpeech
                                )
                            }
                            .padding(vertical = 4.dp)
                    )
                }
                RadioDot(isSelected)
            }
            Gap(11)
        }
        Text(
            "Voice previews use Gemini voices when available, or your device speech.",
            style = SxType.BodySmall,
            color = Sx.Muted
        )
        Gap(14)
        SxCard(
            modifier = Modifier.fillMaxWidth(),
            color = Sx.WellSoft,
            borderColor = Sx.Line,
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { showKeyPanel = !showKeyPanel }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        MonoLabel("Gemini API Key (Optional)", color = Sx.BlueInk)
                        Text(
                            if (vm.hasLocalGeminiKey()) "Personal key saved on this device"
                            else "Live works automatically with device voice. Add your own key for Gemini REST replies.",
                            style = SxType.BodySmall,
                            color = Sx.Muted
                        )
                    }
                    Text(if (showKeyPanel) "Hide" else "Set", style = SxType.ButtonSmall, color = Sx.BlueInk)
                }
                if (showKeyPanel) {
                    ProtoTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        placeholder = "Paste Gemini API key (stored only locally)"
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton("Save Key", { vm.setLocalGeminiApiKey(keyDraft) }, Modifier.weight(1f))
                        OutlineButton("Clear", {
                            keyDraft = ""
                            vm.setLocalGeminiApiKey("")
                        }, Modifier.weight(0.6f), height = 48.dp)
                    }
                }
            }
        }
        Gap(12)
    }
}

/**
 * Exact `SpeakX_Avatar_Studio.html` & `SpeakX_Profile (2).html` Avatar Studio:
 *  - Large circular live preview with dynamic pastel background swatch
 *  - 8 exact pastel colour swatches (`Apricot`, `Sky`, `Mint`, `Rose`, `Lilac`, `Coral`, `Lemon`, `Ice`)
 *  - `People | Animals | Bubu & Dudu` segmented tab control (`#EEEAE3` track, white active pill)
 *  - 4-column scrollable grid of 64 transparent portraits in three collections
 *  - `Reset` top-right action + `Save avatar` sticky footer pill
 */
@Composable
fun AvatarSelectionScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    onBack: () -> Unit,
    selectedAvatarId: Int = p.avatarId,
    onSelectAvatar: ((Int, Int) -> Unit)? = null
) {
    val savedTint by vm.avatarTintIndex.collectAsStateWithLifecycle()
    val initialId = remember(selectedAvatarId) { selectedAvatarId.coerceIn(1, com.example.data.AvatarCount) }
    val initialTint = remember(savedTint, initialId) { savedTint.coerceIn(0, 7) }
    val reduced = LocalReducedMotion.current

    var pickId by rememberSaveable { mutableIntStateOf(initialId) }
    var tintIndex by rememberSaveable { mutableIntStateOf(initialTint) }
    var tabKind by rememberSaveable { mutableIntStateOf(avatarTab(initialId)) }
    val gridState = rememberLazyGridState()

    val shownAvatars = remember(tabKind) {
        SpeakXAvatars.filter { avatarTab(it.id) == tabKind }
    }

    LaunchedEffect(tabKind) { gridState.scrollToItem(0) }

    Column(Modifier.fillMaxSize().background(Sx.Paper)) {
        SxTopBar(
            onBack = onBack,
            trailing = {
                Text(
                    "Reset",
                    style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Sx.BlueInk,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            pickId = initialId
                            tintIndex = initialTint
                            tabKind = avatarTab(initialId)
                        }
                        .padding(horizontal = 8.dp, vertical = 14.dp)
                )
            }
        ) { Text("Choose avatar", style = SxType.TopBar) }

        // Non-scrolling upper stage: live preview + 8 pastel swatches + People/Animals toggle
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                targetState = pickId to tintIndex,
                transitionSpec = {
                    if (reduced) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else (fadeIn(tween(200)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220))) togetherWith fadeOut(tween(120))
                },
                label = "avatar_preview"
            ) { (id, tint) ->
                ProtoAvatar(
                    avatarId = id,
                    tintIndex = tint,
                    size = 152.dp,
                    borderColor = Color.Transparent,
                    borderWidth = 0.dp,
                    contentDescription = avatarOption(id).label
                )
            }
            Spacer(Modifier.height(10.dp))

            // 8 exact pastel colour swatches with #292622 outer ring offset by 3.dp when selected
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarShadeLabels.forEachIndexed { i, shadeName ->
                    val active = tintIndex == i
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(role = Role.RadioButton) { tintIndex = i }
                            .semantics {
                                contentDescription = "$shadeName background"
                                selected = active
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .then(
                                    if (active) Modifier.border(2.dp, Sx.ProtoSwatchRing, CircleShape)
                                    else Modifier
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(avatarBgColor(i))
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            // `People | Animals | Bubu & Dudu` segmented toggle (#EEEAE3 track, white active pill)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Sx.ProtoTabWell)
                    .padding(4.dp)
            ) {
                listOf("People", "Animals", "Bubu & Dudu").forEachIndexed { idx, label ->
                    val active = tabKind == idx
                    Box(
                        modifier = Modifier
                            .weight(if (idx == 2) 1.55f else 1f)
                            .heightIn(min = 40.dp)
                            .then(if (active) Modifier.shadow(2.dp, RoundedCornerShape(11.dp)) else Modifier)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) Sx.White else Color.Transparent)
                            .clickable(role = Role.Tab) { tabKind = idx }
                            .semantics { selected = active },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = SxType.Body.copy(
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                color = if (active) Sx.ProtoTabInk else Sx.ProtoTabMuted
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
        }

        // Scrollable 4-column portrait grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = gridState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(shownAvatars, key = { it.id }) { opt ->
                val active = opt.id == pickId
                val bgTint = if (active) tintIndex else opt.defaultColorIndex
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .then(
                            if (active) Modifier.border(2.dp, Sx.ProtoTileInk, CircleShape)
                            else Modifier
                        )
                        .padding(if (active) 3.dp else 0.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.RadioButton) { pickId = opt.id }
                        .semantics {
                            contentDescription = opt.label
                            selected = active
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ProtoAvatar(
                        avatarId = opt.id,
                        tintIndex = bgTint,
                        size = 76.dp,
                        borderColor = Color.Transparent,
                        borderWidth = 0.dp,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Hairline()
        Actions {
            PrimaryButton("Save avatar", onClick = {
                if (onSelectAvatar != null) {
                    onSelectAvatar(pickId, tintIndex)
                } else {
                    vm.setAvatarSelection(pickId, tintIndex)
                    vm.showToast("Avatar saved")
                }
                onBack()
            })
        }
    }
}

internal fun avatarTab(id: Int) = when { id > 48 -> 2; id > 32 -> 1; else -> 0 }

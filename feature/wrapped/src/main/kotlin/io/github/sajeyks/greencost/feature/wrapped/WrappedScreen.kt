package io.github.sajeyks.greencost.feature.wrapped

import android.app.Activity
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.theme.GcFonts
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.insights.WrappedStory
import io.github.sajeyks.greencost.core.share.ShareCards
import io.github.sajeyks.greencost.core.share.ShareSheet
import io.github.sajeyks.greencost.feature.wrapped.story.CategoriesStory
import io.github.sajeyks.greencost.feature.wrapped.story.FulizaStory
import io.github.sajeyks.greencost.feature.wrapped.story.PeaksStory
import io.github.sajeyks.greencost.feature.wrapped.story.Per1000Story
import io.github.sajeyks.greencost.feature.wrapped.story.TotalStory
import io.github.sajeyks.greencost.feature.wrapped.story.TypicalMonthStory

/** How long a story shows before moving on by itself. */
private const val STORY_MILLIS = 9_000

@Composable
internal fun WrappedScreen(
    onClose: () -> Unit,
    viewModel: WrappedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val s = state) {
        WrappedUiState.Loading -> Box(Modifier.fillMaxSize().background(WrappedStory.TOTAL.style().background))
        WrappedUiState.Empty -> GcScreen(bottomBar = { GcPrimaryButton("Back", onClick = onClose) }) {
            Spacer(Modifier.height(24.dp))
            Text("Nothing to wrap yet", style = GcTheme.type.title, color = GcTheme.colors.text)
            Text("There are no M-Pesa transactions in this period.", style = GcTheme.type.body, color = GcTheme.colors.text2)
        }
        is WrappedUiState.Ready -> StoryPlayer(s.report, s.stories, onClose)
    }
}

@Composable
private fun StoryPlayer(report: WrappedReport, stories: List<WrappedStory>, onClose: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    index = index.coerceIn(0, stories.lastIndex)
    val story = stories[index]
    val style = story.style()
    var held by remember { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(true) }
    var sharing by remember { mutableStateOf(false) }
    // Once the reader opens Share, they're choosing what to look at: stop moving on by ourselves.
    var tookOver by rememberSaveable { mutableStateOf(false) }
    // A finger on any button pauses the story, like a finger on the screen does,
    // so the story can't change between pressing Share and letting go.
    val buttons = remember { MutableInteractionSource() }
    val buttonHeld by buttons.collectIsPressedAsState()
    val autoAdvance = rememberAutoAdvanceAllowed()
    val progress = remember { Animatable(0f) }

    fun go(to: Int) {
        if (to > stories.lastIndex) onClose() else index = to.coerceAtLeast(0)
    }

    BackHandler(onBack = onClose)
    LifecycleResumeEffect(Unit) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    StatusBarIcons(lightBackground = style.isLight)

    LaunchedEffect(index) { progress.snapTo(0f) }
    LaunchedEffect(index, held, buttonHeld, sharing, tookOver, resumed, autoAdvance) {
        // The last story waits for the reader; the others move on after STORY_MILLIS.
        if (!autoAdvance || held || buttonHeld || sharing || tookOver || !resumed || index == stories.lastIndex) return@LaunchedEffect
        val remaining = ((1f - progress.value) * STORY_MILLIS).toInt()
        progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        go(index + 1)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(style.background)
            .pointerInput(stories.size) {
                detectTapGestures(
                    onPress = {
                        held = true
                        tryAwaitRelease()
                        held = false
                    },
                    onLongPress = { },
                    onTap = { offset -> if (offset.x < size.width / 3f) go(index - 1) else go(index + 1) },
                )
            },
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 20.dp)) {
            Segments(count = stories.size, index = index, progress = progress.value, color = style.text)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title(report),
                    fontFamily = GcFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = style.text,
                    modifier = Modifier.weight(1f),
                )
                RoundButton("Close", style.text, Color.Transparent, onClose, buttons) { CloseGlyph(style.text) }
            }
            AnimatedContent(
                targetState = story,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                modifier = Modifier.weight(1f),
                label = "story",
            ) { shown ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight)
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp, if (shown == WrappedStory.TOTAL) Alignment.CenterVertically else Alignment.Top),
                    ) {
                        StoryBody(report, shown)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (index > 0) {
                    RoundButton("Previous story", style.text, style.roundButton, { go(index - 1) }, buttons) { Chevron(style.text, forward = false) }
                }
                Spacer(Modifier.weight(1f))
                RoundButton("Share this story", style.text, style.roundButton, {
                    tookOver = true
                    sharing = true
                }, buttons) {
                    Icon(GcIcons.Share, contentDescription = null, tint = style.text, modifier = Modifier.size(22.dp))
                }
                if (index == stories.lastIndex) {
                    Pill("See all my numbers", style.pill, style.onPill, onClose, buttons)
                } else {
                    RoundButton("Next story", style.text, style.roundButton, { go(index + 1) }, buttons) { Chevron(style.text, forward = true) }
                }
            }
        }
    }
    if (sharing) ShareStory(report, story) { sharing = false }
}

@Composable
private fun ColumnScope.StoryBody(report: WrappedReport, story: WrappedStory) {
    val st = story.style()
    when (story) {
        WrappedStory.TOTAL -> TotalStory(report, st)
        WrappedStory.PER_1000 -> Per1000Story(report, st)
        WrappedStory.CATEGORIES -> CategoriesStory(report, st)
        WrappedStory.FULIZA -> FulizaStory(report, st)
        WrappedStory.TYPICAL_MONTH -> TypicalMonthStory(report, st)
        WrappedStory.PEAKS -> PeaksStory(report, st)
    }
}

/** Share shares the story as it is on screen; the card only names the file and writes the caption. */
@Composable
private fun ShareStory(report: WrappedReport, story: WrappedStory, onDismiss: () -> Unit) {
    ShareSheet(
        card = remember(report, story) { ShareCards.forStory(report, story) },
        picture = { StoryPicture(report, story) },
        onDismiss = onDismiss,
    )
}

/**
 * The story as on screen, without the buttons, plus one line with the download link.
 * A story taller than the picture is scaled down to fit rather than cut off.
 */
@Composable
private fun StoryPicture(report: WrappedReport, story: WrappedStory) {
    val style = story.style()
    Column(Modifier.fillMaxSize().background(style.background).padding(horizontal = 24.dp, vertical = 28.dp)) {
        Text(title(report), fontFamily = GcFonts.Display, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = style.text)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .layout { measurable, constraints ->
                    // Lay the story out at full width and natural height, then shrink it if it doesn't fit.
                    val p = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                    val fit = minOf(1f, constraints.maxHeight / p.height.toFloat())
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val top = if (story == WrappedStory.TOTAL) ((constraints.maxHeight - p.height * fit) / 2).toInt() else 0
                        p.placeWithLayer(((constraints.maxWidth - p.width * fit) / 2).toInt(), top) {
                            scaleX = fit
                            scaleY = fit
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                    }
                },
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                StoryBody(report, story)
            }
        }
        Text(
            "Find yours with GreenCost · sajeyks.github.io/greencost",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = style.text,
            modifier = Modifier.alpha(0.85f),
        )
    }
}

private fun title(r: WrappedReport): String = when (val p = r.period) {
    WrappedPeriod.AllTime -> "Wrapped · All time"
    is WrappedPeriod.OfYear -> if (r.inProgress) "Wrapped · ${p.year} so far" else "Wrapped · ${p.year}"
}

@Composable
private fun Segments(count: Int, index: Int, progress: Float, color: Color) {
    Row(
        Modifier.fillMaxWidth().semantics { contentDescription = "Story ${index + 1} of $count" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(count) { i ->
            val fill = when {
                i < index -> 1f
                i == index -> progress
                else -> 0f
            }
            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = 0.35f))) {
                Box(Modifier.fillMaxWidth(fill).height(4.dp).background(color))
            }
        }
    }
}

@Composable
private fun RoundButton(
    label: String,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
    interactions: MutableInteractionSource,
    glyph: @Composable () -> Unit,
) {
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(container)
            .semantics { contentDescription = label }
            .clickable(interactions, LocalIndication.current, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { glyph() }
}

@Composable
private fun Pill(text: String, container: Color, content: Color, onClick: () -> Unit, interactions: MutableInteractionSource) {
    Box(
        Modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(container)
            .clickable(interactions, LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = GcTheme.type.button, color = content) }
}

/** Stories auto-advance, except for screen-reader users, who move on when they choose. */
@Composable
private fun rememberAutoAdvanceAllowed(): Boolean {
    val context = LocalContext.current
    return remember {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        am.isTouchExplorationEnabled.not()
    }
}

/** Light stories need dark status-bar icons and the reverse; restored on leaving. */
@Composable
private fun StatusBarIcons(lightBackground: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = (view.context as? Activity)?.window ?: return
    DisposableEffect(lightBackground) {
        val controller = WindowCompat.getInsetsController(window, view)
        val before = controller.isAppearanceLightStatusBars to controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = lightBackground
        controller.isAppearanceLightNavigationBars = lightBackground
        onDispose {
            controller.isAppearanceLightStatusBars = before.first
            controller.isAppearanceLightNavigationBars = before.second
        }
    }
}

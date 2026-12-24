package io.github.sajeyks.greencost.core.share

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcIconButton
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcSegmented
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The one share sheet: live card preview, format, "Hide my amounts", and the outlets.
 * The image is captured from the preview at full resolution, so what you see is what is sent.
 */
@Composable
fun ShareSheet(card: ShareCard, onDismiss: () -> Unit, viewModel: ShareViewModel = hiltViewModel()) =
    ShareSheet(card, picture = null, onDismiss = onDismiss, viewModel = viewModel)

/**
 * Shares [picture] exactly as drawn, at 1080 x 1920 (laid out 400 dp wide), instead of a made-up card.
 * [card] still gives the sheet's title, the file name and the caption.
 */
@Composable
fun ShareSheet(card: ShareCard, picture: (@Composable () -> Unit)?, onDismiss: () -> Unit, viewModel: ShareViewModel = hiltViewModel()) {
    val hide by viewModel.hideAmounts.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var format by rememberSaveable { mutableStateOf(CardFormat.STORY) }
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pendingSave by remember { mutableStateOf(false) }

    fun send(outlet: Outlet) = scope.launch {
        val bitmap = layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        viewModel.share(outlet, card, bitmap, hideCaption = picture == null && hide) { context.startActivity(it) }
    }

    val storage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && pendingSave) send(Outlet.SAVE)
        pendingSave = false
    }

    fun onOutlet(outlet: Outlet) {
        val needsStorage = outlet == Outlet.SAVE && Build.VERSION.SDK_INT < 29 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (needsStorage) {
            pendingSave = true
            storage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            send(outlet)
        }
    }

    LaunchedEffect(message) {
        if (message != null) {
            delay(3_500)
            viewModel.messageShown()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val c = GcTheme.colors
        // The dialog has its own window: give its system bars icons that show on our background.
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !c.isDark
                    isAppearanceLightNavigationBars = !c.isDark
                }
            }
        }
        Column(
            Modifier.fillMaxSize().background(c.background).safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(card.sheetTitle, style = GcTheme.type.title.copy(fontSize = GcTheme.type.heading.fontSize * 1.4f), color = c.text, modifier = Modifier.weight(1f))
                GcIconButton(GcIcons.Close, "Close", onClick = onDismiss)
            }

            if (picture != null) {
                ScaledPicture(card, layer, Modifier.weight(1f).fillMaxWidth(), picture)
            } else {
                ScaledCard(card, format, hide, viewModel.link, layer, Modifier.weight(1f).fillMaxWidth())

                GcSegmented(CardFormat.entries, format, { it.label }, { format = it })

                HideRow(hide) { viewModel.setHideAmounts(it) }
            }

            Text(
                if (message != null) message!! else "Every card and caption carries your download link: ${viewModel.link}",
                style = GcTheme.type.caption,
                color = if (message != null) c.greenText else c.text2,
                modifier = Modifier.fillMaxWidth(),
            )

            Outlet.entries.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { outlet -> OutletButton(outlet, Modifier.weight(1f)) { onOutlet(outlet) } }
                }
            }
        }
    }
}

@Composable
private fun ScaledCard(card: ShareCard, format: CardFormat, hide: Boolean, link: String, layer: GraphicsLayer, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = min(constraints.maxWidth / format.widthPx.toFloat(), constraints.maxHeight / format.heightPx.toFloat())
        val density = LocalDensity.current
        val w = with(density) { (format.widthPx * scale).toDp() }
        val h = with(density) { (format.heightPx * scale).toDp() }
        Box(
            Modifier
                .size(w, h)
                .clip(RoundedCornerShape(16.dp))
                .clearAndSetSemantics { contentDescription = "Card preview: ${card.headline.pick(hide)} ${card.sub.pick(hide)}" }
                .layout { measurable, _ ->
                    // Lay the card out at its real pixel size, then draw it scaled down to fit.
                    val placeable = measurable.measure(Constraints.fixed(format.widthPx, format.heightPx))
                    layout((format.widthPx * scale).roundToInt(), (format.heightPx * scale).roundToInt()) {
                        placeable.placeWithLayer(0, 0) {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                    }
                },
        ) {
            ShareCardView(
                card = card,
                format = format,
                hideAmounts = hide,
                link = link,
                modifier = Modifier.drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                },
            )
        }
    }
}

/** The picture is laid out at its real size, then drawn scaled down; the capture keeps full size. */
@Composable
private fun ScaledPicture(card: ShareCard, layer: GraphicsLayer, modifier: Modifier, picture: @Composable () -> Unit) {
    val format = CardFormat.STORY
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = min(constraints.maxWidth / format.widthPx.toFloat(), constraints.maxHeight / format.heightPx.toFloat())
        val density = LocalDensity.current
        val w = with(density) { (format.widthPx * scale).toDp() }
        val h = with(density) { (format.heightPx * scale).toDp() }
        Box(
            Modifier
                .size(w, h)
                .clip(RoundedCornerShape(16.dp))
                .clearAndSetSemantics { contentDescription = "Preview: ${card.headline.pick(false)} ${card.sub.pick(false)}" }
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints.fixed(format.widthPx, format.heightPx))
                    layout((format.widthPx * scale).roundToInt(), (format.heightPx * scale).roundToInt()) {
                        placeable.placeWithLayer(0, 0) {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                    }
                },
        ) {
            val pictureDensity = androidx.compose.ui.unit.Density(density = format.widthPx / PICTURE_WIDTH_DP, fontScale = 1f)
            CompositionLocalProvider(LocalDensity provides pictureDensity) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            layer.record { this@drawWithContent.drawContent() }
                            drawLayer(layer)
                        },
                ) { picture() }
            }
        }
    }
}

private const val PICTURE_WIDTH_DP = 400f

@Composable
private fun HideRow(hide: Boolean, onChange: (Boolean) -> Unit) {
    val c = GcTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface2)
            .clickable(role = Role.Switch) { onChange(!hide) }
            .semantics {
                toggleableState = ToggleableState(hide)
                stateDescription = if (hide) "On" else "Off"
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Hide my amounts", style = GcTheme.type.heading, color = c.text)
            Text("Cards show ratios, percentages and counts only. Remembered for all cards.", style = GcTheme.type.caption, color = c.text2)
        }
        Switch(
            checked = hide,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.green,
                checkedThumbColor = c.onGreen,
                uncheckedTrackColor = c.surface,
                uncheckedThumbColor = c.text2,
                uncheckedBorderColor = c.text2,
            ),
        )
    }
}

@Composable
private fun OutletButton(outlet: Outlet, modifier: Modifier, onClick: () -> Unit) {
    val c = GcTheme.colors
    val primary = outlet == Outlet.MORE
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) c.green else c.surface)
            .then(if (primary) Modifier else Modifier.border(1.dp, c.border, RoundedCornerShape(14.dp)))
            .clickable(role = Role.Button, onClickLabel = if (outlet == Outlet.SAVE) "Save image" else "Share to ${outlet.label}", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(outlet.label, style = GcTheme.type.button.copy(fontSize = GcTheme.type.caption.fontSize), color = if (primary) c.onGreen else c.text)
    }
}

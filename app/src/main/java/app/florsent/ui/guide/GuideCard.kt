package app.florsent.ui.guide

import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.florsent.R
import app.florsent.ui.breathe.rememberReducedMotion
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * The card is laid out on a fixed canvas and scaled to whatever size the PiP window gets, like a
 * video: text never reflows and the finger always lands on its target. Android places PiP at the
 * bottom right with roughly the same area whatever the shape, so the shape is chosen per page to
 * keep the buttons the user needs uncovered: the accessibility warning has full-width "Allow" /
 * "Deny" rows centred low on the screen (a narrow portrait card stays right of their labels), while
 * the other dialogs put their buttons on the right just below the middle (a short landscape card
 * stays under them).
 */
internal class CardShape(val aspectW: Int, val aspectH: Int, val canvasW: Dp, val canvasH: Dp, val screenH: Dp, val captionLines: Int)

internal fun cardShape(kind: GuideKind): CardShape = when (kind) {
    GuideKind.Accessibility -> CardShape(5, 6, 200.dp, 240.dp, 158.dp, 3)
    GuideKind.ZenAccess, GuideKind.RestrictedSettings -> CardShape(3, 2, 240.dp, 160.dp, 102.dp, 2)
}

private const val STEP_MS = 3_000

private val CardBg = Color(0xFF1E211D)
private val CardInk = Color(0xFFE4E3DC)
private val CardInkMuted = Color(0xFFA9ACA3)
private val Sage = Color(0xFFA8C3A6)
private val ScreenBg = Color(0xFFF3F3F0)
private val RowBg = Color(0xFFFFFFFF)
private val MockInk = Color(0xFF23251F)
private val MockMuted = Color(0xFF8E9087)
private val SwitchOn = Color(0xFF56705A)
private val FingerFill = Color(0x592E3A30)

/** What the finger taps on a mock screen. */
private sealed interface Target {
    data class Row(val index: Int) : Target
    data object DetailSwitch : Target
    data object DialogAllow : Target
    data object Overflow : Target
    data object MenuItem : Target
}

private data class MockRow(val label: String?)

/** One mock settings page plus the line of help under it. */
private data class Step(
    val title: String,
    val caption: String,
    val target: Target,
    val header: String? = null,
    val rows: List<MockRow> = emptyList(),
    val detailSwitchLabel: String? = null,
    val dialogTitle: String? = null,
    val menuItem: String? = null,
    val showOverflow: Boolean = false,
)

/** Where the current step's target sits on the mock screen, measured from layout. */
@Stable
private class TargetTracker {
    var screenOrigin by mutableStateOf(Offset.Zero)
    var center by mutableStateOf<Offset?>(null)
}

private fun Modifier.target(tracker: TargetTracker, active: Boolean): Modifier =
    if (!active) this else onGloballyPositioned { tracker.center = it.boundsInRoot().center - tracker.screenOrigin }

@Composable
private fun stepsFor(kind: GuideKind, isSamsung: Boolean): List<Step> {
    val service = stringResource(R.string.accessibility_service_label)
    val app = stringResource(R.string.app_name)
    return when (kind) {
        GuideKind.Accessibility -> {
            val turnOn = Step(
                title = service,
                caption = stringResource(R.string.guide_step_turn_on, service),
                detailSwitchLabel = stringResource(R.string.guide_mock_use_service, service),
                target = Target.DetailSwitch,
            )
            val allow = Step(
                title = service,
                caption = stringResource(R.string.guide_step_allow),
                dialogTitle = stringResource(R.string.guide_mock_allow_question, service),
                target = Target.DialogAllow,
            )
            if (isSamsung) {
                listOf(
                    Step(
                        title = stringResource(R.string.guide_mock_accessibility_samsung),
                        caption = stringResource(R.string.guide_step_samsung_installed),
                        rows = listOf(MockRow(null), MockRow(stringResource(R.string.guide_mock_installed_apps)), MockRow(null)),
                        target = Target.Row(1),
                    ),
                    Step(
                        title = stringResource(R.string.guide_mock_installed_apps),
                        caption = stringResource(R.string.guide_step_tap_service, service),
                        rows = listOf(MockRow(null), MockRow(service), MockRow(null)),
                        target = Target.Row(1),
                    ),
                    turnOn,
                    allow,
                )
            } else {
                listOf(
                    Step(
                        title = stringResource(R.string.guide_mock_accessibility),
                        header = stringResource(R.string.guide_mock_downloaded_apps),
                        caption = stringResource(R.string.guide_step_find_service, service),
                        rows = listOf(MockRow(service), MockRow(null), MockRow(null), MockRow(null)),
                        target = Target.Row(0),
                    ),
                    turnOn,
                    allow,
                )
            }
        }
        GuideKind.ZenAccess -> listOf(
            Step(
                title = stringResource(R.string.guide_mock_zen_access),
                caption = stringResource(R.string.guide_step_zen_find, app),
                rows = listOf(MockRow(null), MockRow(app), MockRow(null)),
                target = Target.Row(1),
            ),
            Step(
                title = app,
                caption = stringResource(R.string.guide_step_turn_on_switch),
                detailSwitchLabel = stringResource(R.string.guide_mock_allow_zen),
                target = Target.DetailSwitch,
            ),
            Step(
                title = app,
                caption = stringResource(R.string.guide_step_allow),
                dialogTitle = stringResource(R.string.guide_mock_allow_question, app),
                target = Target.DialogAllow,
            ),
        )
        GuideKind.RestrictedSettings -> listOf(
            Step(
                title = stringResource(R.string.guide_mock_app_info),
                caption = stringResource(R.string.guide_step_restricted_menu),
                rows = listOf(MockRow(app), MockRow(null), MockRow(null)),
                showOverflow = true,
                target = Target.Overflow,
            ),
            Step(
                title = stringResource(R.string.guide_mock_app_info),
                caption = stringResource(R.string.guide_step_restricted_allow),
                rows = listOf(MockRow(app), MockRow(null), MockRow(null)),
                showOverflow = true,
                menuItem = stringResource(R.string.guide_mock_allow_restricted),
                target = Target.MenuItem,
            ),
        )
    }
}

@Composable
internal fun GuideCard(
    kind: GuideKind,
    isSamsung: Boolean,
    startedAtMs: Long,
    timeoutMs: Long,
    granted: Boolean,
) {
    val steps = stepsFor(kind, isSamsung)
    val shape = cardShape(kind)
    BoxWithConstraints(Modifier.fillMaxSize().background(CardBg), contentAlignment = Alignment.Center) {
        val scale = minOf(maxWidth / shape.canvasW, maxHeight / shape.canvasH)
        val base = LocalDensity.current
        // Scale the whole canvas by changing density: dp and sp grow together, and font scale is
        // fixed so a large system font cannot push the caption out of a window this small.
        CompositionLocalProvider(LocalDensity provides Density(base.density * scale, fontScale = 1f)) {
            Box(Modifier.requiredSize(shape.canvasW, shape.canvasH)) {
                if (granted) DoneState() else Walkthrough(steps, shape)
                TimeoutBar(startedAtMs, timeoutMs, Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

/** Thin bar along the top that drains until the card closes itself. */
@Composable
private fun TimeoutBar(startedAtMs: Long, timeoutMs: Long, modifier: Modifier) {
    var left by remember(startedAtMs) { mutableFloatStateOf(1f) }
    LaunchedEffect(startedAtMs) {
        while (left > 0f) {
            left = (1f - (SystemClock.elapsedRealtime() - startedAtMs).toFloat() / timeoutMs).coerceIn(0f, 1f)
            delay(250)
        }
    }
    Box(modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.08f))) {
        Box(Modifier.fillMaxWidth(left).height(3.dp).background(Sage))
    }
}

@Composable
private fun Walkthrough(steps: List<Step>, shape: CardShape) {
    val reduced = rememberReducedMotion()
    val total = steps.size * STEP_MS
    val t by rememberInfiniteTransition(label = "guide").animateFloat(
        initialValue = 0f,
        targetValue = total.toFloat(),
        animationSpec = infiniteRepeatable(tween(total, easing = LinearEasing)),
        label = "guideClock",
    )
    // Reduced motion: step through the pages with the finger resting on each target, no gliding.
    var reducedIndex by remember(steps) { mutableIntStateOf(0) }
    if (reduced) {
        LaunchedEffect(steps) {
            while (true) {
                delay(STEP_MS.toLong())
                reducedIndex = (reducedIndex + 1) % steps.size
            }
        }
    }
    val index = if (reduced) reducedIndex else floor(t / STEP_MS).toInt().coerceIn(0, steps.lastIndex)
    val local = if (reduced) PRESS_END + 1f else t - index * STEP_MS
    val step = steps[index]
    val tracker = remember { TargetTracker() }

    Column(Modifier.fillMaxSize().padding(top = 8.dp, start = 6.dp, end = 6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(shape.screenH)
                .clip(RoundedCornerShape(12.dp))
                .background(ScreenBg)
                .onGloballyPositioned { tracker.screenOrigin = it.positionInRoot() },
        ) {
            Crossfade(targetState = index, animationSpec = tween(200), label = "guideStep") { i ->
                MockScreen(steps[i], tapped = i == index && local >= PRESSED_AT, tracker = tracker, measure = i == index)
            }
            tracker.center?.let { Finger(it, local, start = DpOffset(shape.canvasW, shape.screenH + 20.dp)) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.Top) {
            Text(
                "${index + 1}/${steps.size}",
                color = Sage,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 1.dp, end = 6.dp),
            )
            Text(
                step.caption,
                color = CardInk,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                maxLines = shape.captionLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Finger timeline within a step: glide in, press, hold. */
private const val MOVE_END = 1_000f
private const val PRESSED_AT = 1_150f
private const val PRESS_END = 1_300f

@Composable
private fun MockScreen(step: Step, tapped: Boolean, tracker: TargetTracker, measure: Boolean) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().height(22.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("←", color = MockInk, fontSize = 10.sp)
                Spacer(Modifier.width(6.dp))
                Text(
                    step.title,
                    color = MockInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (step.showOverflow) {
                    Text(
                        "⋮",
                        color = MockInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp).target(tracker, measure && step.target == Target.Overflow),
                    )
                }
            }
            when {
                step.detailSwitchLabel != null -> DetailBody(step.detailSwitchLabel, on = tapped, tracker, measure)
                step.dialogTitle != null -> DialogBody(step.dialogTitle, tracker, measure)
                else -> ListBody(step, tracker, measure)
            }
        }
        if (step.menuItem != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                Box(
                    Modifier
                        .padding(top = 18.dp, end = 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(RowBg)
                        .border(0.5.dp, MockMuted.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .target(tracker, measure),
                ) {
                    Text(step.menuItem, color = MockInk, fontSize = 9.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ListBody(step: Step, tracker: TargetTracker, measure: Boolean) {
    val targetIndex = (step.target as? Target.Row)?.index ?: -1
    Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        if (step.header != null) {
            Text(
                step.header,
                color = SwitchOn,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
            )
        }
        step.rows.forEachIndexed { i, row ->
            // Rows that are not the target are faded, like the other apps in a real list.
            val focus = i == targetIndex || (targetIndex < 0 && row.label != null)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(25.dp)
                    .padding(vertical = 1.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(RowBg)
                    .alpha(if (focus) 1f else 0.38f)
                    .padding(horizontal = 7.dp)
                    .target(tracker, measure && i == targetIndex),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(13.dp).clip(CircleShape).background(if (row.label != null) Sage else MockMuted.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (row.label != null) Text("F", color = Color(0xFF193320), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(6.dp))
                if (row.label != null) {
                    Text(
                        row.label,
                        color = MockInk,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Box(Modifier.width(72.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(MockMuted.copy(alpha = 0.45f)))
                }
            }
        }
    }
}

@Composable
private fun DetailBody(label: String, on: Boolean, tracker: TargetTracker, measure: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(if (on) Color(0xFFD8E4D5) else RowBg)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = MockInk,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            MockSwitch(on, Modifier.target(tracker, measure))
        }
        Spacer(Modifier.height(8.dp))
        repeat(2) {
            Box(
                Modifier
                    .padding(vertical = 3.dp, horizontal = 6.dp)
                    .width(if (it == 0) 150.dp else 100.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MockMuted.copy(alpha = 0.3f)),
            )
        }
    }
}

@Composable
private fun DialogBody(title: String, tracker: TargetTracker, measure: Boolean) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width(170.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RowBg)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(title, color = MockInk, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            Box(Modifier.width(120.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(MockMuted.copy(alpha = 0.3f)))
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.guide_mock_deny), color = MockMuted, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 8.dp))
                Text(
                    stringResource(R.string.guide_mock_allow),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SwitchOn)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .target(tracker, measure),
                )
            }
        }
    }
}

@Composable
private fun MockSwitch(on: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier.size(26.dp, 15.dp).clip(RoundedCornerShape(8.dp)).background(if (on) SwitchOn else MockMuted.copy(alpha = 0.45f)),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.padding(2.dp).size(11.dp).clip(CircleShape).background(Color.White))
    }
}

/** Soft translucent dot that glides in from the lower right, taps the target, and rests there. */
@Composable
private fun Finger(target: Offset, local: Float, start: DpOffset) {
    val density = LocalDensity.current
    val size = 24.dp
    val (from, half) = with(density) { Offset(start.x.toPx(), start.y.toPx()) to (size / 2).toPx() }
    val move = FastOutSlowInEasing.transform((local / MOVE_END).coerceIn(0f, 1f))
    val pos = from + (target - from) * move
    val press = when {
        local < MOVE_END -> 1f
        local < PRESSED_AT -> 1f - 0.22f * ((local - MOVE_END) / (PRESSED_AT - MOVE_END))
        local < PRESS_END -> 0.78f + 0.22f * ((local - PRESSED_AT) / (PRESS_END - PRESSED_AT))
        else -> 1f
    }
    val fade = when {
        local < 200f -> local / 200f
        local > STEP_MS - 300f -> ((STEP_MS - local) / 300f).coerceIn(0f, 1f)
        else -> 1f
    }
    val offset = IntOffset((pos.x - half).roundToInt(), (pos.y - half).roundToInt())
    val ripple = ((local - PRESSED_AT) / 450f).coerceIn(0f, 1f)
    if (local >= PRESSED_AT && ripple < 1f) {
        Canvas(Modifier.offset { offset }.size(size)) {
            drawCircle(
                color = SwitchOn.copy(alpha = 0.7f * (1f - ripple)),
                radius = this.size.minDimension / 2 * (1f + ripple * 0.9f),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
    Box(
        Modifier
            .offset { offset }
            .size(size)
            .scale(press)
            .alpha(fade)
            .clip(CircleShape)
            .background(FingerFill)
            .border(2.dp, Color.White.copy(alpha = 0.95f), CircleShape),
    )
}

@Composable
private fun DoneState() {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(48.dp)) {
            drawCircle(Sage)
            val w = size.width
            val check = Path().apply {
                moveTo(w * 0.30f, w * 0.52f)
                lineTo(w * 0.44f, w * 0.66f)
                lineTo(w * 0.71f, w * 0.38f)
            }
            drawPath(check, Color(0xFF193320), style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.guide_done), color = CardInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text(stringResource(R.string.guide_done_hint), color = CardInkMuted, fontSize = 10.5.sp)
    }
}

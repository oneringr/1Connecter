package top.onering.easyconnecter.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.icu.util.Calendar
import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import top.onering.easyconnecter.MainActivity
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clockColor = Color(0xFF828282)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
private val dateFormat = DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.ROOT)
private val weekdayFormat = DateTimeFormatter.ofPattern("EEEE", Locale.SIMPLIFIED_CHINESE)
private const val DIGIT_HEIGHT = 100f
private val digitSegments = listOf("abcdef", "bc", "abged", "abgcd", "fgbc",
    "afgcd", "afgecd", "abc", "abcdefg", "abfgcd")

private val segmentShapes = mapOf(
    'a' to listOf(3f to 2f, 5f to 0f, 47f to 0f, 49f to 2f, 42f to 10f, 10f to 10f),
    'b' to listOf(43f to 10f, 50f to 3f, 52f to 5f, 52f to 47f, 50f to 49f, 43f to 41f),
    'c' to listOf(43f to 59f, 50f to 51f, 52f to 53f, 52f to 95f, 50f to 97f, 43f to 90f),
    'd' to listOf(10f to 90f, 42f to 90f, 49f to 98f, 47f to 100f, 5f to 100f, 3f to 98f),
    'e' to listOf(0f to 53f, 2f to 51f, 9f to 59f, 9f to 90f, 2f to 97f, 0f to 95f),
    'f' to listOf(0f to 5f, 2f to 3f, 9f to 10f, 9f to 41f, 2f to 49f, 0f to 47f),
    'g' to listOf(3f to 50f, 7f to 45f, 45f to 45f, 49f to 50f, 45f to 55f, 7f to 55f),
).mapValues { (_, points) ->
    Path().apply {
        moveTo(points.first().first, points.first().second)
        points.drop(1).forEach { (x, y) -> lineTo(x, y) }
        close()
    }
}

@Composable
internal fun ClockScreen(onExit: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val clock = produceState(ZonedDateTime.now(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = ZonedDateTime.now()
                delay(1_000L - System.currentTimeMillis().mod(1_000L))
            }
        }
    }
    val view = LocalView.current
    val activity = view.context as? Activity
    DisposableEffect(view, activity) {
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, view) }
        val previousBehavior = controller?.systemBarsBehavior
        val appActivity = activity as? MainActivity
        appActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        controller?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.apply {
                show(WindowInsetsCompat.Type.systemBars())
                if (previousBehavior != null) systemBarsBehavior = previousBehavior
            }
            appActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }
    BackHandler(onBack = onExit)

    val time by remember(clock) {
        derivedStateOf { clock.value.format(timeFormat) }
    }
    val calendarDay by remember(clock) {
        derivedStateOf { clock.value.toLocalDate() to clock.value.zone }
    }
    val (date, zone) = calendarDay
    val dateDigits = remember(date) { date.format(dateFormat) }
    val localDate = remember(date, zone) { "${date.format(weekdayFormat)}  ${lunarDate(clock.value)}" }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).testTag("clock_screen")
            .clickable(onClickLabel = "退出时钟", onClick = onExit)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val unit = minOf(maxWidth / 1920, maxHeight / 1080)
        Box(Modifier.size(unit * 1920, unit * 1080)) {
            Row(
                Modifier.align(Alignment.TopCenter).offset(y = unit * 165),
                horizontalArrangement = Arrangement.spacedBy(unit * 24),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(unit * 462, unit * 80).semantics { contentDescription = dateDigits }) {
                    scaleDigits(size.height / DIGIT_HEIGHT) {
                        var x = 0f
                        dateDigits.forEach { digit ->
                            drawDigit(digit, x, 0f)
                            x += if (digit == '-') 49f else 59f
                        }
                    }
                }
                BasicText(localDate, style = TextStyle(
                    color = clockColor,
                    fontSize = with(LocalDensity.current) { (unit * 78).toSp() },
                ), maxLines = 1, softWrap = false)
            }

            Canvas(Modifier.fillMaxSize().semantics { contentDescription = time }) {
                val ratio = size.width / 1920f
                scaleDigits(ratio * 5.25f) {
                    val x = 114f / 5.25f
                    val y = 350f / 5.25f
                    drawDigit(time[0], x, y)
                    drawDigit(time[1], x + 67f, y)
                    drawCircle(clockColor, 5.5f, Offset(168f, y + 24f))
                    drawCircle(clockColor, 5.5f, Offset(168f, y + 72f))
                    drawDigit(time[3], x + 172f, y)
                    drawDigit(time[4], x + 239f, y)
                }
            }
            ClockSeconds(clock, unit)
        }
    }
}

@Composable
private fun ClockSeconds(clock: State<ZonedDateTime>, unit: Dp) {
    Canvas(
        Modifier.offset(x = unit * 1700, y = unit * 692).size(unit * 135, unit * 122)
            .graphicsLayer()
            .semantics { contentDescription = "${clock.value.second} 秒" },
    ) {
        val seconds = clock.value.second
        scaleDigits(size.height / DIGIT_HEIGHT) {
            drawDigit('0' + seconds / 10, 0f, 0f)
            drawDigit('0' + seconds % 10, 71f / 1.22f, 0f)
        }
    }
}

private fun DrawScope.scaleDigits(factor: Float, block: DrawScope.() -> Unit) {
    withTransform({ scale(factor, factor, pivot = Offset.Zero) }, block)
}

private fun DrawScope.drawDigit(character: Char, x: Float, y: Float) = translate(x, y) {
    val segments = if (character == '-') "g" else digitSegments[character.digitToInt()]
    segments.forEach { drawPath(segmentShapes.getValue(it), clockColor) }
}

private fun lunarDate(time: ZonedDateTime): String {
    val calendar = ChineseCalendar(TimeZone.getTimeZone(time.zone.id)).apply {
        timeInMillis = time.toInstant().toEpochMilli()
    }
    val zodiac = "鼠牛虎兔龙蛇马羊猴鸡狗猪"[(calendar.get(Calendar.YEAR) - 1).mod(12)]
    val months = listOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "十一", "腊")
    val month = months[calendar.get(Calendar.MONTH)]
    val leap = if (calendar.get(Calendar.IS_LEAP_MONTH) == 1) "闰" else ""
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val numerals = "一二三四五六七八九十"
    val dayText = when (day) {
        in 1..10 -> "初${numerals[day - 1]}"
        in 11..19 -> "十${numerals[day - 11]}"
        20 -> "二十"
        in 21..29 -> "廿${numerals[day - 21]}"
        else -> "三十"
    }
    return "${zodiac}年$leap${month}月$dayText"
}

package com.azerostudio.kadan.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.focus.countdownLabel
import com.azerostudio.kadan.ui.theme.DashboardDeepOcean
import com.azerostudio.kadan.ui.theme.DashboardIce
import com.azerostudio.kadan.ui.theme.DashboardNav
import com.azerostudio.kadan.ui.theme.DashboardOcean
import com.azerostudio.kadan.ui.theme.LightDashboardColors
import com.azerostudio.kadan.ui.theme.KadanTheme

/*
 * FocusSessionScreen — Screen Utama Sesi Fokus Kadan.
 *
 *  - Pale blue dashboard background and glossy lightning focus mark
 *  - Status mimic bar with pulsing cyan dot and "KADAN SESSION", Silent indicator,
 *    and quick actions for Task List and Add Task
 *  - Central squircle timer module with exact vector stopwatch illustration
 *  - Category and urgency pills
 *  - Interactive Command Hub with Emergency dialer, gradient Start/Finish button,
 *    and 10m Snooze trigger
 *  - Minimalist gesture bar that opens the Task List sheet on tap/swipe
 */
@Composable
fun FocusSessionScreen(
    task: Task?,
    tasksCount: Int = 0,
    onOpenTaskList: () -> Unit = {},
    onOpenCapture: () -> Unit = {},
    remainingSeconds: Int = 0,
    sessionFinished: Boolean = false,
    quietModeActive: Boolean = false,
    onStartFocus: () -> Unit = {},
    onEndFocus: () -> Unit = {},
    onSnooze: (minutes: Int) -> Unit = {},
    onCompleteTask: (Task) -> Unit = {}
) {
    val focusFont = FontFamily(
        Font(R.font.jakarta_medium, FontWeight.Medium),
        Font(R.font.jakarta_bold, FontWeight.Bold),
        Font(R.font.jakarta_extra_bold, FontWeight.ExtraBold)
    )
    val ink = LightDashboardColors.ink
    val muted = LightDashboardColors.muted
    val accent = LightDashboardColors.accent
    val isSessionActive = remainingSeconds > 0
    val actionLabel = when {
        isSessionActive -> "Akhiri sesi"
        sessionFinished && task != null && !task.isDone -> "Tandai tugas selesai"
        sessionFinished -> "Tutup sesi"
        else -> "Mulai sesi fokus"
    }
    val canSnooze = !isSessionActive && !sessionFinished && task != null && !task.isDone

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val startInteraction = remember { MutableInteractionSource() }
    val isStartPressed by startInteraction.collectIsPressedAsState()
    val startScale by animateFloatAsState(if (isStartPressed) 0.96f else 1f, label = "startScale")

    val snoozeInteraction = remember { MutableInteractionSource() }
    val isSnoozePressed by snoozeInteraction.collectIsPressedAsState()
    val snoozeScale by animateFloatAsState(if (isSnoozePressed) 0.92f else 1f, label = "snoozeScale")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DashboardIce, LightDashboardColors.background, DashboardIce)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle Top System Status Bar Mimic
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Pulsing cyan dot + "KADAN SESSION"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(DashboardOcean.copy(alpha = pulseAlpha))
                    )
                    Text(
                        text = "KADAN SESSION",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = focusFont),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = ink
                    )
                }

                // Right: Silent status + Task List button + Add Task button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (quietModeActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .alpha(0.7f)
                                .padding(end = 4.dp)
                        ) {
                            SilentDndIcon(
                                modifier = Modifier.size(14.dp),
                                tint = muted
                            )
                            Text(
                                text = "Jangan Ganggu",
                                style = MaterialTheme.typography.labelSmall,
                                color = muted
                            )
                        }
                    }

                    // Button to open all tasks sheet
                    IconButton(
                        onClick = onOpenTaskList,
                        modifier = Modifier.size(36.dp)
                    ) {
                        BadgedBox(
                            badge = {
                                if (tasksCount > 0) {
                                    Badge(
                                        containerColor = DashboardOcean,
                                        contentColor = ink
                                    ) {
                                        Text("$tasksCount", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        ) {
                            TaskListIcon(
                                modifier = Modifier.size(20.dp),
                                tint = muted
                            )
                        }
                    }

                    // Button to quick-add task
                    IconButton(
                        onClick = onOpenCapture,
                        modifier = Modifier.size(36.dp)
                    ) {
                        AddPlusIcon(
                            modifier = Modifier.size(20.dp),
                            tint = DashboardOcean
                        )
                    }
                }
            }

            // Main focus content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                FocusBoltGraphic(
                    modifier = Modifier.padding(bottom = 24.dp).size(width = 142.dp, height = 205.dp)
                )

                // Category & Urgency Pill Badge
                val categoryName = task?.category ?: "Fokus mandiri"
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = LightDashboardColors.panel.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, DashboardIce.copy(alpha = 0.08f)),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Cyan glowing dot
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(DashboardOcean)
                        )

                        Text(
                            text = categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ink
                        )


                    }
                }

                // Task Title / Body
                val taskTitle = task?.title?.ifBlank { null }
                    ?: "Sesi tanpa tugas"
                Text(
                    text = taskTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = focusFont),
                    color = ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .padding(bottom = 22.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenTaskList
                        )
                )

                // Time / Schedule Pill Badge
                val timeRangeText = when {
                    isSessionActive -> "${countdownLabel(remainingSeconds)} tersisa"
                    sessionFinished -> "Aplikasi bisa dibuka lagi"
                    else -> "Pilih durasi fokus"
                }

                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = DashboardNav,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .widthIn(max = 330.dp)
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ScheduleIcon(
                            modifier = Modifier.size(30.dp),
                            tint = DashboardOcean
                        )
                        Text(
                            text = timeRangeText,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = focusFont),
                            fontSize = if (isSessionActive) 27.sp else 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = DashboardIce,
                            maxLines = 1
                        )
                    }
                }

                // Mode Status Pill Badge
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = DashboardOcean.copy(alpha = 0.11f),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LockIcon(
                            modifier = Modifier.size(18.dp),
                            tint = ink
                        )
                        Text(
                            text = if (quietModeActive) "Jangan Ganggu aktif" else "Aplikasi pilihan dijeda selama sesi",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = focusFont),
                            fontWeight = FontWeight.Bold,
                            color = ink
                        )
                    }
                }
            }

            // Primary session action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 342.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .scale(startScale)
                            .shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(percent = 50),
                                ambientColor = DashboardOcean,
                                spotColor = DashboardOcean
                            )
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                brush = Brush.linearGradient(listOf(DashboardOcean, DashboardDeepOcean))
                            )
                            .clickable(
                                interactionSource = startInteraction,
                                indication = null,
                                onClick = {
                                    when {
                                        isSessionActive -> onEndFocus()
                                        sessionFinished && task != null && !task.isDone -> onCompleteTask(task)
                                        sessionFinished -> onEndFocus()
                                        else -> onStartFocus()
                                    }
                                }
                            )
                            .semantics { contentDescription = actionLabel },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isSessionActive && !sessionFinished) {
                                PlayIcon(
                                    modifier = Modifier.size(22.dp),
                                    tint = DashboardIce
                                )
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                    color = DashboardIce
                                )
                            } else {
                                CheckIcon(
                                    modifier = Modifier.size(20.dp),
                                    tint = DashboardIce
                                )
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSessionActive) DashboardIce else DashboardIce
                                )
                            }
                        }
                    }

                    // Right: Snooze Button ("10m Tunda")
                    if (canSnooze) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .scale(snoozeScale)
                                .clip(CircleShape)
                                .background(LightDashboardColors.panel.copy(alpha = 0.65f))
                                .border(1.dp, DashboardIce.copy(alpha = 0.12f), CircleShape)
                                .clickable(
                                    interactionSource = snoozeInteraction,
                                    indication = null,
                                    onClick = { onSnooze(10) }
                                )
                                .semantics { contentDescription = "Tunda 10 Menit" },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "10m",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ink,
                                    lineHeight = 13.sp
                                )
                                Text(
                                    text = "TUNDA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = muted,
                                    lineHeight = 9.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Vector Illustrations & Icons (Exact replicas of design mockup)
// -------------------------------------------------------------

@Composable
fun FocusBoltGraphic(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.semantics { contentDescription = "Ikon fokus" }
    ) {
        val sx = size.width / 100f
        val sy = size.height / 150f
        fun x(value: Float) = value * sx
        fun y(value: Float) = value * sy

        val bolt = Path().apply {
            moveTo(x(57f), y(4f))
            cubicTo(x(63f), y(4f), x(69f), y(8f), x(67f), y(14f))
            lineTo(x(53f), y(56f))
            lineTo(x(71f), y(64f))
            cubicTo(x(80f), y(68f), x(82f), y(75f), x(77f), y(83f))
            lineTo(x(42f), y(143f))
            cubicTo(x(37f), y(152f), x(26f), y(148f), x(28f), y(138f))
            lineTo(x(38f), y(91f))
            lineTo(x(25f), y(85f))
            cubicTo(x(17f), y(81f), x(16f), y(75f), x(20f), y(67f))
            lineTo(x(45f), y(12f))
            cubicTo(x(48f), y(6f), x(52f), y(4f), x(57f), y(4f))
            close()
        }
        drawPath(bolt, color = DashboardNav)

        val face = Path().apply {
            moveTo(x(56f), y(10f))
            cubicTo(x(61f), y(10f), x(64f), y(12f), x(62f), y(17f))
            lineTo(x(47f), y(61f))
            lineTo(x(68f), y(70f))
            cubicTo(x(73f), y(72f), x(74f), y(75f), x(71f), y(80f))
            lineTo(x(39f), y(135f))
            lineTo(x(48f), y(85f))
            lineTo(x(29f), y(77f))
            lineTo(x(50f), y(15f))
            cubicTo(x(51f), y(12f), x(53f), y(10f), x(56f), y(10f))
            close()
        }
        drawPath(
            face,
            brush = Brush.linearGradient(
                colors = listOf(DashboardIce, DashboardOcean, DashboardDeepOcean),
                start = Offset(x(30f), y(8f)),
                end = Offset(x(70f), y(140f))
            )
        )

        val shine = Path().apply {
            moveTo(x(49f), y(17f))
            cubicTo(x(46f), y(29f), x(39f), y(44f), x(31f), y(61f))
        }
        drawPath(
            shine,
            color = DashboardIce.copy(alpha = 0.86f),
            style = Stroke(width = 4f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = DashboardIce,
            radius = 2.4f * sx,
            center = Offset(x(31f), y(68f))
        )
    }
}

@Composable
fun TaskListIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.8f.dp.toPx()
        // Line 1
        drawCircle(color = tint, radius = 1.5f * s, center = Offset(5f * s, 6.5f * s))
        drawLine(color = tint, start = Offset(9f * s, 6.5f * s), end = Offset(20f * s, 6.5f * s), strokeWidth = stroke, cap = StrokeCap.Round)
        // Line 2
        drawCircle(color = tint, radius = 1.5f * s, center = Offset(5f * s, 12f * s))
        drawLine(color = tint, start = Offset(9f * s, 12f * s), end = Offset(20f * s, 12f * s), strokeWidth = stroke, cap = StrokeCap.Round)
        // Line 3
        drawCircle(color = tint, radius = 1.5f * s, center = Offset(5f * s, 17.5f * s))
        drawLine(color = tint, start = Offset(9f * s, 17.5f * s), end = Offset(16f * s, 17.5f * s), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun AddPlusIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 2.2f.dp.toPx()
        drawLine(color = tint, start = Offset(12f * s, 4.5f * s), end = Offset(12f * s, 19.5f * s), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(4.5f * s, 12f * s), end = Offset(19.5f * s, 12f * s), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun PlayIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val path = Path().apply {
            moveTo(8.5f * s, 5f * s)
            lineTo(19f * s, 12f * s)
            lineTo(8.5f * s, 19f * s)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun CheckIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 2.4f.dp.toPx()
        val path = Path().apply {
            moveTo(5f * s, 12f * s)
            lineTo(10f * s, 17f * s)
            lineTo(19f * s, 7f * s)
        }
        drawPath(path = path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun LockIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.6f.dp.toPx()
        val shackle = Path().apply {
            moveTo(8f * s, 11f * s)
            lineTo(8f * s, 7.5f * s)
            cubicTo(8f * s, 5f * s, 16f * s, 5f * s, 16f * s, 7.5f * s)
            lineTo(16f * s, 11f * s)
        }
        drawPath(shackle, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
        drawRoundRect(
            color = tint,
            topLeft = Offset(6f * s, 11f * s),
            size = Size(12f * s, 9f * s),
            cornerRadius = CornerRadius(2.5f * s, 2.5f * s),
            style = Stroke(width = stroke)
        )
    }
}

@Composable
fun SilentDndIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.6f.dp.toPx()
        drawCircle(
            color = tint,
            radius = 8f * s,
            center = Offset(12f * s, 12f * s),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(8f * s, 12f * s),
            end = Offset(16f * s, 12f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun PriorityHighIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 2f.dp.toPx()
        drawLine(
            color = tint,
            start = Offset(12f * s, 5.5f * s),
            end = Offset(12f * s, 13.5f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = tint,
            radius = 1.3f * s,
            center = Offset(12f * s, 17f * s)
        )
    }
}

@Composable
fun ScheduleIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.6f.dp.toPx()
        drawCircle(
            color = tint,
            radius = 8f * s,
            center = Offset(12f * s, 12f * s),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(12f * s, 7f * s),
            end = Offset(12f * s, 12f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(12f * s, 12f * s),
            end = Offset(15.5f * s, 14f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Preview
@Composable
fun FocusSessionPreview() {
    KadanTheme(darkTheme = true) {
        FocusSessionScreen(
            task = Task(
                id = 1,
                title = "Review draft kontrak klien baru",
                category = "Kerja",
                dueDate = 20000,
                dueTimeMinutes = 9 * 60
            )
        )
    }
}

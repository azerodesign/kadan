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
import androidx.compose.foundation.layout.width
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
import com.azerostudio.kadan.ui.theme.DashboardOcean
import com.azerostudio.kadan.ui.theme.LightDashboardColors
import com.azerostudio.kadan.ui.theme.KadanTheme

/*
 * FocusSessionScreen — Screen Utama Sesi Fokus Kadan.
 *
 * Implements the dark cyber-minimalist UI directly from kadan_ui_design.html:
 *  - Ambient cyan radial glow overlay on deep dark background (#070A10)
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
    onEmergencyCall: () -> Unit = {},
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

    val emergencyInteraction = remember { MutableInteractionSource() }
    val isEmergencyPressed by emergencyInteraction.collectIsPressedAsState()
    val emergencyScale by animateFloatAsState(if (isEmergencyPressed) 0.92f else 1f, label = "emergencyScale")

    val snoozeInteraction = remember { MutableInteractionSource() }
    val isSnoozePressed by snoozeInteraction.collectIsPressedAsState()
    val snoozeScale by animateFloatAsState(if (isSnoozePressed) 0.92f else 1f, label = "snoozeScale")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightDashboardColors.background)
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
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = focusFont),
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = muted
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

            // Central Distraction-Free Focus Graphic & Content Module
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DashboardOcean,
                    contentColor = DashboardIce,
                    modifier = Modifier.padding(bottom = 20.dp)
                ) {
                    FocusTimerGraphic(
                        modifier = Modifier.padding(22.dp).size(42.dp),
                        tint = DashboardIce
                    )
                }

                // Category & Urgency Pill Badge
                val categoryName = task?.category ?: "Fokus mandiri"
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = LightDashboardColors.panel,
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

                // Headline Title
                Text(
                    text = when {
                        isSessionActive -> "Sesi Fokus Berjalan"
                        sessionFinished -> "Sesi Fokus Selesai"
                        else -> "Waktunya Fokus"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = DashboardIce,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                // Task Title / Body
                val taskTitle = task?.title?.ifBlank { null }
                    ?: "Sesi tanpa tugas"
                Text(
                    text = taskTitle,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = focusFont),
                    color = muted,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .padding(bottom = 20.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenTaskList
                        )
                )

                // Time / Schedule Pill Badge
                val timeRangeText = when {
                    isSessionActive -> "${countdownLabel(remainingSeconds)} tersisa"
                    sessionFinished -> "Aplikasi pilihan bisa dibuka lagi"
                    else -> "Pilih 10, 20, atau 30 menit"
                }

                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = ink.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, DashboardIce.copy(alpha = 0.12f)),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScheduleIcon(
                            modifier = Modifier.size(16.dp),
                            tint = DashboardOcean
                        )
                        Text(
                            text = timeRangeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = focusFont),
                            fontWeight = FontWeight.Medium,
                            color = ink
                        )
                    }
                }

                // Mode Status Pill Badge
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = ink.copy(alpha = 0.5f),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LockIcon(
                            modifier = Modifier.size(12.dp),
                            tint = muted
                        )
                        Text(
                            text = if (quietModeActive) "Jangan Ganggu aktif" else "Aplikasi pilihan dijeda selama sesi",
                            style = MaterialTheme.typography.labelSmall,
                            color = muted.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Bottom Floating Interactive Command Hub
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Action Triggers Row (max width 342.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 342.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Emergency Phone Button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .scale(emergencyScale)
                            .clip(CircleShape)
                            .background(LightDashboardColors.panel.copy(alpha = 0.65f))
                            .border(1.dp, DashboardIce.copy(alpha = 0.12f), CircleShape)
                            .clickable(
                                interactionSource = emergencyInteraction,
                                indication = null,
                                onClick = onEmergencyCall
                            )
                            .semantics { contentDescription = "Panggilan Darurat" },
                        contentAlignment = Alignment.Center
                    ) {
                        PhoneIcon(
                            modifier = Modifier.size(20.dp),
                            tint = muted
                        )
                    }

                    // Center: Primary Action Button ("Mulai Sesi Fokus" or "Selesaikan Tugas")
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
                                    tint = ink
                                )
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                    color = ink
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
                    } else {
                        Box(Modifier.size(48.dp))
                    }
                }

                // Minimalist Android Gesture Line Indicator (Tap to open Task List)
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 2.dp)
                        .width(128.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(LightDashboardColors.divider.copy(alpha = 0.5f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenTaskList
                        )
                        .semantics { contentDescription = "Buka Daftar Tugas" }
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Vector Illustrations & Icons (Exact replicas of design mockup)
// -------------------------------------------------------------

@Composable
fun FocusTimerGraphic(
    modifier: Modifier = Modifier,
    tint: Color = DashboardIce
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.8f.dp.toPx()

        // Dial circle at (12, 13) radius 8
        drawCircle(
            color = tint,
            radius = 8f * s,
            center = Offset(12f * s, 13f * s),
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Hands: (12, 9) -> (12, 13) -> (14.5, 15)
        val hands = Path().apply {
            moveTo(12f * s, 9f * s)
            lineTo(12f * s, 13f * s)
            lineTo(14.5f * s, 15f * s)
        }
        drawPath(
            path = hands,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Top button bar: (10, 2) to (14, 2)
        drawLine(
            color = tint,
            start = Offset(10f * s, 2f * s),
            end = Offset(14f * s, 2f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Top stem: (12, 2) to (12, 5)
        drawLine(
            color = tint,
            start = Offset(12f * s, 2f * s),
            end = Offset(12f * s, 5f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Top-right side pusher: (19.5, 7.5) to (21, 6)
        drawLine(
            color = tint,
            start = Offset(19.5f * s, 7.5f * s),
            end = Offset(21f * s, 6f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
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
fun PhoneIcon(
    modifier: Modifier = Modifier,
    tint: Color = LightDashboardColors.muted
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.8f.dp.toPx()
        val path = Path().apply {
            moveTo(6.5f * s, 4f * s)
            cubicTo(6.5f * s, 3f * s, 7.5f * s, 2.5f * s, 8.5f * s, 3f * s)
            lineTo(10.2f * s, 5.2f * s)
            cubicTo(10.8f * s, 6f * s, 10.6f * s, 7f * s, 9.8f * s, 7.6f * s)
            lineTo(8.9f * s, 8.3f * s)
            cubicTo(9.7f * s, 10.8f * s, 11.7f * s, 12.8f * s, 14.2f * s, 13.6f * s)
            lineTo(14.9f * s, 12.7f * s)
            cubicTo(15.5f * s, 11.9f * s, 16.5f * s, 11.7f * s, 17.3f * s, 12.3f * s)
            lineTo(19.5f * s, 14f * s)
            cubicTo(20f * s, 15f * s, 19.5f * s, 16f * s, 18.5f * s, 16.5f * s)
            cubicTo(15.5f * s, 18.5f * s, 11f * s, 17.5f * s, 7.5f * s, 14f * s)
            cubicTo(4f * s, 10.5f * s, 3f * s, 6f * s, 5f * s, 3f * s)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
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

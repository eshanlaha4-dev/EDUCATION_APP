package com.example.myapplication

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardVoice
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProjectReportApp() {
    NextgenUniversityApp()
}

@Composable
fun NextgenUniversityApp() {
    var searchOpen by remember { mutableStateOf(false) }
    var admissionOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var introVisible by remember { mutableStateOf(false) }
    val introProgress by animateFloatAsState(
        targetValue = if (introVisible) 1f else 0f,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "introProgress"
    )
    val transition = rememberInfiniteTransition(label = "ambient")
    val floatA by transition.animateFloat(
        initialValue = -10f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatA"
    )
    val floatB by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatB"
    )
    val videoLoop by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "videoLoop"
    )

    LaunchedEffect(Unit) {
        introVisible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NextgenColors.Night)
    ) {
        CinematicBackground(floatA = floatA, floatB = floatB, videoLoop = videoLoop)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .blur(if (searchOpen) 8.dp else 0.dp)
                .graphicsLayer {
                    alpha = 0.84f + introProgress * 0.16f
                    scaleX = 0.985f + introProgress * 0.015f
                    scaleY = 0.985f + introProgress * 0.015f
                },
            contentPadding = PaddingValues(bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(34.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    PremiumNavbar(onSearchClick = { searchOpen = true })
                    HeroSection(
                        floatA = floatA,
                        floatB = floatB,
                        videoLoop = videoLoop,
                        introProgress = introProgress,
                        onApplyClick = { admissionOpen = true }
                    )
                }
            }
            item { StatsSection() }
            item { AdmissionsCtaSection() }
            item { CoursesSection() }
            item { FacultySection() }
            item { TestimonialsSection() }
            item { EventsSection() }
            item { PremiumFooter() }
        }

        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260)),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160))
        ) {
            SearchOverlay(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onClose = { searchOpen = false }
            )
        }

        AnimatedVisibility(
            visible = admissionOpen,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260)),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160))
        ) {
            AdmissionPopup(onClose = { admissionOpen = false })
        }
    }
}

@Composable
private fun CinematicBackground(floatA: Float, floatB: Float, videoLoop: Float) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF030712), Color(0xFF06111F), Color(0xFF020308))
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(360.dp)
                .offset(x = (-130).dp, y = (30 + floatA).dp)
                .blur(80.dp)
                .background(Color(0x55F6C84C), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(320.dp)
                .align(Alignment.TopEnd)
                .offset(x = 120.dp, y = (170 - floatA).dp)
                .blur(90.dp)
                .background(Color(0x5536D6FF), CircleShape)
        )
        Canvas(modifier = Modifier.matchParentSize().alpha(0.28f)) {
            val step = 34.dp.toPx()
            var x = -step
            while (x < size.width + step) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x + size.height * 0.28f, size.height), 1f)
                x += step
            }
            repeat(56) { index ->
                val px = (index * 83f + videoLoop * size.width * 0.22f + floatB * 35f) % size.width
                val py = (index * 149f + videoLoop * size.height * 0.14f + floatB * 70f) % size.height
                drawCircle(
                    Color(0xFFFFD86B).copy(alpha = if (index % 4 == 0) 0.42f else 0.23f),
                    radius = if (index % 3 == 0) 3.2f else 1.7f,
                    center = Offset(px, py)
                )
            }
            repeat(5) { index ->
                val base = ((videoLoop + index * 0.18f) % 1f)
                val start = Offset(size.width * (base - 0.18f), size.height * (0.12f + index * 0.16f))
                val end = Offset(start.x + size.width * 0.42f, start.y + size.height * 0.10f)
                drawLine(Color(0xFFFFD86B).copy(alpha = 0.16f), start, end, 8f)
                drawLine(Color.White.copy(alpha = 0.10f), start + Offset(20f, -14f), end + Offset(20f, -14f), 2f)
            }
        }
    }
}

@Composable
private fun PremiumNavbar(onSearchClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(28.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x66F8C44F), spotColor = Color(0x55F8C44F))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(Brush.radialGradient(listOf(NextgenColors.Gold, Color(0xFFE78A1D))), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.School, contentDescription = null, tint = Color(0xFF080B12))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("NEXTGEN", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp, letterSpacing = 1.sp)
                Text("UNIVERSITY", color = NextgenColors.Gold, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 2.sp)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                listOf("Courses", "Faculty", "Events").forEach {
                    Text(it, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .size(42.dp)
                    .background(Color(0x1AF8C44F), CircleShape)
                    .border(1.dp, Color(0x88F8C44F), CircleShape)
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = NextgenColors.Gold)
            }
        }
    }
}

@Composable
private fun HeroSection(
    floatA: Float,
    floatB: Float,
    videoLoop: Float,
    introProgress: Float,
    onApplyClick: () -> Unit
) {
    var pointerOffset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 620.dp)
            .clip(RoundedCornerShape(30.dp))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(30.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        pointerOffset = event.changes.firstOrNull()?.position ?: pointerOffset
                    }
                }
            }
            .graphicsLayer {
                alpha = introProgress
                translationY = (1f - introProgress) * 28f
            }
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF09111E), Color(0xFF14213B), Color(0xFF070910)),
                    tileMode = TileMode.Clamp
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.nextgen_campus),
            contentDescription = null,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = 0.34f
                    scaleX = 1.05f
                    scaleY = 1.05f
                    translationX = (pointerOffset.x - 420f) * 0.010f
                    translationY = (pointerOffset.y - 320f) * 0.008f
                },
            contentScale = ContentScale.Crop
        )
        HeroVideoBackdrop(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    translationX = (pointerOffset.x - 420f) * 0.018f
                    translationY = (pointerOffset.y - 320f) * 0.014f
                },
            floatB = floatB,
            videoLoop = videoLoop
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x6602040A), Color(0x3302040A), Color(0xEE02040A))
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(220.dp)
                .offset(x = (20 + floatA).dp, y = (34 - floatA * 0.4f).dp)
                .blur(46.dp)
                .background(Color(0x44F8C44F), CircleShape)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            GlassPill(icon = Icons.Default.AutoAwesome, text = "AI-native global campus")
            Text(
                text = "WELCOME TO\nNEXTGEN UNIVERSITY",
                color = Color.White,
                fontSize = 46.sp,
                lineHeight = 49.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Empowering Future Leaders Through Innovation & Excellence",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 18.sp,
                lineHeight = 27.sp,
                modifier = Modifier.fillMaxWidth(0.94f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onApplyClick,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NextgenColors.Gold, contentColor = Color(0xFF090B12)),
                    modifier = Modifier.height(54.dp)
                ) {
                    Text("Apply Now", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = {},
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Film")
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val cards = listOf(
                FeatureCard("AI Powered Learning", "Adaptive labs and tutors", Icons.Default.Psychology),
                FeatureCard("Future Ready Curriculum", "Built for 2030 careers", Icons.Default.Timeline),
                FeatureCard("Global Certification", "Industry-backed credentials", Icons.Default.WorkspacePremium),
                FeatureCard("98% Placement Rate", "Elite hiring network", Icons.Default.Shield)
            )
            cards.chunked(2).forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEachIndexed { index, card ->
                        FloatingInfoCard(
                            card = card,
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    translationY = if ((index + rowIndex) % 2 == 0) floatA else -floatA * 0.6f
                                    rotationZ = if ((index + rowIndex) % 2 == 0) 0.6f else -0.5f
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroVideoBackdrop(modifier: Modifier, floatB: Float, videoLoop: Float) {
    Canvas(modifier = modifier) {
        val gold = Color(0xFFFFD86B)
        val cyan = Color(0xFF7DE3FF)
        val purple = Color(0xFF8E7CFF)

        drawCircle(
            Color(0xFF101827).copy(alpha = 0.72f),
            radius = size.minDimension * 0.70f,
            center = Offset(size.width * 0.52f, size.height * 0.44f)
        )
        drawCircle(
            gold.copy(alpha = 0.12f + floatB * 0.04f),
            radius = size.minDimension * (0.38f + floatB * 0.04f),
            center = Offset(size.width * (0.82f - floatB * 0.04f), size.height * (0.18f + floatB * 0.03f))
        )
        drawCircle(
            cyan.copy(alpha = 0.10f),
            radius = size.minDimension * 0.42f,
            center = Offset(size.width * (0.14f + floatB * 0.03f), size.height * 0.30f)
        )
        drawCircle(
            purple.copy(alpha = 0.07f),
            radius = size.minDimension * 0.34f,
            center = Offset(size.width * 0.46f, size.height * (0.62f - floatB * 0.03f))
        )

        repeat(5) { ring ->
            val progress = (videoLoop + ring * 0.13f) % 1f
            val center = Offset(
                size.width * (0.55f + kotlin.math.cos((progress * 6.28318f).toDouble()).toFloat() * 0.05f),
                size.height * (0.42f + kotlin.math.sin((progress * 6.28318f).toDouble()).toFloat() * 0.035f)
            )
            val radiusX = size.width * (0.16f + ring * 0.045f)
            val radiusY = size.height * (0.065f + ring * 0.02f)
            repeat(42) { pointIndex ->
                val angle = (pointIndex / 42f) * 6.28318f + progress * 0.38f
                val point = Offset(
                    center.x + kotlin.math.cos(angle.toDouble()).toFloat() * radiusX,
                    center.y + kotlin.math.sin(angle.toDouble()).toFloat() * radiusY
                )
                if (pointIndex % 5 == 0) {
                    drawCircle(
                        if (ring % 2 == 0) gold.copy(alpha = 0.20f) else cyan.copy(alpha = 0.16f),
                        radius = 1.8f,
                        center = point
                    )
                }
            }
        }

        drawCircle(
            gold.copy(alpha = 0.20f + floatB * 0.08f),
            radius = size.minDimension * (0.26f + floatB * 0.035f),
            center = Offset(size.width * (0.74f + floatB * 0.03f), size.height * 0.22f)
        )
        drawCircle(
            Color(0xFF35D4FF).copy(alpha = 0.12f),
            radius = size.minDimension * 0.34f,
            center = Offset(size.width * 0.22f, size.height * (0.24f + floatB * 0.06f))
        )
        val path = Path().apply {
            moveTo(0f, size.height * 0.72f)
            lineTo(size.width * 0.10f, size.height * 0.56f)
            lineTo(size.width * 0.18f, size.height * 0.64f)
            lineTo(size.width * 0.30f, size.height * 0.44f)
            lineTo(size.width * 0.43f, size.height * 0.62f)
            lineTo(size.width * 0.58f, size.height * 0.38f)
            lineTo(size.width * 0.74f, size.height * 0.58f)
            lineTo(size.width, size.height * 0.44f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(Color(0xFF243B63).copy(alpha = 0.82f), Color(0xFF05070B))))

        repeat(10) { index ->
            val progress = (videoLoop * 0.72f + index * 0.091f) % 1f
            val x = size.width * (0.02f + progress * 1.06f)
            val y = size.height * (0.18f + (index % 5) * 0.11f)
            val start = Offset(x - size.width * 0.16f, y - size.height * 0.035f)
            val end = Offset(x + size.width * 0.16f, y + size.height * 0.035f)
            drawLine(
                gold.copy(alpha = if (index % 3 == 0) 0.18f else 0.10f),
                start,
                end,
                if (index % 3 == 0) 4.2f else 2.2f
            )
        }

        repeat(9) { index ->
            val phase = (videoLoop + index * 0.11f) % 1f
            val cx = size.width * (0.12f + (index % 3) * 0.31f + kotlin.math.sin((phase * 6.28318f).toDouble()).toFloat() * 0.018f)
            val cy = size.height * (0.16f + (index / 3) * 0.17f + kotlin.math.cos((phase * 6.28318f).toDouble()).toFloat() * 0.014f)
            val side = size.minDimension * (0.026f + (index % 2) * 0.012f)
            val shape = Path().apply {
                moveTo(cx, cy - side)
                lineTo(cx + side, cy)
                lineTo(cx, cy + side)
                lineTo(cx - side, cy)
                close()
            }
            drawPath(shape, Color.White.copy(alpha = 0.035f))
            drawPath(shape, if (index % 2 == 0) gold.copy(alpha = 0.12f) else cyan.copy(alpha = 0.10f))
        }

        repeat(9) { index ->
            val y = size.height * (0.25f + index * 0.048f) + floatB * 18f
            drawLine(gold.copy(alpha = 0.18f), Offset(size.width * 0.08f, y), Offset(size.width * 0.94f, y - 64f), 2.4f)
            drawLine(Color.White.copy(alpha = 0.08f), Offset(size.width * 0.10f, y + 18f), Offset(size.width * 0.82f, y - 34f), 1.2f)
        }

        repeat(7) { index ->
            val progress = (videoLoop + index * 0.145f) % 1f
            val x = size.width * progress
            val y = size.height * (0.14f + index * 0.09f)
            drawLine(
                gold.copy(alpha = 0.22f),
                Offset(x - size.width * 0.22f, y),
                Offset(x + size.width * 0.18f, y + size.height * 0.08f),
                6f
            )
            drawLine(
                Color.White.copy(alpha = 0.12f),
                Offset(x - size.width * 0.18f, y - 16f),
                Offset(x + size.width * 0.16f, y + size.height * 0.06f - 16f),
                1.4f
            )
        }

        repeat(18) { index ->
            val orbit = (videoLoop + index * 0.055f) % 1f
            val center = Offset(size.width * 0.55f, size.height * 0.42f)
            val radiusX = size.width * (0.12f + (index % 4) * 0.025f)
            val radiusY = size.height * (0.07f + (index % 3) * 0.022f)
            val angle = orbit * 6.28318f
            val point = Offset(
                center.x + kotlin.math.cos(angle.toDouble()).toFloat() * radiusX,
                center.y + kotlin.math.sin(angle.toDouble()).toFloat() * radiusY
            )
            drawCircle(
                if (index % 3 == 0) gold.copy(alpha = 0.42f) else Color(0xFF7DE3FF).copy(alpha = 0.26f),
                radius = if (index % 3 == 0) 4.4f else 2.4f,
                center = point
            )
        }

        repeat(6) { index ->
            val left = size.width * (0.17f + index * 0.12f)
            val top = size.height * (0.47f - (index % 3) * 0.055f)
            val tower = Path().apply {
                moveTo(left, size.height * 0.78f)
                lineTo(left + size.width * 0.035f, top)
                lineTo(left + size.width * 0.07f, size.height * 0.78f)
                close()
            }
            drawPath(tower, Color(0xFF0B1324).copy(alpha = 0.78f))
            drawLine(gold.copy(alpha = 0.18f), Offset(left + size.width * 0.035f, top), Offset(left + size.width * 0.035f, size.height * 0.78f), 2f)
        }

        repeat(70) { index ->
            val drift = (videoLoop * 0.18f + index * 0.017f) % 1f
            val px = (size.width * ((index * 0.137f + drift) % 1f))
            val py = (size.height * ((index * 0.211f + drift * 0.38f) % 1f))
            drawCircle(
                when {
                    index % 7 == 0 -> gold.copy(alpha = 0.22f)
                    index % 5 == 0 -> cyan.copy(alpha = 0.14f)
                    else -> Color.White.copy(alpha = 0.08f)
                },
                radius = if (index % 7 == 0) 2.6f else 1.3f,
                center = Offset(px, py)
            )
        }
    }
}

@Composable
private fun StatsSection() {
    PremiumSection(title = "Institutional Signal", subtitle = "A world-class operating system for modern higher education.") {
        ResponsiveGrid(
            items = listOf(
                StatItem("42K+", "active learners", Icons.Default.Groups),
                StatItem("120+", "global partners", Icons.Default.Language),
                StatItem("98%", "placement rate", Icons.Default.WorkspacePremium),
                StatItem("4.9", "student rating", Icons.Default.Star)
            )
        )
    }
}

@Composable
private fun AdmissionsCtaSection() {
    var applicantName by remember { mutableStateOf("") }
    var applicantEmail by remember { mutableStateOf("") }
    var selectedProgram by remember { mutableStateOf("AI Engineering") }
    var submitted by remember { mutableStateOf(false) }
    val canSubmit = applicantName.isNotBlank() && applicantEmail.contains("@")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF101827), Color(0xFF171108), Color(0xFF07111D))
                )
            )
            .border(1.dp, Color(0x55F8C44F), RoundedCornerShape(28.dp))
            .padding(20.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize().alpha(0.22f)) {
            repeat(7) { index ->
                val y = size.height * (index + 1) / 8f
                drawLine(
                    Color(0xFFFFD86B).copy(alpha = 0.24f),
                    Offset(0f, y),
                    Offset(size.width, y - size.height * 0.18f),
                    2f
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassPill(icon = Icons.Default.WorkspacePremium, text = "Applications Open 2026")
            Text(
                text = "Join the next elite cohort of builders, researchers and future leaders.",
                color = Color.White,
                fontSize = 24.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Scholarships, global certification tracks and placement accelerator access are available for early applicants.",
                color = NextgenColors.Muted,
                fontSize = 14.sp,
                lineHeight = 22.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("AI Engineering", "Cyber Defense", "Product Design", "Software Systems").forEach { program ->
                    val selected = selectedProgram == program
                    Surface(
                        modifier = Modifier.clickable { selectedProgram = program },
                        shape = RoundedCornerShape(50),
                        color = if (selected) NextgenColors.Gold else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (selected) NextgenColors.Gold else Color.White.copy(alpha = 0.14f))
                    ) {
                        Text(
                            text = program,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            color = if (selected) Color(0xFF090B12) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AdmissionField(
                    value = applicantName,
                    onValueChange = {
                        applicantName = it
                        submitted = false
                    },
                    placeholder = "Student name",
                    icon = Icons.Default.School
                )
                AdmissionField(
                    value = applicantEmail,
                    onValueChange = {
                        applicantEmail = it
                        submitted = false
                    },
                    placeholder = "Email address",
                    icon = Icons.Default.Mail
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdmissionMiniStat("Scholarship", "up to 70%", Modifier.weight(1f))
                AdmissionMiniStat("Review", "24 hrs", Modifier.weight(1f))
                AdmissionMiniStat("Mode", "Hybrid", Modifier.weight(1f))
            }

            Button(
                onClick = { submitted = true },
                enabled = canSubmit,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NextgenColors.Gold,
                    contentColor = Color(0xFF090B12),
                    disabledContainerColor = Color.White.copy(alpha = 0.12f),
                    disabledContentColor = Color.White.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (submitted) "Application Interest Saved" else "Submit Admission Interest", fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            if (submitted) {
                GlassCard(padding = 14.dp) {
                    Text("Admission preview", color = NextgenColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$applicantName, your interest for $selectedProgram has been recorded. Our admissions team will contact you at $applicantEmail.",
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AdmissionPopup(onClose: () -> Unit) {
    var applicantName by remember { mutableStateOf("") }
    var applicantEmail by remember { mutableStateOf("") }
    var selectedProgram by remember { mutableStateOf("AI Engineering") }
    var submitted by remember { mutableStateOf(false) }
    val canSubmit = applicantName.isNotBlank() && applicantEmail.contains("@")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD902040A))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xF20B1220))
                .border(1.dp, Color(0xAAF8C44F), RoundedCornerShape(30.dp))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Admission 2026", color = NextgenColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Start your NEXTGEN journey", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close admission form", tint = Color.White)
                }
            }

            Text(
                "Choose a program, enter your details, and submit your admission interest.",
                color = NextgenColors.Muted,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("AI Engineering", "Cyber Defense", "Product Design", "Software Systems").forEach { program ->
                    val selected = selectedProgram == program
                    Surface(
                        modifier = Modifier.clickable {
                            selectedProgram = program
                            submitted = false
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) NextgenColors.Gold else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (selected) NextgenColors.Gold else Color.White.copy(alpha = 0.14f))
                    ) {
                        Text(
                            text = program,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            color = if (selected) Color(0xFF090B12) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            AdmissionField(
                value = applicantName,
                onValueChange = {
                    applicantName = it
                    submitted = false
                },
                placeholder = "Student name",
                icon = Icons.Default.School
            )
            AdmissionField(
                value = applicantEmail,
                onValueChange = {
                    applicantEmail = it
                    submitted = false
                },
                placeholder = "Email address",
                icon = Icons.Default.Mail
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdmissionMiniStat("Scholarship", "up to 70%", Modifier.weight(1f))
                AdmissionMiniStat("Review", "24 hrs", Modifier.weight(1f))
                AdmissionMiniStat("Mode", "Hybrid", Modifier.weight(1f))
            }

            Button(
                onClick = { submitted = true },
                enabled = canSubmit,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NextgenColors.Gold,
                    contentColor = Color(0xFF090B12),
                    disabledContainerColor = Color.White.copy(alpha = 0.12f),
                    disabledContentColor = Color.White.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (submitted) "Interest Submitted" else "Submit Admission Interest", fontWeight = FontWeight.Bold)
            }

            if (submitted) {
                GlassCard(padding = 14.dp) {
                    Text("Done", color = NextgenColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "$applicantName, your interest for $selectedProgram is saved. We will contact you at $applicantEmail.",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AdmissionField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        leadingIcon = { Icon(icon, contentDescription = null, tint = NextgenColors.Gold) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = NextgenColors.Gold,
            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
            focusedContainerColor = Color.White.copy(alpha = 0.06f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
            focusedPlaceholderColor = NextgenColors.Muted,
            unfocusedPlaceholderColor = NextgenColors.Muted
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AdmissionMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, color = NextgenColors.Muted, fontSize = 10.sp, maxLines = 1)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun ResponsiveGrid(items: List<StatItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { stat ->
                    GlassStatCard(stat, Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CoursesSection() {
    PremiumSection(title = "Signature Programs", subtitle = "Premium tracks engineered for high-agency students.") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(horizontal = 18.dp)) {
            items(courseCards()) { course ->
                CourseCard(course)
            }
        }
    }
}

@Composable
private fun FacultySection() {
    PremiumSection(title = "Elite Faculty", subtitle = "Researchers, founders and industry mentors in one learning loop.") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            facultyCards().forEach { faculty ->
                FacultyCard(faculty)
            }
        }
    }
}

@Composable
private fun TestimonialsSection() {
    PremiumSection(title = "Student Signal", subtitle = "Learning outcomes with cinematic confidence.") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(horizontal = 18.dp)) {
            items(testimonials()) { item ->
                GlassCard(modifier = Modifier.width(290.dp)) {
                    Text("“", color = NextgenColors.Gold, fontSize = 44.sp, fontWeight = FontWeight.Black)
                    Text(item.quote, color = Color.White.copy(alpha = 0.86f), fontSize = 15.sp, lineHeight = 23.sp)
                    Spacer(Modifier.height(16.dp))
                    Text(item.name, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(item.role, color = NextgenColors.Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun EventsSection() {
    PremiumSection(title = "Live Campus Timeline", subtitle = "A curated stream of summits, labs and placement experiences.") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            events().forEach { event ->
                GlassCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .background(Color(0x1AF8C44F), RoundedCornerShape(16.dp))
                                .border(1.dp, Color(0x55F8C44F), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(event.date, color = NextgenColors.Gold, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, lineHeight = 16.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(event.meta, color = NextgenColors.Muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Default.Event, contentDescription = null, tint = NextgenColors.Gold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("NEXTGEN UNIVERSITY", color = Color.White, fontWeight = FontWeight.Black, fontSize = 21.sp)
        Text("Build your future inside a premium AI-native academic ecosystem.", color = NextgenColors.Muted, lineHeight = 22.sp)
        OutlinedTextField(
            value = "",
            onValueChange = {},
            placeholder = { Text("Join the admissions waitlist") },
            trailingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = NextgenColors.Gold) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = NextgenColors.Gold,
                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                focusedPlaceholderColor = NextgenColors.Muted,
                unfocusedPlaceholderColor = NextgenColors.Muted
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(Icons.Default.Language, Icons.Default.Star, Icons.Default.Shield).forEach {
                Icon(it, contentDescription = null, tint = NextgenColors.Gold)
            }
        }
    }
}

@Composable
private fun PremiumSection(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = NextgenColors.Muted, fontSize = 14.sp, lineHeight = 22.sp)
        }
        content()
    }
}

@Composable
private fun FloatingInfoCard(card: FeatureCard, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier.height(120.dp), padding = 14.dp) {
        Icon(card.icon, contentDescription = null, tint = NextgenColors.Gold, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(10.dp))
        Text(card.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(card.subtitle, color = NextgenColors.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun GlassStatCard(stat: StatItem, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(1400, easing = FastOutSlowInEasing),
        label = "statProgress"
    )
    LaunchedEffect(Unit) {
        visible = true
    }
    val animatedValue = stat.valueForProgress(progress)
    GlassCard(modifier = modifier.aspectRatio(1.18f), padding = 15.dp) {
        Icon(stat.icon, contentDescription = null, tint = NextgenColors.Gold, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(16.dp))
        Text(animatedValue, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
        Text(stat.label, color = NextgenColors.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun CourseCard(course: CourseItem) {
    GlassCard(modifier = Modifier.width(286.dp), padding = 16.dp) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(course.accent.copy(alpha = 0.95f), Color(0xFF111827))))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = course.imageRes),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x6602040A), course.accent.copy(alpha = 0.44f), Color(0xCC02040A))
                        )
                    )
            )
            Icon(course.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(54.dp))
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassPill(text = course.tag)
            GlassPill(icon = Icons.Default.Star, text = course.rating)
        }
        Spacer(Modifier.height(12.dp))
        Text(course.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp, lineHeight = 24.sp)
        Text(course.caption, color = NextgenColors.Muted, fontSize = 13.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CourseMetaChip(course.level, Modifier.weight(1f))
            CourseMetaChip(course.duration, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Text(course.mentor, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {},
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.10f), contentColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enroll Now", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CourseMetaChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = NextgenColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun FacultyCard(faculty: FacultyItem) {
    GlassCard(modifier = Modifier.padding(horizontal = 18.dp), padding = 14.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(faculty.accent, Color(0xFF101827), NextgenColors.Gold.copy(alpha = 0.72f))
                        ),
                        CircleShape
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .shadow(18.dp, CircleShape, ambientColor = faculty.accent.copy(alpha = 0.45f), spotColor = faculty.accent.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = faculty.imageRes),
                    contentDescription = null,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color(0x3302040A))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(faculty.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(faculty.role, color = NextgenColors.Muted, fontSize = 13.sp, lineHeight = 19.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Icons.Default.Language, Icons.Default.Star).forEach {
                    Box(modifier = Modifier.size(34.dp).background(Color.White.copy(alpha = 0.08f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(it, contentDescription = null, tint = NextgenColors.Gold, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    padding: androidx.compose.ui.unit.Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x33F8C44F), spotColor = Color(0x33F8C44F))
            .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.075f))
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
private fun GlassPill(icon: ImageVector? = null, text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = NextgenColors.Gold, modifier = Modifier.size(15.dp)) }
        Text(text, color = Color.White.copy(alpha = 0.86f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SearchOverlay(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC02040A))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClose() },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 90.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xEE0B1220))
                .border(1.dp, Color(0xAAF8C44F), RoundedCornerShape(28.dp))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Search, contentDescription = null, tint = NextgenColors.Gold)
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search programs, faculty, labs...") },
                    singleLine = true,
                    trailingIcon = { Icon(Icons.Default.KeyboardVoice, contentDescription = "Voice search", tint = NextgenColors.Gold) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedPlaceholderColor = NextgenColors.Muted,
                        unfocusedPlaceholderColor = NextgenColors.Muted
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.rotate(if (query.isNotEmpty()) 90f else 0f)) {
                    Icon(Icons.Default.Close, contentDescription = "Close search", tint = Color.White)
                }
            }
            listOf("AI Engineering", "Global MBA", "Cybersecurity Lab", "Placement Accelerator").forEach {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(it, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = NextgenColors.Gold)
                }
            }
        }
    }
}

private object NextgenColors {
    val Night = Color(0xFF02040A)
    val Gold = Color(0xFFF8C44F)
    val Muted = Color(0xFFAAB4C8)
}

private data class FeatureCard(val title: String, val subtitle: String, val icon: ImageVector)
private data class StatItem(val value: String, val label: String, val icon: ImageVector)
private fun StatItem.valueForProgress(progress: Float): String {
    val clamped = progress.coerceIn(0f, 1f)
    return when {
        value.endsWith("K+") -> "${(value.removeSuffix("K+").toFloatOrNull() ?: 0f).times(clamped).toInt()}K+"
        value.endsWith("+") -> "${(value.removeSuffix("+").toFloatOrNull() ?: 0f).times(clamped).toInt()}+"
        value.endsWith("%") -> "${(value.removeSuffix("%").toFloatOrNull() ?: 0f).times(clamped).toInt()}%"
        value.contains(".") -> String.format("%.1f", (value.toFloatOrNull() ?: 0f) * clamped)
        else -> ((value.toFloatOrNull() ?: 0f) * clamped).toInt().toString()
    }
}
private data class CourseItem(
    val title: String,
    val caption: String,
    val tag: String,
    val rating: String,
    val icon: ImageVector,
    val accent: Color,
    val level: String,
    val duration: String,
    val mentor: String,
    val imageRes: Int
)
private data class FacultyItem(val name: String, val role: String, val initials: String, val accent: Color, val imageRes: Int)
private data class TestimonialItem(val quote: String, val name: String, val role: String)
private data class EventItem(val date: String, val title: String, val meta: String)

private fun courseCards() = listOf(
    CourseItem("AI Engineering", "Build agentic systems, neural products and autonomous research workflows.", "AI", "4.9", Icons.Default.Psychology, Color(0xFF6D5DF6), "Advanced", "16 weeks", "Mentor: Dr. Aanya Rao", R.drawable.course_ai),
    CourseItem("Cyber Defense", "Modern security labs, cloud hardening and red-team simulations.", "Security", "4.8", Icons.Default.Shield, Color(0xFF00B8A9), "Pro", "14 weeks", "Mentor: Prof. Kabir Mehta", R.drawable.course_cyber),
    CourseItem("Product Design", "Premium interface craft, interaction systems and design leadership.", "Design", "4.9", Icons.Default.AutoAwesome, Color(0xFFFFB703), "Studio", "12 weeks", "Mentor: Mira Sen", R.drawable.course_design),
    CourseItem("Software Systems", "Distributed systems, Android, cloud architecture and platform engineering.", "Code", "4.8", Icons.Default.Code, Color(0xFF3A86FF), "Core", "18 weeks", "Mentor: Systems Lab", R.drawable.course_software)
)

private fun facultyCards() = listOf(
    FacultyItem("Dr. Aanya Rao", "AI research chair, ex-global robotics lab", "AR", Color(0xFF8E7CFF), R.drawable.faculty_aanya),
    FacultyItem("Prof. Kabir Mehta", "Systems architect and cloud infrastructure mentor", "KM", Color(0xFF00C2A8), R.drawable.faculty_kabir),
    FacultyItem("Mira Sen", "Design executive, product storytelling and UX strategy", "MS", Color(0xFFFFC857), R.drawable.faculty_mira)
)

private fun testimonials() = listOf(
    TestimonialItem("NEXTGEN feels less like an app and more like stepping into the future of education.", "Ishaan Verma", "AI Engineering"),
    TestimonialItem("The mentorship, labs and hiring pipeline changed the shape of my career in one semester.", "Nadia Khan", "Cyber Defense"),
    TestimonialItem("Every course feels premium, practical and obsessively designed around outcomes.", "Rhea Kapoor", "Product Design")
)

private fun events() = listOf(
    EventItem("18\nMAY", "AI Futures Summit", "Founder talks, live demos and research showcases"),
    EventItem("24\nMAY", "Global Certification Week", "Portfolio reviews with international credential partners"),
    EventItem("02\nJUN", "Placement Accelerator", "Mock interviews, hiring labs and recruiter roundtables")
)

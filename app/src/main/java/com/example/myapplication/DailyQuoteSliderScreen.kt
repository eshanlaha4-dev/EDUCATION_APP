package com.example.myapplication

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.delay

@Composable
fun DailyQuoteSliderScreen(
    userName: String,
    isDarkMode: Boolean = false,
    onContinue: () -> Unit
) {
    val quotes = remember { dailyStudyQuotes() }
    val dayOffset = LocalDate.now().dayOfYear % quotes.size
    val todayQuotes = List(3) { index -> quotes[(dayOffset + index) % quotes.size] }
    val pagerState = rememberPagerState(pageCount = { todayQuotes.size })
    var showContent by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(120)
        showContent = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = if (isDarkMode) {
                    Brush.verticalGradient(
                        listOf(Color(0xFF050A16), Color(0xFF0C1931), Color(0xFF12294C))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color(0xFFF3F7FF), Color(0xFFE8F0FF), Color(0xFFDCEAFF))
                    )
                }
            )
    ) {
        QuoteAtmosphere(isDarkMode = isDarkMode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(animationSpec = tween(500)) +
                    slideInVertically(animationSpec = tween(500, easing = FastOutSlowInEasing)) { -40 }
            ) {
                QuoteWelcomeHeader(
                    userName = userName,
                    isDarkMode = isDarkMode
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedVisibility(
                visible = showContent,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true),
                enter = fadeIn(animationSpec = tween(650, delayMillis = 120)) +
                    slideInVertically(
                        animationSpec = tween(650, delayMillis = 120, easing = FastOutSlowInEasing)
                    ) { 60 }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { page ->
                        PremiumQuoteCard(
                            quote = todayQuotes[page],
                            page = page,
                            totalPages = todayQuotes.size,
                            isDarkMode = isDarkMode
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    QuotePagerIndicator(
                        total = todayQuotes.size,
                        selectedIndex = pagerState.currentPage,
                        isDarkMode = isDarkMode
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(animationSpec = tween(750, delayMillis = 220)) +
                    slideInVertically(
                        animationSpec = tween(750, delayMillis = 220, easing = FastOutSlowInEasing)
                    ) { 30 }
            ) {
                QuoteFooterSection(
                    isDarkMode = isDarkMode,
                    onContinue = onContinue
                )
            }
        }
    }
}

@Composable
private fun QuoteAtmosphere(isDarkMode: Boolean) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .padding(top = 90.dp, start = 24.dp)
                .size(180.dp)
                .clip(CircleShape)
                .background(
                    if (isDarkMode) Color(0xFF56A6FF).copy(alpha = 0.10f)
                    else Color(0xFF78B4FF).copy(alpha = 0.20f)
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 180.dp, end = 18.dp)
                .size(140.dp)
                .clip(CircleShape)
                .background(
                    if (isDarkMode) Color(0xFF8A7BFF).copy(alpha = 0.10f)
                    else Color(0xFFAFA2FF).copy(alpha = 0.18f)
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 180.dp, start = 16.dp)
                .size(100.dp)
                .clip(CircleShape)
                .background(
                    if (isDarkMode) Color(0xFF7CD6C1).copy(alpha = 0.10f)
                    else Color(0xFF7CD6C1).copy(alpha = 0.16f)
                )
        )
    }
}

@Composable
private fun QuoteWelcomeHeader(
    userName: String,
    isDarkMode: Boolean
) {
    val titleColor = if (isDarkMode) Color(0xFFF2F6FF) else Color(0xFF10203A)
    val subtitleColor = if (isDarkMode) Color(0xFFB6C4D9) else Color(0xFF5F7088)
    val pillColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.78f)

    Column {
        Surface(
            shape = RoundedCornerShape(50.dp),
            color = pillColor
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = if (isDarkMode) Color(0xFF93C8FF) else Color(0xFF165DFF),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Daily Inspiration",
                    color = if (isDarkMode) Color(0xFFE7F1FF) else Color(0xFF165DFF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Welcome back, $userName",
            color = titleColor,
            fontSize = 31.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 36.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Take a calm moment to reset your focus, refine your mindset, and begin today with intention.",
            color = subtitleColor,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun PremiumQuoteCard(
    quote: StudyQuote,
    page: Int,
    totalPages: Int,
    isDarkMode: Boolean
) {
    val shape = RoundedCornerShape(34.dp)
    val cardBase = if (isDarkMode) Color(0xFF0E1830).copy(alpha = 0.86f) else Color.White.copy(alpha = 0.82f)
    val supporting = if (isDarkMode) Color(0xFFD7E4F7) else Color(0xFF58708D)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp),
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                quote.startColor.copy(alpha = if (isDarkMode) 0.62f else 0.78f),
                                quote.endColor.copy(alpha = if (isDarkMode) 0.88f else 0.95f)
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(1.dp)
                        .clip(shape)
                        .background(cardBase)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(26.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = Color.White.copy(alpha = if (isDarkMode) 0.08f else 0.72f)
                                ) {
                                    Text(
                                        text = quote.tag,
                                        color = if (isDarkMode) Color(0xFFEAF2FF) else quote.endColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }

                                Text(
                                    text = "${page + 1} / $totalPages",
                                    color = supporting,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(modifier = Modifier.height(28.dp))

                            Text(
                                text = "\"",
                                color = quote.endColor.copy(alpha = 0.42f),
                                fontSize = 64.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 52.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = quote.message,
                                color = if (isDarkMode) Color(0xFFF4F7FF) else Color(0xFF0F203B),
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 36.sp
                            )
                        }

                        Column {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White.copy(alpha = if (isDarkMode) 0.08f else 0.60f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                    Text(
                                        text = "Today's Focus",
                                        color = quote.endColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = quote.tip,
                                        color = if (isDarkMode) Color(0xFFD7E4F7) else Color(0xFF46617F),
                                        fontSize = 14.sp,
                                        lineHeight = 21.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = quote.source,
                                color = supporting,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotePagerIndicator(
    total: Int,
    selectedIndex: Int,
    isDarkMode: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { index ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .padding(horizontal = 5.dp)
                    .size(width = if (selected) 28.dp else 8.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            if (isDarkMode) Color(0xFFEAF2FF) else Color(0xFF165DFF)
                        } else {
                            if (isDarkMode) Color.White.copy(alpha = 0.24f) else Color(0xFFB7C8E6)
                        }
                    )
            )
        }
    }
}

@Composable
private fun QuoteFooterSection(
    isDarkMode: Boolean,
    onContinue: () -> Unit
) {
    val titleColor = if (isDarkMode) Color(0xFFEAF2FF) else Color(0xFF10203A)
    val subtitleColor = if (isDarkMode) Color(0xFFB8C6DA) else Color(0xFF62758F)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Build momentum before the day gets busy.",
            color = titleColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Carry this focus into your next lesson and let consistent effort shape the rest.",
            color = subtitleColor,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDarkMode) Color(0xFFEAF2FF) else Color(0xFF165DFF),
                contentColor = if (isDarkMode) Color(0xFF10203A) else Color.White
            )
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Continue",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private data class StudyQuote(
    val tag: String,
    val message: String,
    val tip: String,
    val source: String,
    val startColor: Color,
    val endColor: Color
)

private fun dailyStudyQuotes() = listOf(
    StudyQuote(
        tag = "FOCUS",
        message = "Small, consistent study sessions create a sharper mind than rare bursts of effort.",
        tip = "Protect one uninterrupted block of focused learning before distractions take over.",
        source = "A daily discipline reminder",
        startColor = Color(0xFF0E4E86),
        endColor = Color(0xFF4A93EC)
    ),
    StudyQuote(
        tag = "DISCIPLINE",
        message = "Discipline keeps your progress moving even on the days motivation decides to stay quiet.",
        tip = "Start with the first chapter, not the perfect mood. Momentum follows action.",
        source = "Built for steady growth",
        startColor = Color(0xFF5E2A99),
        endColor = Color(0xFFAA5DDA)
    ),
    StudyQuote(
        tag = "CONSISTENCY",
        message = "Every page you complete today lowers the pressure you carry into tomorrow.",
        tip = "Aim for completion, not intensity. Calm repetition wins over random effort.",
        source = "A mindset for long-term progress",
        startColor = Color(0xFF006A60),
        endColor = Color(0xFF27B7A6)
    ),
    StudyQuote(
        tag = "GROWTH",
        message = "Confusion is often the first sign that your mind is stretching into something stronger.",
        tip = "Revisit one difficult concept slowly and let understanding replace pressure.",
        source = "Designed for deep learning",
        startColor = Color(0xFFB35B07),
        endColor = Color(0xFFFFB24C)
    ),
    StudyQuote(
        tag = "PROGRESS",
        message = "One clear breakthrough can transform the way an entire subject begins to make sense.",
        tip = "Choose the concept you have been avoiding and give it your full attention today.",
        source = "A better way to begin the day",
        startColor = Color(0xFFAD205D),
        endColor = Color(0xFFF36CA2)
    ),
    StudyQuote(
        tag = "COURAGE",
        message = "Slow progress still counts. What matters most is staying in motion long enough to grow.",
        tip = "Do not wait for perfect energy. Start where you are and refine your pace as you go.",
        source = "A grounded reset for today",
        startColor = Color(0xFF2C3FA6),
        endColor = Color(0xFF6E80F1)
    )
)

package ng.educore.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ng.educore.app.R
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.MidnightNavyElevated
import ng.educore.app.core.designsystem.theme.PureWhite

@Composable
fun SplashScreen() {
    val crestScale = remember { Animatable(0.72f) }
    val crestAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(20f) }
    val loaderAlpha = remember { Animatable(0f) }
    val footerAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            crestAlpha.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
        }
        launch {
            crestScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        delay(140)
        launch {
            titleAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            titleOffsetY.animateTo(0f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        delay(120)
        launch {
            loaderAlpha.animateTo(1f, animationSpec = tween(360, easing = FastOutSlowInEasing))
        }
        delay(100)
        footerAlpha.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
    }

    val loop = rememberInfiniteTransition(label = "splash_motion")
    val shimmerSlide by loop.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerSlide",
    )
    val auraScale by loop.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auraScale",
    )
    val orbitAngle by loop.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbitAngle",
    )
    val sparkTwinkle by loop.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sparkTwinkle",
    )

    val obsidianNavy = Color(0xFF040A18)
    val royalSapphire = Color(0xFF102A5C)
    val brightGold = Color(0xFFF3C86A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(obsidianNavy, MidnightNavy, royalSapphire, obsidianNavy),
                )
            )
            .safeDrawingPadding()
            .testTag("splash_screen"),
    ) {
        // Architectural canvas backdrop: radial vignette, subtle beam, dot grid & pixel sparks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.43f

            // Primary warm champagne center bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ChampagneGold.copy(alpha = 0.20f),
                        MidnightNavyElevated.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.62f,
                ),
                radius = size.minDimension * 0.62f,
                center = Offset(cx, cy),
            )

            // Subtle sweeping diagonal light beam
            val beamPath = Path().apply {
                moveTo(w * 0.15f, 0f)
                lineTo(w * 0.58f, 0f)
                lineTo(w * 0.12f, h * 0.52f)
                lineTo(0f, h * 0.36f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        PureWhite.copy(alpha = 0.045f),
                        ChampagneGold.copy(alpha = 0.025f),
                        Color.Transparent,
                    ),
                    start = Offset(w * 0.35f, 0f),
                    end = Offset(0f, h * 0.48f),
                ),
            )

            // Fine dot matrix accent in upper-right & lower-left corners
            val step = 22.dp.toPx()
            for (row in 0..4) {
                for (col in 0..4) {
                    val alphaFactor = ((5 - row) + col) / 14f
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.06f * alphaFactor),
                        radius = 1.2.dp.toPx(),
                        center = Offset(w - 28.dp.toPx() - col * step, 36.dp.toPx() + row * step),
                    )
                    drawCircle(
                        color = ChampagneGold.copy(alpha = 0.07f * alphaFactor),
                        radius = 1.2.dp.toPx(),
                        center = Offset(28.dp.toPx() + col * step, h - 46.dp.toPx() - row * step),
                    )
                }
            }

            // Concentric fine rings around crest
            drawCircle(
                color = ChampagneGold.copy(alpha = 0.12f),
                radius = size.minDimension * 0.27f * auraScale,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = PureWhite.copy(alpha = 0.055f),
                radius = size.minDimension * 0.39f,
                center = Offset(cx, cy),
                style = Stroke(width = 0.9.dp.toPx()),
            )

            // Floating pixel accents echoing EduCoreNG's digital crest motif
            val pxSize = 6.dp.toPx()
            drawRoundRect(
                color = brightGold.copy(alpha = 0.55f * sparkTwinkle),
                topLeft = Offset(cx + 68.dp.toPx(), cy - 64.dp.toPx()),
                size = Size(pxSize, pxSize),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
            drawRoundRect(
                color = ChampagneGold.copy(alpha = 0.35f * (1.2f - sparkTwinkle)),
                topLeft = Offset(cx + 82.dp.toPx(), cy - 48.dp.toPx()),
                size = Size(pxSize * 0.72f, pxSize * 0.72f),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            )
            drawRoundRect(
                color = PureWhite.copy(alpha = 0.28f * sparkTwinkle),
                topLeft = Offset(cx - 78.dp.toPx(), cy + 52.dp.toPx()),
                size = Size(pxSize * 0.78f, pxSize * 0.78f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }

        // Centered Hero Stack
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .offset(y = (-14).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Emblem with breathing halo & metallic swept arcs
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .alpha(crestAlpha.value)
                    .scale(crestScale.value),
            ) {
                // Soft inner glow
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(auraScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    ChampagneGold.copy(alpha = 0.32f),
                                    royalSapphire.copy(alpha = 0.14f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )

                // Dual counter-rotating precision orbital arcs
                Canvas(modifier = Modifier.size(134.dp)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                brightGold.copy(alpha = 0.85f),
                                ChampagneGold.copy(alpha = 0.2f),
                                Color.Transparent,
                            )
                        ),
                        startAngle = orbitAngle,
                        sweepAngle = 110f,
                        useCenter = false,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = PureWhite.copy(alpha = 0.24f),
                        startAngle = -orbitAngle + 150f,
                        sweepAngle = 72f,
                        useCenter = false,
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Glass-sapphire navy crest badge with champagne gold metallic border
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF071E45),
                    border = BorderStroke(
                        width = 1.8.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                brightGold.copy(alpha = 0.95f),
                                ChampagneGold.copy(alpha = 0.45f),
                                PureWhite.copy(alpha = 0.45f),
                                ChampagneGold.copy(alpha = 0.9f),
                            )
                        ),
                    ),
                    shadowElevation = 18.dp,
                    modifier = Modifier.size(104.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_educore_brand_navy),
                        contentDescription = "EduCoreNG Crest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(26.dp)),
                    )
                }
            }

            // Editorial Wordmark + Flanked Subtitle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .offset(y = titleOffsetY.value.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Edu",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PureWhite,
                        letterSpacing = (-0.8).sp,
                    )
                    Text(
                        text = "CoreNG",
                        style = TextStyle(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                            brush = Brush.linearGradient(
                                colors = listOf(brightGold, ChampagneGold, Color(0xFFFFE59E)),
                            ),
                        ),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, ChampagneGold.copy(alpha = 0.7f)),
                                )
                            ),
                    )
                    Text(
                        text = "SMART SCHOOL OPERATIONS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.2.sp,
                        color = PureWhite.copy(alpha = 0.82f),
                    )
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(ChampagneGold.copy(alpha = 0.7f), Color.Transparent),
                                )
                            ),
                    )
                }
            }

            // Sleek animated progress bar & workspace status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(top = 6.dp)
                    .alpha(loaderAlpha.value),
            ) {
                Box(
                    modifier = Modifier
                        .width(156.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(PureWhite.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.38f)
                            .offset(x = (156f * shimmerSlide).dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        ChampagneGold,
                                        brightGold,
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )
                }
                Text(
                    text = "Preparing school workspace...",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite.copy(alpha = 0.58f),
                    letterSpacing = 0.3.sp,
                )
            }
        }

        // Bottom Portal Trust & Brand Pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 24.dp, end = 24.dp)
                .alpha(footerAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Academics  ·  Attendance  ·  Finance  ·  Results",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.46f),
                letterSpacing = 0.4.sp,
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = PureWhite.copy(alpha = 0.07f),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ChampagneGold.copy(alpha = sparkTwinkle)),
                    )
                    Text(
                        text = "educoreng.online",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = brightGold.copy(alpha = 0.94f),
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }
    }
}

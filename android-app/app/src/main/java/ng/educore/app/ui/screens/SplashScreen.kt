package ng.educore.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ng.educore.app.R
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.MidnightNavyElevated
import ng.educore.app.core.designsystem.theme.PureWhite

@Composable
fun SplashScreen() {
    val transition = rememberInfiniteTransition(label = "splash")
    val barOffset by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "barOffset",
    )

    val appear by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "appear",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightNavy, MidnightNavyElevated, MidnightNavy),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .alpha(appear)
                .scale(0.92f + (0.08f * appear)),
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = PureWhite.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.16f)),
                modifier = Modifier.size(96.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                    Image(
                        painter = painterResource(id = R.mipmap.ic_launcher_round),
                        contentDescription = "EduCoreNG",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp)),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Edu",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = PureWhite,
                    letterSpacing = (-0.4).sp,
                )
                Text(
                    text = "CoreNG",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = ChampagneGold,
                    letterSpacing = (-0.4).sp,
                )
            }

            Text(
                text = "Smart School Operations",
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite.copy(alpha = 0.72f),
            )

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .width(116.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(PureWhite.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.45f)
                        .offset(x = (116f * barOffset).dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(ChampagneGold),
                )
            }
        }
    }
}

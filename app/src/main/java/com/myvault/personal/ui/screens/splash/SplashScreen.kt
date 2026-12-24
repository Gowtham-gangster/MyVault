package com.myvault.personal.ui.screens.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.myvault.personal.R
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    var startAnimation by remember { mutableStateOf(false) }

    val alphaAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "splashAlpha"
    )

    val scaleAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.88f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "splashScale"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        // Professional, fast duration without artificial delay
        delay(550)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020713)),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient security lighting, radial glow & curved light lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val cx = width * 0.5f
            val cy = height * 0.5f

            // 1. Soft Radial Ambient Blue Glow centered directly behind the MyVault icon
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0F3670).copy(alpha = 0.82f),
                        Color(0xFF071E42).copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = width * 0.55f
                ),
                radius = width * 0.55f,
                center = Offset(cx, cy)
            )

            // 2. Upper Luminous Curved Light Line (Swirling arc from left towards upper-right)
            val upperCurve = Path().apply {
                moveTo(0f, height * 0.28f)
                cubicTo(
                    width * 0.35f, height * 0.26f,
                    width * 0.65f, height * 0.42f,
                    width, height * 0.40f
                )
            }
            drawPath(
                path = upperCurve,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF0077FE).copy(alpha = 0.45f),
                        Color(0xFF00C6FF).copy(alpha = 0.35f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // 3. Lower Luminous Curved Light Line (Swirling arc from lower-left across lower-center)
            val lowerCurve = Path().apply {
                moveTo(0f, height * 0.62f)
                cubicTo(
                    width * 0.25f, height * 0.60f,
                    width * 0.65f, height * 0.76f,
                    width, height * 0.70f
                )
            }
            drawPath(
                path = lowerCurve,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF0052CC).copy(alpha = 0.35f),
                        Color(0xFF0099FF).copy(alpha = 0.40f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Exact Centered Canonical MyVault App Icon (Clean, Transparent, No White Border or Container)
        Image(
            painter = painterResource(id = R.drawable.app_icon),
            contentDescription = "MyVault App Icon",
            modifier = Modifier
                .size(126.dp)
                .scale(scaleAnim)
                .alpha(alphaAnim),
            contentScale = ContentScale.Fit
        )
    }
}

package com.myvault.personal.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myvault.personal.R

@Composable
fun WelcomeScreen(
    onGetStartedClick: () -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020713))
    ) {
        // 1. Premium Security Ambient Background (Gradients, Ambient Glow, Wave Curvature & Stars)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top Hero Radial Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0F3670).copy(alpha = 0.75f),
                        Color(0xFF081C40).copy(alpha = 0.40f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.5f, height * 0.18f),
                    radius = width * 0.65f
                ),
                radius = width * 0.65f,
                center = Offset(width * 0.5f, height * 0.18f)
            )

            // Bottom CTA Subtle Cyan Ambient Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0077FE).copy(alpha = 0.22f),
                        Color(0xFF00C6FF).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.5f, height * 0.94f),
                    radius = width * 0.60f
                ),
                radius = width * 0.60f,
                center = Offset(width * 0.5f, height * 0.94f)
            )

            // Subtle Background Wave Curves (Left & Right ambient security swooshes)
            val wavePathLeft = Path().apply {
                moveTo(0f, height * 0.22f)
                cubicTo(
                    width * 0.25f, height * 0.28f,
                    width * 0.10f, height * 0.50f,
                    0f, height * 0.55f
                )
                close()
            }
            drawPath(
                path = wavePathLeft,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF081B3D).copy(alpha = 0.45f), Color.Transparent)
                )
            )

            val wavePathRight = Path().apply {
                moveTo(width, height * 0.26f)
                cubicTo(
                    width * 0.75f, height * 0.32f,
                    width * 0.88f, height * 0.58f,
                    width, height * 0.62f
                )
                close()
            }
            drawPath(
                path = wavePathRight,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF081B3D).copy(alpha = 0.45f))
                )
            )

            // Ambient background particles/star specks around hero
            val starPositions = listOf(
                Offset(width * 0.18f, height * 0.08f),
                Offset(width * 0.82f, height * 0.09f),
                Offset(width * 0.12f, height * 0.20f),
                Offset(width * 0.88f, height * 0.21f),
                Offset(width * 0.26f, height * 0.26f),
                Offset(width * 0.76f, height * 0.27f)
            )
            starPositions.forEachIndexed { index, pos ->
                val radius = if (index % 2 == 0) 1.8f else 1.2f
                val alpha = if (index % 2 == 0) 0.65f else 0.40f
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = alpha),
                    radius = radius,
                    center = pos
                )
            }
        }

        // 2. Main Foreground Layout (Responsive, Guaranteed Single-Screen, No Scrolling)
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(animationSpec = tween(350)) + slideInVertically(
                animationSpec = tween(350),
                initialOffsetY = { 35 }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {

                // SECTION 1: HERO AREA (Vault Icon on 3D Glowing Pedestal with Orbital Light Rings)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // 3D Pedestal and Orbital Glowing Rings Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height * 0.62f

                        // Outer Swirling Light Ring (Clockwise tilted arc)
                        drawArc(
                            color = Color(0xFF00C6FF).copy(alpha = 0.55f),
                            startAngle = 140f,
                            sweepAngle = 190f,
                            useCenter = false,
                            topLeft = Offset(cx - 110.dp.toPx(), cy - 65.dp.toPx()),
                            size = Size(220.dp.toPx(), 90.dp.toPx()),
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Inner Orbital Arc (Counter-tilt accent)
                        drawArc(
                            color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                            startAngle = 310f,
                            sweepAngle = 170f,
                            useCenter = false,
                            topLeft = Offset(cx - 95.dp.toPx(), cy - 50.dp.toPx()),
                            size = Size(190.dp.toPx(), 75.dp.toPx()),
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Pedestal 3D Base Drop (Cylindrical depth)
                        val pedW = 150.dp.toPx()
                        val pedH = 34.dp.toPx()
                        val pedDepth = 12.dp.toPx()

                        // Pedestal Cylinder Wall
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0C2D5E),
                                    Color(0xFF031024)
                                )
                            ),
                            topLeft = Offset(cx - pedW / 2f, cy - pedH / 2f + 4.dp.toPx()),
                            size = Size(pedW, pedH + pedDepth),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(pedW / 2f, pedH / 2f)
                        )

                        // Pedestal Top Surface Ellipse
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF14407E),
                                    Color(0xFF071F42)
                                ),
                                center = Offset(cx, cy),
                                radius = pedW / 2f
                            ),
                            topLeft = Offset(cx - pedW / 2f, cy - pedH / 2f),
                            size = Size(pedW, pedH)
                        )

                        // Pedestal Glowing Rim Highlight
                        drawOval(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF0077FE).copy(alpha = 0.2f),
                                    Color(0xFF00E5FF).copy(alpha = 0.85f),
                                    Color(0xFF0077FE).copy(alpha = 0.2f)
                                )
                            ),
                            topLeft = Offset(cx - pedW / 2f, cy - pedH / 2f),
                            size = Size(pedW, pedH),
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }

                    // Authentic Canonical MyVault App Icon (Clean, Transparent, No White Border)
                    Image(
                        painter = painterResource(id = R.drawable.app_icon),
                        contentDescription = "MyVault App Icon",
                        modifier = Modifier
                            .size(116.dp)
                            .padding(bottom = 12.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                // SECTION 2: WELCOME HEADINGS & PRIVACY DESCRIPTION
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                ) {
                    // Heading: "Welcome to " + "MyVault"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Welcome to ",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "MyVault",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            color = Color(0xFF00A3FF)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Your personal offline document and photo vault.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = Color(0xFFE2E8F0),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "Keep your important files private, secure and always\nunder your control.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )
                }

                // SECTION 3: THREE COMPACT PREMIUM SECURITY FEATURE CARDS
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Card 1: Hardware Keystore & AES-256
                    FeatureCard(
                        icon = Icons.Default.Security,
                        iconGradient = listOf(Color(0xFF1D4ED8), Color(0xFF2563EB)),
                        title = "Android Keystore & AES-256",
                        description = "Documents are fully encrypted on device."
                    )

                    // Card 2: 100% Offline & Private
                    FeatureCard(
                        icon = Icons.Default.CloudOff,
                        iconGradient = listOf(Color(0xFF1E3A8A), Color(0xFF1D4ED8)),
                        title = "100% Offline & Private",
                        description = "No clouds, no telemetry, no internet permission."
                    )

                    // Card 3: All Your Important Files
                    FeatureCard(
                        icon = Icons.Default.PhotoLibrary,
                        iconGradient = listOf(Color(0xFF4338CA), Color(0xFF2563EB)),
                        title = "All Your Important Files",
                        description = "Store PDFs, documents, photos and more in one secure place."
                    )
                }

                // SECTION 4: GET STARTED PILL BUTTON (Electric Blue to Cyan Gradient)
                Surface(
                    onClick = onGetStartedClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    shadowElevation = 8.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF0072FE),
                                        Color(0xFF00C6FF)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Get Started",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    letterSpacing = 0.3.sp
                                ),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(
    icon: ImageVector,
    iconGradient: List<Color>,
    title: String,
    description: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF091730).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color(0xFF1E3A6B).copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Squircle Container
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(colors = iconGradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Text Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    ),
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}

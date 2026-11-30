package com.artteacher.sanatdefterim.ui.screens.intro

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush as GradientBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun IntroScreen(
    onNavigateToClasses: () -> Unit
) {
    // Giriş animasyon değerleri
    var startAnimation by remember { mutableStateOf(false) }

    val alphaAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "alpha"
    )

    val scaleAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.82f,
        animationSpec = tween(durationMillis = 1200, easing = OvershootInterpolator(1.2f).toEasing()),
        label = "scale"
    )

    // Sürekli hafifçe süzülen sanatsal fırça/palet hareketi
    val infiniteTransition = rememberInfiniteTransition(label = "floating")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatOffset"
    )

    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )

    // 2.8 saniye sonra otomatik sınıflar sayfasına geçiş
    LaunchedEffect(Unit) {
        startAnimation = true
        delay(3200)
        onNavigateToClasses()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                GradientBrush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2D160F), // Derin sıcak espresso/terracotta
                        Color(0xFF6B2D19), // Sıcak pişmiş toprak
                        Color(0xFF9C4221), // Terracotta
                        Color(0xFFC05621)  // Altın ışıltılı sıcak ton
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Arka plandaki sanatsal sulu boya ve ışık sıçramaları (Canvas)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color(0xFFECC94B).copy(alpha = 0.12f * pulseGlow),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.2f, size.height * 0.25f)
            )
            drawCircle(
                color = Color(0xFF81E6D9).copy(alpha = 0.08f),
                radius = size.width * 0.35f,
                center = Offset(size.width * 0.85f, size.height * 0.4f)
            )
            drawCircle(
                color = Color(0xFFE53E3E).copy(alpha = 0.09f),
                radius = size.width * 0.4f,
                center = Offset(size.width * 0.3f, size.height * 0.75f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(10.dp))

            // Orta Bölüm: Sanat Amblemi, Ders Adı ve Öğretmen İmzası
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .scale(scaleAnim)
                    .alpha(alphaAnim)
            ) {
                // Sanatsal Rozet (Palet + Fırça)
                Box(
                    modifier = Modifier
                        .offset(y = floatOffset.dp)
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(
                            GradientBrush.radialGradient(
                                colors = listOf(Color(0xFFFBD38D), Color(0xFFC05621))
                            )
                        )
                        .border(3.dp, Color(0xFFFFF5EA).copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Palette,
                        contentDescription = "Sanat Paleti",
                        modifier = Modifier.size(54.dp),
                        tint = Color(0xFF2D160F)
                    )
                }

                Spacer(Modifier.height(28.dp))

                // DERSİN ADI
                Text(
                    text = "GÖRSEL SANATLAR",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFF8F0),
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Sanat Portfolyosu & Sınıf Defteri",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFFEEBC8),
                    letterSpacing = 1.sp
                )

                Spacer(Modifier.height(36.dp))

                // ÖĞRETMEN ÖZEL KARTI
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF2D160F).copy(alpha = 0.45f)
                    ),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = GradientBrush.horizontalGradient(
                            colors = listOf(Color(0xFFECC94B), Color(0xFFC05621))
                        ),
                        width = 1.5.dp
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFC05621).copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Brush,
                                contentDescription = null,
                                tint = Color(0xFFFFF8F0),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(Modifier.width(16.dp))

                        Column {
                            Text(
                                text = "PORTFOLYO & TAKİP DEFTERİ",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBD38D),
                                letterSpacing = 1.5.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Görsel Sanatlar",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontFamily = FontFamily.Serif
                            )
                        }
                    }
                }
            }

            // Alt Kısım: Buton (Beklemek istemeyen kullanıcı için)
            Button(
                onClick = onNavigateToClasses,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .alpha(alphaAnim),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFF8F0),
                    contentColor = Color(0xFF7B341E)
                )
            ) {
                Text(
                    text = "Sınıflara Geç",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// Yardımcı Overshoot Easing Fonksiyonu
private class OvershootInterpolator(private val tension: Float = 2.0f) {
    fun toEasing(): Easing = Easing { t ->
        val x = t - 1.0f
        x * x * ((tension + 1) * x + tension) + 1.0f
    }
}

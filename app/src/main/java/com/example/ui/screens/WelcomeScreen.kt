package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.WelcomeTealDeep
import com.example.ui.theme.WelcomeTealGlow

@Composable
fun WelcomeScreen(
    language: AppLanguage,
    hasExistingStudies: Boolean,
    onToggleLanguage: () -> Unit,
    onStart: () -> Unit,
    onOpenDashboard: () -> Unit
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WelcomeTealDeep)
    ) {
        // Subtle architectural radiology grid + radial teal glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WelcomeTealGlow.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.58f, size.height * 0.42f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * 0.58f, size.height * 0.42f),
                radius = size.maxDimension * 0.55f
            )
            val step = 48.dp.toPx()
            val gridColor = BrandMint.copy(alpha = 0.08f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        // Top-end language switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onToggleLanguage,
                modifier = Modifier.testTag("welcome_language_button"),
                colors = ButtonDefaults.textButtonColors(contentColor = BrandMint)
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(
                    text = if (language == AppLanguage.AR) "English" else "العربية",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Centered Hero Lockup
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 12 },
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .widthIn(max = 520.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = BrandMint,
                    border = BorderStroke(8.dp, BrandMint.copy(alpha = 0.14f)),
                    modifier = Modifier.size(78.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MonitorHeart,
                            contentDescription = "TriageRay",
                            tint = BrandTeal,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                Text(
                    text = t("AI-ASSISTED RADIOLOGY REVIEW"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = if (language == AppLanguage.AR) 0.sp else 2.4.sp,
                        fontSize = 11.sp
                    ),
                    color = Color(0xFF9FCBC3),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFF6FBFA))) { append("Triage") }
                        withStyle(SpanStyle(color = BrandCoral)) { append("Ray") }
                    },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    text = t("A clearer first look at every chest X-ray."),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = Color(0xFFC0D8D7),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = Color(0xFFA9C9C5),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = t("Educational prototype · Not a medical device"),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFA9C9C5)
                    )
                }

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = onStart,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("open_dashboard_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandCoral,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = t("Open dashboard"),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                    )
                    Spacer(Modifier.size(10.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (hasExistingStudies) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpenDashboard,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("resume_dashboard_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrandMint.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandMint)
                    ) {
                        Text(text = t("Pre-screening dashboard"))
                    }
                }
            }
        }

        // Bottom disclaimer footer
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = t("PRE-SCREENING DASHBOARD"),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF7FA6A4),
                textAlign = TextAlign.Center
            )
            Text(
                text = t("AI assists the review. The final diagnosis is the doctor's decision."),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF7FA6A4),
                textAlign = TextAlign.Center
            )
        }
    }
}

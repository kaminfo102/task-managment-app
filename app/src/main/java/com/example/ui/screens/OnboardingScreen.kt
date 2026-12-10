package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.ui.theme.AmberOnTertiaryContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.LocalReduceMotion

@Composable
fun OnboardingScreen(
    onSelectLanguage: (AppLanguage) -> Unit,
    onFinish: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val reduceMotion = LocalReduceMotion.current
    var page by remember { mutableIntStateOf(0) }

    val slides = listOf(
        Triple(
            R.drawable.img_onboarding_capture_1796852960500,
            strings.onboardingSlide1Title,
            strings.onboardingSlide1Body,
        ),
        Triple(
            R.drawable.img_onboarding_calendar_1796852959848,
            strings.onboardingSlide2Title,
            strings.onboardingSlide2Body,
        ),
        Triple(
            R.drawable.img_onboarding_goals_1796852960332,
            strings.onboardingSlide3Title,
            strings.onboardingSlide3Body,
        ),
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("onboarding_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Language switcher + Sunny Amber "Skip" pill (Image 1 Screen 1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = lang == AppLanguage.FA,
                        onClick = { onSelectLanguage(AppLanguage.FA) },
                        label = { Text("فارسی") },
                        modifier = Modifier.testTag("onboarding_lang_fa"),
                    )
                    FilterChip(
                        selected = lang == AppLanguage.EN,
                        onClick = { onSelectLanguage(AppLanguage.EN) },
                        label = { Text("English") },
                        modifier = Modifier.testTag("onboarding_lang_en"),
                    )
                }

                Surface(
                    onClick = onFinish,
                    color = AmberTertiary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("onboarding_skip"),
                ) {
                    Text(
                        text = strings.skip,
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberOnTertiaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            // Slide Content
            if (reduceMotion) {
                OnboardingSlideBody(
                    imageRes = slides[page].first,
                    title = slides[page].second,
                    body = slides[page].third,
                )
            } else {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "onboarding_slide",
                ) { idx ->
                    OnboardingSlideBody(
                        imageRes = slides[idx].first,
                        title = slides[idx].second,
                        body = slides[idx].third,
                    )
                }
            }

            // Pager Dots + Coral Circle Arrow CTA / Emerald Mint Get Started (Image 1 Screen 1)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    slides.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .size(width = if (idx == page) 24.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == page) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                if (page < slides.lastIndex) {
                    FloatingActionButton(
                        onClick = { page += 1 },
                        shape = CircleShape,
                        containerColor = CoralAccent,
                        contentColor = Color.White,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .size(62.dp)
                            .testTag("onboarding_next"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = strings.next,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                } else {
                    Button(
                        onClick = onFinish,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(54.dp)
                            .testTag("onboarding_start"),
                    ) {
                        Text(
                            strings.getStarted,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingSlideBody(
    imageRes: Int,
    title: String,
    body: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
        ) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}

package com.nikhilsi.gitavani.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.theme.AppTheme
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val description: String
)

/**
 * Saffron for the welcome screens, as on iOS (OnboardingView.swift). White on it reads at 4.8:1; the old
 * (1.0, 0.42, 0.0) read at 2.85:1.
 */
private val onboardingSaffron = Color(0.748f, 0.314f, 0.0f)

/** The same text as iOS's welcome screens (docs/reviews/2026-12-08-ios-parity-target.md 1.1). */
private val pages = listOf(
    OnboardingPage(
        icon = Icons.AutoMirrored.Filled.MenuBook,
        title = "Welcome to GitaVani",
        subtitle = "The Bhagavad Gita, beautifully presented",
        description = "Read all 701 verses across 18 chapters in Sanskrit, Hindi, and English. No ads, no clutter, just the sacred text."
    ),
    OnboardingPage(
        icon = Icons.Default.Translate,
        title = "Multiple Translations",
        subtitle = "11 scholars, 2 languages",
        description = "Switch between Hindi and English translations. Choose from renowned scholars like Swami Sivananda, Swami Gambirananda, and more."
    ),
    OnboardingPage(
        icon = Icons.Default.Abc,
        title = "Transliteration",
        subtitle = "Sanskrit in Roman script",
        description = "Can't read Devanagari? Toggle transliteration to see Sanskrit verses in Roman letters, making them accessible to everyone."
    ),
    OnboardingPage(
        icon = Icons.Default.Palette,
        title = "Make It Yours",
        subtitle = "4 themes, adjustable font size",
        description = "Choose from Sattva (light), Parchment (warm), Dusk (dark), or Lotus (saffron). Adjust the font size to your comfort."
    )
)

@Composable
fun OnboardingScreen(theme: AppTheme, onComplete: () -> Unit) {
    val pagerState = rememberPagerState { pages.size }
    val coroutineScope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.size - 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.backgroundColor)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            OnboardingPageContent(pages[page], theme)
        }

        PageIndicator(pageCount = pages.size, currentPage = pagerState.currentPage, theme = theme)

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                if (isLastPage) {
                    onComplete()
                } else {
                    coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = onboardingSaffron, contentColor = Color.White)
        ) {
            Text(
                if (isLastPage) "Get Started" else "Next",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        // Skip on pages 1 to 3; on the last page a space of the same height keeps the button from moving.
        Box(Modifier.padding(top = 8.dp, bottom = 16.dp).heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            if (!isLastPage) {
                TextButton(onClick = onComplete, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Skip", fontSize = 15.sp, color = theme.primaryTextColor)
                }
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage, theme: AppTheme) {
    // Scrolls when the text is taller than the page (large font sizes), centered otherwise.
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(page.icon, contentDescription = null, modifier = Modifier.size(64.dp), tint = onboardingSaffron)
            Spacer(Modifier.height(24.dp))
            Text(
                page.title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = theme.primaryTextColor,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(page.subtitle, fontSize = 19.sp, color = theme.primaryTextColor, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Text(
                page.description,
                fontSize = 16.sp,
                color = theme.primaryTextColor,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp
            )
        }
    }
}

@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int, theme: AppTheme) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(pageCount) { index ->
            Canvas(Modifier.size(if (index == currentPage) 10.dp else 8.dp)) {
                drawCircle(color = if (index == currentPage) onboardingSaffron else theme.secondaryTextColor.copy(alpha = 0.4f))
            }
        }
    }
}

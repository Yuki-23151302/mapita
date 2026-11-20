package mx.edu.ita.mapita.feature.auth.onboarding

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaLogo
import mx.edu.ita.mapita.core.designsystem.component.SystemBarsAppearance
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

private data class OnboardingPage(val icon: ImageVector?, @param:StringRes val title: Int, @param:StringRes val body: Int)

private val pages = listOf(
    OnboardingPage(null, R.string.onb_welcome, R.string.app_tagline),
    OnboardingPage(Icons.Outlined.Map, R.string.onb_1_title, R.string.onb_1_body),
    OnboardingPage(Icons.Outlined.Route, R.string.onb_2_title, R.string.onb_2_body),
    OnboardingPage(Icons.Outlined.Notifications, R.string.onb_3_title, R.string.onb_3_body),
)

/**
 * Bienvenida + presentación de funciones (frames «Splash» y «Onboarding»).
 * Se muestra solo la primera vez; «Omitir» lleva directo a iniciar sesión.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    SystemBarsAppearance(darkBackground = true)
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val ext = MapitaTheme.colors
    val esUltima = pager.currentPage == pages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ext.brandDeep)
            .safeDrawingPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.sm), horizontalArrangement = Arrangement.End) {
            if (!esUltima) {
                TextButton(
                    onClick = onFinish,
                    colors = ButtonDefaults.textButtonColors(contentColor = ext.brandMint),
                    modifier = Modifier.height(Sizing.MinTouchTarget),
                ) { Text(stringResource(R.string.onb_skip), style = MaterialTheme.typography.labelLarge) }
            } else {
                Spacer(Modifier.height(Sizing.MinTouchTarget))
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
            PageContent(pages[index])
        }

        PageIndicator(
            count = pages.size,
            current = pager.currentPage,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = Spacing.lg),
        )
        MapitaButton(
            text = stringResource(if (esUltima) R.string.onb_start else R.string.onb_next),
            onClick = {
                if (esUltima) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
            style = MapitaButtonStyle.OnBrand,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = Sizing.ContentMaxWidth)
                .padding(horizontal = Spacing.xl)
                .padding(bottom = Spacing.xl),
        )
    }
}

@Composable
private fun PageContent(page: OnboardingPage) {
    val ext = MapitaTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (page.icon == null) {
            MapitaLogo(maxWidth = 240.dp)
        } else {
            Box(
                modifier = Modifier.size(128.dp).background(ext.brandMint.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(page.icon, contentDescription = null, tint = ext.brandMint, modifier = Modifier.size(64.dp)) }
        }
        Spacer(Modifier.height(Spacing.xl))
        Text(
            text = stringResource(page.title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = stringResource(page.body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PageIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    val ext = MapitaTheme.colors
    val description = stringResource(R.string.onb_page_indicator, current + 1, count)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        repeat(count) { i ->
            val selected = i == current
            val width by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dot")
            val color by animateColorAsState(if (selected) ext.brandMint else ext.brandMint.copy(alpha = 0.35f), label = "dotColor")
            Box(Modifier.height(8.dp).width(width).background(color, CircleShape))
        }
    }
}

@Preview(widthDp = 412, heightDp = 917)
@Composable
private fun OnboardingPreview() {
    MapitaTheme { OnboardingScreen(onFinish = {}) }
}

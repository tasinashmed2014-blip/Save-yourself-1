package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.ShieldLogoMark
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    settingsLoaded: Boolean,
    onboardingCompleted: Boolean,
    permissionExplained: Boolean,
    onNavigateNext: (isDashboard: Boolean, needsPermissions: Boolean) -> Unit
) {
    val scale = remember { Animatable(0.85f) }
    val alpha = remember { Animatable(0f) }
    var navigated by remember { mutableStateOf(false) }

    val latestOnboarding by rememberUpdatedState(onboardingCompleted)
    val latestPermissions by rememberUpdatedState(permissionExplained)
    val latestNavigate by rememberUpdatedState(onNavigateNext)

    fun proceedOnce() {
        if (navigated) return
        navigated = true
        when {
            latestOnboarding && latestPermissions -> latestNavigate(true, false)
            latestOnboarding -> latestNavigate(false, true)
            else -> latestNavigate(false, false)
        }
    }

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f)
    }
    // Navigate promptly once settings load
    LaunchedEffect(settingsLoaded) {
        if (settingsLoaded) {
            delay(500)
            proceedOnce()
        }
    }
    // Guaranteed safety fallback so the splash screen can NEVER hang forever
    LaunchedEffect(Unit) {
        delay(1_800)
        proceedOnce()
    }

    AmbientBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = ::proceedOnce
                )
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .scale(scale.value)
                    .alpha(alpha.value)
            ) {
                ShieldLogoMark(sizeDp = 84)
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Save Yourself",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Privacy-first DNS & digital wellbeing",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(28.dp))
                LinearProgressIndicator(
                    modifier = Modifier.size(width = 120.dp, height = 3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }
        }
    }
}

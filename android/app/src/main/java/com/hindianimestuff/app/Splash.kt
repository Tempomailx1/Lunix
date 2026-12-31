package com.hindianimestuff.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Launch animation: the logo springs in, an orange ring ripples out, then everything fades. */
@Composable
fun Splash(onDone: () -> Unit) {
    val logo = remember { Animatable(0.4f) }
    val ring = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
        delay(350)
        ring.animateTo(1f, tween(800))
        delay(150)
        fade.animateTo(0f, tween(300))
        onDone()
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(Color(0xFF08090D))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(120.dp).graphicsLayer {
            scaleX = 1f + ring.value * 1.4f; scaleY = scaleX; alpha = (1f - ring.value) * 0.5f
        }.clip(CircleShape).background(Color(0xFFFF5E00)))
        Image(painterResource(R.drawable.logo), "HindiAnimestuff",
            Modifier.size(120.dp).graphicsLayer { scaleX = logo.value; scaleY = logo.value }.clip(RoundedCornerShape(28.dp)))
    }
}

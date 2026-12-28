package com.agentsdeck.soascanner.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.theme.Soa
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onDone: () -> Unit) {
    SystemBars(darkStatusIcons = false, darkNavIcons = false)
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        delay(380)
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Soa.Accent), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                alpha = appear.value
                val s = 0.92f + 0.08f * appear.value
                scaleX = s
                scaleY = s
            }
        ) {
            Image(
                painter = painterResource(R.drawable.logo_gramedia),
                contentDescription = "Gramedia",
                modifier = Modifier.width(190.dp).aspectRatio(264.6f / 45.46f),
                colorFilter = ColorFilter.tint(Color.White)
            )
            Spacer(Modifier.height(14.dp))
            Text("SOA Scanner", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
            Spacer(Modifier.height(4.dp))
            Text("Recek EDP & Transfer Order", color = Color(0xBFFFFFFF), fontSize = 11.5.sp)
        }
    }
}

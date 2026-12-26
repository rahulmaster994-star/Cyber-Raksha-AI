package com.cyberraksha.ai.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberraksha.ai.ui.components.CyberBackgroundBox
import com.cyberraksha.ai.ui.components.CyberShieldPulse
import com.cyberraksha.ai.ui.components.CyberStatusBadge
import com.cyberraksha.ai.ui.theme.CyberCyan
import com.cyberraksha.ai.ui.theme.TextPrimary
import com.cyberraksha.ai.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun CyberSplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(850L)
        onFinished()
    }

    CyberBackgroundBox {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CyberShieldPulse(size = 112.dp, accentColor = CyberCyan)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "CYBER RAKSHA AI",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_together_for_a_safer_digital_india_5404bf"),
                fontSize = 13.sp,
                color = CyberCyan,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(20.dp))
            CyberStatusBadge(text = com.cyberraksha.ai.core.CurrentStrings.trf("f_autonomous_fraud_defense_377f9b"), color = CyberCyan)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_initializing_security_shields_99a3cd"),
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
    }
}

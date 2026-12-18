package com.teamhub.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teamhub.presentation.theme.TeamHubBrand
import com.teamhub.presentation.theme.TeamHubLogo

/**
 * Refined Welcome Screen per TH-03.5 Stage 4:
 * Showcases custom Team Hub logo, official tagline, and human-collaborative onboarding.
 */
@Composable
fun WelcomeScreen(
    onCreateTeamClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TeamHubLogo(size = 80.dp)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = TeamHubBrand.APP_NAME.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 4.sp,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Your team's work deserves a permanent home.",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 600.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = TeamHubBrand.TAGLINE,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 520.dp),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Projects are temporary. A team's identity, knowledge, and collective history should endure.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 520.dp),
            )

            Spacer(modifier = Modifier.height(36.dp))

            Button(
                onClick = onCreateTeamClick,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = "Establish Team Workspace",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
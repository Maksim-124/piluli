package ru.piluli.app.ui.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.piluli.app.R
import ru.piluli.app.ui.components.*
import ru.piluli.app.ui.theme.Lora

@Composable
fun OnboardingScreen(busy: Boolean, failed: Boolean, onChoose: (Boolean) -> Unit) {
    BotanicalBackground {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BrandBadge(size = 96)
            Spacer(Modifier.height(12.dp))
            Wordmark()
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.onboarding_welcome_title),
                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.onboarding_welcome_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftTag(text = stringResource(R.string.onboarding_tag_offline))
                SoftTag(text = stringResource(R.string.onboarding_tag_no_account))
            }
            Spacer(Modifier.height(40.dp))
            if (failed) Text(stringResource(R.string.intro_error))
            PillButton(text = stringResource(R.string.intro_create), onClick = { onChoose(true) }, enabled = !busy)
            TextButton(onClick = { onChoose(false) }, enabled = !busy) { Text(stringResource(R.string.intro_later)) }
        }
    }
}

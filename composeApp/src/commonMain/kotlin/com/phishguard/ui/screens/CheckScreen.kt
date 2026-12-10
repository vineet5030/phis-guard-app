package com.phishguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.phishguard.core.PlatformActions
import com.phishguard.core.Verdict
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.threatlog.ThreatLog
import com.phishguard.ui.components.FilterPills
import com.phishguard.ui.components.PgButton
import com.phishguard.ui.components.PgCard
import com.phishguard.ui.components.VerdictPanel
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Samples for the "try it" pills. */
private val samples = linkedMapOf(
    Strings.TrySms to "Dear customer, your SBI account will be blocked today. Update KYC immediately: http://sbi-kyc-update.xyz/login",
    Strings.TryLink to "https://paypa1-secure-login.top/verify",
    Strings.TryNumber to "+232 76 123 456",
)

/** Paste anything and see the verdict straight away. */
@Composable
fun CheckScreen(platform: PlatformActions, modifier: Modifier = Modifier) {
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Verdict?>(null) }
    var sample by remember { mutableStateOf<String?>(null) }

    fun runCheck() {
        if (input.isBlank()) return
        val v = PhishGuardEngine.checkAnything(input)
        result = v
        ThreatLog.record(v.channel, "Manual check", input.trim(), v, platform.timeLabel())
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
    ) {
        ScreenHeader(Strings.CheckTitle, Strings.CheckSub)
        FilterPills(
            options = samples.keys.toList(),
            selected = sample,
            label = { it ?: "" },
            onSelect = {
                sample = it
                input = samples.getValue(it!!)
                result = null
            },
        )
        OutlinedTextField(
            value = input,
            onValueChange = { input = it; result = null; sample = null },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(Strings.CheckHint, style = PgType.Body.copy(color = PgColors.TextMuted)) },
            minLines = 4,
            textStyle = PgType.Body.copy(color = PgColors.TextPrimary),
            shape = RoundedCornerShape(Dimens.CardRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PgColors.Accent,
                unfocusedBorderColor = PgColors.Outline,
                focusedContainerColor = PgColors.Surface,
                unfocusedContainerColor = PgColors.Surface,
                cursorColor = PgColors.Accent,
            ),
        )
        PgButton(Strings.CheckButton, onClick = ::runCheck, modifier = Modifier.fillMaxWidth(), enabled = input.isNotBlank())
        result?.let { v -> PgCard { VerdictPanel(v) } }
    }
}

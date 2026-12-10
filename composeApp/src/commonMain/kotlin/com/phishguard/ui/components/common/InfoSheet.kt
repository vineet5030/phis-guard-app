package com.phishguard.ui.components.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Android bottom sheet with a title; used for Help, About, filters and number lists. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PgColors.Surface,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
        ) {
            Text(title, style = PgType.Title)
            Spacer(Modifier.height(12.dp))
            content()
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** A bold line followed by a body paragraph, for help/about text. */
@Composable
fun InfoParagraph(heading: String, body: String) {
    Text(heading, style = PgType.Subtitle, modifier = Modifier.padding(top = 10.dp))
    Text(body, style = PgType.Body, modifier = Modifier.padding(top = 2.dp))
}

/** A heading that opens to show longer detail ("Learn more"), so the sheet stays easy to scan. */
@Composable
fun LearnMore(heading: String, body: String) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = !open }, contentPadding = PaddingValues(horizontal = 0.dp), modifier = Modifier.padding(top = 4.dp)) {
        Text((if (open) "▾ " else "▸ ") + heading, style = PgType.Subtitle.copy(color = PgColors.Cyan))
    }
    if (open) Text(body, style = PgType.Body)
}

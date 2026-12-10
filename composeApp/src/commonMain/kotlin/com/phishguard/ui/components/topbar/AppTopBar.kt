package com.phishguard.ui.components.topbar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.phishguard.ui.model.LocalPreviewMode
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * The bar at the top of every screen. It sits below Android's status bar
 * (edge-to-edge), shows the logo + app name, an optional screen title in the
 * middle, an optional live-status line, and action icons on the right.
 */
@Composable
fun AppTopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    status: String? = null,
    statusOk: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
        Row(
            Modifier.fillMaxWidth().height(Dimens.TopBarHeight).padding(horizontal = Dimens.ScreenPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandLogo()
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    buildAnnotatedString {
                        append(Strings.AppName)
                        withStyle(SpanStyle(color = PgColors.Green)) { append(" ${Strings.AppNameAccent}") }
                    },
                    style = if (title == null) PgType.AppTitle else PgType.Subtitle,
                )
                if (status != null) LiveDot(status, if (statusOk) PgColors.Green else PgColors.Warn)
            }
            if (title != null) {
                Text(title, style = PgType.Title, modifier = Modifier.padding(end = 4.dp))
            }
            actions()
        }
        HorizontalDivider(color = PgColors.Divider)
        if (LocalPreviewMode.current) PreviewBanner()
    }
}

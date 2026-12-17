package com.primortex.color.ui.components


import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import com.primortex.color.i18n.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.primortex.color.R
import com.primortex.color.ui.util.ContentMaxWidth

/**
 * Frame shared by the plain screens: a title bar, then [content].
 *
 * The title bar is not pinned. It slides away when the content scrolls up and comes back on
 * the first scroll down, so it never takes space from the content. While content is scrolled
 * the bar (and the status bar strip above it) uses the card color, which sets it apart from
 * the page it floats over.
 *
 * @param collapsingHeader false keeps the title bar in place, for screens that lay themselves
 *   out to fit the available height.
 * @param contentBehindBottomBar true lets [content] run to the bottom edge of the screen,
 *   behind the floating tab bar. The screen must then add the bottom of [innerPadding] to
 *   the end of its own scrolling content, so the last item can scroll clear of the bar.
 * @param contentMaxWidth on a wide window [content] gets no wider than this and is centered.
 *   [Dp.Infinity] for a screen that lays itself out for the full width.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    @StringRes titleRes: Int,
    innerPadding: PaddingValues,
    onBack: (() -> Unit)? = null,
    collapsingHeader: Boolean = true,
    contentBehindBottomBar: Boolean = false,
    contentMaxWidth: Dp = ContentMaxWidth,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollBehavior = if (collapsingHeader) {
        TopAppBarDefaults.enterAlwaysScrollBehavior()
    } else {
        TopAppBarDefaults.pinnedScrollBehavior()
    }
    Column(
        Modifier
            .fillMaxSize()
            .padding(
                bottom = if (contentBehindBottomBar) 0.dp else innerPadding.calculateBottomPadding()
            )
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) {
        TopAppBar(
            title = {
                Text(
                    stringResource(titleRes),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBackIosNew,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            },
            actions = actions,
            // The bar covers the status bar strip, so the strip changes color with it.
            windowInsets = WindowInsets(top = innerPadding.calculateTopPadding()),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            scrollBehavior = scrollBehavior
        )
        Column(
            Modifier
                .weight(1f)
                .align(Alignment.CenterHorizontally)
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = if (contentBehindBottomBar) 0.dp else 16.dp)
        ) {
            content()
        }
    }
}

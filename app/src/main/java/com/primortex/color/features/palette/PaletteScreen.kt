// com/primortex/color/features/palette/PaletteScreen.kt
package com.primortex.color.features.palette

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.primortex.color.i18n.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.primortex.color.R
import com.primortex.color.app.Palette
import com.primortex.color.app.PickedColor
import com.primortex.color.service.PaletteService
import com.primortex.color.service.argbToHex
import com.primortex.color.ui.components.ColorDetailsBottomSheet
import com.primortex.color.features.palettedetail.PaletteDetailScreen
import com.primortex.color.ui.components.ScreenScaffold
import com.primortex.color.ui.util.ContentMaxWidth
import com.primortex.color.ui.util.ListCellMinWidth
import com.primortex.color.ui.util.WideContentMaxWidth
import com.primortex.color.ui.util.WidthClass
import com.primortex.color.ui.util.windowWidthClass
import com.primortex.color.ui.theme.swatchMat
import com.primortex.color.ui.components.SwatchSection
import com.primortex.color.ui.TestTags
import com.primortex.color.ui.components.BuddyMood
import com.primortex.color.ui.components.ColorBuddy
import kotlinx.coroutines.delay
import com.primortex.color.ui.util.ltr


@Composable
fun PaletteRoute(
    innerPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onOpenPalette: (String) -> Unit,
    onOpenLiveCameraPicker: () -> Unit,
    onOpenRecentColors: () -> Unit,
    onOpenSavedColors: () -> Unit,
    onOpenSavedPalettes: () -> Unit,
    onOpenColorDetail: (PickedColor) -> Unit
) {
    val viewModel: PaletteViewModel = hiltViewModel()
    PaletteScreen(
        innerPadding = innerPadding,
        onOpenSettings = onOpenSettings,
        onOpenPalette = { palette ->
            viewModel.selectPalette(palette)
            onOpenPalette(palette.id)
        },
        onOpenLiveCameraPicker = onOpenLiveCameraPicker,
        onOpenRecentColors = onOpenRecentColors,
        onOpenSavedColors = onOpenSavedColors,
        onOpenSavedPalettes = onOpenSavedPalettes,
        onOpenColorDetail = onOpenColorDetail
    )
}

@Composable
fun PaletteListRoute(
    innerPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenPalette: (String) -> Unit,
    onOpenColorDetail: (PickedColor) -> Unit
) {
    val viewModel: PaletteListViewModel = hiltViewModel()
    // Wide windows show the chosen palette beside the list, not on a screen of its own.
    if (windowWidthClass() != WidthClass.Expanded) {
        PaletteListScreen(
            innerPadding = innerPadding,
            onBack = onBack,
            onOpenPalette = { palette ->
                viewModel.selectPalette(palette)
                onOpenPalette(palette.id)
            }
        )
        return
    }
    val palettes by viewModel.savedPalettes.collectAsState()
    var chosenId by rememberSaveable { mutableStateOf<String?>(null) }
    val chosen = palettes.firstOrNull { it.id == chosenId } ?: palettes.firstOrNull()
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(2f)) {
            PaletteListScreen(
                innerPadding = innerPadding,
                onBack = onBack,
                onOpenPalette = { palette ->
                    viewModel.selectPalette(palette)
                    chosenId = palette.id
                },
                selectedId = chosen?.id
            )
        }
        Box(Modifier.weight(3f)) {
            if (chosen != null) {
                PaletteDetailScreen(
                    innerPadding = innerPadding,
                    paletteId = chosen.id,
                    startInEditMode = false,
                    // After a delete the pane moves on to the first palette.
                    onBack = { chosenId = null },
                    onOpenColorDetail = onOpenColorDetail,
                    showBack = false
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteScreen(
    innerPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onOpenPalette: (Palette) -> Unit,
    onOpenLiveCameraPicker: () -> Unit,
    onOpenRecentColors: () -> Unit,
    onOpenSavedColors: () -> Unit,
    onOpenSavedPalettes: () -> Unit,
    onOpenColorDetail: (PickedColor) -> Unit
) {
    val viewModel: PaletteViewModel = hiltViewModel()
    val recents by viewModel.recents.collectAsState()
    val savedColors by viewModel.savedColors.collectAsState()
    val savedPalettes by viewModel.savedPalettes.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<PickedColor>>(emptyList()) }
    LaunchedEffect(searchQuery) {
        val q = searchQuery
        delay(120) // debounce typing
        suggestions = viewModel.searchSuggestions(q, limit = 10)
    }
    var detailPick by remember { mutableStateOf<PickedColor?>(null) }
    var showClearPalettesDialog by remember { mutableStateOf(false) }

    // Lists load a moment after launch; wait before calling the collection empty.
    val isEmpty = recents.isEmpty() && savedColors.isEmpty() && savedPalettes.isEmpty()
    var showWelcome by remember { mutableStateOf(false) }
    LaunchedEffect(isEmpty) {
        if (isEmpty) delay(300)
        showWelcome = isEmpty
    }

    // Wide windows: colors on the left, palettes on the right. Without palettes one column is enough.
    val twoColumns = windowWidthClass() == WidthClass.Expanded && savedPalettes.isNotEmpty()
    val paletteThreshold = if (twoColumns) 6 else 3
    val colorItems: LazyListScope.() -> Unit = {
        item {
            ColorSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSubmit = {
                    val top = suggestions.firstOrNull() ?: return@ColorSearchBar
                    viewModel.addSearchPick(PickedColor(argb = top.argb, name = top.name))
                    searchQuery = ""
                },
                onClear = { searchQuery = "" }
            )
        }

        if (suggestions.isNotEmpty()) {
            item { Spacer(Modifier.height(10.dp)) }

            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.suggestions),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }

            item { Spacer(Modifier.height(6.dp)) }

            items(suggestions) { s ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            detailPick = s
                            viewModel.addSearchPick(PickedColor(argb = s.argb, name = s.name))
                            searchQuery = ""
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .background(MaterialTheme.colorScheme.swatchMat, CircleShape)
                            .padding(3.dp)
                            .background(Color(s.argb), CircleShape)
                    )

                    Spacer(Modifier.width(12.dp))

                    Column {
                        Text(
                            text = s.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ltr(argbToHex(s.argb)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (showWelcome) {
            item { Spacer(Modifier.height(16.dp)) }
            item { WelcomeCard(onStartPicking = onOpenLiveCameraPicker) }
        }

        if (recents.isNotEmpty()) {
            item { Spacer(Modifier.height(16.dp)) }
            item {
                RecentCard(
                    recents = recents,
                    onOpenColor = { pick -> detailPick = pick },
                    onSeeMore = onOpenRecentColors
                )
            }
        }

        if (savedColors.isNotEmpty()) {
            item { Spacer(Modifier.height(16.dp)) }
            item {
                SwatchSection(
                    title = stringResource(R.string.saved_colors),
                    picks = savedColors.map { pick -> pick.copy(name = "") },
                    emptyMessage = stringResource(R.string.no_saved_colors),
                    onSwatchClick = { pick -> detailPick = pick },
                    threshold = 10,
                    showFooterToggle = false,
                    showEndSeeMore = true,
                    onEndSeeMore = onOpenSavedColors,
                    swatchSize = 48.dp,
                    swatchShape = CircleShape,
                    swatchLabelBelow = false,
                    actions = {
                        TextButton(onClick = onOpenSavedColors) {
                            Text(stringResource(R.string.see_more))
                        }
                    }
                )
            }
        }
    }

    val paletteItems: LazyListScope.(first: Boolean) -> Unit = { first ->
        if (savedPalettes.isNotEmpty()) {
            if (!first) item { Spacer(Modifier.height(16.dp)) }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        stringResource(R.string.saved_palettes),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenSavedPalettes) {
                        Text(stringResource(R.string.see_more))
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }

            run {
                val hasMoreThanThreshold = savedPalettes.size > paletteThreshold
                val visiblePalettes = if (hasMoreThanThreshold) {
                    savedPalettes.take(paletteThreshold)
                } else {
                    savedPalettes
                }
                itemsIndexed(visiblePalettes) { index, p ->
                    PaletteCard(
                        palette = p,
                        onOpen = { onOpenPalette(p) },
                        modifier = Modifier.testTag("${TestTags.PALETTE_SAVED_CARD_PREFIX}$index")
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (hasMoreThanThreshold) {
                    item { Spacer(Modifier.height(6.dp)) }
                    item {
                        FilledTonalButton(
                            onClick = onOpenSavedPalettes,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(stringResource(R.string.show_more))
                        }
                    }
                }
            }
        }
    }

    ScreenScaffold(
        R.string.my_colors,
        innerPadding,
        contentBehindBottomBar = true,
        contentMaxWidth = if (twoColumns) WideContentMaxWidth else ContentMaxWidth,
        actions = {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag(TestTags.SHELF_SETTINGS_BUTTON)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.settings_title)
                )
            }
        }
    ) {
        // The lists run behind the floating tab bar; this lets their ends scroll clear of it.
        val listPadding = PaddingValues(top = 4.dp, bottom = innerPadding.calculateBottomPadding() + 8.dp)
        if (twoColumns) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = listPadding) {
                    colorItems()
                    item { Spacer(Modifier.height(16.dp)) }
                }
                LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = listPadding) {
                    paletteItems(true)
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = listPadding) {
                colorItems()
                paletteItems(false)
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    detailPick?.let { picked ->
        ColorDetailsBottomSheet(
            detailsFor = viewModel::detailsFor,
            picked = picked,
            onDismiss = { detailPick = null },
            onOpenColorDetail = onOpenColorDetail,
        )
    }

    if (showClearPalettesDialog) {
        ConfirmClearDialog(
            title = stringResource(R.string.clear_saved_palettes_title),
            description = stringResource(R.string.clear_saved_palettes_description),
            onConfirm = {
                viewModel.clearPalettes()
                showClearPalettesDialog = false
            },
            onDismiss = { showClearPalettesDialog = false }
        )
    }
}

@Composable
fun PaletteListScreen(
    innerPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenPalette: (Palette) -> Unit,
    /** The palette that shows beside the list, on wide windows; it gets a highlight. */
    selectedId: String? = null,
) {
    val viewModel: PaletteListViewModel = hiltViewModel()
    val savedPalettes by viewModel.savedPalettes.collectAsState()
    var query by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    val filteredPalettes = remember(savedPalettes, query) {
        val lowered = query.trim().lowercase()
        if (lowered.isBlank()) {
            savedPalettes
        } else {
            savedPalettes.filter { palette ->
                palette.name.lowercase().contains(lowered) ||
                        palette.tags.any { it.lowercase().contains(lowered) } ||
                        palette.note.lowercase().contains(lowered)
            }
        }
    }

    ScreenScaffold(
        titleRes = R.string.saved_palettes,
        innerPadding = innerPadding,
        onBack = onBack,
        contentMaxWidth = WideContentMaxWidth,
        actions = {
            Box(Modifier.wrapContentSize(Alignment.TopEnd)) {
                IconButton(
                    onClick = { menuExpanded = true },
                    enabled = savedPalettes.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.more_options)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete_all)) },
                        onClick = {
                            menuExpanded = false
                            viewModel.clearPalettes()
                        }
                    )
                }
            }
        }
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.clear)
                        )
                    }
                }
            },
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        if (filteredPalettes.isEmpty()) {
            val emptyText = if (query.isBlank()) {
                stringResource(R.string.no_saved_palettes)
            } else {
                stringResource(R.string.no_matching_palettes)
            }
            Text(
                text = emptyText,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(ListCellMinWidth),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredPalettes) { palette ->
                    PaletteCard(
                        palette = palette,
                        onOpen = { onOpenPalette(palette) },
                        selected = palette.id == selectedId
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmClearDialog(
    title: String,
    description: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(description) },
        confirmButton = {
            Button(onClick = onConfirm) { Text(stringResource(R.string.clear)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun ColorSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit = {}
) {
    val prompts = remember {
        listOf(
            R.string.search_hint_one,
            R.string.search_hint_two,
            R.string.search_hint_three,
            R.string.search_hint_four,
            R.string.search_hint_five,
            R.string.search_hint_six,
            R.string.search_hint_seven,
            R.string.search_hint_eight,
            R.string.search_hint_nine,
            R.string.search_hint_ten
        )
    }.map { stringResource(it) }
    var focused by remember { mutableStateOf(false) }
    var idx by remember { mutableIntStateOf(0) }

    LaunchedEffect(query) {
        if (query.isBlank()) idx = 0
    }
    LaunchedEffect(focused, prompts) {
        while (true) {
            delay(2200L)
            if (!focused && query.isBlank()) idx = (idx + 1) % prompts.size
        }
    }

    Column {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            leadingIcon = {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.quick_color_lookup)
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { onSubmit() },
                onDone = { onSubmit() } // in case keyboard shows Done
            ),
            placeholder = {
                AnimatedContent(
                    targetState = prompts[idx],
                    transitionSpec = {
                        ((slideInVertically { it / 6 } + fadeIn(tween(160)))
                                togetherWith (slideOutVertically { -it / 6 } + fadeOut(tween(160)))
                                ).using(SizeTransform(clip = true))
                    },
                    label = "search-placeholder"
                ) { t ->
                    Text(
                        text = t,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

            },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = onClear) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.clear)
                        )
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
            shape = RoundedCornerShape(18.dp)
        )
    }
}

/** The latest pick, large, with the picks before it in a strip underneath. */
@Composable
private fun RecentCard(
    recents: List<PickedColor>,
    onOpenColor: (PickedColor) -> Unit,
    onSeeMore: () -> Unit
) {
    val latest = recents.first()
    val earlier = recents.drop(1).take(5)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenColor(latest) }
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColorBuddy(argb = latest.argb, size = 84.dp)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.recent_colors),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        latest.name.ifBlank { ltr(argbToHex(latest.argb)) },
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        ltr(argbToHex(latest.argb)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (earlier.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        earlier.forEach { pick ->
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { onOpenColor(pick) }
                                    .background(MaterialTheme.colorScheme.swatchMat)
                                    .padding(3.dp)
                                    .background(Color(pick.argb), CircleShape)
                            )
                        }
                    }
                    IconButton(onClick = onSeeMore) {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = stringResource(R.string.see_more)
                        )
                    }
                }
            }
        }
    }
}

/** Shown only while nothing has been picked or saved yet. */
@Composable
private fun WelcomeCard(onStartPicking: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                ColorBuddy(argb = 0xFF8ECAE6.toInt(), size = 60.dp, mood = BuddyMood.Sleepy)
                ColorBuddy(argb = 0xFFFFD166.toInt(), size = 84.dp, mood = BuddyMood.Sleepy)
                ColorBuddy(argb = 0xFFB8D8B8.toInt(), size = 52.dp, mood = BuddyMood.Sleepy)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.no_saved_colors),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onStartPicking) {
                Text(stringResource(R.string.live_picking))
            }
        }
    }
}

/** One saved palette: its colors as a strip of blocks, then name, tags and note. */
@Composable
private fun PaletteCard(
    palette: Palette,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    Surface(
        onClick = onOpen,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                palette.colors.take(PaletteService.MAX_COLORS_PER_PALETTE).forEach { p ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(p.argb))
                    )
                }
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    palette.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (palette.tags.isNotEmpty()) {
                    Text(
                        palette.tags.joinToString(" \u2022 "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (palette.note.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        palette.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

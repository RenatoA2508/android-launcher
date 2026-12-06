package com.renato.launcher.search

import com.renato.launcher.appearance.LocalLauncherColors
import com.renato.launcher.appearance.StatusBarOn
import com.renato.launcher.appearance.searchPanelColor
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renato.launcher.core.model.InstalledApp
import com.renato.launcher.notifications.NotificationBadgeStore
import com.renato.launcher.ui.components.AppContextMenu
import com.renato.launcher.ui.components.LauncherSearchBar
import com.renato.launcher.ui.components.LauncherAppIconWithBadge
import com.renato.launcher.ui.icons.PreloadLauncherAppIcons
import com.renato.launcher.ui.icons.rememberLauncherAppIcon
import com.renato.launcher.ui.interactions.launcherTransitionCombinedClickable
import com.renato.launcher.ui.interactions.launcherTransitionClickable

@Composable
fun SearchScreen(
    active: Boolean,
    apps: List<InstalledApp>,
    recentApps: List<InstalledApp>,
    recentSearchApps: List<InstalledApp>,
    favoriteApps: List<InstalledApp>,
    onAppClick: (
        InstalledApp,
        Boolean
    ) -> Unit,
    onAppInfo: (InstalledApp) -> Unit,
    onRemoveFavorite: (InstalledApp) -> Unit,
    onUninstallApp: (InstalledApp) -> Unit,
    onOpenAllApps: () -> Unit,
    onBack: () -> Unit
) {
    if (active) {
        SearchWindowEffect()
        if (LocalLauncherColors.current.custom) StatusBarOn(MaterialTheme.colorScheme.surface)
    }

    val notificationCounts by
        NotificationBadgeStore
            .counts
            .collectAsState()

    var query by remember {
        mutableStateOf("")
    }

    val focusRequester =
        remember {
            FocusRequester()
        }

    val focusManager =
        LocalFocusManager.current

    val keyboardController =
        LocalSoftwareKeyboardController.current

    val gridState =
        rememberLazyGridState()

    val density =
        LocalDensity.current

    val swipeDownThresholdPx =
        remember(density) {
            with(density) {
                72.dp.toPx()
            }
        }

    /*
     * Shared search engine.
     *
     * The index is built only when the installed
     * application list changes.
     */
    val searchEngine =
        remember(apps) {
            AppSearchEngine(
                apps =
                    apps
            )
        }

    /*
     * Search now consumes exactly the same ranking
     * engine as FavoritePickerScreen.
     */
    val results =
        remember(
            searchEngine,
            query
        ) {
            searchEngine.search(
                query =
                    query
            )
        }

    val favoriteAppKeys =
        remember(
            favoriteApps
        ) {
            favoriteApps
                .mapTo(
                    HashSet()
                ) { app ->
                    appKey(
                        app
                    )
                }
        }

    /*
     * Empty Search is intentionally one compact row per history section.
     * The repository also caps these lists at four; the take() calls keep the
     * layout invariant even if another caller supplies a larger list later.
     */
    val compactRecentApps =
        remember(
            recentApps
        ) {
            recentApps.take(
                4
            )
        }

    val compactRecentSearchApps =
        remember(
            recentSearchApps
        ) {
            recentSearchApps.take(
                4
            )
        }

    /*
     * Shared launcher icon cache.
     *
     * Empty Search:
     * preload immediately visible history.
     *
     * Typed Search:
     * preload the first results.
     */
    val iconsToPreload =
        if (query.isBlank()) {

            compactRecentApps +
                compactRecentSearchApps

        } else {

            results.take(
                12
            )
        }

    PreloadLauncherAppIcons(
        apps =
            iconsToPreload
                .distinctBy {
                    appKey(it)
                }
    )

    fun closeSearch() {

        keyboardController?.hide()

        focusManager.clearFocus()

        onBack()
    }

    /*
     * Swipe down closes Search only when the grid is
     * already at its top.
     */
    val swipeDownConnection =
        remember(
            gridState,
            swipeDownThresholdPx,
            keyboardController,
            focusManager,
            onBack
        ) {

            object :
                NestedScrollConnection {

                var accumulatedDownwardDrag =
                    0f

                var closeTriggered =
                    false

                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {

                    val isAtTop =
                        gridState
                            .firstVisibleItemIndex == 0 &&
                            gridState
                                .firstVisibleItemScrollOffset == 0

                    if (
                        source ==
                            NestedScrollSource.UserInput &&
                        isAtTop &&
                        available.y > 0f
                    ) {

                        accumulatedDownwardDrag +=
                            available.y

                        if (
                            !closeTriggered &&
                            accumulatedDownwardDrag >=
                                swipeDownThresholdPx
                        ) {

                            closeTriggered =
                                true

                            keyboardController
                                ?.hide()

                            focusManager
                                .clearFocus()

                            onBack()
                        }

                    } else if (
                        available.y < 0f ||
                        !isAtTop
                    ) {

                        accumulatedDownwardDrag =
                            0f

                        closeTriggered =
                            false
                    }

                    /*
                     * Observe the drag but don't consume
                     * it, so LazyVerticalGrid continues
                     * scrolling normally.
                     */
                    return Offset.Zero
                }

                override suspend fun onPreFling(
                    available: Velocity
                ): Velocity {

                    accumulatedDownwardDrag =
                        0f

                    closeTriggered =
                        false

                    return Velocity.Zero
                }
            }
        }

    BackHandler(enabled = active) {
        closeSearch()
    }

    /*
     * Search startup:
     *
     * frame 1 -> compose
     * frame 2 -> request focus
     * frame 3 -> show keyboard
     */
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect

        withFrameNanos { }

        focusRequester.requestFocus()

        withFrameNanos { }

        keyboardController?.show()
    }

    /*
     * New queries always begin at the top of the
     * result grid.
     */
    LaunchedEffect(query) {

        if (
            query.isNotBlank() &&
            (
                gridState
                    .firstVisibleItemIndex > 0 ||
                    gridState
                        .firstVisibleItemScrollOffset > 0
                )
        ) {

            gridState.scrollToItem(
                0
            )
        }
    }

    /*
     * testTagsAsResourceId keeps Search discoverable
     * by UI Automator for Baseline Profile generation.
     */
    Surface(
        modifier =
            Modifier
                .fillMaxSize()
                .semantics {
                    testTagsAsResourceId =
                        true
                }
                .testTag(
                    SEARCH_ROOT_TAG
                ),
        color =
            searchPanelColor()
    ) {

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
        ) {

            LauncherSearchBar(
                query =
                    query,
                onQueryChange = {
                    query = it
                },
                focusRequester =
                    focusRequester,
                onBack = {
                    closeSearch()
                },
                onClear = {
                    query = ""
                },
                onSubmit = {

                    results
                        .firstOrNull()
                        ?.let { app ->

                            onAppClick(
                                app,
                                true
                            )
                        }
                },
                fieldTestTag =
                    SEARCH_FIELD_TAG
            )

            LazyVerticalGrid(
                columns =
                    GridCells.Fixed(
                        4
                    ),
                state =
                    gridState,
                modifier =
                    Modifier
                        .weight(
                            1f
                        )
                        .fillMaxWidth()
                        .imePadding()
                        .nestedScroll(
                            swipeDownConnection
                        ),
                contentPadding =
                    PaddingValues(
                        start =
                            20.dp,
                        end =
                            20.dp,
                        top =
                            6.dp,
                        bottom =
                            16.dp
                    ),
                horizontalArrangement =
                    Arrangement.spacedBy(
                        8.dp
                    ),
                verticalArrangement =
                    Arrangement.spacedBy(
                        4.dp
                    )
            ) {

                /*
                 * =================================================
                 * EMPTY QUERY
                 * =================================================
                 */

                if (query.isBlank()) {

                    /*
                     * RECENT APPS
                     *
                     * A single compact row keeps empty Search inside the
                     * visible area above the keyboard.
                     */
                    if (
                        compactRecentApps
                            .isNotEmpty()
                    ) {
                        item(
                            key =
                                "recent-heading",
                            contentType =
                                "heading",
                            span = {
                                GridItemSpan(
                                    maxLineSpan
                                )
                            }
                        ) {
                            SearchSectionHeader(
                                title =
                                    "Recientes"
                            )
                        }

                        items(
                            items =
                                compactRecentApps,
                            key = {
                                    app ->

                                "recent:" +
                                    appKey(
                                        app
                                    )
                            },
                            contentType = {
                                "app"
                            }
                        ) {
                                app ->

                            SearchAppItem(
                                app =
                                    app,
                                compact =
                                    true,
                                isFavorite =
                                    appKey(app) in
                                        favoriteAppKeys,
                                notificationCount =
                                    NotificationBadgeStore
                                        .countFor(
                                            counts =
                                                notificationCounts,
                                            app =
                                                app
                                        ),
                                onClick = {
                                    onAppClick(
                                        app,
                                        false
                                    )
                                },
                                onAppInfo = {
                                    onAppInfo(
                                        app
                                    )
                                },
                                onRemoveFavorite = {
                                    onRemoveFavorite(
                                        app
                                    )
                                },
                                onUninstallApp = {
                                    onUninstallApp(
                                        app
                                    )
                                }
                            )
                        }
                    }

                    /*
                     * RECENTLY SEARCHED APPS
                     */
                    if (
                        compactRecentSearchApps
                            .isNotEmpty()
                    ) {
                        item(
                            key =
                                "recent-search-heading",
                            contentType =
                                "heading",
                            span = {
                                GridItemSpan(
                                    maxLineSpan
                                )
                            }
                        ) {
                            SearchSectionHeader(
                                title =
                                    "Buscadas recientemente"
                            )
                        }

                        items(
                            items =
                                compactRecentSearchApps,
                            key = {
                                    app ->

                                "searched:" +
                                    appKey(
                                        app
                                    )
                            },
                            contentType = {
                                "app"
                            }
                        ) {
                                app ->

                            SearchAppItem(
                                app =
                                    app,
                                compact =
                                    true,
                                isFavorite =
                                    appKey(app) in
                                        favoriteAppKeys,
                                notificationCount =
                                    NotificationBadgeStore
                                        .countFor(
                                            counts =
                                                notificationCounts,
                                            app =
                                                app
                                        ),
                                onClick = {
                                    /*
                                     * Opening an app from the saved searched row
                                     * is a second real use, so it graduates to
                                     * generic Recents instead of being recorded
                                     * as another typed-search launch.
                                     */
                                    onAppClick(
                                        app,
                                        false
                                    )
                                },
                                onAppInfo = {
                                    onAppInfo(
                                        app
                                    )
                                },
                                onRemoveFavorite = {
                                    onRemoveFavorite(
                                        app
                                    )
                                },
                                onUninstallApp = {
                                    onUninstallApp(
                                        app
                                    )
                                }
                            )
                        }
                    }

                    /*
                     * All Apps is always available from empty Search, even when
                     * history has not been populated yet.
                     */
                    item(
                        key =
                            "all-apps-launcher",
                        contentType =
                            "action",
                        span = {
                            GridItemSpan(
                                maxLineSpan
                            )
                        }
                    ) {
                        SearchAllAppsButton(
                            onClick = {
                                keyboardController
                                    ?.hide()

                                focusManager
                                    .clearFocus()

                                onOpenAllApps()
                            }
                        )
                    }

                } else if (
                    results.isEmpty()
                ) {

                    /*
                     * =================================================
                     * NO RESULTS
                     * =================================================
                     */
                    item(
                        key =
                            "no-results",
                        contentType =
                            "message",
                        span = {
                            GridItemSpan(
                                maxLineSpan
                            )
                        }
                    ) {

                        NoResultsState(
                            query =
                                query
                        )
                    }

                } else {

                    /*
                     * =================================================
                     * SEARCH RESULTS
                     * =================================================
                     *
                     * No heading.
                     * No result count.
                     *
                     * Results begin immediately below
                     * the search bar.
                     */
                    itemsIndexed(
                        items =
                            results,
                        key = {
                                _,
                                app ->

                            "result:" +
                                appKey(
                                    app
                                )
                        },
                        contentType = {
                                _,
                                _ ->

                            "app"
                        }
                    ) {
                            index,
                            app ->

                        SearchAppItem(
                            app =
                                app,
                            testTag =
                                "$SEARCH_RESULT_TAG_PREFIX$index",
                            isFavorite =
                                appKey(app) in
                                    favoriteAppKeys,
                            notificationCount =
                                NotificationBadgeStore
                                    .countFor(
                                        counts =
                                            notificationCounts,
                                        app =
                                            app
                                    ),
                            onClick = {
                                onAppClick(
                                    app,
                                    true
                                )
                            },
                            onAppInfo = {
                                onAppInfo(
                                    app
                                )
                            },
                            onRemoveFavorite = {
                                onRemoveFavorite(
                                    app
                                )
                            },
                            onUninstallApp = {
                                onUninstallApp(
                                    app
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(
    title: String
) {

    Text(
        text =
            title,
        modifier =
            Modifier.padding(
                top =
                    4.dp,
                bottom =
                    0.dp
            ),
        fontSize =
            15.sp,
        fontWeight =
            FontWeight.SemiBold,
        color =
            MaterialTheme
                .colorScheme
                .onSurface
    )
}

@Composable
private fun SearchAllAppsButton(
    onClick: () -> Unit
) {
    val shape =
        RoundedCornerShape(
            18.dp
        )

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    top =
                        8.dp
                ),
        shape =
            shape,
        color =
            MaterialTheme
                .colorScheme
                .surfaceContainer
                .copy(
                    alpha =
                        0.78f
                )
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag(
                        ALL_APPS_BUTTON_TAG
                    )
                    .heightIn(
                        min =
                            48.dp
                    )
                    .launcherTransitionClickable(
                        shape =
                            shape,
                        onClickLabel =
                            "Todas las aplicaciones",
                        onClick =
                            onClick
                    )
                    .padding(
                        horizontal =
                            16.dp,
                        vertical =
                            10.dp
                    ),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Text(
                text =
                    "Todas las aplicaciones",
                modifier =
                    Modifier.weight(
                        1f
                    ),
                fontSize =
                    15.sp,
                fontWeight =
                    FontWeight.SemiBold,
                color =
                    MaterialTheme
                        .colorScheme
                        .onSurface
            )

            Text(
                text =
                    "›",
                fontSize =
                    24.sp,
                color =
                    MaterialTheme
                        .colorScheme
                        .onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NoResultsState(
    query: String
) {

    Text(
        text =
            "No encontramos una aplicación para \"$query\".",
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    top =
                        40.dp,
                    start =
                        24.dp,
                    end =
                        24.dp
                ),
        textAlign =
            TextAlign.Center,
        fontSize =
            14.sp,
        color =
            MaterialTheme
                .colorScheme
                .onSurfaceVariant
    )
}

@Composable
private fun SearchAppItem(
    app: InstalledApp,
    testTag: String? = null,
    compact: Boolean = false,
    isFavorite: Boolean,
    notificationCount: Int,
    onClick: () -> Unit,
    onAppInfo: () -> Unit,
    onRemoveFavorite: () -> Unit,
    onUninstallApp: () -> Unit
) {
    val iconBitmap =
        rememberLauncherAppIcon(
            app
        )

    val hapticFeedback =
        LocalHapticFeedback.current

    var menuExpanded by
        remember(
            app.componentName,
            app.user
        ) {
            mutableStateOf(
                false
            )
        }

    /*
     * Search tiles are intentionally a little squarer than Home.
     * The pressed state illuminates this rounded rectangle instead
     * of showing a circular spot in the middle of the cell.
     */
    val shape =
        RoundedCornerShape(
            14.dp
        )

    Box(
        modifier =
            Modifier.fillMaxWidth()
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (
                            testTag != null
                        ) {
                            Modifier.testTag(
                                testTag
                            )
                        } else {
                            Modifier
                        }
                    )
                    .launcherTransitionCombinedClickable(
                        shape =
                            shape,
                        onClickLabel =
                            "Abrir ${app.label}",
                        onLongClickLabel =
                            "Opciones de ${app.label}",
                        onLongClick = {
                            hapticFeedback
                                .performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )

                            menuExpanded =
                                true
                        },
                        onClick =
                            onClick
                    )
                    .padding(
                        start =
                            3.dp,
                        end =
                            3.dp,
                        top =
                            if (
                                compact
                            ) {
                                8.dp
                            } else {
                                6.dp
                            },
                        bottom =
                            if (
                                compact
                            ) {
                                3.dp
                            } else {
                                6.dp
                            }
                    ),
            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {
            LauncherAppIconWithBadge(
                bitmap =
                    iconBitmap,
                contentDescription =
                    app.label,
                iconSize =
                    if (
                        compact
                    ) {
                        36.dp
                    } else {
                        44.dp
                    },
                notificationCount =
                    notificationCount
            )

            Spacer(
                modifier =
                    Modifier.height(
                        if (
                            compact
                        ) {
                            3.dp
                        } else {
                            5.dp
                        }
                    )
            )

            Text(
                text =
                    app.label,
                maxLines =
                    if (
                        compact
                    ) {
                        1
                    } else {
                        2
                    },
                overflow =
                    TextOverflow.Ellipsis,
                textAlign =
                    TextAlign.Center,
                fontSize =
                    if (
                        compact
                    ) {
                        11.sp
                    } else {
                        12.sp
                    },
                lineHeight =
                    if (
                        compact
                    ) {
                        12.sp
                    } else {
                        13.sp
                    },
                color =
                    MaterialTheme
                        .colorScheme
                        .onSurface
            )
        }

        AppContextMenu(
            expanded =
                menuExpanded,
            app =
                app,
            showRemoveFromHome =
                isFavorite,
            onDismiss = {
                menuExpanded =
                    false
            },
            onAppInfo = {
                menuExpanded =
                    false

                onAppInfo()
            },
            onRemoveFavorite = {
                menuExpanded =
                    false

                onRemoveFavorite()
            },
            onUninstallApp = {
                menuExpanded =
                    false

                onUninstallApp()
            }
        )
    }
}

@Composable
internal fun SearchWindowEffect() {

    val context =
        LocalContext.current

    val activity =
        remember(context) {
            context.findActivity()
        }

    DisposableEffect(
        activity
    ) {

        val window =
            activity?.window

        if (
            window != null &&
            Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.S
        ) {

            window.addFlags(
                WindowManager
                    .LayoutParams
                    .FLAG_BLUR_BEHIND
            )

            val attributes =
                window.attributes

            attributes
                .setBlurBehindRadius(
                    24
                )

            window.attributes =
                attributes
        }

        onDispose {

            if (
                window != null &&
                Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.S
            ) {

                val attributes =
                    window.attributes

                attributes
                    .setBlurBehindRadius(
                        0
                    )

                window.attributes =
                    attributes

                window.clearFlags(
                    WindowManager
                        .LayoutParams
                        .FLAG_BLUR_BEHIND
                )
            }
        }
    }
}

private fun Context.findActivity():
    Activity? {

    var currentContext =
        this

    while (
        currentContext is
            ContextWrapper
    ) {

        if (
            currentContext is Activity
        ) {
            return currentContext
        }

        currentContext =
            currentContext.baseContext
    }

    return null
}

private fun appKey(
    app: InstalledApp
): String {

    return "${app.user.hashCode()}:" +
        app.componentName
            .flattenToString()
}

/*
 * Stable automation identifiers used by
 * BaselineProfileGenerator.
 */
private const val SEARCH_ROOT_TAG =
    "launcher_search_root"

private const val SEARCH_FIELD_TAG =
    "launcher_search_field"

private const val SEARCH_RESULT_TAG_PREFIX =
    "launcher_search_result_"

private const val ALL_APPS_BUTTON_TAG =
    "launcher_all_apps_button"

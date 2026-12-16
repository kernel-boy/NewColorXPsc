package com.oneplus.newcolorxpsc.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.oneplus.newcolorxpsc.R
import com.oneplus.newcolorxpsc.SoftwareUpdateActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.oneplus.coloros17.ui.bottombar.AppVisualEffects
import com.oneplus.coloros17.ui.bottombar.ColorOs17BottomNavigationBar
import com.oneplus.coloros17.ui.bottombar.ColorOs17CardShape
import com.oneplus.coloros17.ui.bottombar.ColorOs17ScrollableScaffold
import com.oneplus.coloros17.ui.bottombar.ColorOsWindowDropdownPreference
import com.oneplus.coloros17.ui.bottombar.LocalAppVisualEffects
import com.oneplus.coloros17.ui.components.ColorOS17GroupedCard
import com.oneplus.coloros17.ui.components.ColorOS17HeroBannerCard
import com.oneplus.coloros17.ui.components.ColorOS17PreferenceRow
import com.oneplus.coloros17.ui.components.ColorOS17StatusCard
import com.oneplus.coloros17.ui.components.ColorOS17TopBar
import com.oneplus.coloros17.ui.components.SettingsCardRow
import com.oneplus.coloros17.ui.components.SettingsDivider
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsSection
import com.oneplus.coloros17.ui.components.SettingsSwitchPreference
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.glass.ColorOsLiquidIconBadge
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.system.DeviceDiagnostics
import com.oneplus.newcolorxpsc.system.RootAndLspHelper
import io.github.suqi8.coui.kmp.basic.NavigationItem
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Root navigation spring parameters for ColorOS 17 smooth transitions
private val RootPageSpring = spring<Float>(
    dampingRatio = 0.95f,
    stiffness = 375f,
    visibilityThreshold = 0.001f,
)
private val FastOutSlowInEase = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)

@Composable
fun NewColorXPscApp() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("newcolorxpsc_prefs", Context.MODE_PRIVATE)
    }
    var themeMode by remember {
        val saved = prefs.getString("theme_mode", AppThemeMode.DARK.name)
        val initial = AppThemeMode.entries.firstOrNull { it.name == saved } ?: AppThemeMode.DARK
        mutableStateOf(initial)
    }
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    val isLegacyFast = remember(context) { DeviceCompatibility.isLegacyOrLowEndFast(context) }
    var backgroundBlur by remember(isLegacyFast) { mutableStateOf(!isLegacyFast) }
    var glassOutline by remember(isLegacyFast) { mutableStateOf(!isLegacyFast) }
    LaunchedEffect(context) {
        val compat = withContext(Dispatchers.Default) { DeviceCompatibility.detect(context) }
        backgroundBlur = !compat.isLegacyOrLowEnd
        glassOutline = !compat.isLegacyOrLowEnd
    }
    var smootherCorners by remember { mutableStateOf(true) }
    var hideBottomLabels by remember { mutableStateOf(false) }
    var mainPageSwipeEnabled by remember { mutableStateOf(true) }
    var moduleSafeMode by remember {
        mutableStateOf(
            LspServiceBridge.getBoolean(
                context,
                LspPrefs.KEY_SAFE_MODE,
                LspPrefs.DEFAULT_SAFE_MODE,
            ),
        )
    }

    val visualEffects = remember(backgroundBlur, glassOutline) {
        AppVisualEffects(
            backgroundBlur = backgroundBlur,
            outline = glassOutline,
            animationBlur = backgroundBlur,
        )
    }

    ColorOS17Theme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalAppVisualEffects provides visualEffects,
            LocalLauncherIcon provides rememberLauncherIcon(),
        ) {
            NewColorXPscContent(
                themeMode = themeMode,
                onThemeModeChange = {
                    themeMode = it
                    prefs.edit().putString("theme_mode", it.name).apply()
                },
                smootherCorners = smootherCorners,
                onSmootherCornersChange = { smootherCorners = it },
                backgroundBlur = backgroundBlur,
                onBackgroundBlurChange = { backgroundBlur = it },
                glassOutline = glassOutline,
                onGlassOutlineChange = { glassOutline = it },
                hideBottomLabels = hideBottomLabels,
                onHideBottomLabelsChange = { hideBottomLabels = it },
                mainPageSwipeEnabled = mainPageSwipeEnabled,
                onMainPageSwipeEnabledChange = { mainPageSwipeEnabled = it },
                moduleSafeMode = moduleSafeMode,
                onModuleSafeModeChange = {
                    moduleSafeMode = it
                    LspServiceBridge.setBoolean(LspPrefs.KEY_SAFE_MODE, it)
                },
            )
        }
    }
}

@Composable
private fun NewColorXPscContent(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    smootherCorners: Boolean,
    onSmootherCornersChange: (Boolean) -> Unit,
    backgroundBlur: Boolean,
    onBackgroundBlurChange: (Boolean) -> Unit,
    glassOutline: Boolean,
    onGlassOutlineChange: (Boolean) -> Unit,
    hideBottomLabels: Boolean,
    onHideBottomLabelsChange: (Boolean) -> Unit,
    mainPageSwipeEnabled: Boolean,
    onMainPageSwipeEnabledChange: (Boolean) -> Unit,
    moduleSafeMode: Boolean,
    onModuleSafeModeChange: (Boolean) -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    val scrollPos = remember { Animatable(0f) }
    var dragScrollPos by remember { mutableStateOf<Float?>(null) }
    var inFlightTargetTab by remember { mutableIntStateOf(0) }
    var directJumpPair by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val directJumpProgress = remember { Animatable(0f) }
    var directJumpDragOverride by remember { mutableStateOf<Float?>(null) }
    var transitionJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val mountedTabs = remember { mutableStateListOf(true, false, false) }
    var isModuleOverlayOpen by remember { mutableStateOf(false) }
    var isBottomBarHiddenOnModules by remember { mutableStateOf(false) }

    fun currentContinuousPos(): Float = (dragScrollPos ?: scrollPos.value).coerceIn(0f, 2f)
    fun currentDirectProgress(): Float = (directJumpDragOverride ?: directJumpProgress.value).coerceIn(0f, 1f)

    val prefs = remember(context) {
        context.getSharedPreferences("newcolorxpsc_prefs", Context.MODE_PRIVATE)
    }
    var selectedLanguage by remember {
        val saved = prefs.getString("language", AppLanguage.SYSTEM.name)
        val initial = AppLanguage.entries.firstOrNull { it.name == saved } ?: AppLanguage.SYSTEM
        mutableStateOf(initial)
    }
    val resolvedLang = remember(selectedLanguage) { resolveLanguage(selectedLanguage) }
    val strings = remember(selectedLanguage) { stringsFor(selectedLanguage) }

    CompositionLocalProvider(LocalAppLang provides resolvedLang) {

    val lspConnected by LspServiceBridge.isConnected.collectAsState()

    var diagnostics by remember {
        mutableStateOf(
            DeviceDiagnostics(
                model = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
                marketName = android.os.Build.MODEL,
                androidVersion = android.os.Build.VERSION.RELEASE,
                apiLevel = android.os.Build.VERSION.SDK_INT,
                colorOsVersion = "ColorOS",
                buildDisplayId = android.os.Build.DISPLAY,
                kernelVersion = System.getProperty("os.version") ?: "Unknown",
                rootStatus = "...",
                isRootAvailable = false,
                isLsposedConnected = RootAndLspHelper.isLsposedModuleActive(),
            ),
        )
    }

    LaunchedEffect(Unit) {
        diagnostics = RootAndLspHelper.collectDiagnostics()
    }

    val moduleApps = rememberModuleApps(strings, resolvedLang)

    LaunchedEffect(lspConnected) {
        diagnostics = diagnostics.copy(isLsposedConnected = lspConnected)
    }

    var showRestartDialog by remember { mutableStateOf(false) }
    var showLsposedDialog by remember { mutableStateOf(false) }

    val navItems = remember(strings) {
        listOf(
            NavigationItem(strings.navHome, Icons.Rounded.Home),
            NavigationItem(strings.navModules, Icons.Rounded.Apps),
            NavigationItem(strings.navSettings, Icons.Rounded.Settings),
        )
    }
    val selectedIcons = remember {
        listOf(Icons.Rounded.Home, Icons.Rounded.Apps, Icons.Rounded.Settings)
    }
    val unselectedIcons = remember {
        listOf(Icons.Outlined.Home, Icons.Outlined.Apps, Icons.Outlined.Settings)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.surfacePage),
    ) {
        val pageWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val modulesVisibleForOverlay by remember {
            derivedStateOf {
                directJumpPair == null && kotlin.math.abs(currentContinuousPos() - 1f) < 0.999f
            }
        }
        val overlayActiveOnModules = isModuleOverlayOpen && modulesVisibleForOverlay
        val bottomBarShouldHide = isBottomBarHiddenOnModules && modulesVisibleForOverlay

        val swipeEnabled = mainPageSwipeEnabled && !overlayActiveOnModules
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(swipeEnabled, pageWidthPx) {
                    if (!swipeEnabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var totalDragX = 0f
                        var canConsumeHorizontal = false
                        val dragStart = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                            val pos = currentContinuousPos()
                            val allow = if (directJumpPair != null) {
                                true
                            } else {
                                (overSlop < 0f && pos < 1.995f) || (overSlop > 0f && pos > 0.005f)
                            }
                            if (allow) {
                                canConsumeHorizontal = true
                                change.consume()
                                totalDragX = overSlop
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                            }
                        }
                        if (dragStart != null && canConsumeHorizontal) {
                            val wasAnimating = transitionJob?.isActive == true
                            transitionJob?.cancel()
                            val dj = directJumpPair
                            if (dj != null) {
                                val jumpDir = if (dj.second > dj.first) -1f else 1f
                                val startP = currentDirectProgress()
                                val prevTarget = inFlightTargetTab
                                var handedOffToAnim = false
                                directJumpDragOverride = (startP + (totalDragX * jumpDir) / pageWidthPx).coerceIn(0f, 1f)
                                try {
                                    val finished = horizontalDrag(dragStart.id) { change: PointerInputChange ->
                                        val delta = change.positionChange().x
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        totalDragX += delta
                                        directJumpDragOverride = (startP + (totalDragX * jumpDir) / pageWidthPx).coerceIn(0f, 1f)
                                        change.consume()
                                    }
                                    val pNow = (directJumpDragOverride ?: startP).coerceIn(0f, 1f)
                                    val rawVelX = if (finished) {
                                        velocityTracker.calculateVelocity().x.coerceIn(-8000f, 8000f)
                                    } else {
                                        0f
                                    }
                                    val dirVel = rawVelX * jumpDir
                                    val flingForward = dirVel > 450f
                                    val flingBack = dirVel < -450f
                                    val netDeltaP = pNow - startP
                                    val commit = when {
                                        flingForward -> true
                                        flingBack -> false
                                        wasAnimating && kotlin.math.abs(netDeltaP) < 0.08f -> {
                                            if (prevTarget == dj.second && netDeltaP >= -0.02f) {
                                                true
                                            } else if (prevTarget == dj.first && netDeltaP <= 0.02f) {
                                                false
                                            } else {
                                                pNow >= 0.5f
                                            }
                                        }
                                        netDeltaP > 0f -> (startP < 0.02f && pNow >= 0.28f) || netDeltaP >= 0.28f || pNow >= 0.5f
                                        netDeltaP < 0f -> !((startP > 0.98f && pNow <= 0.72f) || netDeltaP <= -0.28f || pNow < 0.5f)
                                        else -> pNow >= 0.5f
                                    }
                                    val finalTab = if (commit) dj.second else dj.first
                                    selectedTab = finalTab
                                    inFlightTargetTab = finalTab
                                    val targetP = if (commit) 1f else 0f
                                    val jumpVel = dirVel / pageWidthPx
                                    handedOffToAnim = true
                                    transitionJob = scope.launch {
                                        directJumpProgress.snapTo(pNow)
                                        directJumpDragOverride = null
                                        directJumpProgress.animateTo(
                                            targetValue = targetP,
                                            animationSpec = RootPageSpring,
                                            initialVelocity = jumpVel,
                                        )
                                        scrollPos.snapTo(finalTab.toFloat())
                                        directJumpPair = null
                                    }
                                } finally {
                                    if (!handedOffToAnim) {
                                        directJumpDragOverride = null
                                    }
                                }
                            } else {
                                val startPos = currentContinuousPos()
                                val prevTarget = inFlightTargetTab
                                var handedOffToAnim = false
                                dragScrollPos = (startPos - totalDragX / pageWidthPx).coerceIn(0f, 2f)
                                try {
                                    val finished = horizontalDrag(dragStart.id) { change: PointerInputChange ->
                                        val delta = change.positionChange().x
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        totalDragX += delta
                                        dragScrollPos = (startPos - totalDragX / pageWidthPx).coerceIn(0f, 2f)
                                        change.consume()
                                    }
                                    val pEnd = (dragScrollPos ?: startPos).coerceIn(0f, 2f)
                                    val rawVelX = if (finished) {
                                        velocityTracker.calculateVelocity().x.coerceIn(-8000f, 8000f)
                                    } else {
                                        0f
                                    }
                                    val pageVel = -rawVelX / pageWidthPx
                                    val flingThreshold = 450f / pageWidthPx
                                    val targetTab = computeContinuousTabTarget(
                                        startPos = startPos,
                                        endPos = pEnd,
                                        pageVelocity = pageVel,
                                        flingThreshold = flingThreshold,
                                        previousTarget = prevTarget,
                                        wasAnimating = wasAnimating,
                                    )
                                    selectedTab = targetTab
                                    inFlightTargetTab = targetTab
                                    handedOffToAnim = true
                                    transitionJob = scope.launch {
                                        scrollPos.snapTo(pEnd)
                                        dragScrollPos = null
                                        scrollPos.animateTo(
                                            targetValue = targetTab.toFloat(),
                                            animationSpec = RootPageSpring,
                                            initialVelocity = pageVel,
                                        )
                                    }
                                } finally {
                                    if (!handedOffToAnim) {
                                        dragScrollPos = null
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            for (pageIndex in 0..2) {
                val isPageVisible by remember(pageIndex) {
                    derivedStateOf {
                        val dj = directJumpPair
                        if (dj != null) {
                            pageIndex == dj.first || pageIndex == dj.second
                        } else {
                            kotlin.math.abs(currentContinuousPos() - pageIndex.toFloat()) < 0.999f
                        }
                    }
                }
                if ((selectedTab == pageIndex || isPageVisible) && !mountedTabs[pageIndex]) {
                    mountedTabs[pageIndex] = true
                }
                val shouldMount = mountedTabs[pageIndex] ||
                    selectedTab == pageIndex ||
                    isPageVisible

                if (shouldMount) {
                    val zIdx = if (pageIndex == selectedTab) 1f else if (isPageVisible) 0f else -1f
                    val modulesActive = pageIndex == 1 && isPageVisible
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(zIdx)
                            .graphicsLayer {
                                val dj = directJumpPair
                                val tx: Float
                                val vis: Boolean
                                if (dj != null) {
                                    val (from, to) = dj
                                    val p = currentDirectProgress()
                                    val dir = if (to > from) 1f else -1f
                                    when (pageIndex) {
                                        from -> {
                                            vis = true
                                            tx = -dir * p * pageWidthPx
                                        }
                                        to -> {
                                            vis = true
                                            tx = dir * (1f - p) * pageWidthPx
                                        }
                                        else -> {
                                            vis = false
                                            tx = pageWidthPx * 2f
                                        }
                                    }
                                } else {
                                    val pos = currentContinuousPos()
                                    val offsetPages = pageIndex.toFloat() - pos
                                    vis = kotlin.math.abs(offsetPages) < 0.999f
                                    tx = if (vis) offsetPages * pageWidthPx else pageWidthPx * 2f
                                }
                                translationX = tx
                                alpha = if (vis) 1f else 0f
                            },
                    ) {
                        when (pageIndex) {
                            0 -> HomeTab(
                                strings = strings,
                                language = selectedLanguage,
                                diagnostics = diagnostics,
                                onRefreshDiagnostics = {
                                    scope.launch {
                                        diagnostics = RootAndLspHelper.collectDiagnostics()
                                    }
                                },
                                onOpenLsposed = {
                                    if (!RootAndLspHelper.openLsposedManager(context)) {
                                        showLsposedDialog = true
                                    }
                                },
                                onHeroLongPress = {
                                    context.startActivity(
                                        Intent(context, SoftwareUpdateActivity::class.java).putExtra(
                                            "language",
                                            selectedLanguage.name,
                                        ),
                                    )
                                },
                            )
                            1 -> ModulesTabContent(
                                resolvedApps = moduleApps,
                                strings = strings,
                                isLsposedConnected = diagnostics.isLsposedConnected,
                                isTabActive = modulesActive,
                                onOpenLsposed = {
                                    if (!RootAndLspHelper.openLsposedManager(context)) {
                                        showLsposedDialog = true
                                    }
                                },
                                onRestartSystemUi = { showRestartDialog = true },
                                onOverlayOpenChange = { isModuleOverlayOpen = it },
                                onBottomBarHiddenChange = { isBottomBarHiddenOnModules = it },
                            )
                            else -> SettingsTab(
                                strings = strings,
                                language = selectedLanguage,
                                onLanguageChange = {
                                    selectedLanguage = it
                                    prefs.edit().putString("language", it.name).apply()
                                },
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                smootherCorners = smootherCorners,
                                backgroundBlur = backgroundBlur,
                                glassOutline = glassOutline,
                                hideBottomLabels = hideBottomLabels,
                                mainPageSwipeEnabled = mainPageSwipeEnabled,
                                moduleSafeMode = moduleSafeMode,
                                diagnostics = diagnostics,
                                onShareBugReport = { RootAndLspHelper.shareBugReport(context, diagnostics) },
                                onRestartSystemUi = { showRestartDialog = true },
                                onOpenLsposed = {
                                    if (!RootAndLspHelper.openLsposedManager(context)) {
                                        showLsposedDialog = true
                                    }
                                },
                                onSmootherCornersChange = onSmootherCornersChange,
                                onBackgroundBlurChange = onBackgroundBlurChange,
                                onGlassOutlineChange = onGlassOutlineChange,
                                onHideBottomLabelsChange = onHideBottomLabelsChange,
                                onMainPageSwipeEnabledChange = onMainPageSwipeEnabledChange,
                                onModuleSafeModeChange = onModuleSafeModeChange,
                            )
                        }
                    }
                }
            }
        }

        val bottomBarAlpha = remember { Animatable(1f) }
        var bottomBarInFront by remember { mutableStateOf(true) }
        LaunchedEffect(bottomBarShouldHide) {
            if (bottomBarShouldHide) {
                bottomBarAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
                )
                bottomBarInFront = false
            } else {
                bottomBarInFront = true
                delay(90)
                bottomBarAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                )
            }
        }
        ColorOs17BottomNavigationBar(
            items = navItems,
            selectedIndex = selectedTab,
            onItemSelected = { index ->
                if (!bottomBarInFront || bottomBarShouldHide) return@ColorOs17BottomNavigationBar
                val curDj = directJumpPair
                val curDjP = currentDirectProgress()
                val curContinuous = currentContinuousPos()
                val alreadySettled = curDj == null && kotlin.math.abs(curContinuous - index.toFloat()) < 0.002f
                if (alreadySettled) return@ColorOs17BottomNavigationBar
                selectedTab = index
                inFlightTargetTab = index
                transitionJob?.cancel()
                directJumpDragOverride = null
                dragScrollPos = null
                transitionJob = scope.launch {
                    if (curDj != null) {
                        when (index) {
                            curDj.first -> {
                                val reverseStart = (1f - curDjP).coerceIn(0f, 1f)
                                directJumpPair = curDj.second to index
                                directJumpProgress.snapTo(reverseStart)
                                directJumpProgress.animateTo(1f, RootPageSpring)
                                scrollPos.snapTo(index.toFloat())
                                directJumpPair = null
                            }
                            curDj.second -> {
                                directJumpProgress.snapTo(curDjP)
                                directJumpProgress.animateTo(1f, RootPageSpring)
                                scrollPos.snapTo(index.toFloat())
                                directJumpPair = null
                            }
                            else -> {
                                // Jumping from Home <-> Settings into Modules (1): align Home/Settings seamlessly
                                val seamlessStart = if (curDjP < 0.5f) {
                                    if (curDj.first == 0) curDjP else 2f - curDjP
                                } else {
                                    val rem = 1f - curDjP
                                    if (curDj.second == 0) rem else 2f - rem
                                }
                                directJumpPair = null
                                scrollPos.snapTo(seamlessStart)
                                scrollPos.animateTo(index.toFloat(), RootPageSpring)
                            }
                        }
                    } else {
                        val startTab = curContinuous.roundToInt().coerceIn(0, 2)
                        val isRestingOnTab = kotlin.math.abs(curContinuous - startTab.toFloat()) < 0.02f
                        if (isRestingOnTab && kotlin.math.abs(index - startTab) == 2) {
                            directJumpPair = startTab to index
                            directJumpProgress.snapTo(0f)
                            directJumpProgress.animateTo(1f, RootPageSpring)
                            scrollPos.snapTo(index.toFloat())
                            directJumpPair = null
                        } else {
                            scrollPos.snapTo(curContinuous)
                            scrollPos.animateTo(index.toFloat(), RootPageSpring)
                        }
                    }
                }
            },
            selectedIcons = selectedIcons,
            unselectedIcons = unselectedIcons,
            hideLabels = hideBottomLabels,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(if (bottomBarInFront) 10f else -1f)
                .graphicsLayer {
                    val a = bottomBarAlpha.value.coerceIn(0f, 1f)
                    alpha = a
                    translationY = (1f - a) * 28.dp.toPx()
                },
        )
    }

    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            containerColor = tokens.surfaceCardElevated,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            title = { Text(strings.restartDialogTitle) },
            text = { Text(strings.restartDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartDialog = false
                        scope.launch {
                            val res = RootAndLspHelper.restartSystemUi()
                            val msg = if (res.success) strings.restartSuccess else strings.restartFailed
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text(strings.actionConfirm, color = tokens.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartDialog = false }) {
                    Text(strings.actionCancel, color = tokens.textSecondary)
                }
            },
        )
    }

    if (showLsposedDialog) {
        val statusMsg = if (diagnostics.isLsposedConnected) {
            strings.lsposedDialogMessageConnected
        } else {
            strings.lsposedDialogMessageDisconnected
        }
        AlertDialog(
            onDismissRequest = { showLsposedDialog = false },
            containerColor = tokens.surfaceCardElevated,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            title = { Text(strings.settingLsposed) },
            text = { Text(statusMsg) },
            confirmButton = {
                TextButton(onClick = { showLsposedDialog = false }) {
                    Text(strings.actionOk, color = tokens.primary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("LSPosed Dialer Code", "*#*#5776733#*#*"))
                        Toast.makeText(context, "*#*#5776733#*#*", Toast.LENGTH_SHORT).show()
                        showLsposedDialog = false
                    },
                ) {
                    Text(strings.scopeBannerCopy, color = tokens.textSecondary)
                }
            },
        )
    }
    }
}

private fun computeContinuousTabTarget(
    startPos: Float,
    endPos: Float,
    pageVelocity: Float,
    flingThreshold: Float,
    previousTarget: Int,
    wasAnimating: Boolean,
): Int {
    val netDrag = endPos - startPos
    val anchor = startPos.roundToInt().coerceIn(0, 2)
    if (pageVelocity > flingThreshold) {
        return if (netDrag >= -0.05f) {
            maxOf(anchor + 1, kotlin.math.ceil(endPos).toInt()).coerceIn(0, 2)
        } else {
            kotlin.math.ceil(endPos).toInt().coerceIn(0, 2)
        }
    }
    if (pageVelocity < -flingThreshold) {
        return if (netDrag <= 0.05f) {
            minOf(anchor - 1, kotlin.math.floor(endPos).toInt()).coerceIn(0, 2)
        } else {
            kotlin.math.floor(endPos).toInt().coerceIn(0, 2)
        }
    }
    if (wasAnimating && kotlin.math.abs(netDrag) < 0.08f) {
        if ((previousTarget - startPos) * netDrag >= -0.02f) {
            return previousTarget.coerceIn(0, 2)
        }
    }
    val isRestingStart = kotlin.math.abs(startPos - anchor.toFloat()) < 0.02f
    if (netDrag > 0f) {
        val localFloor = kotlin.math.floor(endPos).toInt()
        if (endPos >= localFloor + 0.28f && netDrag >= 0.28f) {
            return (localFloor + 1).coerceIn(0, 2)
        }
        if ((isRestingStart && endPos >= anchor + 0.28f) || (endPos >= anchor + 0.28f && netDrag > 0.08f)) {
            return (anchor + 1).coerceIn(0, 2)
        }
    } else if (netDrag < 0f) {
        val localCeil = kotlin.math.ceil(endPos).toInt()
        if (endPos <= localCeil - 0.28f && netDrag <= -0.28f) {
            return (localCeil - 1).coerceIn(0, 2)
        }
        if ((isRestingStart && endPos <= anchor - 0.28f) || (endPos <= anchor - 0.28f && netDrag < -0.08f)) {
            return (anchor - 1).coerceIn(0, 2)
        }
    }
    return endPos.roundToInt().coerceIn(0, 2)
}

@Composable
private fun HomeTab(
    strings: AppStrings,
    language: AppLanguage,
    diagnostics: DeviceDiagnostics,
    onRefreshDiagnostics: () -> Unit,
    onOpenLsposed: () -> Unit,
    onHeroLongPress: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val lang = LocalAppLang.current
    val isNarrowScreen = LocalConfiguration.current.screenWidthDp < 340
    val appVersionName = com.oneplus.newcolorxpsc.BuildConfig.VERSION_NAME
    val heroAvatarShape = remember { RoundedCornerShape(16.dp) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val lspConnected by LspServiceBridge.isConnected.collectAsState()
    var recommendedApps by remember { mutableStateOf<List<com.oneplus.newcolorxpsc.system.RecommendedScopeApp>>(emptyList()) }
    var selectedScope by remember { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(context, lifecycleOwner, lspConnected) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val (apps, scope) = withContext(Dispatchers.IO) {
                DeviceCompatibility.getRecommendedScopeApps(context) to
                    (if (lspConnected) LspServiceBridge.selectedScope() else null)
            }
            recommendedApps = apps
            selectedScope = scope
            awaitCancellation()
        }
    }
    val missingScopeApps = selectedScope?.let { scope ->
        recommendedApps.filter { it.installed && it.packageName !in scope }
    } ?: recommendedApps
    var scopeExpanded by remember { mutableStateOf(true) }

    ColorOs17ScrollableScaffold(
        title = strings.navHome,
        horizontalPadding = if (isTablet) 32.dp else 16.dp,
        verticalSpacing = 12.dp,
        maxContentWidth = if (isTablet) 840.dp else 760.dp,
    ) {
        item(key = "home_hero") {
            ColorOS17HeroBannerCard(
                title = "NewColorXPsc",
                subtitle = "$appVersionName · ${diagnostics.colorOsVersion}",
                detail = diagnostics.marketName,
                onLongPress = onHeroLongPress,
                trailingContent = {
                    Box(
                        modifier = Modifier.size(74.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = LocalLauncherIcon.current,
                            contentDescription = "NewColorXPsc Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(70.dp)
                                .clip(heroAvatarShape)
                                .border(1.2.dp, Color.White.copy(alpha = 0.36f), heroAvatarShape),
                        )
                        if (diagnostics.isLsposedConnected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF4BE38D),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0E1B33)),
                            )
                        }
                    }
                },
            )
        }
        item(key = "home_status_row") {
            if (isNarrowScreen) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ColorOS17StatusCard(
                        title = strings.rootStatusTitle,
                        value = diagnostics.rootStatus,
                        accentColor = if (diagnostics.isRootAvailable) tokens.heroGreenAccent else tokens.textSecondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ColorOS17StatusCard(
                        title = strings.lsposedTitle,
                        value = if (diagnostics.isLsposedConnected) strings.lsposedConnected else strings.lsposedNotConnected,
                        accentColor = if (diagnostics.isLsposedConnected) tokens.heroGreenAccent else tokens.textSecondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ColorOS17StatusCard(
                        title = strings.rootStatusTitle,
                        value = diagnostics.rootStatus,
                        accentColor = if (diagnostics.isRootAvailable) tokens.heroGreenAccent else tokens.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    ColorOS17StatusCard(
                        title = strings.lsposedTitle,
                        value = if (diagnostics.isLsposedConnected) strings.lsposedConnected else strings.lsposedNotConnected,
                        accentColor = if (diagnostics.isLsposedConnected) tokens.heroGreenAccent else tokens.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (!diagnostics.isRootAvailable || !diagnostics.isLsposedConnected) {
            item(key = "home_setup_banner") {
                SetupRequirementsBanner(
                    strings = strings,
                    isRootAvailable = diagnostics.isRootAvailable,
                    isLsposedConnected = diagnostics.isLsposedConnected,
                    onRefresh = {
                        hapticClick()
                        onRefreshDiagnostics()
                    },
                    onOpenLsposed = {
                        hapticClick()
                        onOpenLsposed()
                    },
                )
            }
        }
        if (missingScopeApps.isNotEmpty()) {
            item(key = "home_scope_banner") {
                RecommendedScopeBanner(
                    strings = strings,
                    lang = lang,
                    apps = missingScopeApps,
                    expanded = scopeExpanded,
                    onToggleExpand = {
                        hapticClick()
                        scopeExpanded = !scopeExpanded
                    },
                    onCopyList = {
                        hapticClick()
                        val text = missingScopeApps.joinToString("\n") { it.packageName }
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("NewColorXPsc LSPosed Scope", text))
                        Toast.makeText(context, strings.scopeBannerCopied, Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
        item(key = "home_device_info") {
            ColorOS17GroupedCard {
                ColorOS17PreferenceRow(
                    title = strings.labelAndroidApi,
                    value = "Android ${diagnostics.androidVersion} / API ${diagnostics.apiLevel}",
                )
                ColorOS17PreferenceRow(
                    title = strings.labelModel,
                    value = diagnostics.model,
                )
                ColorOS17PreferenceRow(
                    title = strings.labelSystemVersion,
                    value = diagnostics.buildDisplayId,
                )
                ColorOS17PreferenceRow(
                    title = strings.labelKernel,
                    value = diagnostics.kernelVersion,
                    showDivider = false,
                )
            }
        }
    }
}

@Composable
private fun SetupRequirementsBanner(
    strings: AppStrings,
    isRootAvailable: Boolean,
    isLsposedConnected: Boolean,
    onRefresh: () -> Unit,
    onOpenLsposed: () -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    val okColor = Color(0xFF2AC769)
    val warnColor = Color(0xFFFF9500)

    ColorOS17GroupedCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(warnColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = warnColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.setupBannerTitle,
                        color = tokens.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.setupBannerSummary,
                        color = tokens.textSummary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            SetupCheckRow(
                label = strings.setupBannerRootLabel,
                isReady = isRootAvailable,
                readyColor = okColor,
                pendingColor = warnColor,
            )
            Spacer(modifier = Modifier.height(6.dp))
            SetupCheckRow(
                label = strings.setupBannerLspLabel,
                isReady = isLsposedConnected,
                readyColor = okColor,
                pendingColor = warnColor,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(CircleShape)
                        .background(tokens.primary)
                        .clickable(onClick = onOpenLsposed)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = strings.modulesOpenLsposed,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(CircleShape)
                        .background(tokens.primary.copy(alpha = 0.14f))
                        .clickable(onClick = onRefresh)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = strings.setupBannerRefresh,
                        color = tokens.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupCheckRow(
    label: String,
    isReady: Boolean,
    readyColor: Color,
    pendingColor: Color,
) {
    val tokens = ColorOS17Theme.tokens
    val dotColor = if (isReady) readyColor else pendingColor
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            color = tokens.textPrimary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (isReady) "OK" else "!",
            color = dotColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun RecommendedScopeBanner(
    strings: AppStrings,
    lang: ResolvedLang,
    apps: List<com.oneplus.newcolorxpsc.system.RecommendedScopeApp>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopyList: () -> Unit,
) {
    val tokens = ColorOS17Theme.tokens

    ColorOS17GroupedCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tokens.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = tokens.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.scopeBannerTitle,
                        color = tokens.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.scopeBannerSummary,
                        color = tokens.textSummary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = tokens.textSecondary,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(240, easing = FastOutSlowInEase)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEase)) + fadeOut(tween(120)),
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    apps.forEachIndexed { index, app ->
                        if (index > 0) SettingsDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = app.title(lang),
                                    color = tokens.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    color = tokens.primary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.role(lang),
                                    color = tokens.textSummary,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val badgeColor = if (app.required) Color(0xFF1677FF) else Color(0xFF2AC769)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(badgeColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = if (app.required) strings.scopeBannerRequired else strings.scopeBannerInstalled,
                                    color = badgeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(tokens.primary.copy(alpha = 0.14f))
                            .clickable(onClick = onCopyList)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = tokens.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.scopeBannerCopy,
                            color = tokens.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    strings: AppStrings,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    smootherCorners: Boolean,
    backgroundBlur: Boolean,
    glassOutline: Boolean,
    hideBottomLabels: Boolean,
    mainPageSwipeEnabled: Boolean,
    moduleSafeMode: Boolean,
    diagnostics: DeviceDiagnostics,
    onShareBugReport: () -> Unit,
    onRestartSystemUi: () -> Unit,
    onOpenLsposed: () -> Unit,
    onSmootherCornersChange: (Boolean) -> Unit,
    onBackgroundBlurChange: (Boolean) -> Unit,
    onGlassOutlineChange: (Boolean) -> Unit,
    onHideBottomLabelsChange: (Boolean) -> Unit,
    onMainPageSwipeEnabledChange: (Boolean) -> Unit,
    onModuleSafeModeChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    var showVersionDetails by remember { mutableStateOf(false) }
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val lang = LocalAppLang.current
    val versionLabel = RootAndLspHelper.appVersionLabel

    val cardCorner = if (smootherCorners) 20.dp else 24.dp

    ColorOs17ScrollableScaffold(
        title = strings.navSettings,
        horizontalPadding = if (isTablet) 24.dp else 0.dp,
        maxContentWidth = if (isTablet) 840.dp else 760.dp,
    ) {
        // About App Card (ONextBox COUI clean card styling, zero fog/border)
        item {
            val avatarShape = remember { RoundedCornerShape(12.dp) }
            SettingsGroup(cornerRadius = cardCorner) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showVersionDetails = !showVersionDetails }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(avatarShape)
                                    .background(tokens.primary.copy(alpha = 0.08f), avatarShape),
                            ) {
                                Image(
                                    painter = LocalLauncherIcon.current,
                                    contentDescription = "NewColorXPsc",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "NewColorXPsc",
                                    color = tokens.textPrimary,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = strings.aboutSubtitle,
                                    color = tokens.textSummary,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.primary.copy(alpha = 0.14f), CircleShape),
                        ) {
                            Text(
                                text = strings.aboutBuildBadge,
                                color = tokens.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = showVersionDetails,
                        enter = expandVertically(tween(260, easing = FastOutSlowInEase)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(220, easing = FastOutSlowInEase)) + fadeOut(tween(140)),
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "v$versionLabel · ${diagnostics.colorOsVersion} · ${diagnostics.marketName}",
                                color = tokens.textSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsGroup(cornerRadius = cardCorner) {
                SettingsCardRow(
                    title = strings.softwareUpdateTitle,
                    summary = versionLabel,
                    showArrow = true,
                    leadingContent = { SettingsLeadingIcon(Icons.Rounded.Refresh, Color(0xFF1677FF)) },
                    onClick = {
                        context.startActivity(Intent(context, SoftwareUpdateActivity::class.java))
                    },
                )
                SettingsDivider()
                SettingsCardRow(
                    title = "GitHub",
                    leadingContent = { ProjectIcon(R.drawable.ic_github, tokens.textPrimary) },
                    summary = PROJECT_REPO,
                    showArrow = true,
                    onClick = { context.openProjectLink("https://github.com/$PROJECT_REPO") },
                )
                SettingsDivider()
                SettingsCardRow(
                    title = "Telegram",
                    leadingContent = { ProjectIcon(R.drawable.ic_telegram, Color(0xFF229ED9)) },
                    summary = "@NewColorXPsc",
                    showArrow = true,
                    onClick = { context.openProjectLink("https://t.me/NewColorXPsc") },
                )
            }
        }

        // Core Settings Group
        item {
            SettingsGroup(cornerRadius = cardCorner) {
                SettingsCardRow(
                    title = strings.settingShareBugReport,
                    summary = strings.settingShareBugReportSub,
                    showArrow = true,
                    leadingContent = {
                        SettingsLeadingIcon(Icons.Rounded.BugReport, Color(0xFF1677FF))
                    },
                    onClick = onShareBugReport,
                )
                SettingsDivider()
                SettingsCardRow(
                    title = strings.settingRestartSystemUi,
                    summary = strings.settingRestartSystemUiSub,
                    showArrow = true,
                    leadingContent = {
                        SettingsLeadingIcon(Icons.Rounded.Refresh, Color(0xFFFF9500))
                    },
                    onClick = onRestartSystemUi,
                )
                SettingsDivider()
                ColorOsWindowDropdownPreference(
                    items = AppLanguage.entries.map { it.label },
                    selectedIndex = language.ordinal,
                    title = strings.settingLanguage,
                    startAction = {
                        SettingsLeadingIcon(Icons.Rounded.Language, Color(0xFF5856D6))
                    },
                    onSelectedIndexChange = { onLanguageChange(AppLanguage.entries[it]) },
                )
                SettingsDivider()
                SettingsCardRow(
                    title = strings.settingLsposed,
                    summary = "",
                    trailing = if (diagnostics.isLsposedConnected) strings.lsposedConnected else strings.lsposedNotConnected,
                    showArrow = true,
                    leadingContent = {
                        SettingsLeadingIcon(
                            Icons.Rounded.Extension,
                            if (diagnostics.isLsposedConnected) Color(0xFF2AC769) else Color(0xFF3A3A3C),
                        )
                    },
                    onClick = onOpenLsposed,
                )
                SettingsDivider()
                SettingsSwitchPreference(
                    title = strings.settingSafeMode,
                    summary = strings.settingSafeModeSub,
                    checked = moduleSafeMode,
                    onCheckedChange = onModuleSafeModeChange,
                    startAction = {
                        SettingsLeadingIcon(Icons.Rounded.Security, Color(0xFFFF3B30))
                    },
                )
            }
        }

        // Display & Theme Settings
        item {
            SettingsSection(title = strings.sectionDisplayTheme)
        }
        item {
            SettingsGroup(cornerRadius = cardCorner) {
                ColorOsWindowDropdownPreference(
                    items = AppThemeMode.entries.map { it.label(lang) },
                    selectedIndex = themeMode.ordinal,
                    title = strings.settingThemeMode,
                    startAction = {
                        SettingsLeadingIcon(Icons.Rounded.Palette, Color(0xFF0088FF))
                    },
                    onSelectedIndexChange = { onThemeModeChange(AppThemeMode.entries[it]) },
                )
                SettingsDivider()
                SettingsSwitchPreference(
                    title = strings.settingSmootherCorners,
                    checked = smootherCorners,
                    onCheckedChange = onSmootherCornersChange,
                )
            }
        }

        // Visual Effects Group
        item {
            SettingsSection(title = strings.sectionVisualEffects)
        }
        item {
            SettingsGroup(cornerRadius = cardCorner) {
                SettingsSwitchPreference(
                    title = strings.settingBackgroundBlur,
                    checked = backgroundBlur,
                    onCheckedChange = onBackgroundBlurChange,
                )
                SettingsDivider()
                SettingsSwitchPreference(
                    title = strings.settingOutline,
                    checked = glassOutline,
                    onCheckedChange = onGlassOutlineChange,
                )
            }
        }

        // Navigation & Gestures Group
        item {
            SettingsSection(title = strings.sectionNavigation)
        }
        item {
            SettingsGroup(cornerRadius = cardCorner) {
                SettingsSwitchPreference(
                    title = strings.settingHideBottomLabels,
                    checked = hideBottomLabels,
                    onCheckedChange = onHideBottomLabelsChange,
                )
                SettingsDivider()
                SettingsSwitchPreference(
                    title = strings.settingMainPageSwipe,
                    checked = mainPageSwipeEnabled,
                    onCheckedChange = onMainPageSwipeEnabledChange,
                )
            }
        }
    }
}

@Composable
private fun SettingsLeadingIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    background: Color,
) {
    ColorOsLiquidIconBadge(
        tintColor = background,
        cornerRadius = 10.dp,
        softTinted = true,
        modifier = Modifier.size(34.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = background,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun ProjectIcon(@androidx.annotation.DrawableRes drawable: Int, tint: Color) {
    ColorOsLiquidIconBadge(
        tintColor = tint,
        cornerRadius = 10.dp,
        softTinted = true,
        modifier = Modifier.size(34.dp),
    ) {
        Icon(painterResource(drawable), contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
    }
}

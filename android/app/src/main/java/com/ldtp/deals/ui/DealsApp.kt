package com.ldtp.deals.ui

import android.os.Build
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ldtp.deals.BuildConfig
import com.ldtp.deals.data.AppUpdateInfo
import com.ldtp.deals.data.AppUpdater
import com.ldtp.deals.data.DealsRepository
import com.ldtp.deals.data.UpdateCheckResult
import com.ldtp.deals.model.AccentPalette
import com.ldtp.deals.model.AppTab
import com.ldtp.deals.model.CacheMetadata
import com.ldtp.deals.model.Deal
import com.ldtp.deals.model.DealCategory
import com.ldtp.deals.model.PriceFilter
import com.ldtp.deals.model.SortOption
import com.ldtp.deals.model.ThemeMode
import com.ldtp.deals.ui.theme.DealsTheme
import com.ldtp.deals.widget.DealsWidgetProvider
import com.ldtp.deals.worker.DealAlertWorker
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val EmeraldAccent = Color(0xFF10B981)
private const val AUTO_UPDATE_INTERVAL_MS = 6L * 60L * 60L * 1000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealsApp(
    repository: DealsRepository,
    deviceOnline: Boolean,
    @Suppress("UNUSED_PARAMETER") initialUrl: String? = null,
    onOpenExternalUrl: (String) -> Unit,
    onShareDeal: (title: String, text: String) -> Unit,
    onRequestNotificationPermission: ((Boolean) -> Unit) -> Unit = { it(true) }
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var themeMode by remember { mutableStateOf(repository.getThemeMode()) }
    var accentPalette by remember { mutableStateOf(repository.getAccentPalette()) }
    var useDynamicColors by remember { mutableStateOf(repository.isDynamicColorsEnabled()) }
    var activeTab by remember { mutableStateOf(AppTab.FEED) }

    var deals by remember { mutableStateOf(repository.getCachedDeals()) }
    var categories by remember { mutableStateOf(repository.getCachedCategories()) }
    var cacheMeta by remember { mutableStateOf(repository.getCacheMetadata()) }

    var selectedCategoryId by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(SortOption.LATEST) }
    var priceFilter by remember { mutableStateOf(PriceFilter.ALL) }
    var isGridLayout by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    var hasMorePages by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var selectedDeal by remember { mutableStateOf<Deal?>(null) }

    // Background Deal Drop Alerts state
    var alertsEnabled by remember { mutableStateOf(repository.isDealAlertsEnabled()) }
    var alertKeywords by remember { mutableStateOf(repository.getAlertKeywords()) }
    var alertMaxPriceText by remember {
        val saved = repository.getAlertMaxPrice()
        mutableStateOf(if (saved > 0.0) saved.toInt().toString() else "")
    }

    // GitHub Auto-Update state
    var githubRepo by remember { mutableStateOf(repository.getGithubRepo()) }
    var autoCheckUpdates by remember { mutableStateOf(repository.isAutoCheckUpdatesEnabled()) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var sha256Verified by remember { mutableStateOf(false) }
    var needsInstallPermission by remember { mutableStateOf(false) }
    var updateError by remember { mutableStateOf<String?>(null) }

    fun refreshDeals() {
        scope.launch {
            isRefreshing = true
            val pageResult = repository.fetchDeals(
                isOnline = deviceOnline,
                categoryId = selectedCategoryId,
                searchQuery = searchQuery,
                page = 1,
                perPage = 15
            )
            deals = pageResult.deals
            currentPage = 1
            hasMorePages = pageResult.hasMore
            categories = repository.fetchCategories(deviceOnline)
            cacheMeta = repository.getCacheMetadata()
            DealsWidgetProvider.updateAllWidgets(context)
            isRefreshing = false
        }
    }

    fun loadNextPage() {
        if (!deviceOnline || isLoadingMore || isRefreshing || !hasMorePages) return
        scope.launch {
            isLoadingMore = true
            val nextPage = currentPage + 1
            val pageResult = repository.fetchDeals(
                isOnline = true,
                categoryId = selectedCategoryId,
                searchQuery = searchQuery,
                page = nextPage,
                perPage = 15
            )
            if (pageResult.deals.isNotEmpty()) {
                val existingIds = deals.map { it.id }.toHashSet()
                val uniqueNew = pageResult.deals.filter { it.id !in existingIds }
                if (uniqueNew.isNotEmpty()) {
                    deals = deals + uniqueNew
                }
                currentPage = nextPage
                hasMorePages = pageResult.hasMore && uniqueNew.isNotEmpty()
            } else {
                hasMorePages = false
            }
            isLoadingMore = false
        }
    }

    fun checkForGithubUpdates(manual: Boolean) {
        if (!deviceOnline) {
            if (manual) updateStatusText = "Connect to the internet to check for updates."
            return
        }
        scope.launch {
            isCheckingUpdate = true
            updateError = null
            if (manual) updateStatusText = null
            val result = AppUpdater.checkForUpdates(githubRepo, BuildConfig.VERSION_NAME)
            repository.saveLastUpdateCheckMillis()
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    availableUpdate = result.info
                    updateStatusText = "Update v${result.info.versionName} available"
                    if (manual) showUpdateDialog = true
                }
                is UpdateCheckResult.UpToDate -> {
                    availableUpdate = null
                    if (manual) updateStatusText = "You're on the latest version (v${result.currentVersion})"
                }
                UpdateCheckResult.NotConfigured -> {
                    if (manual) updateStatusText = "Enter your GitHub repo (owner/repo) to check updates"
                }
                is UpdateCheckResult.Error -> {
                    if (manual) updateStatusText = result.message
                }
            }
            isCheckingUpdate = false
        }
    }

    fun downloadAndInstallUpdate(info: AppUpdateInfo) {
        scope.launch {
            updateError = null
            needsInstallPermission = false

            val existing = downloadedApkFile
            if (existing != null && existing.exists()) {
                if (!AppUpdater.canInstallPackages(context)) {
                    needsInstallPermission = true
                    AppUpdater.openInstallPermissionSettings(context)
                    return@launch
                }
                AppUpdater.installApkInPlace(context, existing)
                return@launch
            }

            isDownloadingUpdate = true
            downloadProgress = 0
            sha256Verified = false
            val downloadResult = AppUpdater.downloadUpdateApk(context, info) { pct ->
                downloadProgress = pct
            }
            isDownloadingUpdate = false

            downloadResult.onSuccess { result ->
                downloadedApkFile = result.file
                sha256Verified = result.sha256Verified
                if (!AppUpdater.canInstallPackages(context)) {
                    needsInstallPermission = true
                    AppUpdater.openInstallPermissionSettings(context)
                } else {
                    val launched = AppUpdater.installApkInPlace(context, result.file)
                    if (!launched) {
                        updateError = "Could not open Android package installer."
                    }
                }
            }.onFailure { err ->
                updateError = err.message ?: "Download failed. Try again."
            }
        }
    }

    LaunchedEffect(deviceOnline) {
        refreshDeals()
        if (deviceOnline && autoCheckUpdates && AppUpdater.isValidRepo(githubRepo)) {
            val elapsed = System.currentTimeMillis() - repository.getLastUpdateCheckMillis()
            if (elapsed >= AUTO_UPDATE_INTERVAL_MS) {
                checkForGithubUpdates(manual = false)
            }
        }
    }

    val selectedCategoryName = remember(categories, selectedCategoryId) {
        if (selectedCategoryId == 0) ""
        else categories.firstOrNull { it.id == selectedCategoryId }?.name.orEmpty()
    }

    val filteredDeals = remember(deals, selectedCategoryId, searchQuery, sortOption, priceFilter) {
        var list = deals
        if (selectedCategoryId > 0) {
            list = list.filter { d -> d.categories.any { it.id == selectedCategoryId } }
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter { d ->
                d.title.lowercase().contains(q) ||
                    d.cleanTitle.lowercase().contains(q) ||
                    d.excerpt.lowercase().contains(q)
            }
        }
        list = when (priceFilter) {
            PriceFilter.ALL -> list
            PriceFilter.UNDER_25 -> list.filter { it.numericPrice in 0.01..25.0 }
            PriceFilter.UNDER_50 -> list.filter { it.numericPrice in 0.01..50.0 }
            PriceFilter.DEEP_DISCOUNT -> list.filter { it.discountPercent >= 50 }
        }
        when (sortOption) {
            SortOption.LATEST -> list.sortedByDescending { it.date }
            SortOption.DISCOUNT -> list.sortedByDescending { it.discountPercent }
            SortOption.PRICE_LOW -> list.sortedBy { it.numericPrice }
        }
    }

    val screenTitle = when (activeTab) {
        AppTab.FEED -> "Clearance Deals"
        AppTab.CATEGORIES -> "Categories"
        AppTab.SETTINGS -> "Settings"
    }

    DealsTheme(
        themeMode = themeMode,
        accentPalette = accentPalette,
        useDynamicColors = useDynamicColors
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    if (!deviceOnline) {
                        OfflineStatusBanner(cachedCount = deals.size)
                    }
                    availableUpdate?.let { update ->
                        UpdateAvailableBanner(
                            versionName = update.versionName,
                            onTapUpdate = { showUpdateDialog = true },
                            onDismiss = { availableUpdate = null }
                        )
                    }
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { activeTab = AppTab.FEED }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Bolt,
                                        contentDescription = "Clearance Deals",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = screenTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (activeTab == AppTab.FEED) {
                                        Text(
                                            text = "deals.ldtp.com",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            if (activeTab == AppTab.FEED) {
                                IconButton(onClick = { showSearch = !showSearch }) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = if (showSearch) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { isGridLayout = !isGridLayout }) {
                                    Icon(
                                        if (isGridLayout) Icons.Default.List else AppIcons.Grid,
                                        contentDescription = "Toggle Layout"
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val next = if (themeMode == ThemeMode.LIGHT) ThemeMode.AMOLED else ThemeMode.LIGHT
                                    themeMode = next
                                    repository.saveThemeMode(next)
                                }
                            ) {
                                Icon(
                                    if (themeMode == ThemeMode.LIGHT) AppIcons.Moon else AppIcons.Sun,
                                    contentDescription = "Toggle Theme"
                                )
                            }
                        }
                    )
                    if (showSearch && activeTab == AppTab.FEED) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search clearance deals...") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    val navItems = listOf(
                        Triple(AppTab.FEED, AppTab.FEED.label, AppIcons.Flame),
                        Triple(AppTab.CATEGORIES, AppTab.CATEGORIES.label, AppIcons.Grid),
                        Triple(AppTab.SETTINGS, AppTab.SETTINGS.label, Icons.Default.Settings)
                    )
                    navItems.forEach { (tab, label, icon) ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = {
                                Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
                            },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (activeTab) {
                    AppTab.FEED -> DealsFeedScreen(
                        deals = filteredDeals,
                        selectedCategoryId = selectedCategoryId,
                        selectedCategoryName = selectedCategoryName,
                        onClearCategory = {
                            selectedCategoryId = 0
                            refreshDeals()
                        },
                        priceFilter = priceFilter,
                        onPriceFilterChange = { priceFilter = it },
                        sortOption = sortOption,
                        onSortChange = { sortOption = it },
                        isGridLayout = isGridLayout,
                        isRefreshing = isRefreshing,
                        isLoadingMore = isLoadingMore,
                        hasMorePages = hasMorePages && deviceOnline,
                        onRefresh = { refreshDeals() },
                        onLoadMore = { loadNextPage() },
                        onSelectDeal = { selectedDeal = it }
                    )

                    AppTab.CATEGORIES -> CategoriesScreen(
                        categories = categories,
                        selectedCategoryId = selectedCategoryId,
                        onSelectCategory = { catId ->
                            selectedCategoryId = catId
                            activeTab = AppTab.FEED
                            refreshDeals()
                        }
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        themeMode = themeMode,
                        accentPalette = accentPalette,
                        useDynamicColors = useDynamicColors,
                        cacheMeta = cacheMeta,
                        alertsEnabled = alertsEnabled,
                        alertKeywords = alertKeywords,
                        alertMaxPriceText = alertMaxPriceText,
                        githubRepo = githubRepo,
                        autoCheckUpdates = autoCheckUpdates,
                        isCheckingUpdate = isCheckingUpdate,
                        updateStatusText = updateStatusText,
                        availableUpdate = availableUpdate,
                        onSelectMode = {
                            themeMode = it
                            repository.saveThemeMode(it)
                        },
                        onSelectAccent = {
                            accentPalette = it
                            repository.saveAccentPalette(it)
                        },
                        onToggleDynamicColors = {
                            useDynamicColors = it
                            repository.setDynamicColorsEnabled(it)
                        },
                        onToggleAlerts = { wantEnabled ->
                            if (wantEnabled) {
                                onRequestNotificationPermission { granted ->
                                    alertsEnabled = granted
                                    repository.setDealAlertsEnabled(granted)
                                    DealAlertWorker.syncSchedule(context, granted)
                                }
                            } else {
                                alertsEnabled = false
                                repository.setDealAlertsEnabled(false)
                                DealAlertWorker.syncSchedule(context, false)
                            }
                        },
                        onAlertKeywordsChange = {
                            alertKeywords = it
                            repository.saveAlertKeywords(it)
                        },
                        onAlertMaxPriceChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            alertMaxPriceText = clean
                            repository.saveAlertMaxPrice(clean.toDoubleOrNull() ?: 0.0)
                        },
                        onGithubRepoChange = {
                            githubRepo = it
                            repository.saveGithubRepo(it)
                        },
                        onAutoCheckChange = {
                            autoCheckUpdates = it
                            repository.setAutoCheckUpdatesEnabled(it)
                        },
                        onCheckUpdates = { checkForGithubUpdates(manual = true) },
                        onOpenUpdateDialog = { showUpdateDialog = true },
                        onClearCache = {
                            repository.clearCache()
                            deals = emptyList()
                            cacheMeta = repository.getCacheMetadata()
                            DealsWidgetProvider.updateAllWidgets(context)
                        }
                    )
                }
            }
        }

        selectedDeal?.let { deal ->
            DealDetailBottomSheet(
                deal = deal,
                onDismiss = { selectedDeal = null },
                onBuyNow = { onOpenExternalUrl(deal.buyUrl) },
                onOpenSource = { onOpenExternalUrl(deal.sourceUrl) },
                onShare = {
                    onShareDeal(
                        deal.cleanTitle,
                        "${deal.cleanTitle} — ${deal.price} (${deal.discountPercent}% off)\n${deal.buyUrl}"
                    )
                }
            )
        }

        if (showUpdateDialog && availableUpdate != null) {
            val update = availableUpdate!!
            AppUpdateDialog(
                update = update,
                currentVersion = BuildConfig.VERSION_NAME,
                isDownloading = isDownloadingUpdate,
                progress = downloadProgress,
                isDownloaded = downloadedApkFile?.exists() == true,
                sha256Verified = sha256Verified,
                needsInstallPermission = needsInstallPermission,
                errorText = updateError,
                onDownloadOrInstall = { downloadAndInstallUpdate(update) },
                onDismiss = {
                    if (!isDownloadingUpdate) showUpdateDialog = false
                }
            )
        }
    }
}

@Composable
private fun OfflineStatusBanner(cachedCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFD97706))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            AppIcons.WifiOff,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (cachedCount > 0) "Offline · Showing $cachedCount cached deals"
            else "Offline · Pull to refresh once connected",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UpdateAvailableBanner(
    versionName: String,
    onTapUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onTapUpdate() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                AppIcons.Download,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Update v$versionName ready · Tap to install",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Dismiss",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun AppUpdateDialog(
    update: AppUpdateInfo,
    currentVersion: String,
    isDownloading: Boolean,
    progress: Int,
    isDownloaded: Boolean,
    sha256Verified: Boolean,
    needsInstallPermission: Boolean,
    errorText: String?,
    onDownloadOrInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val sizeMb = if (update.apkSizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", update.apkSizeBytes / (1024.0 * 1024.0))
    } else {
        "Signed APK"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                AppIcons.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Update v${update.versionName} Available",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current: v$currentVersion → New: v${update.versionName} ($sizeMb)",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        AppIcons.ShieldCheck,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (sha256Verified) {
                            "SHA-256 verified · Installs without losing app data"
                        } else if (!update.sha256SumsUrl.isNullOrBlank()) {
                            "SHA-256 verified on download · Preserves all app data"
                        } else {
                            "Installs directly over your current app without losing data"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldAccent,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = update.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { (progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = if (progress >= 96) "Verifying SHA-256 checksum..."
                            else "Downloading signed APK... $progress%",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (needsInstallPermission) {
                    Text(
                        text = "Allow \"Install unknown apps\" for Clearance Deals in Settings, then tap Install Update again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF59E0B)
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadOrInstall,
                enabled = !isDownloading
            ) {
                Text(
                    when {
                        isDownloading -> "Downloading..."
                        isDownloaded -> "Install Update"
                        else -> "Download & Install"
                    }
                )
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text("Later")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DealsFeedScreen(
    deals: List<Deal>,
    selectedCategoryId: Int,
    selectedCategoryName: String,
    onClearCategory: () -> Unit,
    priceFilter: PriceFilter,
    onPriceFilterChange: (PriceFilter) -> Unit,
    sortOption: SortOption,
    onSortChange: (SortOption) -> Unit,
    isGridLayout: Boolean,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    hasMorePages: Boolean,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectDeal: (Deal) -> Unit
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    val shouldLoadMoreList by remember(deals.size, hasMorePages) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            hasMorePages && total > 0 && lastVisible >= total - 3
        }
    }

    val shouldLoadMoreGrid by remember(deals.size, hasMorePages) {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            hasMorePages && total > 0 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMoreList) {
        if (shouldLoadMoreList && !isGridLayout) onLoadMore()
    }

    LaunchedEffect(shouldLoadMoreGrid) {
        if (shouldLoadMoreGrid && isGridLayout) onLoadMore()
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (selectedCategoryName.isNotBlank()) selectedCategoryName
                        else "Latest Clearance Deals",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedCategoryId > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "All",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onClearCategory() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${deals.size} deals",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(PriceFilter.entries) { filter ->
                    FilterChip(
                        selected = priceFilter == filter,
                        onClick = { onPriceFilterChange(filter) },
                        label = { Text(filter.label, fontSize = 11.sp) }
                    )
                }
                items(SortOption.entries) { sort ->
                    FilterChip(
                        selected = sortOption == sort,
                        onClick = { onSortChange(sort) },
                        label = { Text(sort.label, fontSize = 11.sp) }
                    )
                }
            }

            if (deals.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            AppIcons.Flame,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No clearance deals loaded", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pull down to fetch latest deals from deals.ldtp.com",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onPriceFilterChange(PriceFilter.ALL)
                                onClearCategory()
                            }
                        ) {
                            Text("Refresh Deals")
                        }
                    }
                }
            } else if (isGridLayout) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(deals, key = { it.id }) { deal ->
                        DealCardItem(
                            deal = deal,
                            onClick = { onSelectDeal(deal) },
                            compact = true
                        )
                    }
                    if (isLoadingMore) {
                        item(span = { GridItemSpan(2) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(deals, key = { it.id }) { deal ->
                        DealCardItem(
                            deal = deal,
                            onClick = { onSelectDeal(deal) },
                            compact = false
                        )
                    }
                    if (isLoadingMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesScreen(
    categories: List<DealCategory>,
    selectedCategoryId: Int,
    onSelectCategory: (Int) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Browse Categories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${categories.size} sections",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(categories, key = { it.id }) { cat ->
            val selected = cat.id == selectedCategoryId
            Card(
                onClick = { onSelectCategory(cat.id) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (cat.id == 0) AppIcons.Flame else AppIcons.Tag,
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = cat.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (cat.count > 0) {
                                Text(
                                    text = "${cat.count} deals",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Icon(
                        if (selected) Icons.Default.Check else Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DealImageStage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            )
        } else {
            Icon(
                AppIcons.Tag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun DealCardItem(
    deal: Deal,
    onClick: () -> Unit,
    compact: Boolean
) {
    val categoryName = deal.categories.firstOrNull()?.name ?: "Clearance"
    val metaLine = "${deal.dealStore} · $categoryName · ${deal.dateFormatted}"

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (compact) {
            Column(modifier = Modifier.padding(10.dp)) {
                DealImageStage(
                    imageUrl = deal.image,
                    contentDescription = deal.cleanTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.15f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = metaLine,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = deal.cleanTitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = deal.price,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (deal.originalPrice.isNotBlank()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = deal.originalPrice,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                    if (deal.discountPercent > 0) {
                        Text(
                            text = "-${deal.discountPercent}%",
                            color = EmeraldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DealImageStage(
                    imageUrl = deal.image,
                    contentDescription = deal.cleanTitle,
                    modifier = Modifier.size(88.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = metaLine,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = deal.cleanTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = deal.price,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (deal.originalPrice.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = deal.originalPrice,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                        if (deal.discountPercent > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "-${deal.discountPercent}%",
                                color = EmeraldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    themeMode: ThemeMode,
    accentPalette: AccentPalette,
    useDynamicColors: Boolean,
    cacheMeta: CacheMetadata,
    alertsEnabled: Boolean,
    alertKeywords: String,
    alertMaxPriceText: String,
    githubRepo: String,
    autoCheckUpdates: Boolean,
    isCheckingUpdate: Boolean,
    updateStatusText: String?,
    availableUpdate: AppUpdateInfo?,
    onSelectMode: (ThemeMode) -> Unit,
    onSelectAccent: (AccentPalette) -> Unit,
    onToggleDynamicColors: (Boolean) -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onAlertKeywordsChange: (String) -> Unit,
    onAlertMaxPriceChange: (String) -> Unit,
    onGithubRepoChange: (String) -> Unit,
    onAutoCheckChange: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onClearCache: () -> Unit
) {
    val lastSyncFormatted = remember(cacheMeta.lastSyncMillis) {
        if (cacheMeta.lastSyncMillis <= 0L) "Not synced yet"
        else SimpleDateFormat("h:mm a", Locale.US).format(Date(cacheMeta.lastSyncMillis))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Background Deal Drop Alerts (WorkManager)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DEAL DROP ALERTS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Background deal notifications", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Checks deals.ldtp.com every 30 min via WorkManager",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = alertsEnabled, onCheckedChange = onToggleAlerts)
                }

                if (alertsEnabled) {
                    OutlinedTextField(
                        value = alertKeywords,
                        onValueChange = onAlertKeywordsChange,
                        label = { Text("Keywords (comma separated, optional)", fontSize = 11.sp) },
                        placeholder = { Text("headphones, xbox, knife") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = alertMaxPriceText,
                        onValueChange = onAlertMaxPriceChange,
                        label = { Text("Max price in USD (optional)", fontSize = 11.sp) },
                        placeholder = { Text("50") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // App Updates (GitHub Releases + SHA-256)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            AppIcons.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "APP UPDATES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-check GitHub releases", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "SHA-256 verified · Upgrades in-place without losing data",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoCheckUpdates, onCheckedChange = onAutoCheckChange)
                }

                OutlinedTextField(
                    value = githubRepo,
                    onValueChange = onGithubRepoChange,
                    label = { Text("GitHub Repo (owner/repo)", fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!updateStatusText.isNullOrBlank()) {
                    Text(
                        text = updateStatusText,
                        fontSize = 12.sp,
                        color = if (availableUpdate != null) EmeraldAccent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (availableUpdate != null) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                Button(
                    onClick = if (availableUpdate != null) onOpenUpdateDialog else onCheckUpdates,
                    enabled = !isCheckingUpdate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isCheckingUpdate -> "Checking..."
                            availableUpdate != null -> "Install v${availableUpdate.versionName}"
                            else -> "Check for Updates"
                        },
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Display Theme
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "DISPLAY THEME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = themeMode == mode
                        val icon = when (mode) {
                            ThemeMode.AMOLED -> AppIcons.Smartphone
                            ThemeMode.DARK -> AppIcons.Moon
                            ThemeMode.LIGHT -> AppIcons.Sun
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .clickable { onSelectMode(mode) }
                                .padding(vertical = 12.dp, horizontal = 6.dp)
                        ) {
                            Icon(
                                icon,
                                contentDescription = mode.label,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(mode.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                mode.subtitle,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Material You Accent & Android 12+ Dynamic Wallpaper Colors
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MATERIAL YOU COLORS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (useDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            "Wallpaper"
                        } else {
                            accentPalette.label
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dynamic wallpaper colors", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Match your Android 12+ wallpaper palette",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = useDynamicColors, onCheckedChange = onToggleDynamicColors)
                    }
                }

                if (!useDynamicColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = accentPalette == palette
                            val swatchColor = Color(palette.hex)
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(swatchColor.copy(alpha = 0.14f))
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) swatchColor else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectAccent(palette) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = palette.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Offline Cache (Clear Cache only — feed uses pull-to-refresh)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            AppIcons.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "OFFLINE CACHE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${cacheMeta.totalDeals} deals · ${cacheMeta.estimatedSizeKb} KB",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Deals auto-save locally while you browse. Last synced $lastSyncFormatted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Cache", fontSize = 12.sp)
                }
            }
        }

        Text(
            text = "Clearance Deals v${BuildConfig.VERSION_NAME} · deals.ldtp.com · com.ldtp.deals",
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 6.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DealDetailBottomSheet(
    deal: Deal,
    onDismiss: () -> Unit,
    onBuyNow: () -> Unit,
    onOpenSource: () -> Unit,
    onShare: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categoryName = deal.categories.firstOrNull()?.name ?: "Clearance"
    val metaLine = "${deal.dealStore} · $categoryName · ${deal.dateFormatted}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share")
                }
            }

            DealImageStage(
                imageUrl = deal.image,
                contentDescription = deal.cleanTitle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )

            Text(
                text = deal.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = deal.price,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (deal.originalPrice.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = deal.originalPrice,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
                if (deal.discountPercent > 0) {
                    Text(
                        text = "Save ${deal.discountPercent}%",
                        color = EmeraldAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (deal.excerpt.isNotBlank()) {
                Text(
                    text = deal.excerpt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onBuyNow,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buy on ${deal.dealStore}", fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onOpenSource,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("View original listing on deals.ldtp.com", fontSize = 12.sp)
            }
        }
    }
}

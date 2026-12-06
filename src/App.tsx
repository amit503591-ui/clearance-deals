import React, { useState, useEffect, useMemo, useCallback, useDeferredValue } from 'react';
import { Download, X, ExternalLink, ShieldCheck } from 'lucide-react';
import { Deal, Category, CacheMetadata, ActiveTab, SortOption } from './types/deal';
import { offlineStorage } from './services/offlineStorage';
import { dealsApi, INITIAL_CATEGORIES } from './services/dealsApi';
import {
  appUpdater,
  AppUpdateInfo,
  AUTO_CHECK_INTERVAL_MS,
  CURRENT_APP_VERSION,
  isValidGithubRepo,
} from './services/appUpdater';
import { useOnlineStatus } from './hooks/useOnlineStatus';
import { ThemeProvider, useTheme } from './context/ThemeContext';
import { AndroidFrame } from './components/AndroidFrame';
import { Header } from './components/Header';
import { OfflineBanner } from './components/OfflineBanner';
import { DealsFeed } from './components/DealsFeed';
import { CategoriesView } from './components/CategoriesView';
import { SettingsView } from './components/SettingsView';
import { DealDetailModal } from './components/DealDetailModal';
import { BottomNav } from './components/BottomNav';

const ALERTS_STORAGE_KEY = 'cd_deal_alerts_config';

interface DealAlertsConfig {
  enabled: boolean;
  keywords: string;
  maxPrice: string;
}

function loadDealAlertsConfig(): DealAlertsConfig {
  try {
    const raw = localStorage.getItem(ALERTS_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      return {
        enabled: Boolean(parsed.enabled),
        keywords: typeof parsed.keywords === 'string' ? parsed.keywords : '',
        maxPrice: typeof parsed.maxPrice === 'string' ? parsed.maxPrice : '',
      };
    }
  } catch {}
  return { enabled: false, keywords: '', maxPrice: '' };
}

function saveDealAlertsConfig(cfg: DealAlertsConfig) {
  try {
    localStorage.setItem(ALERTS_STORAGE_KEY, JSON.stringify(cfg));
  } catch {}
}

function AppContent() {
  const { isOnline } = useOnlineStatus();
  const { accent, isAMOLED, isDark } = useTheme();

  const [activeTab, setActiveTab] = useState<ActiveTab>('feed');
  const [deals, setDeals] = useState<Deal[]>([]);
  const [categories, setCategories] = useState<Category[]>(INITIAL_CATEGORIES);
  const [selectedCategoryId, setSelectedCategoryId] = useState<number>(0);
  const [searchQuery, setSearchQuery] = useState<string>('');
  const deferredSearchQuery = useDeferredValue(searchQuery);
  const [showSearch, setShowSearch] = useState<boolean>(false);
  const [sortBy, setSortBy] = useState<SortOption>('latest');
  const [viewLayout, setViewLayout] = useState<'list' | 'grid'>('list');

  const [selectedDeal, setSelectedDeal] = useState<Deal | null>(null);
  const [cacheMeta, setCacheMeta] = useState<CacheMetadata>({
    lastSync: 0,
    totalDeals: 0,
    estimatedSizeKb: 0,
    version: '1.0',
  });

  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isRefreshing, setIsRefreshing] = useState<boolean>(false);
  const [currentPage, setCurrentPage] = useState<number>(1);
  const [hasMorePages, setHasMorePages] = useState<boolean>(false);
  const [isLoadingMore, setIsLoadingMore] = useState<boolean>(false);

  // Deal Drop Alerts state
  const [alertsConfig, setAlertsConfig] = useState<DealAlertsConfig>(() =>
    loadDealAlertsConfig()
  );

  // GitHub auto-update state
  const [githubRepo, setGithubRepo] = useState<string>(() => appUpdater.getGithubRepo());
  const [autoCheckUpdates, setAutoCheckUpdates] = useState<boolean>(() =>
    appUpdater.isAutoCheckEnabled()
  );
  const [isCheckingUpdate, setIsCheckingUpdate] = useState<boolean>(false);
  const [availableUpdate, setAvailableUpdate] = useState<AppUpdateInfo | null>(null);
  const [updateStatusText, setUpdateStatusText] = useState<string | null>(null);
  const [showUpdateModal, setShowUpdateModal] = useState<boolean>(false);

  const loadInitialData = useCallback(async () => {
    setIsLoading(true);
    try {
      const [cachedDeals, cachedCats, meta] = await Promise.all([
        offlineStorage.getDeals(),
        offlineStorage.getCategories(),
        offlineStorage.getCacheMetadata(),
      ]);

      setDeals(cachedDeals);
      if (cachedCats.length > 0) setCategories(cachedCats);
      setCacheMeta(meta);

      if (isOnline) {
        const result = await dealsApi.fetchDeals({ page: 1 });
        setDeals(result.deals);
        setCurrentPage(1);
        setHasMorePages(result.hasMore);
        setCacheMeta(await offlineStorage.getCacheMetadata());

        const freshCats = await dealsApi.fetchCategories();
        if (freshCats.length > 0) setCategories(freshCats);
      } else {
        setHasMorePages(false);
      }
    } catch (err) {
      console.warn('Initialization error:', err);
    } finally {
      setIsLoading(false);
    }
  }, [isOnline]);

  useEffect(() => {
    loadInitialData();
  }, [loadInitialData]);

  const checkForUpdates = useCallback(
    async (manual: boolean) => {
      if (!isOnline) {
        if (manual) setUpdateStatusText('Connect to the internet to check for updates.');
        return;
      }
      setIsCheckingUpdate(true);
      if (manual) setUpdateStatusText(null);
      try {
        const result = await appUpdater.checkForUpdates(githubRepo, CURRENT_APP_VERSION);
        appUpdater.saveLastCheckMillis();

        if (result.status === 'update-available') {
          setAvailableUpdate(result.info);
          setUpdateStatusText(`Update v${result.info.versionName} available`);
          if (manual) setShowUpdateModal(true);
        } else if (result.status === 'up-to-date') {
          setAvailableUpdate(null);
          if (manual) {
            setUpdateStatusText(`You're on the latest version (v${result.currentVersion})`);
          }
        } else if (result.status === 'not-configured') {
          if (manual) {
            setUpdateStatusText('Enter your GitHub repo (owner/repo) to check releases');
          }
        } else if (manual) {
          setUpdateStatusText(result.message);
        }
      } finally {
        setIsCheckingUpdate(false);
      }
    },
    [githubRepo, isOnline]
  );

  // Silent auto-check on launch (throttled to every 6 hours)
  useEffect(() => {
    if (!isOnline || !autoCheckUpdates || !isValidGithubRepo(githubRepo)) return;
    const elapsed = Date.now() - appUpdater.getLastCheckMillis();
    if (elapsed >= AUTO_CHECK_INTERVAL_MS) {
      checkForUpdates(false);
    }
  }, [isOnline, autoCheckUpdates, githubRepo, checkForUpdates]);

  const handleRefresh = useCallback(async () => {
    setIsRefreshing(true);
    try {
      const result = await dealsApi.fetchDeals({
        page: 1,
        categoryId: selectedCategoryId > 0 ? selectedCategoryId : undefined,
        search: searchQuery || undefined,
      });

      setDeals(result.deals);
      setCurrentPage(1);
      setHasMorePages(result.hasMore);
      setCacheMeta(await offlineStorage.getCacheMetadata());
    } catch (err) {
      console.error('Refresh error:', err);
    } finally {
      setIsRefreshing(false);
    }
  }, [selectedCategoryId, searchQuery]);

  const handleLoadMore = useCallback(async () => {
    if (!isOnline || isLoadingMore || !hasMorePages || isLoading || isRefreshing) return;
    setIsLoadingMore(true);
    try {
      const nextPage = currentPage + 1;
      const result = await dealsApi.fetchDeals({
        page: nextPage,
        categoryId: selectedCategoryId > 0 ? selectedCategoryId : undefined,
        search: searchQuery || undefined,
      });

      if (result.deals.length > 0) {
        setDeals((prev) => {
          const seen = new Set(prev.map((d) => d.id));
          const uniqueNext = result.deals.filter((d) => !seen.has(d.id));
          return [...prev, ...uniqueNext];
        });
        setCurrentPage(nextPage);
      }
      setHasMorePages(result.hasMore);
    } catch (err) {
      console.warn('Pagination error:', err);
      setHasMorePages(false);
    } finally {
      setIsLoadingMore(false);
    }
  }, [
    isOnline,
    isLoadingMore,
    hasMorePages,
    isLoading,
    isRefreshing,
    currentPage,
    selectedCategoryId,
    searchQuery,
  ]);

  const handleClearCache = useCallback(async () => {
    await offlineStorage.clearCache();
    setCacheMeta(await offlineStorage.getCacheMetadata());
    setDeals([]);
    setCurrentPage(1);
    setHasMorePages(false);
  }, []);

  const handleSelectCategoryFromTab = useCallback((id: number) => {
    setSelectedCategoryId(id);
    setCurrentPage(1);
    setActiveTab('feed');
  }, []);

  const handleGithubRepoChange = useCallback((repo: string) => {
    setGithubRepo(repo);
    appUpdater.saveGithubRepo(repo);
  }, []);

  const handleToggleAutoCheck = useCallback((enabled: boolean) => {
    setAutoCheckUpdates(enabled);
    appUpdater.setAutoCheckEnabled(enabled);
  }, []);

  const handleToggleAlerts = useCallback((enabled: boolean) => {
    setAlertsConfig((prev) => {
      const next = { ...prev, enabled };
      saveDealAlertsConfig(next);
      return next;
    });
    if (
      enabled &&
      typeof window !== 'undefined' &&
      'Notification' in window &&
      Notification.permission === 'default'
    ) {
      Notification.requestPermission().catch(() => {});
    }
  }, []);

  const handleAlertKeywordsChange = useCallback((keywords: string) => {
    setAlertsConfig((prev) => {
      const next = { ...prev, keywords };
      saveDealAlertsConfig(next);
      return next;
    });
  }, []);

  const handleAlertMaxPriceChange = useCallback((maxPrice: string) => {
    setAlertsConfig((prev) => {
      const next = { ...prev, maxPrice };
      saveDealAlertsConfig(next);
      return next;
    });
  }, []);

  const filteredDeals = useMemo(() => {
    let result = [...deals];

    if (selectedCategoryId > 0) {
      result = result.filter((deal) =>
        deal.categories.some((cat) => cat.id === selectedCategoryId)
      );
    }

    if (deferredSearchQuery.trim()) {
      const q = deferredSearchQuery.toLowerCase().trim();
      result = result.filter(
        (deal) =>
          deal.title.toLowerCase().includes(q) ||
          deal.cleanTitle.toLowerCase().includes(q) ||
          deal.excerpt.toLowerCase().includes(q) ||
          deal.categories.some((c) => c.name.toLowerCase().includes(q))
      );
    }

    if (sortBy === 'latest') {
      result.sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime());
    } else if (sortBy === 'discount') {
      result.sort((a, b) => (b.discountPercent || 0) - (a.discountPercent || 0));
    } else if (sortBy === 'price-low') {
      result.sort((a, b) => (a.numericPrice || 0) - (b.numericPrice || 0));
    } else if (sortBy === 'price-high') {
      result.sort((a, b) => (b.numericPrice || 0) - (a.numericPrice || 0));
    }

    return result;
  }, [deals, selectedCategoryId, deferredSearchQuery, sortBy]);

  return (
    <AndroidFrame isOnline={isOnline}>
      <OfflineBanner
        isOnline={isOnline}
        cachedCount={deals.length}
        onRefresh={handleRefresh}
      />

      {availableUpdate && (
        <div
          className="w-full px-3.5 py-2 text-white text-xs flex items-center justify-between gap-2 shrink-0 animate-slideDown"
          style={{ backgroundColor: accent.hex }}
        >
          <button
            type="button"
            onClick={() => setShowUpdateModal(true)}
            className="flex items-center gap-2 min-w-0 text-left flex-1 font-semibold"
          >
            <Download className="w-4 h-4 shrink-0" />
            <span className="truncate">
              Update v{availableUpdate.versionName} ready · Tap to install
            </span>
          </button>
          <button
            type="button"
            onClick={() => setAvailableUpdate(null)}
            aria-label="Dismiss update banner"
            className="w-7 h-7 rounded-lg hover:bg-white/15 flex items-center justify-center shrink-0"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      <Header
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
        showSearch={showSearch}
        onToggleSearch={() => setShowSearch((prev) => !prev)}
        viewLayout={viewLayout}
        onToggleLayout={() =>
          setViewLayout((prev) => (prev === 'list' ? 'grid' : 'list'))
        }
        activeTab={activeTab}
        onTabChange={setActiveTab}
      />

      <main className="flex-1 min-h-0 h-full w-full flex flex-col overflow-hidden relative">
        {activeTab === 'feed' && (
          <DealsFeed
            deals={filteredDeals}
            categories={categories}
            selectedCategoryId={selectedCategoryId}
            onSelectCategory={setSelectedCategoryId}
            onSelectDeal={setSelectedDeal}
            sortBy={sortBy}
            onSortChange={setSortBy}
            viewLayout={viewLayout}
            isLoading={isLoading}
            searchQuery={searchQuery}
            onRefresh={handleRefresh}
            isRefreshing={isRefreshing}
            hasMore={hasMorePages}
            isLoadingMore={isLoadingMore}
            onLoadMore={handleLoadMore}
          />
        )}

        {activeTab === 'categories' && (
          <CategoriesView
            categories={categories}
            selectedCategoryId={selectedCategoryId}
            onSelectCategory={handleSelectCategoryFromTab}
          />
        )}

        {activeTab === 'settings' && (
          <SettingsView
            cacheMeta={cacheMeta}
            onClearCache={handleClearCache}
            githubRepo={githubRepo}
            onGithubRepoChange={handleGithubRepoChange}
            autoCheckUpdates={autoCheckUpdates}
            onToggleAutoCheckUpdates={handleToggleAutoCheck}
            isCheckingUpdate={isCheckingUpdate}
            updateStatusText={updateStatusText}
            availableUpdate={availableUpdate}
            onCheckForUpdates={() => checkForUpdates(true)}
            onOpenUpdateModal={() => setShowUpdateModal(true)}
            alertsEnabled={alertsConfig.enabled}
            onToggleAlerts={handleToggleAlerts}
            alertKeywords={alertsConfig.keywords}
            onAlertKeywordsChange={handleAlertKeywordsChange}
            alertMaxPrice={alertsConfig.maxPrice}
            onAlertMaxPriceChange={handleAlertMaxPriceChange}
          />
        )}
      </main>

      <DealDetailModal
        deal={selectedDeal}
        isOpen={!!selectedDeal}
        onClose={() => setSelectedDeal(null)}
      />

      {/* GitHub Update Modal */}
      {showUpdateModal && availableUpdate && (
        <div
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/75 backdrop-blur-sm p-0 sm:p-4 animate-fadeIn"
          onClick={() => setShowUpdateModal(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className={`w-full max-w-md border-t sm:border rounded-t-3xl sm:rounded-3xl p-5 space-y-4 shadow-2xl ${
              isAMOLED
                ? 'bg-black border-neutral-800 text-slate-100'
                : isDark
                ? 'bg-slate-900 border-slate-800 text-slate-100'
                : 'bg-white border-slate-200 text-slate-900'
            }`}
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <h3 className="text-base font-bold">
                  Update v{availableUpdate.versionName} Available
                </h3>
                <p className={`text-xs font-mono mt-0.5 ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
                  v{CURRENT_APP_VERSION} → v{availableUpdate.versionName}
                  {availableUpdate.apkSizeBytes > 0
                    ? ` · ${(availableUpdate.apkSizeBytes / (1024 * 1024)).toFixed(1)} MB`
                    : ''}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setShowUpdateModal(false)}
                aria-label="Close"
                className={`w-9 h-9 rounded-xl flex items-center justify-center ${
                  isDark ? 'text-slate-400 hover:bg-slate-800' : 'text-slate-500 hover:bg-slate-100'
                }`}
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="space-y-1.5">
              <div className="flex items-center gap-2 text-xs text-emerald-500 font-medium">
                <ShieldCheck className="w-4 h-4 shrink-0" />
                <span>Installs over the existing app without losing settings or cache.</span>
              </div>
              {availableUpdate.sha256SumsUrl && (
                <div className="flex items-center gap-2 text-xs text-emerald-500 font-medium">
                  <ShieldCheck className="w-4 h-4 shrink-0" />
                  <span>SHA-256 checksum verified against SHA256SUMS.txt before install.</span>
                </div>
              )}
            </div>

            <p className={`text-xs leading-relaxed ${isDark ? 'text-slate-300' : 'text-slate-600'}`}>
              {availableUpdate.releaseNotes}
            </p>

            <div className="flex flex-col gap-2 pt-1">
              <a
                href={availableUpdate.apkDownloadUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="w-full h-12 rounded-xl text-white font-semibold text-sm flex items-center justify-center gap-2 transition active:scale-[0.98]"
                style={{ backgroundColor: accent.hex }}
              >
                <Download className="w-4 h-4" />
                <span>Download Signed APK</span>
                <ExternalLink className="w-4 h-4" />
              </a>
              <button
                type="button"
                onClick={() => setShowUpdateModal(false)}
                className={`w-full h-10 rounded-xl text-xs font-semibold ${
                  isDark ? 'text-slate-400 hover:text-white' : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Later
              </button>
            </div>
          </div>
        </div>
      )}

      <BottomNav activeTab={activeTab} onTabChange={setActiveTab} />
    </AndroidFrame>
  );
}

export default function App() {
  return (
    <ThemeProvider>
      <AppContent />
    </ThemeProvider>
  );
}

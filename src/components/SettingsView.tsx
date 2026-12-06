import React, { useState } from 'react';
import {
  Moon,
  Sun,
  Smartphone,
  Check,
  Trash2,
  HardDrive,
  Download,
  Bell,
} from 'lucide-react';
import { CacheMetadata } from '../types/deal';
import {
  AppUpdateInfo,
  CURRENT_APP_VERSION,
} from '../services/appUpdater';
import {
  useTheme,
  ACCENT_PALETTES,
  AccentColor,
  ThemeMode,
} from '../context/ThemeContext';

interface SettingsViewProps {
  cacheMeta: CacheMetadata;
  onClearCache: () => Promise<void>;
  githubRepo: string;
  onGithubRepoChange: (repo: string) => void;
  autoCheckUpdates: boolean;
  onToggleAutoCheckUpdates: (enabled: boolean) => void;
  isCheckingUpdate: boolean;
  updateStatusText: string | null;
  availableUpdate: AppUpdateInfo | null;
  onCheckForUpdates: () => Promise<void>;
  onOpenUpdateModal: () => void;
  alertsEnabled: boolean;
  onToggleAlerts: (enabled: boolean) => void;
  alertKeywords: string;
  onAlertKeywordsChange: (keywords: string) => void;
  alertMaxPrice: string;
  onAlertMaxPriceChange: (price: string) => void;
}

const THEME_OPTIONS: {
  id: ThemeMode;
  label: string;
  sublabel: string;
  icon: React.FC<{ className?: string }>;
}[] = [
  { id: 'amoled', label: 'AMOLED', sublabel: 'Pure black', icon: Smartphone },
  { id: 'dark', label: 'Dark', sublabel: 'Slate', icon: Moon },
  { id: 'light', label: 'Light', sublabel: 'Daylight', icon: Sun },
];

export const SettingsView: React.FC<SettingsViewProps> = ({
  cacheMeta,
  onClearCache,
  githubRepo,
  onGithubRepoChange,
  autoCheckUpdates,
  onToggleAutoCheckUpdates,
  isCheckingUpdate,
  updateStatusText,
  availableUpdate,
  onCheckForUpdates,
  onOpenUpdateModal,
  alertsEnabled,
  onToggleAlerts,
  alertKeywords,
  onAlertKeywordsChange,
  alertMaxPrice,
  onAlertMaxPriceChange,
}) => {
  const {
    themeMode,
    setThemeMode,
    accentColor,
    setAccentColor,
    accent,
    useDynamicColors,
    setUseDynamicColors,
    isAMOLED,
    isDark,
  } = useTheme();
  const [isClearing, setIsClearing] = useState(false);

  const surfaceClass = isAMOLED
    ? 'bg-neutral-950 border-neutral-900'
    : isDark
    ? 'bg-slate-900/70 border-slate-800/80'
    : 'bg-white border-slate-200/90';

  const inputClass = isAMOLED
    ? 'bg-black border-neutral-800 text-white placeholder-slate-600 focus:border-neutral-600'
    : isDark
    ? 'bg-slate-950 border-slate-800 text-white placeholder-slate-600 focus:border-slate-600'
    : 'bg-slate-50 border-slate-200 text-slate-900 placeholder-slate-400 focus:bg-white focus:border-slate-300';

  const handleClear = async () => {
    setIsClearing(true);
    try {
      await onClearCache();
    } finally {
      setIsClearing(false);
    }
  };

  const formattedSync = cacheMeta.lastSync
    ? new Date(cacheMeta.lastSync).toLocaleTimeString([], {
        hour: '2-digit',
        minute: '2-digit',
      })
    : 'Not synced yet';

  return (
    <div className="w-full flex-1 h-full overflow-y-auto overscroll-y-contain touch-pan-y android-scrollbar">
      <div className="w-full max-w-2xl mx-auto px-4 pt-4 pb-24 space-y-5">
        {/* App Updates (GitHub Releases In-Place APK Updater with SHA-256) */}
        <section className={`rounded-2xl border p-4 space-y-3.5 ${surfaceClass}`}>
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Download className="w-4 h-4" style={{ color: accent.hex }} />
              <h2
                className={`text-xs font-semibold uppercase tracking-wider ${
                  isDark ? 'text-slate-400' : 'text-slate-500'
                }`}
              >
                App Updates
              </h2>
            </div>
            <span
              className={`text-xs font-mono tabular-nums ${
                isDark ? 'text-slate-400' : 'text-slate-500'
              }`}
            >
              v{CURRENT_APP_VERSION}
            </span>
          </div>

          <div className="flex items-center justify-between gap-3">
            <div className="min-w-0">
              <div className={`text-xs font-semibold ${isDark ? 'text-slate-100' : 'text-slate-900'}`}>
                Auto-check GitHub releases
              </div>
              <p className={`text-[11px] mt-0.5 ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
                SHA-256 verified · Updates in-place without losing data
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={autoCheckUpdates}
              aria-label="Auto-check GitHub releases"
              onClick={() => onToggleAutoCheckUpdates(!autoCheckUpdates)}
              className={`w-12 h-7 rounded-full p-1 transition-colors shrink-0 flex items-center ${
                autoCheckUpdates
                  ? ''
                  : isDark
                  ? 'bg-slate-800'
                  : 'bg-slate-200'
              }`}
              style={{
                backgroundColor: autoCheckUpdates ? accent.hex : undefined,
              }}
            >
              <span
                className={`w-5 h-5 rounded-full bg-white shadow-xs transition-transform ${
                  autoCheckUpdates ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>

          <div>
            <label
              htmlFor="github-repo-input"
              className={`block text-[11px] font-medium mb-1 ${
                isDark ? 'text-slate-400' : 'text-slate-500'
              }`}
            >
              GitHub Repository (owner/repo)
            </label>
            <input
              id="github-repo-input"
              type="text"
              value={githubRepo}
              onChange={(e) => onGithubRepoChange(e.target.value)}
              placeholder="amit503591-ui/clearance-deals"
              className={`w-full h-11 px-3 rounded-xl border text-xs font-mono focus:outline-none transition ${inputClass}`}
            />
          </div>

          {updateStatusText && (
            <p
              className={`text-xs font-medium ${
                availableUpdate
                  ? 'text-emerald-500'
                  : isDark
                  ? 'text-slate-400'
                  : 'text-slate-500'
              }`}
            >
              {updateStatusText}
            </p>
          )}

          <button
            type="button"
            onClick={availableUpdate ? onOpenUpdateModal : onCheckForUpdates}
            disabled={isCheckingUpdate}
            className="w-full min-h-[44px] px-4 rounded-xl text-white text-xs font-semibold flex items-center justify-center gap-2 transition active:scale-[0.98] disabled:opacity-60"
            style={{ backgroundColor: accent.hex }}
          >
            <Download className={`w-4 h-4 ${isCheckingUpdate ? 'animate-pulse' : ''}`} />
            <span>
              {isCheckingUpdate
                ? 'Checking GitHub Releases...'
                : availableUpdate
                ? `Install v${availableUpdate.versionName} APK`
                : 'Check for Updates'}
            </span>
          </button>
        </section>

        {/* Background Deal Drop Alerts (WorkManager on Android) */}
        <section className={`rounded-2xl border p-4 space-y-3.5 ${surfaceClass}`}>
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Bell className="w-4 h-4" style={{ color: accent.hex }} />
              <h2
                className={`text-xs font-semibold uppercase tracking-wider ${
                  isDark ? 'text-slate-400' : 'text-slate-500'
                }`}
              >
                Deal Drop Alerts
              </h2>
            </div>
            <span
              className={`text-[11px] font-mono tabular-nums ${
                isDark ? 'text-slate-400' : 'text-slate-500'
              }`}
            >
              Every 30m
            </span>
          </div>

          <div className="flex items-center justify-between gap-3">
            <div className="min-w-0">
              <div className={`text-xs font-semibold ${isDark ? 'text-slate-100' : 'text-slate-900'}`}>
                Background deal notifications
              </div>
              <p className={`text-[11px] mt-0.5 ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
                Checks deals.ldtp.com in background and updates Home Screen Widget
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={alertsEnabled}
              aria-label="Background deal notifications"
              onClick={() => onToggleAlerts(!alertsEnabled)}
              className={`w-12 h-7 rounded-full p-1 transition-colors shrink-0 flex items-center ${
                alertsEnabled
                  ? ''
                  : isDark
                  ? 'bg-slate-800'
                  : 'bg-slate-200'
              }`}
              style={{
                backgroundColor: alertsEnabled ? accent.hex : undefined,
              }}
            >
              <span
                className={`w-5 h-5 rounded-full bg-white shadow-xs transition-transform ${
                  alertsEnabled ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>

          {alertsEnabled && (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-0.5">
              <div>
                <label
                  htmlFor="alert-keywords-input"
                  className={`block text-[11px] font-medium mb-1 ${
                    isDark ? 'text-slate-400' : 'text-slate-500'
                  }`}
                >
                  Keywords (comma-separated)
                </label>
                <input
                  id="alert-keywords-input"
                  type="text"
                  value={alertKeywords}
                  onChange={(e) => onAlertKeywordsChange(e.target.value)}
                  placeholder="headphones, kitchen, xbox"
                  className={`w-full h-11 px-3 rounded-xl border text-xs focus:outline-none transition ${inputClass}`}
                />
              </div>

              <div>
                <label
                  htmlFor="alert-max-price-input"
                  className={`block text-[11px] font-medium mb-1 ${
                    isDark ? 'text-slate-400' : 'text-slate-500'
                  }`}
                >
                  Max Price (USD)
                </label>
                <input
                  id="alert-max-price-input"
                  type="number"
                  min="0"
                  step="1"
                  value={alertMaxPrice}
                  onChange={(e) => onAlertMaxPriceChange(e.target.value)}
                  placeholder="Any price (e.g. 50)"
                  className={`w-full h-11 px-3 rounded-xl border text-xs font-mono tabular-nums focus:outline-none transition ${inputClass}`}
                />
              </div>
            </div>
          )}
        </section>

        {/* Display Theme */}
        <section className={`rounded-2xl border p-4 space-y-3 ${surfaceClass}`}>
          <h2
            className={`text-xs font-semibold uppercase tracking-wider ${
              isDark ? 'text-slate-400' : 'text-slate-500'
            }`}
          >
            Display Theme
          </h2>

          <div className="grid grid-cols-3 gap-2">
            {THEME_OPTIONS.map((opt) => {
              const Icon = opt.icon;
              const isSelected = themeMode === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setThemeMode(opt.id)}
                  className={`min-h-[76px] p-2.5 rounded-xl border flex flex-col items-center justify-center gap-1 transition active:scale-[0.98] ${
                    isSelected
                      ? ''
                      : isAMOLED
                      ? 'bg-black border-neutral-800 text-slate-300 hover:border-neutral-700'
                      : isDark
                      ? 'bg-slate-950/60 border-slate-800 text-slate-300 hover:border-slate-700'
                      : 'bg-slate-50 border-slate-200 text-slate-700 hover:bg-slate-100'
                  }`}
                  style={
                    isSelected
                      ? {
                          borderColor: accent.hex,
                          backgroundColor: `${accent.hex}18`,
                          color: isDark ? '#ffffff' : '#0f172a',
                        }
                      : undefined
                  }
                >
                  <Icon
                    className="w-5 h-5"
                    {...(isSelected ? { style: { color: accent.hex } } : {})}
                  />
                  <span className="text-xs font-semibold leading-tight">{opt.label}</span>
                  <span
                    className={`text-[10px] leading-tight ${
                      isDark ? 'text-slate-400' : 'text-slate-500'
                    }`}
                  >
                    {opt.sublabel}
                  </span>
                </button>
              );
            })}
          </div>
        </section>

        {/* Material You Accent & Dynamic Wallpaper Colors */}
        <section className={`rounded-2xl border p-4 space-y-3.5 ${surfaceClass}`}>
          <div className="flex items-center justify-between">
            <h2
              className={`text-xs font-semibold uppercase tracking-wider ${
                isDark ? 'text-slate-400' : 'text-slate-500'
              }`}
            >
              Material You Colors
            </h2>
            <span
              className={`text-xs font-medium ${
                isDark ? 'text-slate-300' : 'text-slate-700'
              }`}
            >
              {useDynamicColors ? 'Wallpaper Dynamic' : accent.name}
            </span>
          </div>

          <div className="flex items-center justify-between gap-3">
            <div className="min-w-0">
              <div className={`text-xs font-semibold ${isDark ? 'text-slate-100' : 'text-slate-900'}`}>
                Dynamic Wallpaper Colors (Android 12+)
              </div>
              <p className={`text-[11px] mt-0.5 ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
                Adapts to your Android wallpaper while keeping pure AMOLED black
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={useDynamicColors}
              aria-label="Dynamic Wallpaper Colors"
              onClick={() => setUseDynamicColors(!useDynamicColors)}
              className={`w-12 h-7 rounded-full p-1 transition-colors shrink-0 flex items-center ${
                useDynamicColors
                  ? ''
                  : isDark
                  ? 'bg-slate-800'
                  : 'bg-slate-200'
              }`}
              style={{
                backgroundColor: useDynamicColors ? accent.hex : undefined,
              }}
            >
              <span
                className={`w-5 h-5 rounded-full bg-white shadow-xs transition-transform ${
                  useDynamicColors ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>

          <div className="flex items-center justify-between gap-2 pt-1">
            {(Object.keys(ACCENT_PALETTES) as AccentColor[]).map((key) => {
              const palette = ACCENT_PALETTES[key];
              const isSelected = accentColor === key;
              return (
                <button
                  key={key}
                  type="button"
                  onClick={() => setAccentColor(key)}
                  aria-label={palette.name}
                  className="w-12 h-12 rounded-2xl flex items-center justify-center transition-transform active:scale-95"
                  style={{
                    backgroundColor: `${palette.hex}1A`,
                    border: isSelected
                      ? `2px solid ${palette.hex}`
                      : '2px solid transparent',
                  }}
                >
                  <span
                    className="w-7 h-7 rounded-full flex items-center justify-center shadow-xs"
                    style={{ backgroundColor: palette.hex }}
                  >
                    {isSelected && <Check className="w-4 h-4 text-white stroke-[2.8]" />}
                  </span>
                </button>
              );
            })}
          </div>
        </section>

        {/* Offline Cache */}
        <section className={`rounded-2xl border p-4 space-y-3.5 ${surfaceClass}`}>
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <HardDrive className="w-4 h-4" style={{ color: accent.hex }} />
              <h2
                className={`text-xs font-semibold uppercase tracking-wider ${
                  isDark ? 'text-slate-400' : 'text-slate-500'
                }`}
              >
                Offline Cache
              </h2>
            </div>
            <span
              className={`text-xs font-mono tabular-nums ${
                isDark ? 'text-slate-400' : 'text-slate-500'
              }`}
            >
              {cacheMeta.totalDeals} deals · {cacheMeta.estimatedSizeKb} KB
            </span>
          </div>

          <p className={`text-xs leading-relaxed ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
            Deals cache automatically while browsing. Pull down on the Deals feed to refresh. Last
            synced {formattedSync}.
          </p>

          <button
            type="button"
            onClick={handleClear}
            disabled={isClearing}
            className={`w-full min-h-[44px] px-4 rounded-xl border text-xs font-semibold flex items-center justify-center gap-2 transition active:scale-[0.98] disabled:opacity-60 ${
              isAMOLED
                ? 'bg-black border-neutral-800 text-slate-300 hover:text-white'
                : isDark
                ? 'bg-slate-950 border-slate-800 text-slate-300 hover:text-white'
                : 'bg-slate-50 border-slate-200 text-slate-700 hover:bg-slate-100'
            }`}
          >
            <Trash2 className="w-3.5 h-3.5" />
            <span>{isClearing ? 'Clearing...' : 'Clear Cache'}</span>
          </button>
        </section>

        {/* Quiet App Info Footer */}
        <footer
          className={`text-center text-[11px] font-mono pt-2 ${
            isDark ? 'text-slate-500' : 'text-slate-400'
          }`}
        >
          Clearance Deals v{CURRENT_APP_VERSION} · deals.ldtp.com · com.ldtp.deals
        </footer>
      </div>
    </div>
  );
};

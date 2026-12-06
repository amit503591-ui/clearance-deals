import React from 'react';
import {
  Zap,
  Search,
  LayoutGrid,
  List,
  Sun,
  Moon,
  X,
} from 'lucide-react';
import { ActiveTab } from '../types/deal';
import { useTheme } from '../context/ThemeContext';

interface HeaderProps {
  searchQuery: string;
  onSearchChange: (q: string) => void;
  showSearch: boolean;
  onToggleSearch: () => void;
  viewLayout: 'list' | 'grid';
  onToggleLayout: () => void;
  activeTab: ActiveTab;
  onTabChange: (tab: ActiveTab) => void;
}

const TAB_TITLES: Record<ActiveTab, string> = {
  feed: 'Clearance Deals',
  categories: 'Categories',
  settings: 'Settings',
};

export const Header: React.FC<HeaderProps> = ({
  searchQuery,
  onSearchChange,
  showSearch,
  onToggleSearch,
  viewLayout,
  onToggleLayout,
  activeTab,
  onTabChange,
}) => {
  const { accent, isAMOLED, isDark, toggleTheme } = useTheme();

  const iconBtnClass = isAMOLED
    ? 'text-slate-300 hover:text-white hover:bg-neutral-900'
    : isDark
    ? 'text-slate-300 hover:text-white hover:bg-slate-800/80'
    : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100';

  return (
    <header
      className={`sticky top-0 z-20 backdrop-blur-md border-b px-3.5 py-2 transition-colors duration-200 shrink-0 ${
        isAMOLED
          ? 'bg-black/95 border-neutral-900'
          : isDark
          ? 'bg-slate-950/92 border-slate-800/70'
          : 'bg-white/92 border-slate-200/80'
      }`}
    >
      <div className="flex items-center justify-between gap-2 min-h-[44px]">
        {/* Brand / Current Screen Title */}
        <button
          type="button"
          onClick={() => onTabChange('feed')}
          className="flex items-center gap-2.5 text-left min-w-0 group"
        >
          <div
            className="w-8 h-8 rounded-xl flex items-center justify-center shrink-0 transition-transform active:scale-95"
            style={{ backgroundColor: accent.hex }}
          >
            <Zap className="w-4 h-4 text-white fill-white" />
          </div>
          <div className="min-w-0">
            <h1
              className={`font-bold text-[15px] tracking-tight leading-tight truncate ${
                isDark ? 'text-white' : 'text-slate-900'
              }`}
            >
              {TAB_TITLES[activeTab]}
            </h1>
            {activeTab === 'feed' && (
              <span
                className={`text-[11px] font-mono block leading-tight truncate ${
                  isDark ? 'text-slate-400' : 'text-slate-500'
                }`}
              >
                deals.ldtp.com
              </span>
            )}
          </div>
        </button>

        {/* Contextual Actions (max 3 clean 44px touch targets) */}
        <div className="flex items-center gap-0.5 shrink-0">
          {activeTab === 'feed' && (
            <>
              <button
                type="button"
                onClick={onToggleSearch}
                aria-label="Search deals"
                className={`w-11 h-11 rounded-xl flex items-center justify-center transition ${
                  showSearch ? 'text-white' : iconBtnClass
                }`}
                style={{ backgroundColor: showSearch ? accent.hex : undefined }}
              >
                <Search className="w-[19px] h-[19px]" />
              </button>

              <button
                type="button"
                onClick={onToggleLayout}
                aria-label={viewLayout === 'list' ? 'Switch to grid view' : 'Switch to list view'}
                className={`w-11 h-11 rounded-xl flex items-center justify-center transition ${iconBtnClass}`}
              >
                {viewLayout === 'list' ? (
                  <LayoutGrid className="w-[19px] h-[19px]" />
                ) : (
                  <List className="w-[19px] h-[19px]" />
                )}
              </button>
            </>
          )}

          <button
            type="button"
            onClick={toggleTheme}
            aria-label={isDark ? 'Switch to light mode' : 'Switch to dark mode'}
            className={`w-11 h-11 rounded-xl flex items-center justify-center transition ${iconBtnClass}`}
          >
            {isDark ? (
              <Sun className="w-[19px] h-[19px] text-amber-400" />
            ) : (
              <Moon className="w-[19px] h-[19px]" />
            )}
          </button>
        </div>
      </div>

      {/* Expandable Search Input */}
      {showSearch && activeTab === 'feed' && (
        <div className="mt-2 pb-1 animate-slideDown">
          <div className="relative flex items-center">
            <Search className="w-4 h-4 absolute left-3.5 text-slate-400 pointer-events-none" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => onSearchChange(e.target.value)}
              placeholder="Search clearance deals..."
              autoFocus
              className={`w-full h-11 rounded-xl pl-10 pr-10 text-sm focus:outline-none transition ${
                isAMOLED
                  ? 'bg-neutral-900 border border-neutral-800 text-white placeholder-slate-500 focus:border-neutral-600'
                  : isDark
                  ? 'bg-slate-900 border border-slate-800 text-white placeholder-slate-500 focus:border-slate-600'
                  : 'bg-slate-100 border border-slate-200 text-slate-900 placeholder-slate-500 focus:bg-white focus:border-slate-300'
              }`}
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => onSearchChange('')}
                aria-label="Clear search"
                className="w-9 h-9 absolute right-1 rounded-lg flex items-center justify-center text-slate-400 hover:text-slate-200"
              >
                <X className="w-4 h-4" />
              </button>
            )}
          </div>
        </div>
      )}
    </header>
  );
};

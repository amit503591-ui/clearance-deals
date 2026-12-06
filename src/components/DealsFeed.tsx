import React, { useState, useMemo, useEffect, useRef } from 'react';
import { Flame, X, Loader2 } from 'lucide-react';
import { Deal, Category, SortOption } from '../types/deal';
import { DealCard } from './DealCard';
import { SwipeRefreshLayout } from './SwipeRefreshLayout';
import { useTheme } from '../context/ThemeContext';

interface DealsFeedProps {
  deals: Deal[];
  categories: Category[];
  selectedCategoryId: number;
  onSelectCategory: (id: number) => void;
  onSelectDeal: (deal: Deal) => void;
  sortBy: SortOption;
  onSortChange: (sort: SortOption) => void;
  viewLayout: 'list' | 'grid';
  isLoading: boolean;
  searchQuery: string;
  onRefresh: () => Promise<void>;
  isRefreshing?: boolean;
  hasMore?: boolean;
  isLoadingMore?: boolean;
  onLoadMore?: () => void;
}

type PriceFilter = 'all' | 'under25' | 'under50' | 'deepDiscount';

const PRICE_FILTERS: { id: PriceFilter; label: string }[] = [
  { id: 'all', label: 'All' },
  { id: 'under25', label: 'Under $25' },
  { id: 'under50', label: 'Under $50' },
  { id: 'deepDiscount', label: '50%+ Off' },
];

const SORT_OPTIONS: { id: SortOption; label: string }[] = [
  { id: 'latest', label: 'Latest' },
  { id: 'discount', label: 'Top % Off' },
  { id: 'price-low', label: 'Lowest $' },
];

export const DealsFeed: React.FC<DealsFeedProps> = ({
  deals,
  categories,
  selectedCategoryId,
  onSelectCategory,
  onSelectDeal,
  sortBy,
  onSortChange,
  viewLayout,
  isLoading,
  searchQuery,
  onRefresh,
  isRefreshing = false,
  hasMore = false,
  isLoadingMore = false,
  onLoadMore,
}) => {
  const { accent, isAMOLED, isDark } = useTheme();
  const [priceFilter, setPriceFilter] = useState<PriceFilter>('all');
  const sentinelRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!hasMore || isLoadingMore || isLoading || !onLoadMore) return;
    const node = sentinelRef.current;
    if (!node || typeof IntersectionObserver === 'undefined') return;

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting) {
          onLoadMore();
        }
      },
      { rootMargin: '220px' }
    );

    observer.observe(node);
    return () => observer.disconnect();
  }, [hasMore, isLoadingMore, isLoading, onLoadMore, deals.length]);

  const filteredByBudget = useMemo(() => {
    if (priceFilter === 'under25') {
      return deals.filter((d) => d.numericPrice > 0 && d.numericPrice <= 25);
    }
    if (priceFilter === 'under50') {
      return deals.filter((d) => d.numericPrice > 0 && d.numericPrice <= 50);
    }
    if (priceFilter === 'deepDiscount') {
      return deals.filter((d) => (d.discountPercent || 0) >= 50);
    }
    return deals;
  }, [deals, priceFilter]);

  const selectedCategoryName = useMemo(() => {
    if (selectedCategoryId === 0) return '';
    return categories.find((c) => c.id === selectedCategoryId)?.name || '';
  }, [categories, selectedCategoryId]);

  const chipIdle = isAMOLED
    ? 'bg-neutral-950 border-neutral-800 text-slate-300 hover:text-white'
    : isDark
    ? 'bg-slate-900 border-slate-800 text-slate-300 hover:text-white'
    : 'bg-white border-slate-200 text-slate-700 hover:text-slate-900';

  return (
    <SwipeRefreshLayout
      onRefresh={onRefresh}
      isRefreshing={isRefreshing}
      className="w-full flex-1"
    >
      <div className="w-full max-w-4xl mx-auto px-3.5 pt-3.5 pb-24 space-y-3.5">
        {/* Feed Heading */}
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2 min-w-0">
            <h2
              className={`text-base font-bold tracking-tight truncate ${
                isDark ? 'text-white' : 'text-slate-900'
              }`}
            >
              {searchQuery
                ? `Results for "${searchQuery}"`
                : selectedCategoryName || 'Latest Clearance Deals'}
            </h2>
            {selectedCategoryId > 0 && !searchQuery && (
              <button
                type="button"
                onClick={() => onSelectCategory(0)}
                aria-label="Clear category filter"
                className={`h-7 px-2 rounded-lg text-[11px] font-medium inline-flex items-center gap-1 shrink-0 transition ${
                  isDark
                    ? 'bg-slate-800 text-slate-300 hover:text-white'
                    : 'bg-slate-100 text-slate-600 hover:text-slate-900'
                }`}
              >
                <X className="w-3 h-3" />
                <span>All</span>
              </button>
            )}
          </div>

          <span
            className={`text-xs font-mono tabular-nums shrink-0 ${
              isDark ? 'text-slate-400' : 'text-slate-500'
            }`}
          >
            {filteredByBudget.length} deals
          </span>
        </div>

        {/* Compact Filter & Sort Row */}
        <div className="flex items-center justify-between gap-2 overflow-x-auto no-scrollbar -mx-3.5 px-3.5">
          <div className="flex items-center gap-1.5 shrink-0">
            {PRICE_FILTERS.map((f) => {
              const isActive = priceFilter === f.id;
              return (
                <button
                  key={f.id}
                  type="button"
                  onClick={() => setPriceFilter(f.id)}
                  className={`h-8 px-2.5 rounded-lg text-[11px] font-semibold border transition ${
                    isActive ? 'text-white border-transparent' : chipIdle
                  }`}
                  style={{
                    backgroundColor: isActive ? accent.hex : undefined,
                  }}
                >
                  {f.label}
                </button>
              );
            })}
          </div>

          <select
            aria-label="Sort deals"
            value={sortBy}
            onChange={(e) => onSortChange(e.target.value as SortOption)}
            className={`h-8 px-2.5 rounded-lg text-[11px] font-semibold border shrink-0 focus:outline-none ${chipIdle}`}
          >
            {SORT_OPTIONS.map((opt) => (
              <option key={opt.id} value={opt.id}>
                {opt.label}
              </option>
            ))}
          </select>
        </div>

        {/* Skeleton Loading */}
        {isLoading && filteredByBudget.length === 0 && (
          <div className={viewLayout === 'grid' ? 'grid grid-cols-2 gap-3' : 'space-y-3'}>
            {[1, 2, 3, 4].map((i) => (
              <div
                key={i}
                className={`p-3 rounded-2xl border animate-pulse flex gap-3 ${
                  isAMOLED
                    ? 'bg-neutral-950 border-neutral-900'
                    : isDark
                    ? 'bg-slate-900/60 border-slate-800'
                    : 'bg-white border-slate-200'
                }`}
              >
                <div
                  className={`w-24 h-24 rounded-xl shrink-0 ${
                    isDark ? 'bg-slate-800' : 'bg-slate-200'
                  }`}
                />
                <div className="flex-1 space-y-2 py-1">
                  <div className={`w-1/2 h-3 rounded ${isDark ? 'bg-slate-800' : 'bg-slate-200'}`} />
                  <div className={`w-full h-4 rounded ${isDark ? 'bg-slate-800' : 'bg-slate-200'}`} />
                  <div className={`w-1/3 h-4 rounded ${isDark ? 'bg-slate-800' : 'bg-slate-200'}`} />
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Empty State */}
        {!isLoading && filteredByBudget.length === 0 && (
          <div
            className={`text-center py-14 px-5 rounded-2xl border space-y-3 ${
              isAMOLED
                ? 'bg-neutral-950 border-neutral-900'
                : isDark
                ? 'bg-slate-900/50 border-slate-800'
                : 'bg-white border-slate-200'
            }`}
          >
            <Flame className="w-9 h-9 text-slate-400 mx-auto stroke-[1.6]" />
            <h3 className={`font-semibold text-sm ${isDark ? 'text-slate-100' : 'text-slate-900'}`}>
              {deals.length === 0 ? 'No cached deals yet' : 'No matching clearance deals'}
            </h3>
            <p className={`text-xs ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
              {deals.length === 0
                ? 'Pull down to fetch the latest deals from deals.ldtp.com.'
                : 'Pull down to refresh or reset your filters.'}
            </p>
            <button
              type="button"
              onClick={() => {
                if (deals.length === 0) {
                  onRefresh();
                } else {
                  setPriceFilter('all');
                  onSelectCategory(0);
                }
              }}
              className="h-11 px-4 rounded-xl text-white font-semibold text-xs transition active:scale-95"
              style={{ backgroundColor: accent.hex }}
            >
              {deals.length === 0 ? 'Fetch Latest Deals' : 'Reset Filters'}
            </button>
          </div>
        )}

        {/* Deals List / Grid */}
        <div
          className={
            viewLayout === 'grid'
              ? 'grid grid-cols-2 gap-3'
              : 'flex flex-col gap-3'
          }
        >
          {filteredByBudget.map((deal) => (
            <DealCard
              key={deal.id}
              deal={deal}
              onSelectDeal={onSelectDeal}
              layout={viewLayout}
            />
          ))}
        </div>

        {/* Infinite Scroll Sentinel & Footer */}
        {filteredByBudget.length > 0 && (
          <div ref={sentinelRef} className="py-3 flex items-center justify-center">
            {isLoadingMore ? (
              <div
                className={`inline-flex items-center gap-2 text-xs font-medium ${
                  isDark ? 'text-slate-400' : 'text-slate-500'
                }`}
              >
                <Loader2 className="w-4 h-4 animate-spin" style={{ color: accent.hex }} />
                <span>Loading more deals...</span>
              </div>
            ) : !hasMore ? (
              <span
                className={`text-[11px] font-mono ${
                  isDark ? 'text-slate-600' : 'text-slate-400'
                }`}
              >
                You&apos;ve reached the end of the clearance feed
              </span>
            ) : null}
          </div>
        )}
      </div>
    </SwipeRefreshLayout>
  );
};

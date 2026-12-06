import React from 'react';
import {
  Flame,
  Home,
  Tv,
  Shirt,
  Gamepad2,
  Bike,
  Utensils,
  Footprints,
  Tag,
  ChevronRight,
  Check,
} from 'lucide-react';
import { Category } from '../types/deal';
import { useTheme } from '../context/ThemeContext';

interface CategoriesViewProps {
  categories: Category[];
  selectedCategoryId: number;
  onSelectCategory: (id: number) => void;
}

function getCategoryIcon(slug: string, id: number): React.FC<{ className?: string }> {
  if (id === 0 || slug === 'all') return Flame;
  if (slug.includes('home') || slug.includes('patio') || slug.includes('garden')) return Home;
  if (slug.includes('electr') || slug.includes('tech') || slug.includes('audio')) return Tv;
  if (slug.includes('cloth') || slug.includes('fashion')) return Shirt;
  if (slug.includes('game')) return Gamepad2;
  if (slug.includes('sport') || slug.includes('outdoor')) return Bike;
  if (slug.includes('kitchen') || slug.includes('kniv')) return Utensils;
  if (slug.includes('shoe') || slug.includes('foot')) return Footprints;
  return Tag;
}

export const CategoriesView: React.FC<CategoriesViewProps> = ({
  categories,
  selectedCategoryId,
  onSelectCategory,
}) => {
  const { accent, isAMOLED, isDark } = useTheme();

  const surfaceClass = isAMOLED
    ? 'bg-neutral-950 border-neutral-900'
    : isDark
    ? 'bg-slate-900/75 border-slate-800/80'
    : 'bg-white border-slate-200/90';

  return (
    <div className="w-full flex-1 h-full overflow-y-auto overscroll-y-contain touch-pan-y android-scrollbar">
      <div className="w-full max-w-2xl mx-auto px-3.5 pt-4 pb-24 space-y-3">
        <div className="flex items-baseline justify-between gap-2 px-0.5">
          <h2
            className={`text-base font-bold tracking-tight ${
              isDark ? 'text-white' : 'text-slate-900'
            }`}
          >
            Browse Categories
          </h2>
          <span
            className={`text-xs font-mono tabular-nums ${
              isDark ? 'text-slate-400' : 'text-slate-500'
            }`}
          >
            {categories.length} sections
          </span>
        </div>

        <div className={`rounded-2xl border overflow-hidden divide-y ${surfaceClass} ${
          isAMOLED ? 'divide-neutral-900' : isDark ? 'divide-slate-800/80' : 'divide-slate-100'
        }`}>
          {categories.map((cat) => {
            const Icon = getCategoryIcon(cat.slug, cat.id);
            const isSelected = selectedCategoryId === cat.id;

            return (
              <button
                key={cat.id}
                type="button"
                onClick={() => onSelectCategory(cat.id)}
                className={`w-full min-h-[60px] px-4 py-3 flex items-center justify-between gap-3 text-left transition-colors active:opacity-80 ${
                  isSelected
                    ? ''
                    : isAMOLED
                    ? 'hover:bg-neutral-900/70'
                    : isDark
                    ? 'hover:bg-slate-800/50'
                    : 'hover:bg-slate-50'
                }`}
                style={{
                  backgroundColor: isSelected ? `${accent.hex}14` : undefined,
                }}
              >
                <div className="flex items-center gap-3.5 min-w-0">
                  <div
                    className={`w-10 h-10 rounded-xl flex items-center justify-center shrink-0 ${
                      isSelected
                        ? 'text-white'
                        : isAMOLED
                        ? 'bg-neutral-900 text-slate-300'
                        : isDark
                        ? 'bg-slate-800 text-slate-300'
                        : 'bg-slate-100 text-slate-600'
                    }`}
                    style={{
                      backgroundColor: isSelected ? accent.hex : undefined,
                    }}
                  >
                    <Icon className="w-[18px] h-[18px]" />
                  </div>

                  <div className="min-w-0">
                    <div
                      className={`text-sm font-semibold truncate ${
                        isDark ? 'text-slate-100' : 'text-slate-900'
                      }`}
                    >
                      {cat.name}
                    </div>
                    {cat.count > 0 && (
                      <div
                        className={`text-xs font-mono tabular-nums mt-0.5 ${
                          isDark ? 'text-slate-400' : 'text-slate-500'
                        }`}
                      >
                        {cat.count} deals
                      </div>
                    )}
                  </div>
                </div>

                {isSelected ? (
                  <Check
                    className="w-5 h-5 shrink-0 stroke-[2.5]"
                    style={{ color: accent.hex }}
                  />
                ) : (
                  <ChevronRight
                    className={`w-4 h-4 shrink-0 ${
                      isDark ? 'text-slate-500' : 'text-slate-400'
                    }`}
                  />
                )}
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};

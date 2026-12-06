import React from 'react';
import { Flame, LayoutGrid, Settings } from 'lucide-react';
import { ActiveTab } from '../types/deal';
import { useTheme } from '../context/ThemeContext';

interface BottomNavProps {
  activeTab: ActiveTab;
  onTabChange: (tab: ActiveTab) => void;
}

export const BottomNav: React.FC<BottomNavProps> = ({
  activeTab,
  onTabChange,
}) => {
  const { accent, isAMOLED, isDark } = useTheme();

  const tabs: {
    id: ActiveTab;
    label: string;
    icon: React.FC<{ className?: string }>;
  }[] = [
    { id: 'feed', label: 'Deals', icon: Flame },
    { id: 'categories', label: 'Categories', icon: LayoutGrid },
    { id: 'settings', label: 'Settings', icon: Settings },
  ];

  return (
    <nav
      aria-label="Primary navigation"
      className={`w-full backdrop-blur-lg border-t px-3 py-1.5 grid grid-cols-3 items-center z-30 sticky bottom-0 select-none shrink-0 transition-colors duration-200 ${
        isAMOLED
          ? 'bg-black/95 border-neutral-900'
          : isDark
          ? 'bg-slate-950/95 border-slate-800/80'
          : 'bg-white/95 border-slate-200/90'
      }`}
    >
      {tabs.map((tab) => {
        const Icon = tab.icon;
        const isActive = activeTab === tab.id;

        return (
          <button
            key={tab.id}
            type="button"
            onClick={() => onTabChange(tab.id)}
            aria-current={isActive ? 'page' : undefined}
            className={`min-h-[48px] flex flex-col items-center justify-center gap-0.5 transition-colors duration-150 ${
              isActive
                ? 'font-semibold'
                : isDark
                ? 'text-slate-400 hover:text-slate-200'
                : 'text-slate-500 hover:text-slate-900'
            }`}
            style={{ color: isActive ? accent.hex : undefined }}
          >
            <div
              className="w-16 h-7 rounded-full flex items-center justify-center transition-colors duration-150"
              style={{
                backgroundColor: isActive ? `${accent.hex}20` : 'transparent',
              }}
            >
              <Icon
                className={`w-[20px] h-[20px] ${
                  isActive ? 'stroke-[2.3]' : 'stroke-[1.8]'
                }`}
              />
            </div>

            <span className="text-[11px] leading-none tracking-tight">
              {tab.label}
            </span>
          </button>
        );
      })}
    </nav>
  );
};

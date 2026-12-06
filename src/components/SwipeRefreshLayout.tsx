import React, { useState, useRef, useCallback } from 'react';
import { RefreshCw } from 'lucide-react';
import { useTheme } from '../context/ThemeContext';

interface SwipeRefreshLayoutProps {
  children: React.ReactNode;
  onRefresh: () => Promise<void>;
  isRefreshing?: boolean;
  pullThreshold?: number;
  className?: string;
  disabled?: boolean;
}

export const SwipeRefreshLayout: React.FC<SwipeRefreshLayoutProps> = ({
  children,
  onRefresh,
  isRefreshing: externalRefreshing = false,
  pullThreshold = 68,
  className = '',
  disabled = false,
}) => {
  const { accent, isAMOLED, isDark } = useTheme();
  const containerRef = useRef<HTMLDivElement>(null);
  const [pullDistance, setPullDistance] = useState<number>(0);
  const [isDragging, setIsDragging] = useState<boolean>(false);
  const [internalRefreshing, setInternalRefreshing] = useState<boolean>(false);
  const startYRef = useRef<number | null>(null);
  const draggingRef = useRef<boolean>(false);
  const hapticFiredRef = useRef<boolean>(false);

  const isRefreshing = externalRefreshing || internalRefreshing;

  const triggerHaptic = useCallback((duration = 15) => {
    if (typeof navigator !== 'undefined' && 'vibrate' in navigator) {
      try {
        navigator.vibrate(duration);
      } catch {}
    }
  }, []);

  const handleStart = (clientY: number) => {
    if (disabled || isRefreshing) return;

    const container = containerRef.current;
    const isAtTop = !container || container.scrollTop <= 1;

    if (isAtTop) {
      startYRef.current = clientY;
      draggingRef.current = true;
      hapticFiredRef.current = false;
      setIsDragging(true);
    }
  };

  const handleMove = (clientY: number) => {
    if (!draggingRef.current || startYRef.current === null || isRefreshing) return;

    const diff = clientY - startYRef.current;

    if (diff > 0) {
      const dampedDistance = Math.min(116, Math.pow(diff, 0.85) * 1.25);
      setPullDistance(dampedDistance);

      if (dampedDistance >= pullThreshold && !hapticFiredRef.current) {
        hapticFiredRef.current = true;
        triggerHaptic(18);
      }
    } else {
      draggingRef.current = false;
      startYRef.current = null;
      setIsDragging(false);
      setPullDistance(0);
    }
  };

  const handleEnd = async () => {
    if (!draggingRef.current) return;
    draggingRef.current = false;
    startYRef.current = null;
    setIsDragging(false);

    if (pullDistance >= pullThreshold && !isRefreshing) {
      setInternalRefreshing(true);
      triggerHaptic(22);
      try {
        await onRefresh();
      } catch (err) {
        console.error('Pull-to-refresh failed:', err);
      } finally {
        setTimeout(() => {
          setInternalRefreshing(false);
          setPullDistance(0);
        }, 350);
      }
    } else {
      setPullDistance(0);
    }
  };

  const onTouchStart = (e: React.TouchEvent) => handleStart(e.touches[0].clientY);
  const onTouchMove = (e: React.TouchEvent) => handleMove(e.touches[0].clientY);
  const onTouchEnd = () => handleEnd();

  const onMouseDown = (e: React.MouseEvent) => {
    if (e.button !== 0) return;
    const target = e.target as HTMLElement | null;
    if (target?.closest('button, a, input, select')) return;
    handleStart(e.clientY);
  };
  const onMouseMove = (e: React.MouseEvent) => {
    if (draggingRef.current) handleMove(e.clientY);
  };
  const onMouseUp = () => handleEnd();

  const progress = Math.min(1, pullDistance / pullThreshold);
  const rotationDegrees = Math.min(360, pullDistance * 4.2);
  const showIndicator = pullDistance > 8 || isRefreshing;

  return (
    <div className="relative flex-1 flex flex-col min-h-0 w-full h-full overflow-hidden">
      {/* Floating Material 3 Pull-to-Refresh Spinner */}
      <div
        aria-live="polite"
        className={`absolute left-1/2 z-40 pointer-events-none flex flex-col items-center gap-1.5 ${
          isDragging ? '' : 'transition-all duration-200 ease-out'
        }`}
        style={{
          top: isRefreshing
            ? '12px'
            : pullDistance > 0
            ? `${Math.max(-44, pullDistance - 44)}px`
            : '-52px',
          opacity: showIndicator ? 1 : 0,
          transform: `translateX(-50%) scale(${isRefreshing ? 1 : Math.max(0.7, progress)})`,
        }}
      >
        <div
          className={`w-10 h-10 rounded-full border shadow-lg flex items-center justify-center ${
            isAMOLED
              ? 'bg-black border-neutral-800 text-slate-200'
              : isDark
              ? 'bg-slate-900 border-slate-700 text-slate-200'
              : 'bg-white border-slate-200 text-slate-700'
          }`}
        >
          <RefreshCw
            className={`w-4.5 h-4.5 ${isRefreshing ? 'animate-spin' : ''}`}
            style={{
              color: isRefreshing || pullDistance >= pullThreshold ? accent.hex : undefined,
              transform: isRefreshing ? undefined : `rotate(${rotationDegrees}deg)`,
            }}
          />
        </div>
        {(pullDistance > 20 || isRefreshing) && (
          <span
            className={`text-[11px] font-semibold px-2.5 py-0.5 rounded-full backdrop-blur-md ${
              isAMOLED
                ? 'bg-black/85 text-slate-300'
                : isDark
                ? 'bg-slate-900/85 text-slate-300'
                : 'bg-white/90 text-slate-600 shadow-xs'
            }`}
            style={{
              color: isRefreshing || pullDistance >= pullThreshold ? accent.hex : undefined,
            }}
          >
            {isRefreshing
              ? 'Refreshing deals...'
              : pullDistance >= pullThreshold
              ? 'Release to refresh'
              : 'Pull to refresh'}
          </span>
        )}
      </div>

      {/* Scrollable Feed Viewport */}
      <div
        ref={containerRef}
        onTouchStart={onTouchStart}
        onTouchMove={onTouchMove}
        onTouchEnd={onTouchEnd}
        onTouchCancel={onTouchEnd}
        onMouseDown={onMouseDown}
        onMouseMove={onMouseMove}
        onMouseUp={onMouseUp}
        onMouseLeave={onMouseUp}
        className={`relative overflow-y-auto overscroll-y-contain flex-1 h-full touch-pan-y android-scrollbar ${className}`}
        style={{ WebkitOverflowScrolling: 'touch' }}
      >
        <div
          className={`${isDragging ? '' : 'transition-transform duration-200 ease-out'} min-h-full`}
          style={
            pullDistance > 0 || isRefreshing
              ? {
                  transform: isRefreshing
                    ? 'translateY(48px)'
                    : `translateY(${pullDistance * 0.42}px)`,
                }
              : undefined
          }
        >
          {children}
        </div>
      </div>
    </div>
  );
};

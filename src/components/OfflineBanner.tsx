import React from 'react';
import { WifiOff, RefreshCw } from 'lucide-react';

interface OfflineBannerProps {
  isOnline: boolean;
  cachedCount: number;
  onRefresh: () => void;
}

export const OfflineBanner: React.FC<OfflineBannerProps> = ({
  isOnline,
  cachedCount,
  onRefresh,
}) => {
  if (isOnline) return null;

  return (
    <div className="w-full bg-amber-600 text-white px-3.5 py-2 flex items-center justify-between gap-2 text-xs shrink-0 animate-slideDown">
      <div className="flex items-center gap-2 min-w-0">
        <WifiOff className="w-4 h-4 shrink-0 text-amber-100" />
        <span className="font-medium truncate">
          Offline · Showing {cachedCount} cached deals
        </span>
      </div>

      <button
        type="button"
        onClick={onRefresh}
        aria-label="Retry connection"
        className="w-8 h-8 rounded-lg bg-white/15 hover:bg-white/25 flex items-center justify-center shrink-0 transition"
      >
        <RefreshCw className="w-3.5 h-3.5" />
      </button>
    </div>
  );
};

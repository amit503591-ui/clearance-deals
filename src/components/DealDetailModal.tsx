import React, { useState, useEffect } from 'react';
import {
  X,
  ExternalLink,
  Share2,
  ShoppingBag,
  Check,
  Tag,
} from 'lucide-react';
import { Deal } from '../types/deal';
import { useTheme } from '../context/ThemeContext';

interface DealDetailModalProps {
  deal: Deal | null;
  isOpen: boolean;
  onClose: () => void;
}

export const DealDetailModal: React.FC<DealDetailModalProps> = ({
  deal,
  isOpen,
  onClose,
}) => {
  const { accent, isAMOLED, isDark } = useTheme();
  const [copied, setCopied] = useState(false);
  const [imgFailed, setImgFailed] = useState(false);

  useEffect(() => {
    setImgFailed(false);
    setCopied(false);
  }, [deal?.id]);

  if (!isOpen || !deal) return null;

  const showImage = Boolean(deal.image) && !imgFailed;
  const metaLine = [
    deal.dealStore || 'Amazon',
    deal.categories[0]?.name || 'Clearance',
    deal.dateFormatted,
  ]
    .filter(Boolean)
    .join(' · ');

  const handleShare = async () => {
    const shareData = {
      title: deal.cleanTitle,
      text: `${deal.cleanTitle} — ${deal.price}`,
      url: deal.buyUrl || deal.sourceUrl,
    };

    if (typeof navigator !== 'undefined' && navigator.share) {
      try {
        await navigator.share(shareData);
      } catch {}
    } else {
      try {
        await navigator.clipboard.writeText(
          `${deal.cleanTitle} (${deal.price})\n${deal.buyUrl}`
        );
        setCopied(true);
        setTimeout(() => setCopied(false), 2000);
      } catch {}
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/75 backdrop-blur-sm p-0 sm:p-4 animate-fadeIn"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className={`w-full max-w-lg border-t sm:border rounded-t-3xl sm:rounded-3xl shadow-2xl flex flex-col max-h-[88dvh] overflow-hidden ${
          isAMOLED
            ? 'bg-black border-neutral-800 text-slate-100'
            : isDark
            ? 'bg-slate-900 border-slate-800 text-slate-100'
            : 'bg-white border-slate-200 text-slate-900'
        }`}
      >
        {/* Drag Handle */}
        <div className="pt-2.5 pb-1 flex justify-center sm:hidden shrink-0">
          <div
            className={`w-10 h-1 rounded-full ${
              isDark ? 'bg-slate-700' : 'bg-slate-300'
            }`}
          />
        </div>

        {/* Sheet Header */}
        <div
          className={`px-4 py-2 border-b flex items-center justify-between shrink-0 ${
            isAMOLED
              ? 'border-neutral-900'
              : isDark
              ? 'border-slate-800'
              : 'border-slate-200'
          }`}
        >
          <span
            className={`text-xs font-medium truncate ${
              isDark ? 'text-slate-400' : 'text-slate-500'
            }`}
          >
            {metaLine}
          </span>

          <div className="flex items-center gap-1 shrink-0">
            <button
              type="button"
              onClick={handleShare}
              aria-label="Share deal"
              className={`w-10 h-10 rounded-xl flex items-center justify-center transition ${
                isDark
                  ? 'text-slate-300 hover:bg-slate-800'
                  : 'text-slate-600 hover:bg-slate-100'
              }`}
            >
              {copied ? (
                <Check className="w-4 h-4 text-emerald-500" />
              ) : (
                <Share2 className="w-4 h-4" />
              )}
            </button>

            <button
              type="button"
              onClick={onClose}
              aria-label="Close"
              className={`w-10 h-10 rounded-xl flex items-center justify-center transition ${
                isDark
                  ? 'text-slate-400 hover:bg-slate-800 hover:text-white'
                  : 'text-slate-500 hover:bg-slate-100 hover:text-slate-900'
              }`}
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Scrollable Sheet Body */}
        <div className="flex-1 overflow-y-auto p-4 space-y-4">
          <div
            className={`w-full aspect-[16/11] rounded-2xl p-4 flex items-center justify-center overflow-hidden ${
              isAMOLED
                ? 'bg-neutral-950 border border-neutral-900'
                : isDark
                ? 'bg-slate-950 border border-slate-800/80'
                : 'bg-slate-50 border border-slate-200/80'
            }`}
          >
            {showImage ? (
              <img
                src={deal.image}
                alt={deal.cleanTitle}
                referrerPolicy="no-referrer"
                className="max-h-full max-w-full object-contain"
                onError={() => setImgFailed(true)}
              />
            ) : (
              <div className="flex flex-col items-center gap-1.5 text-slate-400">
                <Tag className="w-8 h-8 stroke-[1.6]" />
                <span className="text-xs">Image unavailable</span>
              </div>
            )}
          </div>

          <h2
            className={`text-base font-bold leading-snug ${
              isDark ? 'text-white' : 'text-slate-900'
            }`}
          >
            {deal.title}
          </h2>

          {/* Pricing Block */}
          <div
            className={`p-3.5 rounded-2xl border flex items-baseline justify-between gap-2 ${
              isAMOLED
                ? 'bg-neutral-950 border-neutral-900'
                : isDark
                ? 'bg-slate-950 border-slate-800'
                : 'bg-slate-50 border-slate-200'
            }`}
          >
            <div className="flex items-baseline gap-2 flex-wrap">
              <span
                className="text-2xl font-extrabold font-mono tabular-nums"
                style={{ color: accent.hex }}
              >
                {deal.price}
              </span>
              {deal.originalPrice && (
                <span
                  className={`text-sm font-mono tabular-nums line-through ${
                    isDark ? 'text-slate-500' : 'text-slate-400'
                  }`}
                >
                  {deal.originalPrice}
                </span>
              )}
            </div>

            {deal.discountPercent && (
              <span className="text-xs font-bold text-emerald-500 tabular-nums shrink-0">
                Save {deal.discountPercent}%
              </span>
            )}
          </div>

          {/* Concise Summary */}
          {deal.excerpt && (
            <p
              className={`text-xs leading-relaxed ${
                isDark ? 'text-slate-300' : 'text-slate-600'
              }`}
            >
              {deal.excerpt}
            </p>
          )}
        </div>

        {/* Sticky Bottom CTA */}
        <div
          className={`p-4 border-t space-y-2.5 shrink-0 ${
            isAMOLED
              ? 'bg-black border-neutral-900'
              : isDark
              ? 'bg-slate-900 border-slate-800'
              : 'bg-white border-slate-200'
          }`}
        >
          <a
            href={deal.buyUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="w-full h-12 rounded-xl text-white font-semibold text-sm flex items-center justify-center gap-2 transition active:scale-[0.98]"
            style={{ backgroundColor: accent.hex }}
          >
            <ShoppingBag className="w-4 h-4" />
            <span>Buy on {deal.dealStore || 'Amazon'}</span>
            <ExternalLink className="w-4 h-4" />
          </a>

          <div className="text-center">
            <a
              href={deal.sourceUrl}
              target="_blank"
              rel="noopener noreferrer"
              className={`text-xs transition hover:underline ${
                isDark
                  ? 'text-slate-400 hover:text-slate-200'
                  : 'text-slate-500 hover:text-slate-800'
              }`}
            >
              View original listing on deals.ldtp.com
            </a>
          </div>
        </div>
      </div>
    </div>
  );
};

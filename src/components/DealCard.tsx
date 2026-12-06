import React, { useState } from 'react';
import { ExternalLink, Tag } from 'lucide-react';
import { Deal } from '../types/deal';
import { useTheme } from '../context/ThemeContext';

interface DealCardProps {
  deal: Deal;
  onSelectDeal: (deal: Deal) => void;
  layout?: 'list' | 'grid';
}

const DealCardComponent: React.FC<DealCardProps> = ({
  deal,
  onSelectDeal,
  layout = 'list',
}) => {
  const { accent, isAMOLED, isDark } = useTheme();
  const [imgFailed, setImgFailed] = useState(false);

  const showImage = Boolean(deal.image) && !imgFailed;
  const primaryCategory = deal.categories[0]?.name || 'Clearance';
  const metaLine = [deal.dealStore || 'Amazon', primaryCategory, deal.dateFormatted]
    .filter(Boolean)
    .join(' · ');

  const cardBg = isAMOLED
    ? 'bg-neutral-950 border-neutral-900 hover:border-neutral-700'
    : isDark
    ? 'bg-slate-900/75 border-slate-800/80 hover:border-slate-700'
    : 'bg-white border-slate-200/90 hover:border-slate-300';

  const imgStageBg = isAMOLED
    ? 'bg-neutral-900'
    : isDark
    ? 'bg-slate-800/70'
    : 'bg-slate-50';

  if (layout === 'grid') {
    return (
      <article
        onClick={() => onSelectDeal(deal)}
        className={`group rounded-2xl border overflow-hidden transition-colors duration-150 cursor-pointer flex flex-col ${cardBg}`}
      >
        <div
          className={`relative aspect-[4/3] w-full flex items-center justify-center p-3 overflow-hidden ${imgStageBg}`}
        >
          {showImage ? (
            <img
              src={deal.image}
              alt={deal.cleanTitle}
              loading="lazy"
              referrerPolicy="no-referrer"
              className="max-h-full max-w-full object-contain transition-transform duration-200 group-hover:scale-[1.03]"
              onError={() => setImgFailed(true)}
            />
          ) : (
            <div className="flex flex-col items-center justify-center gap-1 text-slate-400">
              <Tag className="w-7 h-7 stroke-[1.6]" />
              <span className="text-[10px] font-medium">No preview</span>
            </div>
          )}
        </div>

        <div className="p-3.5 flex-1 flex flex-col justify-between gap-2.5">
          <div>
            <p className={`text-[11px] truncate ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
              {metaLine}
            </p>
            <h3
              className={`font-semibold text-sm line-clamp-2 leading-snug mt-1 ${
                isDark ? 'text-slate-100' : 'text-slate-900'
              }`}
            >
              {deal.cleanTitle}
            </h3>
          </div>

          <div className="flex items-end justify-between gap-2 pt-1">
            <div>
              <div className="flex items-baseline gap-1.5">
                <span
                  className="text-base font-bold font-mono tabular-nums"
                  style={{ color: accent.hex }}
                >
                  {deal.price}
                </span>
                {deal.originalPrice && (
                  <span
                    className={`text-xs font-mono tabular-nums line-through ${
                      isDark ? 'text-slate-500' : 'text-slate-400'
                    }`}
                  >
                    {deal.originalPrice}
                  </span>
                )}
              </div>
              {deal.discountPercent && (
                <span className="text-[11px] font-semibold text-emerald-500 tabular-nums">
                  {deal.discountPercent}% off
                </span>
              )}
            </div>

            <a
              href={deal.buyUrl}
              target="_blank"
              rel="noopener noreferrer"
              onClick={(e) => e.stopPropagation()}
              aria-label={`Open ${deal.cleanTitle} offer`}
              className="min-h-[38px] px-3 rounded-xl text-white text-xs font-semibold inline-flex items-center gap-1 transition active:scale-95"
              style={{ backgroundColor: accent.hex }}
            >
              <span>Deal</span>
              <ExternalLink className="w-3.5 h-3.5" />
            </a>
          </div>
        </div>
      </article>
    );
  }

  return (
    <article
      onClick={() => onSelectDeal(deal)}
      className={`group rounded-2xl border p-3 transition-colors duration-150 cursor-pointer flex gap-3.5 ${cardBg}`}
    >
      {/* Thumbnail */}
      <div
        className={`w-24 h-24 shrink-0 rounded-xl flex items-center justify-center p-2 overflow-hidden ${imgStageBg}`}
      >
        {showImage ? (
          <img
            src={deal.image}
            alt={deal.cleanTitle}
            loading="lazy"
            referrerPolicy="no-referrer"
            className="max-h-full max-w-full object-contain transition-transform duration-200 group-hover:scale-[1.04]"
            onError={() => setImgFailed(true)}
          />
        ) : (
          <Tag className="w-6 h-6 text-slate-400 stroke-[1.6]" />
        )}
      </div>

      {/* Details */}
      <div className="flex-1 min-w-0 flex flex-col justify-between gap-2">
        <div>
          <p className={`text-[11px] truncate ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
            {metaLine}
          </p>
          <h3
            className={`font-semibold text-[13.5px] line-clamp-2 leading-snug mt-0.5 ${
              isDark ? 'text-slate-100' : 'text-slate-900'
            }`}
          >
            {deal.cleanTitle}
          </h3>
        </div>

        <div className="flex items-center justify-between gap-2">
          <div className="flex items-baseline gap-1.5 flex-wrap">
            <span
              className="text-base font-bold font-mono tabular-nums"
              style={{ color: accent.hex }}
            >
              {deal.price}
            </span>
            {deal.originalPrice && (
              <span
                className={`text-xs font-mono tabular-nums line-through ${
                  isDark ? 'text-slate-500' : 'text-slate-400'
                }`}
              >
                {deal.originalPrice}
              </span>
            )}
            {deal.discountPercent && (
              <span className="text-[11px] font-semibold text-emerald-500 tabular-nums">
                -{deal.discountPercent}%
              </span>
            )}
          </div>

          <a
            href={deal.buyUrl}
            target="_blank"
            rel="noopener noreferrer"
            onClick={(e) => e.stopPropagation()}
            className="h-10 px-3.5 rounded-xl text-white text-xs font-semibold inline-flex items-center gap-1 shrink-0 transition active:scale-95"
            style={{ backgroundColor: accent.hex }}
          >
            <span>Buy</span>
            <ExternalLink className="w-3.5 h-3.5" />
          </a>
        </div>
      </div>
    </article>
  );
};

export const DealCard = React.memo(DealCardComponent);

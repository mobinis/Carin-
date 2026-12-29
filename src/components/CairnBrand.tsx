import type { ReactNode } from 'react';
import {
  Briefcase,
  BookOpen,
  Heart,
  Layers,
  Leaf,
  Moon,
  Sparkles,
} from 'lucide-react';
import { CairnThemeTokens, canonicalCategoryKey, getCategoryPalette } from '../theme/presets';

export function CairnLogoMark({
  color,
  accent,
  size = 22,
}: {
  color: string;
  accent: string;
  size?: number;
}) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 28 28"
      fill="none"
      aria-hidden="true"
      className="shrink-0"
    >
      <rect x="3.5" y="19" width="21" height="5.5" rx="2.75" fill={color} />
      <rect x="6.5" y="12.5" width="15" height="5" rx="2.5" fill={color} opacity="0.88" />
      <rect x="9.5" y="6.5" width="9" height="4.5" rx="2.25" fill={accent} />
      <circle cx="14" cy="3.8" r="1.6" fill={accent} opacity="0.9" />
    </svg>
  );
}

export function CairnCard({
  tokens,
  children,
  className = '',
  onClick,
}: {
  tokens: CairnThemeTokens;
  children: ReactNode;
  className?: string;
  onClick?: () => void;
}) {
  const baseStyle = {
    backgroundColor: tokens.surfaceRaised,
    borderColor: tokens.line,
    color: tokens.text,
  };

  if (onClick) {
    return (
      <button
        type="button"
        onClick={onClick}
        style={baseStyle}
        className={`w-full text-left rounded-[16px] border p-4 transition-all duration-150 hover:opacity-95 active:scale-[0.995] cursor-pointer ${className}`}
      >
        {children}
      </button>
    );
  }

  return (
    <div
      style={baseStyle}
      className={`rounded-[16px] border p-4 transition-colors duration-200 ${className}`}
    >
      {children}
    </div>
  );
}

export function CairnSelectChip({
  label,
  selected,
  tokens,
  onClick,
}: {
  label: string;
  selected: boolean;
  tokens: CairnThemeTokens;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={selected}
      style={{
        backgroundColor: selected ? tokens.emberSoft : tokens.surfaceSunken,
        borderColor: selected ? tokens.ember : tokens.line,
        color: selected ? tokens.emberText : tokens.text2,
      }}
      className="px-3 py-1.5 rounded-[10px] border text-xs font-semibold whitespace-nowrap transition-colors duration-150 cursor-pointer shrink-0"
    >
      {label}
    </button>
  );
}

export function CairnTagBadge({
  text,
  tokens,
  tone = 'neutral',
}: {
  text: string;
  tokens: CairnThemeTokens;
  tone?: 'neutral' | 'ember' | 'ok' | 'warn' | 'danger';
}) {
  const palette =
    tone === 'ember'
      ? { bg: tokens.emberSoft, fg: tokens.emberText, border: `${tokens.ember}44` }
      : tone === 'ok'
        ? { bg: tokens.okSoft, fg: tokens.ok, border: `${tokens.ok}44` }
        : tone === 'warn'
          ? { bg: tokens.warnSoft, fg: tokens.warn, border: `${tokens.warn}44` }
          : tone === 'danger'
            ? { bg: tokens.dangerSoft, fg: tokens.danger, border: `${tokens.danger}44` }
            : { bg: tokens.surfaceSunken, fg: tokens.text2, border: tokens.line };

  return (
    <span
      style={{
        backgroundColor: palette.bg,
        color: palette.fg,
        borderColor: palette.border,
      }}
      className="inline-flex items-center px-2 py-0.5 rounded-[8px] border text-[11px] font-semibold leading-tight whitespace-nowrap"
    >
      {text}
    </span>
  );
}

export function CairnProgressTrack({
  percent,
  tokens,
  fillColor,
}: {
  percent: number;
  tokens: CairnThemeTokens;
  fillColor?: string;
}) {
  const clamped = Math.max(0, Math.min(100, Number.isFinite(percent) ? percent : 0));
  return (
    <div
      style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
      className="w-full h-2.5 rounded-full border overflow-hidden"
      role="progressbar"
      aria-valuenow={Math.round(clamped)}
      aria-valuemin={0}
      aria-valuemax={100}
    >
      <div
        style={{
          width: `${clamped}%`,
          backgroundColor: fillColor ?? tokens.ember,
        }}
        className="h-full rounded-full transition-all duration-300"
      />
    </div>
  );
}

export function CategoryIconTile({
  category,
  isDark,
  size = 'md',
}: {
  category: string;
  isDark: boolean;
  size?: 'sm' | 'md';
}) {
  const pal = getCategoryPalette(category, isDark);
  const key = canonicalCategoryKey(category);
  const iconSize = size === 'sm' ? 14 : 17;
  const boxClass = size === 'sm' ? 'w-7 h-7 rounded-[8px]' : 'w-9 h-9 rounded-[11px]';

  const Icon =
    key === 'deep-work'
      ? Briefcase
      : key === 'learning'
        ? BookOpen
        : key === 'health'
          ? Leaf
          : key === 'relationships'
            ? Heart
            : key === 'joy'
              ? Sparkles
              : key === 'rest'
                ? Moon
                : Layers;

  return (
    <span
      style={{
        backgroundColor: pal.soft,
        borderColor: pal.border,
        color: pal.main,
      }}
      className={`${boxClass} border inline-flex items-center justify-center shrink-0`}
      title={pal.label}
    >
      <Icon size={iconSize} />
    </span>
  );
}

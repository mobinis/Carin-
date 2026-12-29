import {
  Archive,
  BookOpen,
  Calendar,
  Download,
  Home,
  MessageSquareHeart,
  Moon,
  Plus,
  Search,
  Shield,
  Sparkles,
  Sun,
  User,
  Wind,
} from 'lucide-react';
import { CairnThemeTokens } from '../theme/presets';
import { PrimaryRoute } from '../types/cairn';
import { CairnLogoMark } from './CairnBrand';

const ROUTE_TITLES: Record<PrimaryRoute, string> = {
  today: 'Home',
  plan: 'Plan',
  learn: 'Learn',
  vault: 'Vault',
  you: 'You',
};

const NAV_ITEMS: Array<{ id: PrimaryRoute; label: string; Icon: typeof Home }> = [
  { id: 'today', label: 'Home', Icon: Home },
  { id: 'plan', label: 'Plan', Icon: Calendar },
  { id: 'learn', label: 'Learn', Icon: BookOpen },
  { id: 'vault', label: 'Vault', Icon: Archive },
  { id: 'you', label: 'You', Icon: User },
];

export function SanctuaryHeaderBar({
  route,
  tokens,
  isDark,
  lowEnergyMode,
  remindersCount,
  onToggleLowEnergy,
  onToggleTheme,
  onOpenSearch,
  onOpenBreathPacer,
  onOpenPocketWins,
  onOpenThoughtReframe,
  onOpenBackupTab,
  onSelectRoute,
}: {
  route: PrimaryRoute;
  tokens: CairnThemeTokens;
  isDark: boolean;
  lowEnergyMode: boolean;
  remindersCount: number;
  onToggleLowEnergy: () => void;
  onToggleTheme: () => void;
  onOpenSearch: () => void;
  onOpenBreathPacer: () => void;
  onOpenPocketWins: () => void;
  onOpenThoughtReframe: () => void;
  onOpenBackupTab: () => void;
  onSelectRoute: (route: PrimaryRoute) => void;
}) {
  return (
    <header
      style={{
        backgroundColor: `${tokens.surface}eb`,
        borderColor: tokens.line,
        color: tokens.text,
      }}
      className="sticky top-0 z-30 border-b backdrop-blur-md transition-colors duration-200"
    >
      <div className="max-w-[900px] mx-auto px-3 sm:px-4 h-14 flex items-center justify-between gap-2">
        <button
          type="button"
          onClick={() => onSelectRoute('today')}
          className="inline-flex items-center gap-2.5 cursor-pointer shrink-0"
          aria-label="Go to Cairn Home"
        >
          <CairnLogoMark color={tokens.primary} accent={tokens.ember} size={22} />
          <div className="flex items-baseline gap-2">
            <span className="font-display text-base font-semibold tracking-tight">Cairn</span>
            <span
              style={{ color: tokens.text3 }}
              className="hidden sm:inline text-xs font-medium"
            >
              {ROUTE_TITLES[route]}
              {remindersCount > 0 ? ` · ${remindersCount}` : ''}
            </span>
          </div>
        </button>

        <div className="flex items-center gap-1 overflow-x-auto">
          <HeaderIconButton
            title="Global Search"
            tokens={tokens}
            onClick={onOpenSearch}
          >
            <Search size={16} />
          </HeaderIconButton>

          <HeaderIconButton
            title="Breath Pacer"
            tokens={tokens}
            onClick={onOpenBreathPacer}
          >
            <Wind size={16} />
          </HeaderIconButton>

          <HeaderIconButton
            title="Thought Reframe"
            tokens={tokens}
            onClick={onOpenThoughtReframe}
          >
            <MessageSquareHeart size={16} />
          </HeaderIconButton>

          <HeaderIconButton
            title="Pocket Wins"
            tokens={tokens}
            onClick={onOpenPocketWins}
          >
            <Sparkles size={16} />
          </HeaderIconButton>

          <HeaderIconButton
            title={lowEnergyMode ? 'Disable Minimum Viable Day' : 'Enable Minimum Viable Day'}
            tokens={tokens}
            active={lowEnergyMode}
            onClick={onToggleLowEnergy}
          >
            <Shield size={16} />
          </HeaderIconButton>

          <HeaderIconButton
            title="Local Backup & Export"
            tokens={tokens}
            onClick={onOpenBackupTab}
          >
            <Download size={16} />
          </HeaderIconButton>

          <HeaderIconButton
            title={isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
            tokens={tokens}
            onClick={onToggleTheme}
          >
            {isDark ? <Sun size={16} /> : <Moon size={16} />}
          </HeaderIconButton>
        </div>
      </div>
    </header>
  );
}

function HeaderIconButton({
  title,
  tokens,
  active = false,
  onClick,
  children,
}: {
  title: string;
  tokens: CairnThemeTokens;
  active?: boolean;
  onClick: () => void;
  children: React.ReactNode;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      title={title}
      aria-label={title}
      aria-pressed={active || undefined}
      style={{
        backgroundColor: active ? tokens.emberSoft : 'transparent',
        color: active ? tokens.emberText : tokens.text2,
        borderColor: active ? `${tokens.ember}55` : 'transparent',
      }}
      className="w-8 h-8 rounded-[9px] border inline-flex items-center justify-center transition-colors hover:opacity-80 cursor-pointer shrink-0"
    >
      {children}
    </button>
  );
}

export function SanctuaryBottomBar({
  route,
  tokens,
  isDark,
  onSelectRoute,
  onOpenQuickAdd,
}: {
  route: PrimaryRoute;
  tokens: CairnThemeTokens;
  isDark: boolean;
  onSelectRoute: (route: PrimaryRoute) => void;
  onOpenQuickAdd: () => void;
}) {
  return (
    <nav
      aria-label="Primary navigation"
      className="fixed bottom-3 inset-x-0 z-30 flex justify-center px-3 pointer-events-none"
    >
      <div
        style={{
          backgroundColor: isDark ? `${tokens.surfaceRaised}ee` : `${tokens.surfaceRaised}f2`,
          borderColor: tokens.lineStrong,
        }}
        className="pointer-events-auto flex items-center gap-1 px-2 py-1.5 rounded-[18px] border shadow-lg backdrop-blur-md max-w-[540px] w-full justify-between"
      >
        {NAV_ITEMS.slice(0, 2).map(({ id, label, Icon }) => {
          const active = route === id;
          return (
            <NavTabButton
              key={id}
              label={label}
              active={active}
              tokens={tokens}
              onClick={() => onSelectRoute(id)}
              icon={<Icon size={17} />}
            />
          );
        })}

        <button
          type="button"
          onClick={onOpenQuickAdd}
          aria-label="Quick add"
          title="Quick add"
          style={{
            backgroundColor: tokens.ember,
            color: tokens.onEmber,
          }}
          className="w-11 h-11 rounded-[14px] inline-flex items-center justify-center shadow-sm transition-transform active:scale-95 cursor-pointer shrink-0"
        >
          <Plus size={20} />
        </button>

        {NAV_ITEMS.slice(2).map(({ id, label, Icon }) => {
          const active = route === id;
          return (
            <NavTabButton
              key={id}
              label={label}
              active={active}
              tokens={tokens}
              onClick={() => onSelectRoute(id)}
              icon={<Icon size={17} />}
            />
          );
        })}
      </div>
    </nav>
  );
}

function NavTabButton({
  label,
  active,
  tokens,
  onClick,
  icon,
}: {
  label: string;
  active: boolean;
  tokens: CairnThemeTokens;
  onClick: () => void;
  icon: React.ReactNode;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-current={active ? 'page' : undefined}
      style={{
        backgroundColor: active ? tokens.emberSoft : 'transparent',
        color: active ? tokens.emberText : tokens.text2,
      }}
      className="flex-1 min-w-[52px] h-11 rounded-[12px] flex flex-col items-center justify-center gap-0.5 transition-colors cursor-pointer"
    >
      {icon}
      <span className="text-[10px] font-semibold leading-none">{label}</span>
    </button>
  );
}

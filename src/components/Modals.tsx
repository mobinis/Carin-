import { useEffect, useMemo, useState } from 'react';
import { Pause, Play, Plus, RotateCcw, Search, Sparkles, X } from 'lucide-react';
import { COGNITIVE_TRAPS, PLAYBOOK_SCRIPTS, WHOLE_LIFE_DOMAINS } from '../data/catalogs';
import { CairnThemeTokens, CategoryKey } from '../theme/presets';
import { CairnAppState, JournalEntry, PrimaryRoute, TaskBucket } from '../types/cairn';
import { CairnSelectChip, CairnTagBadge, CategoryIconTile } from './CairnBrand';

function ModalBackdrop({
  tokens,
  title,
  subtitle,
  onClose,
  children,
}: {
  tokens: CairnThemeTokens;
  title: string;
  subtitle?: string;
  onClose: () => void;
  children: React.ReactNode;
}) {
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [onClose]);

  return (
    <div
      className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      role="dialog"
      aria-modal="true"
      aria-label={title}
    >
      <div
        style={{
          backgroundColor: tokens.surfaceRaised,
          borderColor: tokens.lineStrong,
          color: tokens.text,
        }}
        className="w-full max-w-lg max-h-[85vh] overflow-y-auto rounded-[18px] border shadow-xl"
      >
        <div
          style={{ borderColor: tokens.line }}
          className="px-5 py-4 border-b flex items-start justify-between gap-3 sticky top-0 bg-inherit"
        >
          <div>
            <h2 className="font-display text-lg font-semibold">{title}</h2>
            {subtitle && (
              <p style={{ color: tokens.text2 }} className="text-xs mt-0.5">
                {subtitle}
              </p>
            )}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            style={{ backgroundColor: tokens.surfaceSunken, color: tokens.text2 }}
            className="w-8 h-8 rounded-[9px] inline-flex items-center justify-center cursor-pointer shrink-0"
          >
            <X size={16} />
          </button>
        </div>
        <div className="p-5">{children}</div>
      </div>
    </div>
  );
}

const CATEGORIES: Array<{ key: CategoryKey; label: string }> = [
  { key: 'deep-work', label: 'Deep Craft' },
  { key: 'learning', label: 'Learning' },
  { key: 'health', label: 'Vitality' },
  { key: 'relationships', label: 'Care' },
  { key: 'joy', label: 'Joy & Wins' },
  { key: 'rest', label: 'Rest' },
  { key: 'systems', label: 'Systems' },
];

export function QuickAddModal({
  tokens,
  onClose,
  onAddTask,
  onAddTimeBlock,
  onAddHabit,
  onAddInbox,
  onAddJournal,
}: {
  tokens: CairnThemeTokens;
  onClose: () => void;
  onAddTask: (title: string, bucket: TaskBucket, category: CategoryKey) => void;
  onAddTimeBlock: (title: string, category: CategoryKey, startMinutes: number, durationMinutes: number) => void;
  onAddHabit: (title: string, emoji: string, category: CategoryKey, ifThenAnchor?: string) => void;
  onAddInbox: (text: string) => void;
  onAddJournal: (mood: JournalEntry['mood'], text: string, gratitude: string) => void;
}) {
  const [tab, setTab] = useState<'task' | 'block' | 'habit' | 'inbox' | 'journal'>('task');
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState<CategoryKey>('deep-work');
  const [bucket, setBucket] = useState<TaskBucket>('today');
  const [blockTime, setBlockTime] = useState('15:00');
  const [blockDuration, setBlockDuration] = useState(45);
  const [habitEmoji, setHabitEmoji] = useState('🪨');
  const [habitAnchor, setHabitAnchor] = useState('');
  const [mood, setMood] = useState<JournalEntry['mood']>(4);
  const [gratitude, setGratitude] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleaned = title.trim();
    if (!cleaned) return;

    if (tab === 'task') {
      onAddTask(cleaned, bucket, category);
    } else if (tab === 'block') {
      const [h, m] = blockTime.split(':').map(Number);
      onAddTimeBlock(cleaned, category, (h || 9) * 60 + (m || 0), Math.max(10, Math.min(240, blockDuration)));
    } else if (tab === 'habit') {
      onAddHabit(cleaned, habitEmoji.trim() || '🪨', category, habitAnchor.trim() || undefined);
    } else if (tab === 'inbox') {
      onAddInbox(cleaned);
    } else {
      onAddJournal(mood, cleaned, gratitude);
    }
    onClose();
  };

  return (
    <ModalBackdrop
      tokens={tokens}
      title="Quick Create"
      subtitle="Add one canonical record directly to Cairn"
      onClose={onClose}
    >
      <div className="flex gap-1.5 overflow-x-auto pb-3">
        {(
          [
            ['task', 'Task'],
            ['block', 'Time Block'],
            ['habit', 'Habit'],
            ['inbox', 'Inbox'],
            ['journal', 'Journal'],
          ] as const
        ).map(([id, label]) => (
          <CairnSelectChip
            key={id}
            label={label}
            selected={tab === id}
            tokens={tokens}
            onClick={() => setTab(id)}
          />
        ))}
      </div>

      <form onSubmit={handleSubmit} className="space-y-3">
        {tab === 'journal' ? (
          <>
            <div className="flex items-center gap-2">
              <span style={{ color: tokens.text2 }} className="text-xs font-medium">
                Mood:
              </span>
              {([1, 2, 3, 4, 5] as const).map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setMood(m)}
                  style={{
                    backgroundColor: mood === m ? tokens.emberSoft : tokens.surfaceSunken,
                    borderColor: mood === m ? tokens.ember : tokens.line,
                    color: mood === m ? tokens.emberText : tokens.text2,
                  }}
                  className="w-8 h-8 rounded-[8px] border text-xs font-semibold cursor-pointer"
                >
                  {m}
                </button>
              ))}
            </div>
            <textarea
              rows={3}
              required
              autoFocus
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Write a quick private reflection…"
              style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
              className="w-full rounded-[10px] border px-3 py-2 text-sm"
            />
            <input
              type="text"
              value={gratitude}
              onChange={(e) => setGratitude(e.target.value)}
              placeholder="Gratitude note (comma separated)…"
              style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
              className="w-full rounded-[10px] border px-3 py-2 text-sm"
            />
          </>
        ) : (
          <input
            type="text"
            required
            autoFocus
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder={
              tab === 'task'
                ? 'Clear next action…'
                : tab === 'block'
                  ? 'Focus block title…'
                  : tab === 'habit'
                    ? 'Tiny repeatable habit…'
                    : 'Thought, errand, or open loop…'
            }
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
            className="w-full rounded-[10px] border px-3 py-2.5 text-sm"
          />
        )}

        {(tab === 'task' || tab === 'block' || tab === 'habit') && (
          <div className="grid grid-cols-2 gap-2.5">
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value as CategoryKey)}
              style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
              className="rounded-[10px] border px-3 py-2 text-xs"
              aria-label="Category"
            >
              {CATEGORIES.map((c) => (
                <option key={c.key} value={c.key}>
                  {c.label}
                </option>
              ))}
            </select>

            {tab === 'task' && (
              <select
                value={bucket}
                onChange={(e) => setBucket(e.target.value as TaskBucket)}
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="rounded-[10px] border px-3 py-2 text-xs"
                aria-label="Task bucket"
              >
                <option value="today">Today</option>
                <option value="upcoming">Upcoming</option>
                <option value="anytime">Anytime</option>
              </select>
            )}

            {tab === 'habit' && (
              <input
                type="text"
                maxLength={4}
                value={habitEmoji}
                onChange={(e) => setHabitEmoji(e.target.value)}
                placeholder="Emoji"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="rounded-[10px] border px-3 py-2 text-sm"
                aria-label="Habit emoji"
              />
            )}
          </div>
        )}

        {tab === 'block' && (
          <div className="grid grid-cols-2 gap-2.5">
            <input
              type="time"
              value={blockTime}
              onChange={(e) => setBlockTime(e.target.value)}
              style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
              className="rounded-[10px] border px-3 py-2 text-sm"
              aria-label="Start time"
            />
            <input
              type="number"
              min={10}
              max={240}
              step={5}
              value={blockDuration}
              onChange={(e) => setBlockDuration(Number(e.target.value))}
              style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
              className="rounded-[10px] border px-3 py-2 text-sm"
              aria-label="Duration minutes"
            />
          </div>
        )}

        {tab === 'habit' && (
          <input
            type="text"
            value={habitAnchor}
            onChange={(e) => setHabitAnchor(e.target.value)}
            placeholder="If-Then anchor (e.g., After morning tea…)"
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
            className="w-full rounded-[10px] border px-3 py-2 text-sm"
          />
        )}

        <div className="flex justify-end gap-2 pt-2">
          <button
            type="button"
            onClick={onClose}
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text2 }}
            className="px-4 py-2 rounded-[10px] border text-xs font-semibold cursor-pointer"
          >
            Cancel
          </button>
          <button
            type="submit"
            style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
            className="px-4 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer"
          >
            <Plus size={14} /> Save
          </button>
        </div>
      </form>
    </ModalBackdrop>
  );
}

export function GlobalSearchModal({
  state,
  tokens,
  isDark,
  onClose,
  onNavigate,
}: {
  state: CairnAppState;
  tokens: CairnThemeTokens;
  isDark: boolean;
  onClose: () => void;
  onNavigate: (route: PrimaryRoute) => void;
}) {
  const [query, setQuery] = useState('');

  const results = useMemo(() => {
    const q = query.trim().toLowerCase();
    const items: Array<{ id: string; title: string; subtitle: string; route: PrimaryRoute; category: string }> = [];

    for (const t of state.tasks) {
      items.push({ id: `t-${t.id}`, title: t.title, subtitle: `Task · ${t.bucket}`, route: 'plan', category: t.category });
    }
    for (const g of state.goals) {
      items.push({ id: `g-${g.id}`, title: g.title, subtitle: `Goal · ${g.horizon}`, route: 'plan', category: g.category });
    }
    for (const b of state.timeBlocks) {
      items.push({ id: `b-${b.id}`, title: b.title, subtitle: `Time Block · ${b.dateStr}`, route: 'plan', category: b.category });
    }
    for (const h of state.habits) {
      items.push({ id: `h-${h.id}`, title: h.title, subtitle: 'Habit', route: 'today', category: h.category });
    }
    for (const d of WHOLE_LIFE_DOMAINS) {
      items.push({ id: `d-${d.id}`, title: d.title, subtitle: 'Learn Domain', route: 'learn', category: d.category });
    }
    for (const r of state.resources) {
      items.push({ id: `r-${r.id}`, title: r.title, subtitle: `Library · ${r.kind}`, route: 'learn', category: 'learning' });
    }
    for (const n of state.notes) {
      items.push({ id: `n-${n.id}`, title: n.title, subtitle: 'Fieldbook Note', route: 'vault', category: n.category });
    }
    for (const pb of PLAYBOOK_SCRIPTS) {
      items.push({ id: `p-${pb.id}`, title: pb.title, subtitle: `Playbook · ${pb.category}`, route: 'vault', category: 'relationships' });
    }
    // Privacy boundary: omit journal text while Privacy Veil is active.
    if (!state.settings.journalPrivacyVeil) {
      for (const j of state.journalEntries) {
        items.push({
          id: `j-${j.id}`,
          title: j.text.slice(0, 64),
          subtitle: `Journal · ${j.dateStr}`,
          route: 'vault',
          category: 'rest',
        });
      }
    }

    if (!q) return items.slice(0, 12);
    return items.filter(
      (it) => it.title.toLowerCase().includes(q) || it.subtitle.toLowerCase().includes(q)
    );
  }, [query, state]);

  return (
    <ModalBackdrop
      tokens={tokens}
      title="Search Cairn"
      subtitle={
        state.settings.journalPrivacyVeil
          ? 'Private journal entries hidden while Privacy Veil is active'
          : 'Jump across tasks, goals, domains, notes & playbooks'
      }
      onClose={onClose}
    >
      <div className="space-y-3">
        <div className="relative">
          <Search
            size={15}
            style={{ color: tokens.text3 }}
            className="absolute left-3 top-1/2 -translate-y-1/2"
          />
          <input
            type="text"
            autoFocus
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search anything in your sanctuary…"
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
            className="w-full rounded-[10px] border pl-9 pr-3 py-2.5 text-sm"
          />
        </div>

        <div className="space-y-1.5 max-h-80 overflow-y-auto">
          {results.length === 0 ? (
            <p style={{ color: tokens.text2 }} className="text-xs text-center py-6">
              No matches found for &ldquo;{query}&rdquo;.
            </p>
          ) : (
            results.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  onNavigate(item.route);
                  onClose();
                }}
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
                className="w-full flex items-center gap-3 p-2.5 rounded-[11px] border text-left hover:opacity-90 cursor-pointer"
              >
                <CategoryIconTile category={item.category} isDark={isDark} size="sm" />
                <div className="min-w-0 flex-1">
                  <div className="text-sm font-medium truncate">{item.title}</div>
                  <div style={{ color: tokens.text2 }} className="text-[11px] truncate">
                    {item.subtitle}
                  </div>
                </div>
                <CairnTagBadge text={item.route} tokens={tokens} />
              </button>
            ))
          )}
        </div>
      </div>
    </ModalBackdrop>
  );
}

const BREATH_PHASES = [
  { label: 'Inhale gently', seconds: 4, scale: 'scale-110' },
  { label: 'Top-up sip', seconds: 1, scale: 'scale-120' },
  { label: 'Hold soft', seconds: 2, scale: 'scale-115' },
  { label: 'Long exhale', seconds: 6, scale: 'scale-90' },
];

export function BreathPacerModal({
  tokens,
  onClose,
}: {
  tokens: CairnThemeTokens;
  onClose: () => void;
}) {
  const [running, setRunning] = useState(true);
  const [timerState, setTimerState] = useState({
    phaseIdx: 0,
    remaining: BREATH_PHASES[0].seconds,
    cycles: 0,
  });

  useEffect(() => {
    if (!running) return;
    const timer = window.setInterval(() => {
      setTimerState((prev) => {
        if (prev.remaining > 1) {
          return { ...prev, remaining: prev.remaining - 1 };
        }
        const nextIdx = (prev.phaseIdx + 1) % BREATH_PHASES.length;
        return {
          phaseIdx: nextIdx,
          remaining: BREATH_PHASES[nextIdx].seconds,
          cycles: nextIdx === 0 ? prev.cycles + 1 : prev.cycles,
        };
      });
    }, 1000);
    return () => window.clearInterval(timer);
  }, [running]);

  const phase = BREATH_PHASES[timerState.phaseIdx];
  const { remaining, cycles } = timerState;

  return (
    <ModalBackdrop
      tokens={tokens}
      title="Physiological Sigh Pacer"
      subtitle="Double inhale with a slow, lengthening exhale"
      onClose={onClose}
    >
      <div className="flex flex-col items-center gap-5 py-4">
        <div
          style={{
            backgroundColor: tokens.emberSoft,
            borderColor: tokens.ember,
            color: tokens.emberText,
          }}
          className={`w-40 h-40 rounded-full border-2 flex flex-col items-center justify-center transition-transform duration-1000 ${
            running ? phase.scale : 'scale-100'
          }`}
        >
          <span className="font-mono-num text-3xl font-semibold">{remaining}s</span>
          <span className="text-xs font-semibold mt-1">{phase.label}</span>
        </div>

        <div style={{ color: tokens.text2 }} className="text-xs font-mono-num">
          Completed cycles: {cycles}
        </div>

        <div className="flex gap-2">
          <button
            type="button"
            onClick={() => setRunning((r) => !r)}
            style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
            className="px-4 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer"
          >
            {running ? <Pause size={14} /> : <Play size={14} />}
            {running ? 'Pause' : 'Resume'}
          </button>
          <button
            type="button"
            onClick={() => {
              setTimerState({
                phaseIdx: 0,
                remaining: BREATH_PHASES[0].seconds,
                cycles: 0,
              });
            }}
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
            className="px-3.5 py-2 rounded-[10px] border text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer"
          >
            <RotateCcw size={13} /> Reset
          </button>
        </div>
      </div>
    </ModalBackdrop>
  );
}

export function ThoughtReframeModal({
  tokens,
  onClose,
  onSave,
}: {
  tokens: CairnThemeTokens;
  onClose: () => void;
  onSave: (harshThought: string, trap: string, groundedReframe: string) => void;
}) {
  const [harshThought, setHarshThought] = useState('');
  const [trapId, setTrapId] = useState(COGNITIVE_TRAPS[0].id);
  const [reframe, setReframe] = useState('');
  const selectedTrap = COGNITIVE_TRAPS.find((t) => t.id === trapId) ?? COGNITIVE_TRAPS[0];

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!harshThought.trim() || !reframe.trim()) return;
    onSave(harshThought.trim(), selectedTrap.label, reframe.trim());
    onClose();
  };

  return (
    <ModalBackdrop
      tokens={tokens}
      title="Thought Reframe"
      subtitle="Name the trap softly, then draft a grounded alternative"
      onClose={onClose}
    >
      <form onSubmit={handleSubmit} className="space-y-3.5">
        <div className="space-y-1">
          <label style={{ color: tokens.text2 }} className="text-xs font-semibold">
            What harsh thought is looping?
          </label>
          <textarea
            rows={2}
            required
            value={harshThought}
            onChange={(e) => setHarshThought(e.target.value)}
            placeholder="e.g., I missed one block so the whole week is ruined."
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
            className="w-full rounded-[10px] border px-3 py-2 text-sm"
          />
        </div>

        <div className="space-y-1.5">
          <span style={{ color: tokens.text2 }} className="text-xs font-semibold block">
            Spot the pattern
          </span>
          <div className="flex flex-wrap gap-1.5">
            {COGNITIVE_TRAPS.map((t) => (
              <CairnSelectChip
                key={t.id}
                label={t.label}
                selected={trapId === t.id}
                tokens={tokens}
                onClick={() => setTrapId(t.id)}
              />
            ))}
          </div>
          <p style={{ color: tokens.text3 }} className="text-xs italic pt-0.5">
            {selectedTrap.hint}
          </p>
        </div>

        <div className="space-y-1">
          <label style={{ color: tokens.text2 }} className="text-xs font-semibold">
            Grounded, kinder reframe
          </label>
          <textarea
            rows={2}
            required
            value={reframe}
            onChange={(e) => setReframe(e.target.value)}
            placeholder="What would you tell a loyal friend in the exact same spot?"
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
            className="w-full rounded-[10px] border px-3 py-2 text-sm"
          />
        </div>

        <div className="flex justify-end gap-2 pt-1">
          <button
            type="button"
            onClick={onClose}
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text2 }}
            className="px-4 py-2 rounded-[10px] border text-xs font-semibold cursor-pointer"
          >
            Cancel
          </button>
          <button
            type="submit"
            style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
            className="px-4 py-2 rounded-[10px] text-xs font-semibold cursor-pointer"
          >
            Save Reframe
          </button>
        </div>
      </form>
    </ModalBackdrop>
  );
}

export function PocketWinsModal({
  state,
  tokens,
  onClose,
  onAddWin,
}: {
  state: CairnAppState;
  tokens: CairnThemeTokens;
  onClose: () => void;
  onAddWin: (text: string) => void;
}) {
  const [text, setText] = useState('');

  return (
    <ModalBackdrop
      tokens={tokens}
      title="Pocket Wins"
      subtitle="Small proofs that steady effort really happened"
      onClose={onClose}
    >
      <div className="space-y-4">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!text.trim()) return;
            onAddWin(text.trim());
            setText('');
          }}
          className="flex gap-2"
        >
          <input
            type="text"
            autoFocus
            value={text}
            onChange={(e) => setText(e.target.value)}
            placeholder="Log one small win today…"
            style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
            className="flex-1 rounded-[10px] border px-3 py-2 text-sm"
          />
          <button
            type="submit"
            style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
            className="px-3.5 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
          >
            <Sparkles size={14} /> Add
          </button>
        </form>

        <div className="space-y-2 max-h-64 overflow-y-auto">
          {state.pocketWins.length === 0 ? (
            <p style={{ color: tokens.text2 }} className="text-xs text-center py-4">
              No wins recorded yet. Even drinking water counts.
            </p>
          ) : (
            state.pocketWins.map((win) => (
              <div
                key={win.id}
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
                className="rounded-[11px] border px-3 py-2.5 flex items-center justify-between gap-3"
              >
                <span className="text-sm">{win.text}</span>
                <span style={{ color: tokens.text3 }} className="text-[11px] font-mono-num shrink-0">
                  {win.dateStr}
                </span>
              </div>
            ))
          )}
        </div>
      </div>
    </ModalBackdrop>
  );
}

import { useState } from 'react';
import {
  Check,
  Clock,
  Pause,
  Play,
  Shield,
  Sparkles,
  ArrowRight,
} from 'lucide-react';
import {
  WEATHER_OPTIONS,
  formatTimeMinutes,
  getDaySeason,
} from '../data/catalogs';
import { CairnStoneVisual } from '../state/useCairnStore';
import { CairnThemeTokens, getCategoryPalette } from '../theme/presets';
import { CairnAppState, PrimaryRoute, WeatherMoodId } from '../types/cairn';
import {
  CairnCard,
  CairnProgressTrack,
  CairnSelectChip,
  CairnTagBadge,
  CategoryIconTile,
} from '../components/CairnBrand';

function formatElapsed(sec: number): string {
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

export function TodayScreen({
  state,
  tokens,
  today,
  stones,
  sdtPulse,
  progression,
  onSetWeather,
  onToggleHabit,
  onStartBlock,
  onPauseBlock,
  onCompleteBlock,
  onToggleTask,
  onNavigate,
  onOpenBreathPacer,
  onOpenThoughtReframe,
}: {
  state: CairnAppState;
  tokens: CairnThemeTokens;
  today: string;
  stones: CairnStoneVisual[];
  sdtPulse: Array<{ id: string; label: string; score: number; category: string; cue: string }>;
  progression: { xp: number; coins: number; level: number; progressPercent: number; nextLevelXp: number };
  onSetWeather: (mood: WeatherMoodId) => void;
  onToggleHabit: (id: string) => void;
  onStartBlock: (id: string) => void;
  onPauseBlock: (id: string) => void;
  onCompleteBlock: (id: string) => void;
  onToggleTask: (id: string) => void;
  onNavigate: (route: PrimaryRoute) => void;
  onOpenBreathPacer: () => void;
  onOpenThoughtReframe: () => void;
}) {
  const [subTab, setSubTab] = useState<'now' | 'agenda' | 'pulse' | 'hubs'>('now');
  const isDark = state.settings.isDarkMode;
  const lowEnergy = state.settings.lowEnergyMode;

  const hour = new Date().getHours();
  const season = getDaySeason(hour);
  const currentWeather = state.weatherByDate[today] ?? 'steady';

  const todayBlocks = state.timeBlocks.filter((b) => b.dateStr === today);
  const activeBlock = todayBlocks.find((b) => b.status === 'active');
  const visibleBlocks = lowEnergy ? todayBlocks.slice(0, 2) : todayBlocks;

  const visibleHabits = lowEnergy
    ? state.habits.filter((h) => h.isMvdEssential)
    : state.habits;
  const doneHabitsCount = state.habits.filter((h) => (h.completionsByDate[today] ?? 0) >= h.target).length;

  const todayTasks = state.tasks.filter(
    (t) => (t.bucket === 'today' || t.dueDate === today) && (!lowEnergy || t.isMvdEssential || !t.completed)
  );
  const openTasks = todayTasks.filter((t) => !t.completed);

  const nextBlock = todayBlocks.find((b) => b.status === 'active' || b.status === 'planned' || b.status === 'paused');

  return (
    <div className="space-y-4">
      {/* Sub-navigation bar */}
      <div className="flex items-center justify-between gap-2">
        <div className="flex gap-1.5 overflow-x-auto pb-0.5">
          {(
            [
              ['now', 'Now'],
              ['agenda', 'Agenda'],
              ['pulse', 'Pulse'],
              ['hubs', 'Hubs'],
            ] as const
          ).map(([id, label]) => (
            <CairnSelectChip
              key={id}
              label={label}
              selected={subTab === id}
              tokens={tokens}
              onClick={() => setSubTab(id)}
            />
          ))}
        </div>
        <span style={{ color: tokens.text3 }} className="text-xs font-mono-num shrink-0">
          {today}
        </span>
      </div>

      {lowEnergy && (
        <div
          style={{ backgroundColor: tokens.emberSoft, borderColor: tokens.ember }}
          className="rounded-[14px] border p-3.5 flex items-center gap-3"
        >
          <Shield size={18} style={{ color: tokens.emberText }} className="shrink-0" />
          <div className="text-xs">
            <span className="font-semibold" style={{ color: tokens.emberText }}>
              Minimum Viable Day active.
            </span>{' '}
            <span style={{ color: tokens.text2 }}>
              Showing essential stones only so today feels gentle and achievable.
            </span>
          </div>
        </div>
      )}

      {/* Active Focus Block Banner */}
      {activeBlock && (
        <CairnCard tokens={tokens} className="border-2" >
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0">
              <CategoryIconTile category={activeBlock.category} isDark={isDark} />
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <CairnTagBadge text="Focusing Now" tokens={tokens} tone="ember" />
                  <span className="font-mono-num text-xs font-semibold" style={{ color: tokens.emberText }}>
                    {formatElapsed(activeBlock.elapsedSeconds)} / {activeBlock.durationMinutes}m
                  </span>
                </div>
                <div className="text-sm font-semibold truncate mt-1">{activeBlock.title}</div>
              </div>
            </div>
            <div className="flex items-center gap-1.5 shrink-0">
              <button
                type="button"
                onClick={() => onPauseBlock(activeBlock.id)}
                style={{ backgroundColor: tokens.surfaceSunken, color: tokens.text, borderColor: tokens.line }}
                className="px-3 py-2 rounded-[10px] border text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
              >
                <Pause size={13} /> Pause
              </button>
              <button
                type="button"
                onClick={() => onCompleteBlock(activeBlock.id)}
                style={{ backgroundColor: tokens.ok, color: '#ffffff' }}
                className="px-3 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
              >
                <Check size={13} /> Done
              </button>
            </div>
          </div>
        </CairnCard>
      )}

      {subTab === 'now' && (
        <>
          {/* Morning Sanctuary Hero */}
          <div
            style={{ backgroundColor: tokens.surfaceRaised, borderColor: tokens.line }}
            className="rounded-[16px] border overflow-hidden"
          >
            <div className="relative h-36 sm:h-44 overflow-hidden">
              <img
                src="/images/cairn_morning_sanctuary.jpg"
                alt="Warm organic Cairn sanctuary"
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/30 to-transparent" />
              <div className="absolute bottom-3 left-4 right-4 text-white">
                <div className="text-[11px] uppercase tracking-wider opacity-85 font-medium">
                  {season.title} · Level {progression.level}
                </div>
                <h2 className="font-display text-xl sm:text-2xl font-semibold">
                  {season.greeting}, {state.settings.userName}
                </h2>
              </div>
            </div>
            <div className="p-4 space-y-3">
              <p style={{ color: tokens.text2 }} className="text-sm leading-relaxed">
                {season.poeticCue}
              </p>

              {/* Daily Weather Check-in */}
              <div className="space-y-1.5">
                <div style={{ color: tokens.text3 }} className="text-[11px] font-semibold uppercase tracking-wider">
                  Inner weather check-in
                </div>
                <div className="flex flex-wrap gap-1.5">
                  {WEATHER_OPTIONS.map((w) => {
                    const selected = currentWeather === w.id;
                    return (
                      <button
                        key={w.id}
                        type="button"
                        onClick={() => onSetWeather(w.id)}
                        style={{
                          backgroundColor: selected ? tokens.emberSoft : tokens.surfaceSunken,
                          borderColor: selected ? tokens.ember : tokens.line,
                          color: selected ? tokens.emberText : tokens.text2,
                        }}
                        className="px-3 py-1.5 rounded-[10px] border text-xs font-medium inline-flex items-center gap-1.5 cursor-pointer"
                      >
                        <span>{w.emoji}</span>
                        <span>{w.label}</span>
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>
          </div>

          {/* Living Cairn Stone Stack + Next Best Step */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <CairnCard tokens={tokens}>
              <div className="flex items-center justify-between mb-3">
                <div>
                  <h3 className="font-display text-base font-semibold">Today’s Cairn</h3>
                  <p style={{ color: tokens.text2 }} className="text-xs">
                    {stones.length} stone{stones.length === 1 ? '' : 's'} placed from real acts
                  </p>
                </div>
                <CairnTagBadge text={`${progression.xp} XP`} tokens={tokens} tone="ember" />
              </div>

              <div
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
                className="rounded-[12px] border p-4 flex flex-col-reverse items-center gap-1.5 min-h-[140px] justify-start"
              >
                {stones.map((stone) => {
                  const pal = getCategoryPalette(stone.category, isDark);
                  return (
                    <div
                      key={stone.id}
                      title={`${stone.label} — ${stone.subtitle}`}
                      style={{
                        width: `${stone.widthPercent}%`,
                        backgroundColor: pal.soft,
                        borderColor: pal.border,
                        color: pal.ink,
                        transform: `rotate(${stone.tiltDeg}deg)`,
                      }}
                      className="px-3 py-1.5 rounded-full border text-center text-[11px] font-semibold truncate shadow-xs"
                    >
                      {stone.label}
                    </div>
                  );
                })}
              </div>
            </CairnCard>

            <CairnCard tokens={tokens} className="flex flex-col justify-between space-y-4">
              <div className="space-y-2">
                <div className="flex items-center justify-between">
                  <CairnTagBadge text="Next Best Step" tokens={tokens} tone="ember" />
                  <span style={{ color: tokens.text3 }} className="text-xs font-mono-num">
                    {doneHabitsCount}/{state.habits.length} habits
                  </span>
                </div>
                {nextBlock ? (
                  <>
                    <h3 className="font-display text-lg font-semibold">{nextBlock.title}</h3>
                    <p style={{ color: tokens.text2 }} className="text-xs leading-relaxed">
                      Scheduled at {formatTimeMinutes(nextBlock.startMinutes)} · {nextBlock.durationMinutes} min
                      {nextBlock.notes ? ` — ${nextBlock.notes}` : ''}
                    </p>
                  </>
                ) : (
                  <>
                    <h3 className="font-display text-lg font-semibold">
                      {openTasks[0]?.title ?? 'Take a calm breath or journal a reflection'}
                    </h3>
                    <p style={{ color: tokens.text2 }} className="text-xs">
                      All scheduled blocks for today are complete.
                    </p>
                  </>
                )}
              </div>

              <div className="flex flex-wrap gap-2">
                {nextBlock && (
                  <button
                    type="button"
                    onClick={() => onStartBlock(nextBlock.id)}
                    style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                    className="px-4 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer"
                  >
                    <Play size={14} />
                    {nextBlock.status === 'active' ? 'Focusing' : 'Start Focus Block'}
                  </button>
                )}
                <button
                  type="button"
                  onClick={season.suggestedRitualLabel === 'Thought Reframe' ? onOpenThoughtReframe : onOpenBreathPacer}
                  style={{ backgroundColor: tokens.surfaceSunken, color: tokens.text, borderColor: tokens.line }}
                  className="px-3.5 py-2 rounded-[10px] border text-xs font-semibold cursor-pointer"
                >
                  {season.suggestedRitualLabel}
                </button>
              </div>
            </CairnCard>
          </div>

          {/* Habits & Today's Tasks */}
          <CairnCard tokens={tokens} className="space-y-3">
            <div className="flex items-center justify-between">
              <h3 className="font-display text-base font-semibold">Daily Rhythm & Habits</h3>
              <span style={{ color: tokens.text2 }} className="text-xs font-mono-num">
                {doneHabitsCount} of {state.habits.length}
              </span>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {visibleHabits.map((h) => {
                const done = (h.completionsByDate[today] ?? 0) >= h.target;
                return (
                  <button
                    key={h.id}
                    type="button"
                    onClick={() => onToggleHabit(h.id)}
                    style={{
                      backgroundColor: done ? tokens.okSoft : tokens.surfaceSunken,
                      borderColor: done ? tokens.ok + '66' : tokens.line,
                      color: tokens.text,
                    }}
                    className="flex items-center gap-3 p-3 rounded-[12px] border text-left cursor-pointer transition-colors"
                  >
                    <span className="text-lg">{h.emoji}</span>
                    <div className="flex-1 min-w-0">
                      <div className={`text-sm font-medium truncate ${done ? 'line-through opacity-75' : ''}`}>
                        {h.title}
                      </div>
                      {h.ifThenAnchor && (
                        <div style={{ color: tokens.text2 }} className="text-[11px] truncate">
                          {h.ifThenAnchor}
                        </div>
                      )}
                    </div>
                    <span
                      style={{
                        backgroundColor: done ? tokens.ok : tokens.surface,
                        borderColor: done ? tokens.ok : tokens.lineStrong,
                        color: done ? '#fff' : tokens.text2,
                      }}
                      className="w-6 h-6 rounded-full border inline-flex items-center justify-center shrink-0"
                    >
                      {done && <Check size={13} />}
                    </span>
                  </button>
                );
              })}
            </div>
          </CairnCard>

          <CairnCard tokens={tokens} className="space-y-3">
            <div className="flex items-center justify-between">
              <h3 className="font-display text-base font-semibold">Today’s Focus Tasks</h3>
              <button
                type="button"
                onClick={() => onNavigate('plan')}
                style={{ color: tokens.emberText }}
                className="text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
              >
                Open Plan <ArrowRight size={13} />
              </button>
            </div>
            <div className="space-y-2">
              {todayTasks.length === 0 ? (
                <p style={{ color: tokens.text2 }} className="text-xs py-2">
                  No open tasks for today. Tap + to add one.
                </p>
              ) : (
                todayTasks.map((t) => (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => onToggleTask(t.id)}
                    style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
                    className="w-full flex items-center gap-3 p-3 rounded-[12px] border text-left cursor-pointer"
                  >
                    <CategoryIconTile category={t.category} isDark={isDark} size="sm" />
                    <span className={`flex-1 text-sm font-medium ${t.completed ? 'line-through opacity-60' : ''}`}>
                      {t.title}
                    </span>
                    <span
                      style={{
                        backgroundColor: t.completed ? tokens.ok : tokens.surface,
                        borderColor: t.completed ? tokens.ok : tokens.lineStrong,
                        color: t.completed ? '#fff' : 'transparent',
                      }}
                      className="w-5 h-5 rounded-md border inline-flex items-center justify-center"
                    >
                      <Check size={12} />
                    </span>
                  </button>
                ))
              )}
            </div>
          </CairnCard>
        </>
      )}

      {subTab === 'agenda' && (
        <CairnCard tokens={tokens} className="space-y-3">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="font-display text-base font-semibold">Today’s Time Blocks</h3>
              <p style={{ color: tokens.text2 }} className="text-xs">
                Tap Start to run a live focus timer on any block
              </p>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('plan')}
              style={{ color: tokens.emberText }}
              className="text-xs font-semibold cursor-pointer"
            >
              Schedule more →
            </button>
          </div>
          <div className="space-y-2.5">
            {visibleBlocks.map((b) => {
              const isDone = b.status === 'completed';
              const isActive = b.status === 'active';
              return (
                <div
                  key={b.id}
                  style={{
                    backgroundColor: isActive ? tokens.emberSoft : tokens.surfaceSunken,
                    borderColor: isActive ? tokens.ember : tokens.line,
                  }}
                  className="rounded-[12px] border p-3.5 flex items-center justify-between gap-3"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <CategoryIconTile category={b.category} isDark={isDark} size="sm" />
                    <div className="min-w-0">
                      <div className={`text-sm font-semibold truncate ${isDone ? 'line-through opacity-60' : ''}`}>
                        {b.title}
                      </div>
                      <div style={{ color: tokens.text2 }} className="text-xs font-mono-num flex items-center gap-2">
                        <span className="inline-flex items-center gap-1">
                          <Clock size={12} />
                          {formatTimeMinutes(b.startMinutes)} · {b.durationMinutes}m
                        </span>
                        {b.elapsedSeconds > 0 && <span>({formatElapsed(b.elapsedSeconds)})</span>}
                      </div>
                    </div>
                  </div>
                  <div className="flex items-center gap-1.5 shrink-0">
                    {!isDone && (
                      <button
                        type="button"
                        onClick={() => (isActive ? onPauseBlock(b.id) : onStartBlock(b.id))}
                        style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                        className="px-3 py-1.5 rounded-[8px] text-xs font-semibold cursor-pointer"
                      >
                        {isActive ? 'Pause' : 'Start'}
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => onCompleteBlock(b.id)}
                      style={{
                        backgroundColor: isDone ? tokens.okSoft : tokens.surface,
                        borderColor: isDone ? tokens.ok : tokens.line,
                        color: isDone ? tokens.ok : tokens.text,
                      }}
                      className="px-2.5 py-1.5 rounded-[8px] border text-xs font-semibold cursor-pointer"
                    >
                      {isDone ? 'Done' : 'Check'}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </CairnCard>
      )}

      {subTab === 'pulse' && (
        <CairnCard tokens={tokens} className="space-y-4">
          <div>
            <h3 className="font-display text-base font-semibold">Self-Determination Nourishment</h3>
            <p style={{ color: tokens.text2 }} className="text-xs">
              Derived from your autonomy, focus completions, and care check-ins
            </p>
          </div>
          <div className="space-y-3">
            {sdtPulse.map((g) => {
              const pal = getCategoryPalette(g.category, isDark);
              return (
                <div key={g.id} className="space-y-1.5">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold">{g.label}</span>
                    <span style={{ color: tokens.text2 }} className="font-mono-num">
                      {g.score}% · {g.cue}
                    </span>
                  </div>
                  <CairnProgressTrack percent={g.score} tokens={tokens} fillColor={pal.main} />
                </div>
              );
            })}
          </div>
        </CairnCard>
      )}

      {subTab === 'hubs' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          {[
            { title: 'Plan & Time Blocking', desc: 'Goals, tasks & day timeline', route: 'plan' as PrimaryRoute, cat: 'systems' },
            { title: 'Whole-Life Learn', desc: 'Domains, recall cards & lessons', route: 'learn' as PrimaryRoute, cat: 'learning' },
            { title: 'Vault & Playbooks', desc: 'Inbox, fieldbook & calm scripts', route: 'vault' as PrimaryRoute, cat: 'relationships' },
            { title: 'You & Sanctuary', desc: 'Themes, balance & local backup', route: 'you' as PrimaryRoute, cat: 'health' },
          ].map((hub) => (
            <CairnCard key={hub.title} tokens={tokens} onClick={() => onNavigate(hub.route)}>
              <div className="flex items-center gap-3">
                <CategoryIconTile category={hub.cat} isDark={isDark} />
                <div className="flex-1 min-w-0">
                  <div className="text-sm font-semibold">{hub.title}</div>
                  <div style={{ color: tokens.text2 }} className="text-xs">
                    {hub.desc}
                  </div>
                </div>
                <Sparkles size={15} style={{ color: tokens.emberText }} />
              </div>
            </CairnCard>
          ))}
        </div>
      )}
    </div>
  );
}

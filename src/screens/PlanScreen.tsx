import { useState } from 'react';
import { Check, Clock, Play, Plus, Trash2 } from 'lucide-react';
import { formatTimeMinutes } from '../data/catalogs';
import { CairnThemeTokens, CategoryKey } from '../theme/presets';
import { CairnAppState, GoalItem, TaskBucket } from '../types/cairn';
import {
  CairnCard,
  CairnProgressTrack,
  CairnSelectChip,
  CairnTagBadge,
  CategoryIconTile,
} from '../components/CairnBrand';

export function PlanScreen({
  state,
  tokens,
  today,
  onToggleTask,
  onAddTask,
  onAddGoal,
  onUpdateGoalProgress,
  onAddTimeBlock,
  onStartBlock,
  onCompleteBlock,
  onDeleteBlock,
}: {
  state: CairnAppState;
  tokens: CairnThemeTokens;
  today: string;
  onToggleTask: (id: string) => void;
  onAddTask: (title: string, bucket: TaskBucket, category: CategoryKey) => void;
  onAddGoal: (title: string, horizon: GoalItem['horizon'], category: CategoryKey, why: string) => void;
  onUpdateGoalProgress: (id: string, delta: number) => void;
  onAddTimeBlock: (title: string, category: CategoryKey, startMinutes: number, durationMinutes: number) => void;
  onStartBlock: (id: string) => void;
  onCompleteBlock: (id: string) => void;
  onDeleteBlock: (id: string) => void;
}) {
  const [section, setSection] = useState<'overview' | 'goals' | 'tasks' | 'timeline' | 'review'>('overview');
  const [bucketFilter, setBucketFilter] = useState<TaskBucket | 'completed'>('today');
  const [newTaskTitle, setNewTaskTitle] = useState('');
  const [newGoalTitle, setNewGoalTitle] = useState('');
  const [newGoalWhy, setNewGoalWhy] = useState('');
  const [blockTitle, setBlockTitle] = useState('');
  const [blockTime, setBlockTime] = useState('14:00');
  const [blockDuration, setBlockDuration] = useState(45);

  const isDark = state.settings.isDarkMode;
  const openTasks = state.tasks.filter((t) => !t.completed);
  const doneTasks = state.tasks.filter((t) => t.completed);
  const todayBlocks = state.timeBlocks.filter((b) => b.dateStr === today);
  const plannedMinutes = todayBlocks.reduce((acc, b) => acc + b.durationMinutes, 0);
  const completedMinutes = todayBlocks
    .filter((b) => b.status === 'completed')
    .reduce((acc, b) => acc + b.durationMinutes, 0);

  const filteredTasks =
    bucketFilter === 'completed'
      ? doneTasks
      : state.tasks.filter((t) => !t.completed && t.bucket === bucketFilter);

  return (
    <div className="space-y-4">
      <div className="flex gap-1.5 overflow-x-auto pb-1">
        {(
          [
            ['overview', 'Overview'],
            ['goals', 'Goals'],
            ['tasks', 'Tasks'],
            ['timeline', 'Time Blocking'],
            ['review', 'Review'],
          ] as const
        ).map(([id, label]) => (
          <CairnSelectChip
            key={id}
            label={label}
            selected={section === id}
            tokens={tokens}
            onClick={() => setSection(id)}
          />
        ))}
      </div>

      {section === 'overview' && (
        <div className="space-y-4">
          <div className="grid grid-cols-3 gap-2.5">
            <CairnCard tokens={tokens}>
              <div style={{ color: tokens.text2 }} className="text-[11px]">Active Goals</div>
              <div className="font-mono-num text-xl font-semibold mt-1">{state.goals.length}</div>
            </CairnCard>
            <CairnCard tokens={tokens}>
              <div style={{ color: tokens.text2 }} className="text-[11px]">Open Tasks</div>
              <div className="font-mono-num text-xl font-semibold mt-1">{openTasks.length}</div>
            </CairnCard>
            <CairnCard tokens={tokens}>
              <div style={{ color: tokens.text2 }} className="text-[11px]">Planned Today</div>
              <div className="font-mono-num text-xl font-semibold mt-1">{plannedMinutes}m</div>
            </CairnCard>
          </div>

          <CairnCard tokens={tokens} className="space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="font-display text-base font-semibold">Goals & Horizons</h2>
              <button
                type="button"
                onClick={() => setSection('goals')}
                style={{ color: tokens.emberText }}
                className="text-xs font-semibold cursor-pointer"
              >
                Manage →
              </button>
            </div>
            <div className="space-y-3">
              {state.goals.map((g) => (
                <div key={g.id} className="space-y-1.5">
                  <div className="flex items-center justify-between gap-2 text-sm">
                    <span className="font-medium truncate">{g.title}</span>
                    <span className="font-mono-num text-xs" style={{ color: tokens.text2 }}>
                      {g.progress}%
                    </span>
                  </div>
                  <CairnProgressTrack percent={g.progress} tokens={tokens} />
                </div>
              ))}
            </div>
          </CairnCard>

          <CairnCard tokens={tokens} className="space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="font-display text-base font-semibold">Quick Add Task</h2>
              <CairnTagBadge text="Today" tokens={tokens} tone="ember" />
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newTaskTitle.trim()) return;
                onAddTask(newTaskTitle, 'today', 'deep-work');
                setNewTaskTitle('');
              }}
              className="flex gap-2"
            >
              <input
                type="text"
                value={newTaskTitle}
                onChange={(e) => setNewTaskTitle(e.target.value)}
                placeholder="Add a clear next action…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="flex-1 rounded-[10px] border px-3 py-2 text-sm"
              />
              <button
                type="submit"
                style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                className="px-4 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
              >
                <Plus size={14} /> Add
              </button>
            </form>
          </CairnCard>
        </div>
      )}

      {section === 'goals' && (
        <div className="space-y-4">
          <CairnCard tokens={tokens} className="space-y-3">
            <h2 className="font-display text-base font-semibold">New Goal</h2>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newGoalTitle.trim()) return;
                onAddGoal(newGoalTitle, 'Quarter', 'deep-work', newGoalWhy);
                setNewGoalTitle('');
                setNewGoalWhy('');
              }}
              className="space-y-2.5"
            >
              <input
                type="text"
                value={newGoalTitle}
                onChange={(e) => setNewGoalTitle(e.target.value)}
                placeholder="Goal title…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="w-full rounded-[10px] border px-3 py-2 text-sm"
              />
              <input
                type="text"
                value={newGoalWhy}
                onChange={(e) => setNewGoalWhy(e.target.value)}
                placeholder="Why does this matter?"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="w-full rounded-[10px] border px-3 py-2 text-sm"
              />
              <button
                type="submit"
                style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                className="px-4 py-2 rounded-[10px] text-xs font-semibold cursor-pointer"
              >
                Create Goal
              </button>
            </form>
          </CairnCard>

          <div className="space-y-3">
            {state.goals.map((g) => (
              <CairnCard key={g.id} tokens={tokens} className="space-y-3">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <CategoryIconTile category={g.category} isDark={isDark} />
                    <div className="min-w-0">
                      <div className="text-sm font-semibold">{g.title}</div>
                      <div style={{ color: tokens.text2 }} className="text-xs">
                        {g.whyMatters}
                      </div>
                    </div>
                  </div>
                  <CairnTagBadge text={g.horizon} tokens={tokens} />
                </div>
                <CairnProgressTrack percent={g.progress} tokens={tokens} />
                <div className="flex items-center justify-between text-xs">
                  <span className="font-mono-num" style={{ color: tokens.text2 }}>
                    {g.progress}% complete
                  </span>
                  <div className="flex gap-1.5">
                    <button
                      type="button"
                      onClick={() => onUpdateGoalProgress(g.id, -10)}
                      style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
                      className="px-2.5 py-1 rounded-md border cursor-pointer"
                    >
                      -10%
                    </button>
                    <button
                      type="button"
                      onClick={() => onUpdateGoalProgress(g.id, 10)}
                      style={{ backgroundColor: tokens.emberSoft, color: tokens.emberText, borderColor: tokens.ember + '44' }}
                      className="px-2.5 py-1 rounded-md border font-semibold cursor-pointer"
                    >
                      +10%
                    </button>
                  </div>
                </div>
              </CairnCard>
            ))}
          </div>
        </div>
      )}

      {section === 'tasks' && (
        <div className="space-y-3">
          <div className="flex gap-1.5 overflow-x-auto pb-1">
            {(
              [
                ['today', 'Today'],
                ['upcoming', 'Upcoming'],
                ['anytime', 'Anytime'],
                ['completed', 'Completed'],
              ] as const
            ).map(([b, label]) => (
              <CairnSelectChip
                key={b}
                label={label}
                selected={bucketFilter === b}
                tokens={tokens}
                onClick={() => setBucketFilter(b)}
              />
            ))}
          </div>

          <CairnCard tokens={tokens} className="space-y-2.5">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newTaskTitle.trim()) return;
                onAddTask(
                  newTaskTitle,
                  bucketFilter === 'completed' ? 'today' : bucketFilter,
                  'systems'
                );
                setNewTaskTitle('');
              }}
              className="flex gap-2 pb-1"
            >
              <input
                type="text"
                value={newTaskTitle}
                onChange={(e) => setNewTaskTitle(e.target.value)}
                placeholder="Add task to this bucket…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="flex-1 rounded-[10px] border px-3 py-2 text-sm"
              />
              <button
                type="submit"
                style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                className="px-4 py-2 rounded-[10px] text-xs font-semibold cursor-pointer"
              >
                Add
              </button>
            </form>

            {filteredTasks.length === 0 ? (
              <p style={{ color: tokens.text2 }} className="text-xs py-4 text-center">
                Nothing in this bucket right now.
              </p>
            ) : (
              filteredTasks.map((t) => (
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
          </CairnCard>
        </div>
      )}

      {section === 'timeline' && (
        <div className="space-y-4">
          <CairnCard tokens={tokens} className="space-y-3">
            <h2 className="font-display text-base font-semibold">Schedule a Time Block</h2>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!blockTitle.trim()) return;
                const [h, m] = blockTime.split(':').map(Number);
                onAddTimeBlock(blockTitle, 'deep-work', (h || 9) * 60 + (m || 0), blockDuration);
                setBlockTitle('');
              }}
              className="grid grid-cols-1 sm:grid-cols-4 gap-2"
            >
              <input
                type="text"
                value={blockTitle}
                onChange={(e) => setBlockTitle(e.target.value)}
                placeholder="Block focus title…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="sm:col-span-2 rounded-[10px] border px-3 py-2 text-sm"
              />
              <input
                type="time"
                value={blockTime}
                onChange={(e) => setBlockTime(e.target.value)}
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="rounded-[10px] border px-3 py-2 text-sm"
              />
              <div className="flex gap-2">
                <input
                  type="number"
                  min={10}
                  max={240}
                  step={5}
                  value={blockDuration}
                  onChange={(e) => setBlockDuration(Number(e.target.value))}
                  style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                  className="w-20 rounded-[10px] border px-2.5 py-2 text-sm"
                />
                <button
                  type="submit"
                  style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                  className="flex-1 rounded-[10px] px-3 py-2 text-xs font-semibold cursor-pointer"
                >
                  Schedule
                </button>
              </div>
            </form>
          </CairnCard>

          <CairnCard tokens={tokens} className="space-y-2.5">
            <div className="flex items-center justify-between">
              <h3 className="font-display text-base font-semibold">Day Timeline ({today})</h3>
              <span className="font-mono-num text-xs" style={{ color: tokens.text2 }}>
                {completedMinutes}/{plannedMinutes}m
              </span>
            </div>
            {todayBlocks.map((b) => (
              <div
                key={b.id}
                style={{
                  backgroundColor: b.status === 'active' ? tokens.emberSoft : tokens.surfaceSunken,
                  borderColor: b.status === 'active' ? tokens.ember : tokens.line,
                }}
                className="rounded-[12px] border p-3 flex items-center justify-between gap-2"
              >
                <div className="flex items-center gap-3 min-w-0">
                  <CategoryIconTile category={b.category} isDark={isDark} size="sm" />
                  <div className="min-w-0">
                    <div className={`text-sm font-medium truncate ${b.status === 'completed' ? 'line-through opacity-60' : ''}`}>
                      {b.title}
                    </div>
                    <div style={{ color: tokens.text2 }} className="text-xs font-mono-num flex items-center gap-1">
                      <Clock size={12} />
                      {formatTimeMinutes(b.startMinutes)} · {b.durationMinutes} min
                    </div>
                  </div>
                </div>
                <div className="flex items-center gap-1.5 shrink-0">
                  {b.status !== 'completed' && (
                    <button
                      type="button"
                      onClick={() => onStartBlock(b.id)}
                      style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                      className="p-2 rounded-[8px] cursor-pointer"
                      aria-label="Start focus block"
                    >
                      <Play size={13} />
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => onCompleteBlock(b.id)}
                    style={{
                      backgroundColor: b.status === 'completed' ? tokens.ok : tokens.surface,
                      borderColor: b.status === 'completed' ? tokens.ok : tokens.line,
                      color: b.status === 'completed' ? '#fff' : tokens.text,
                    }}
                    className="p-2 rounded-[8px] border cursor-pointer"
                    aria-label="Complete time block"
                  >
                    <Check size={13} />
                  </button>
                  <button
                    type="button"
                    onClick={() => onDeleteBlock(b.id)}
                    style={{ color: tokens.text3 }}
                    className="p-2 rounded-[8px] cursor-pointer"
                    aria-label="Delete time block"
                  >
                    <Trash2 size={13} />
                  </button>
                </div>
              </div>
            ))}
          </CairnCard>
        </div>
      )}

      {section === 'review' && (
        <CairnCard tokens={tokens} className="space-y-3">
          <h2 className="font-display text-base font-semibold">Rhythm Review</h2>
          <p style={{ color: tokens.text2 }} className="text-xs">
            Honest summary derived directly from your recorded sessions and tasks
          </p>
          <div className="grid grid-cols-2 gap-3 text-sm">
            <div style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }} className="rounded-[12px] border p-3">
              <div style={{ color: tokens.text2 }} className="text-xs">Focus completed today</div>
              <div className="font-mono-num text-lg font-semibold mt-1">{completedMinutes} min</div>
            </div>
            <div style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }} className="rounded-[12px] border p-3">
              <div style={{ color: tokens.text2 }} className="text-xs">Tasks finished</div>
              <div className="font-mono-num text-lg font-semibold mt-1">
                {doneTasks.length} / {state.tasks.length}
              </div>
            </div>
            <div style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }} className="rounded-[12px] border p-3">
              <div style={{ color: tokens.text2 }} className="text-xs">Journal reflections</div>
              <div className="font-mono-num text-lg font-semibold mt-1">{state.journalEntries.length}</div>
            </div>
            <div style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }} className="rounded-[12px] border p-3">
              <div style={{ color: tokens.text2 }} className="text-xs">Lessons completed</div>
              <div className="font-mono-num text-lg font-semibold mt-1">{state.completedLessonIds.length}</div>
            </div>
          </div>
        </CairnCard>
      )}
    </div>
  );
}

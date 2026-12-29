import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { WHOLE_LIFE_DOMAINS } from '../data/catalogs';
import {
  CategoryKey,
  FontPresetId,
  ThemePresetId,
  getFontPreset,
  getThemeTokens,
} from '../theme/presets';
import {
  CairnAppState,
  GoalItem,
  JournalEntry,
  SavedResource,
  TaskBucket,
  WeatherMoodId,
} from '../types/cairn';

export interface CairnStoneVisual {
  id: string;
  label: string;
  subtitle: string;
  category: CategoryKey;
  widthPercent: number;
  tiltDeg: number;
}

const STORAGE_KEY = 'cairn_sanctuary_web_state_v1';

function localDateKey(d = new Date()): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

function addDaysKey(base: string, days: number): string {
  const [y, m, d] = base.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  dt.setDate(dt.getDate() + days);
  return localDateKey(dt);
}

function makeId(prefix: string): string {
  return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
}

function buildStarterState(today: string): CairnAppState {
  const starterCards = WHOLE_LIFE_DOMAINS.slice(0, 4).map((domain, idx) => ({
    id: `rc_${domain.id}`,
    domainTitle: domain.shortTitle,
    prompt: domain.lessons[0].recallPrompt,
    answer: domain.lessons[0].recallAnswer,
    intervalDays: idx === 0 ? 1 : 2,
    nextDueDate: today,
  }));

  return {
    version: 1,
    settings: {
      userName: 'Friend',
      isDarkMode: false,
      lowEnergyMode: false,
      themePreset: 'ink_ember_default',
      fontPreset: 'warm_editorial',
      journalPrivacyVeil: false,
    },
    remindersCount: 2,
    xp: 120,
    coins: 45,
    weatherByDate: { [today]: 'steady' },
    habits: [
      {
        id: 'hab_water',
        title: 'Morning water & daylight',
        emoji: '🌤️',
        target: 1,
        category: 'health',
        isMvdEssential: true,
        ifThenAnchor: 'After getting out of bed → open blinds & drink one glass',
        completionsByDate: { [today]: 1 },
      },
      {
        id: 'hab_focus',
        title: 'One calm focus stone',
        emoji: '🪨',
        target: 1,
        category: 'deep-work',
        isMvdEssential: true,
        ifThenAnchor: 'After morning tea → phone in another room for 25 min',
        completionsByDate: {},
      },
      {
        id: 'hab_walk',
        title: '15-min easy walk',
        emoji: '🌿',
        target: 1,
        category: 'health',
        ifThenAnchor: 'After lunch → step outside without podcasts',
        completionsByDate: {},
      },
      {
        id: 'hab_shutdown',
        title: 'Evening shutdown note',
        emoji: '🕯️',
        target: 1,
        category: 'rest',
        isMvdEssential: true,
        ifThenAnchor: 'At 18:00 → write tomorrow’s first small stone',
        completionsByDate: {},
      },
    ],
    tasks: [
      {
        id: 'tsk_plan_1',
        title: 'Outline one priority artifact for today',
        bucket: 'today',
        category: 'deep-work',
        completed: false,
        dueDate: today,
        isMvdEssential: true,
      },
      {
        id: 'tsk_care_1',
        title: 'Send a gentle check-in text to a friend',
        bucket: 'today',
        category: 'relationships',
        completed: false,
        dueDate: today,
      },
      {
        id: 'tsk_sys_1',
        title: 'Tidy one small desk surface',
        bucket: 'anytime',
        category: 'systems',
        completed: false,
      },
      {
        id: 'tsk_learn_1',
        title: 'Review two active recall cards',
        bucket: 'upcoming',
        category: 'learning',
        completed: false,
        dueDate: addDaysKey(today, 1),
      },
    ],
    goals: [
      {
        id: 'goal_focus',
        title: 'Protect steady morning craft blocks',
        horizon: 'Quarter',
        category: 'deep-work',
        whyMatters: 'Unhurried depth compounds real capability without burnout.',
        progress: 40,
      },
      {
        id: 'goal_sleep',
        title: 'Hold a calm circadian wind-down',
        horizon: 'Month',
        category: 'rest',
        whyMatters: 'Restorative sleep steadies patience and attention.',
        progress: 55,
      },
    ],
    timeBlocks: [
      {
        id: 'blk_morning',
        title: 'Deep craft cornerstone',
        category: 'deep-work',
        dateStr: today,
        startMinutes: 9 * 60,
        durationMinutes: 50,
        elapsedSeconds: 0,
        status: 'planned',
        notes: 'Single concrete deliverable, notifications silenced.',
      },
      {
        id: 'blk_walk',
        title: 'Midday daylight reset',
        category: 'health',
        dateStr: today,
        startMinutes: 12 * 60 + 30,
        durationMinutes: 20,
        elapsedSeconds: 0,
        status: 'planned',
      },
      {
        id: 'blk_learn',
        title: 'Whole-Life reading & recall',
        category: 'learning',
        dateStr: today,
        startMinutes: 16 * 60,
        durationMinutes: 30,
        elapsedSeconds: 0,
        status: 'planned',
      },
    ],
    completedLessonIds: ['wl_l_01a'],
    completedExerciseIds: [],
    recallCards: starterCards,
    resources: [
      {
        id: 'res_1',
        title: 'Small Stones & Floor-Over-Ceiling Guide',
        kind: 'Guide',
        topic: 'Whole Life',
        keyTakeaway: 'A calm 12-minute fallback keeps momentum alive on heavy days.',
        status: 'reading',
      },
    ],
    inbox: [
      {
        id: 'inb_1',
        text: 'Pick a relaxing book for evening screen-free wind-down',
        createdAt: today,
        status: 'inbox',
      },
    ],
    notes: [
      {
        id: 'note_1',
        title: 'Floor Over Ceiling',
        category: 'learning',
        summary: 'Consistent modest sessions outperform heroic sporadic bouts.',
        teachBackNote: 'Make the minimum day small enough that skipping feels harder than starting.',
        createdAt: today,
      },
    ],
    journalEntries: [
      {
        id: 'jrn_1',
        dateStr: today,
        mood: 4,
        text: 'Starting gently today—focusing on one honest block instead of trying to solve everything before noon.',
        gratitude: ['Warm coffee', 'Quiet morning light'],
      },
    ],
    pocketWins: [
      {
        id: 'win_1',
        text: 'Showed up calmly and opened Cairn',
        dateStr: today,
      },
    ],
    thoughtReframes: [],
  };
}

function isPlainObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function sanitizeParsedState(raw: unknown, today: string): CairnAppState | null {
  if (!isPlainObject(raw)) return null;
  if (
    !isPlainObject(raw.settings) ||
    !Array.isArray(raw.habits) ||
    !Array.isArray(raw.tasks) ||
    !Array.isArray(raw.goals) ||
    !Array.isArray(raw.timeBlocks)
  ) {
    return null;
  }
  const starter = buildStarterState(today);
  const safeSettings = raw.settings;
  return {
    version: typeof raw.version === 'number' ? raw.version : 1,
    settings: {
      userName: typeof safeSettings.userName === 'string' ? safeSettings.userName : starter.settings.userName,
      isDarkMode: Boolean(safeSettings.isDarkMode),
      lowEnergyMode: Boolean(safeSettings.lowEnergyMode),
      themePreset:
        typeof safeSettings.themePreset === 'string'
          ? (safeSettings.themePreset as ThemePresetId)
          : starter.settings.themePreset,
      fontPreset:
        typeof safeSettings.fontPreset === 'string'
          ? (safeSettings.fontPreset as FontPresetId)
          : starter.settings.fontPreset,
      journalPrivacyVeil: Boolean(safeSettings.journalPrivacyVeil),
    },
    remindersCount: typeof raw.remindersCount === 'number' ? raw.remindersCount : 0,
    xp: typeof raw.xp === 'number' && Number.isFinite(raw.xp) ? raw.xp : starter.xp,
    coins: typeof raw.coins === 'number' && Number.isFinite(raw.coins) ? raw.coins : starter.coins,
    weatherByDate: isPlainObject(raw.weatherByDate)
      ? (Object.fromEntries(
          Object.entries(raw.weatherByDate).filter(
            ([k, v]) => k !== '__proto__' && k !== 'constructor' && k !== 'prototype' && typeof v === 'string'
          )
        ) as Record<string, WeatherMoodId>)
      : starter.weatherByDate,
    habits: raw.habits as CairnAppState['habits'],
    tasks: raw.tasks as CairnAppState['tasks'],
    goals: raw.goals as CairnAppState['goals'],
    timeBlocks: raw.timeBlocks as CairnAppState['timeBlocks'],
    completedLessonIds: Array.isArray(raw.completedLessonIds)
      ? (raw.completedLessonIds.filter((x) => typeof x === 'string') as string[])
      : starter.completedLessonIds,
    completedExerciseIds: Array.isArray(raw.completedExerciseIds)
      ? (raw.completedExerciseIds.filter((x) => typeof x === 'string') as string[])
      : starter.completedExerciseIds,
    recallCards: Array.isArray(raw.recallCards)
      ? (raw.recallCards as CairnAppState['recallCards'])
      : starter.recallCards,
    resources: Array.isArray(raw.resources)
      ? (raw.resources as CairnAppState['resources'])
      : starter.resources,
    inbox: Array.isArray(raw.inbox) ? (raw.inbox as CairnAppState['inbox']) : starter.inbox,
    notes: Array.isArray(raw.notes) ? (raw.notes as CairnAppState['notes']) : starter.notes,
    journalEntries: Array.isArray(raw.journalEntries)
      ? (raw.journalEntries as CairnAppState['journalEntries'])
      : starter.journalEntries,
    pocketWins: Array.isArray(raw.pocketWins)
      ? (raw.pocketWins as CairnAppState['pocketWins'])
      : starter.pocketWins,
    thoughtReframes: Array.isArray(raw.thoughtReframes)
      ? (raw.thoughtReframes as CairnAppState['thoughtReframes'])
      : starter.thoughtReframes,
  };
}

function loadInitialState(today: string): CairnAppState {
  try {
    const saved = window.localStorage.getItem(STORAGE_KEY);
    if (!saved) return buildStarterState(today);
    const parsed = JSON.parse(saved);
    return sanitizeParsedState(parsed, today) ?? buildStarterState(today);
  } catch {
    return buildStarterState(today);
  }
}

export function useCairnStore() {
  const today = useMemo(() => localDateKey(), []);
  const [state, setState] = useState<CairnAppState>(() => loadInitialState(today));
  const [toast, setToast] = useState<string | null>(null);
  const toastTimerRef = useRef<number | null>(null);
  const lastTickRef = useRef<number>(Date.now());

  const showToast = useCallback((message: string) => {
    setToast(message);
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = window.setTimeout(() => {
      setToast(null);
      toastTimerRef.current = null;
    }, 2400);
  }, []);

  useEffect(() => {
    return () => {
      if (toastTimerRef.current !== null) {
        window.clearTimeout(toastTimerRef.current);
      }
    };
  }, []);

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore quota/storage errors in restricted browser contexts.
    }
  }, [state]);

  useEffect(() => {
    const font = getFontPreset(state.settings.fontPreset);
    document.documentElement.style.setProperty('--cairn-body-font', font.bodyFont);
    document.documentElement.style.setProperty('--cairn-display-font', font.displayFont);
  }, [state.settings.fontPreset]);

  const hasActiveBlock = state.timeBlocks.some((b) => b.status === 'active');

  useEffect(() => {
    if (!hasActiveBlock) return;
    lastTickRef.current = Date.now();
    const id = window.setInterval(() => {
      const now = Date.now();
      const deltaSeconds = Math.max(1, Math.round((now - lastTickRef.current) / 1000));
      lastTickRef.current = now;
      setState((prev) => ({
        ...prev,
        timeBlocks: prev.timeBlocks.map((b) =>
          b.status === 'active'
            ? { ...b, elapsedSeconds: b.elapsedSeconds + deltaSeconds }
            : b
        ),
      }));
    }, 1000);
    return () => window.clearInterval(id);
  }, [hasActiveBlock]);

  const tokens = useMemo(
    () => getThemeTokens(state.settings.themePreset, state.settings.isDarkMode),
    [state.settings.themePreset, state.settings.isDarkMode]
  );

  const progression = useMemo(() => {
    const levelSize = 200;
    const level = Math.floor(state.xp / levelSize) + 1;
    const currentFloor = (level - 1) * levelSize;
    const nextLevelXp = level * levelSize;
    const progressPercent = Math.round(((state.xp - currentFloor) / levelSize) * 100);
    return {
      xp: state.xp,
      coins: state.coins,
      level,
      progressPercent: Math.max(0, Math.min(100, progressPercent)),
      nextLevelXp,
    };
  }, [state.xp, state.coins]);

  const livingCairnStones = useMemo<CairnStoneVisual[]>(() => {
    const stones: CairnStoneVisual[] = [];
    const tilts = [-1.5, 1.2, -0.8, 1.6, -1.1, 0.9];
    const pushStone = (id: string, label: string, subtitle: string, category: CategoryKey) => {
      const idx = stones.length;
      stones.push({
        id,
        label,
        subtitle,
        category,
        widthPercent: Math.max(52, 94 - idx * 6),
        tiltDeg: tilts[idx % tilts.length],
      });
    };

    for (const h of state.habits) {
      if ((h.completionsByDate[today] ?? 0) >= h.target) {
        pushStone(`st_h_${h.id}`, h.title, 'Daily habit', h.category);
      }
    }
    for (const b of state.timeBlocks) {
      if (b.dateStr === today && b.status === 'completed') {
        pushStone(`st_b_${b.id}`, b.title, `${b.durationMinutes}m focus`, b.category);
      }
    }
    for (const t of state.tasks) {
      if (t.completed) {
        pushStone(`st_t_${t.id}`, t.title, 'Completed task', t.category);
      }
    }
    if (stones.length === 0) {
      pushStone('st_seed', 'First quiet stone', 'Check in whenever ready', 'rest');
    }
    return stones.slice(0, 7);
  }, [state.habits, state.timeBlocks, state.tasks, today]);

  const sdtPulse = useMemo(() => {
    const doneHabits = state.habits.filter((h) => (h.completionsByDate[today] ?? 0) >= h.target).length;
    const habitRatio = state.habits.length ? doneHabits / state.habits.length : 0;
    const doneBlocks = state.timeBlocks.filter((b) => b.status === 'completed').length;
    const doneTasks = state.tasks.filter((t) => t.completed).length;

    const autonomy = Math.min(100, Math.round(45 + habitRatio * 35 + (state.weatherByDate[today] ? 15 : 0)));
    const competence = Math.min(100, Math.round(35 + doneBlocks * 20 + doneTasks * 10 + state.completedLessonIds.length * 8));
    const relatedness = Math.min(100, Math.round(40 + state.journalEntries.length * 10 + state.pocketWins.length * 8));

    return [
      {
        id: 'autonomy',
        label: 'Autonomy & Choice',
        score: autonomy,
        category: 'deep-work',
        cue: autonomy >= 70 ? 'Steady ownership' : 'Keep steps small',
      },
      {
        id: 'competence',
        label: 'Competence & Craft',
        score: competence,
        category: 'learning',
        cue: competence >= 70 ? 'Clear traction' : 'One focused stone helps',
      },
      {
        id: 'relatedness',
        label: 'Care & Connection',
        score: relatedness,
        category: 'relationships',
        cue: relatedness >= 70 ? 'Warmly grounded' : 'Log a kind reflection',
      },
    ];
  }, [state.habits, state.timeBlocks, state.tasks, state.weatherByDate, state.completedLessonIds.length, state.journalEntries.length, state.pocketWins.length, today]);

  const toggleLowEnergyMode = useCallback(() => {
    setState((prev) => {
      const next = !prev.settings.lowEnergyMode;
      showToast(next ? 'Minimum Viable Day enabled' : 'Standard day view restored');
      return { ...prev, settings: { ...prev.settings, lowEnergyMode: next } };
    });
  }, [showToast]);

  const toggleTheme = useCallback(() => {
    setState((prev) => ({
      ...prev,
      settings: { ...prev.settings, isDarkMode: !prev.settings.isDarkMode },
    }));
  }, []);

  const setWeather = useCallback(
    (mood: WeatherMoodId) => {
      setState((prev) => ({
        ...prev,
        weatherByDate: { ...prev.weatherByDate, [today]: mood },
      }));
      showToast('Weather check-in saved');
    },
    [today, showToast]
  );

  const toggleHabitToday = useCallback(
    (id: string) => {
      setState((prev) => {
        let earned = false;
        const habits = prev.habits.map((h) => {
          if (h.id !== id) return h;
          const current = h.completionsByDate[today] ?? 0;
          const nextCount = current >= h.target ? 0 : h.target;
          earned = nextCount > current;
          return {
            ...h,
            completionsByDate: { ...h.completionsByDate, [today]: nextCount },
          };
        });
        if (earned) showToast('Habit stone placed (+10 XP)');
        return {
          ...prev,
          habits,
          xp: prev.xp + (earned ? 10 : 0),
          coins: prev.coins + (earned ? 3 : 0),
        };
      });
    },
    [today, showToast]
  );

  const addHabit = useCallback(
    (title: string, emoji: string, category: CategoryKey, ifThenAnchor?: string) => {
      setState((prev) => ({
        ...prev,
        habits: [
          ...prev.habits,
          {
            id: makeId('hab'),
            title,
            emoji,
            target: 1,
            category,
            isMvdEssential: false,
            ifThenAnchor,
            completionsByDate: {},
          },
        ],
      }));
      showToast('Habit added');
    },
    [showToast]
  );

  const startTimeBlock = useCallback(
    (id: string) => {
      lastTickRef.current = Date.now();
      setState((prev) => ({
        ...prev,
        timeBlocks: prev.timeBlocks.map((b) =>
          b.id === id
            ? { ...b, status: 'active' }
            : b.status === 'active'
              ? { ...b, status: 'paused' }
              : b
        ),
      }));
      showToast('Focus block started');
    },
    [showToast]
  );

  const pauseTimeBlock = useCallback(
    (id: string) => {
      setState((prev) => ({
        ...prev,
        timeBlocks: prev.timeBlocks.map((b) =>
          b.id === id && b.status === 'active' ? { ...b, status: 'paused' } : b
        ),
      }));
      showToast('Focus block paused');
    },
    [showToast]
  );

  const completeTimeBlock = useCallback(
    (id: string) => {
      setState((prev) => {
        let newlyDone = false;
        const timeBlocks = prev.timeBlocks.map((b) => {
          if (b.id !== id) return b;
          if (b.status !== 'completed') newlyDone = true;
          return { ...b, status: 'completed' as const };
        });
        if (newlyDone) showToast('Focus block completed (+25 XP)');
        return {
          ...prev,
          timeBlocks,
          xp: prev.xp + (newlyDone ? 25 : 0),
          coins: prev.coins + (newlyDone ? 8 : 0),
        };
      });
    },
    [showToast]
  );

  const deleteTimeBlock = useCallback(
    (id: string) => {
      setState((prev) => ({
        ...prev,
        timeBlocks: prev.timeBlocks.filter((b) => b.id !== id),
      }));
      showToast('Time block removed');
    },
    [showToast]
  );

  const addTimeBlock = useCallback(
    (title: string, category: CategoryKey, startMinutes: number, durationMinutes: number) => {
      setState((prev) => ({
        ...prev,
        timeBlocks: [
          ...prev.timeBlocks,
          {
            id: makeId('blk'),
            title: title.trim(),
            category,
            dateStr: today,
            startMinutes,
            durationMinutes,
            elapsedSeconds: 0,
            status: 'planned' as const,
          },
        ].sort((a, b) => a.startMinutes - b.startMinutes),
      }));
      showToast('Time block scheduled');
    },
    [today, showToast]
  );

  const toggleTask = useCallback(
    (id: string) => {
      setState((prev) => {
        let completedNow = false;
        const tasks = prev.tasks.map((t) => {
          if (t.id !== id) return t;
          completedNow = !t.completed;
          return { ...t, completed: completedNow };
        });
        if (completedNow) showToast('Task done (+10 XP)');
        return {
          ...prev,
          tasks,
          xp: prev.xp + (completedNow ? 10 : 0),
          coins: prev.coins + (completedNow ? 2 : 0),
        };
      });
    },
    [showToast]
  );

  const addTask = useCallback(
    (title: string, bucket: TaskBucket, category: CategoryKey) => {
      setState((prev) => ({
        ...prev,
        tasks: [
          {
            id: makeId('tsk'),
            title: title.trim(),
            bucket,
            category,
            completed: false,
            dueDate: bucket === 'today' ? today : undefined,
          },
          ...prev.tasks,
        ],
      }));
      showToast('Task added');
    },
    [today, showToast]
  );

  const addGoal = useCallback(
    (title: string, horizon: GoalItem['horizon'], category: CategoryKey, why: string) => {
      setState((prev) => ({
        ...prev,
        goals: [
          {
            id: makeId('goal'),
            title: title.trim(),
            horizon,
            category,
            whyMatters: why.trim() || 'Meaningful steady direction.',
            progress: 0,
          },
          ...prev.goals,
        ],
      }));
      showToast('Goal created');
    },
    [showToast]
  );

  const updateGoalProgress = useCallback((id: string, delta: number) => {
    setState((prev) => ({
      ...prev,
      goals: prev.goals.map((g) =>
        g.id === id ? { ...g, progress: Math.max(0, Math.min(100, g.progress + delta)) } : g
      ),
    }));
  }, []);

  const completeLesson = useCallback(
    (lessonId: string) => {
      setState((prev) => {
        if (prev.completedLessonIds.includes(lessonId)) return prev;
        showToast('Lesson completed (+15 XP)');
        return {
          ...prev,
          completedLessonIds: [...prev.completedLessonIds, lessonId],
          xp: prev.xp + 15,
          coins: prev.coins + 4,
        };
      });
    },
    [showToast]
  );

  const completeExercise = useCallback(
    (exerciseId: string) => {
      setState((prev) => {
        if (prev.completedExerciseIds.includes(exerciseId)) return prev;
        showToast('Practice check verified (+20 XP)');
        return {
          ...prev,
          completedExerciseIds: [...prev.completedExerciseIds, exerciseId],
          xp: prev.xp + 20,
          coins: prev.coins + 5,
        };
      });
    },
    [showToast]
  );

  const reviewRecallCard = useCallback(
    (cardId: string, quality: 'again' | 'good') => {
      setState((prev) => {
        const recallCards = prev.recallCards.map((c) => {
          if (c.id !== cardId) return c;
          const nextInterval = quality === 'again' ? 1 : Math.min(30, Math.max(2, c.intervalDays * 2));
          return {
            ...c,
            intervalDays: nextInterval,
            nextDueDate: addDaysKey(today, nextInterval),
          };
        });
        showToast(quality === 'good' ? 'Recall strengthened (+15 XP)' : 'Scheduled again for tomorrow');
        return {
          ...prev,
          recallCards,
          xp: prev.xp + (quality === 'good' ? 15 : 0),
          coins: prev.coins + (quality === 'good' ? 4 : 0),
        };
      });
    },
    [today, showToast]
  );

  const addResource = useCallback(
    (title: string, kind: SavedResource['kind'], topic: string, takeaway: string) => {
      setState((prev) => ({
        ...prev,
        resources: [
          {
            id: makeId('res'),
            title: title.trim(),
            kind,
            topic: topic.trim() || 'Whole Life',
            keyTakeaway: takeaway.trim() || undefined,
            status: 'saved',
          },
          ...prev.resources,
        ],
      }));
      showToast('Saved to Library');
    },
    [showToast]
  );

  const cycleResourceStatus = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      resources: prev.resources.map((r) => {
        if (r.id !== id) return r;
        const next: SavedResource['status'] =
          r.status === 'saved' ? 'reading' : r.status === 'reading' ? 'completed' : 'saved';
        return { ...r, status: next };
      }),
    }));
  }, []);

  const addInboxCapture = useCallback(
    (text: string) => {
      setState((prev) => ({
        ...prev,
        inbox: [
          {
            id: makeId('inb'),
            text: text.trim(),
            createdAt: today,
            status: 'inbox',
          },
          ...prev.inbox,
        ],
      }));
      showToast('Captured in Inbox');
    },
    [today, showToast]
  );

  const triageInboxItem = useCallback(
    (id: string, target: 'task' | 'note' | 'resource' | 'archive') => {
      setState((prev) => {
        const item = prev.inbox.find((i) => i.id === id);
        if (!item) return prev;
        const inbox = prev.inbox.map((i) =>
          i.id === id
            ? { ...i, status: target === 'archive' ? ('archived' as const) : ('triaged' as const) }
            : i
        );
        if (target === 'task') {
          showToast('Moved to Today tasks');
          return {
            ...prev,
            inbox,
            tasks: [
              { id: makeId('tsk'), title: item.text, bucket: 'today', category: 'systems', completed: false, dueDate: today },
              ...prev.tasks,
            ],
          };
        }
        if (target === 'note') {
          showToast('Saved as Fieldbook note');
          return {
            ...prev,
            inbox,
            notes: [
              { id: makeId('note'), title: item.text, category: 'learning', summary: 'Triaged from Inbox.', createdAt: today },
              ...prev.notes,
            ],
          };
        }
        if (target === 'resource') {
          showToast('Saved to Library');
          return {
            ...prev,
            inbox,
            resources: [
              { id: makeId('res'), title: item.text, kind: 'Guide', topic: 'Whole Life', status: 'saved' },
              ...prev.resources,
            ],
          };
        }
        showToast('Archived');
        return { ...prev, inbox };
      });
    },
    [today, showToast]
  );

  const addFieldbookNote = useCallback(
    (title: string, category: CategoryKey, summary: string, teachBack: string) => {
      setState((prev) => ({
        ...prev,
        notes: [
          {
            id: makeId('note'),
            title: title.trim(),
            category,
            summary: summary.trim(),
            teachBackNote: teachBack.trim() || undefined,
            createdAt: today,
          },
          ...prev.notes,
        ],
        xp: prev.xp + 20,
        coins: prev.coins + 5,
      }));
      showToast('Fieldbook note saved (+20 XP)');
    },
    [today, showToast]
  );

  const addJournalEntry = useCallback(
    (mood: JournalEntry['mood'], text: string, gratitude: string) => {
      const gratitudeList = gratitude
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      setState((prev) => ({
        ...prev,
        journalEntries: [
          {
            id: makeId('jrn'),
            dateStr: today,
            mood,
            text: text.trim(),
            gratitude: gratitudeList,
          },
          ...prev.journalEntries,
        ],
        xp: prev.xp + 20,
        coins: prev.coins + 5,
      }));
      showToast('Reflection saved (+20 XP)');
    },
    [today, showToast]
  );

  const toggleJournalVeil = useCallback(() => {
    setState((prev) => ({
      ...prev,
      settings: { ...prev.settings, journalPrivacyVeil: !prev.settings.journalPrivacyVeil },
    }));
  }, []);

  const addThoughtReframe = useCallback(
    (harshThought: string, trap: string, groundedReframe: string) => {
      setState((prev) => ({
        ...prev,
        thoughtReframes: [
          {
            id: makeId('ref'),
            harshThought,
            trap,
            groundedReframe,
            dateStr: today,
          },
          ...prev.thoughtReframes,
        ],
        xp: prev.xp + 15,
      }));
      showToast('Thought reframe saved (+15 XP)');
    },
    [today, showToast]
  );

  const addPocketWin = useCallback(
    (text: string) => {
      setState((prev) => ({
        ...prev,
        pocketWins: [{ id: makeId('win'), text: text.trim(), dateStr: today }, ...prev.pocketWins],
        xp: prev.xp + 5,
      }));
      showToast('Pocket win logged (+5 XP)');
    },
    [today, showToast]
  );

  const setUserName = useCallback((name: string) => {
    setState((prev) => ({
      ...prev,
      settings: { ...prev.settings, userName: name },
    }));
  }, []);

  const setThemePreset = useCallback((themePreset: ThemePresetId) => {
    setState((prev) => ({
      ...prev,
      settings: { ...prev.settings, themePreset },
    }));
  }, []);

  const setFontPreset = useCallback((fontPreset: FontPresetId) => {
    setState((prev) => ({
      ...prev,
      settings: { ...prev.settings, fontPreset },
    }));
  }, []);

  const exportBackupJson = useCallback(() => {
    try {
      const payload = JSON.stringify(state, null, 2);
      const blob = new Blob([payload], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `cairn-backup-${today}.json`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      showToast('Backup JSON downloaded');
    } catch {
      showToast('Could not export backup');
    }
  }, [state, today, showToast]);

  const importBackupJson = useCallback(
    (json: string): boolean => {
      try {
        const parsed = JSON.parse(json);
        const clean = sanitizeParsedState(parsed, today);
        if (!clean) {
          showToast('Invalid Cairn backup format');
          return false;
        }
        setState(clean);
        showToast('Backup restored');
        return true;
      } catch {
        showToast('Could not parse backup JSON');
        return false;
      }
    },
    [today, showToast]
  );

  const resetToStarter = useCallback(() => {
    setState(buildStarterState(today));
    showToast('Reset to starter state');
  }, [today, showToast]);

  return {
    state,
    tokens,
    today,
    toast,
    progression,
    livingCairnStones,
    sdtPulse,
    toggleLowEnergyMode,
    toggleTheme,
    setWeather,
    toggleHabitToday,
    addHabit,
    startTimeBlock,
    pauseTimeBlock,
    completeTimeBlock,
    deleteTimeBlock,
    addTimeBlock,
    toggleTask,
    addTask,
    addGoal,
    updateGoalProgress,
    completeLesson,
    completeExercise,
    reviewRecallCard,
    addResource,
    cycleResourceStatus,
    addInboxCapture,
    triageInboxItem,
    addFieldbookNote,
    addJournalEntry,
    toggleJournalVeil,
    addThoughtReframe,
    addPocketWin,
    setUserName,
    setThemePreset,
    setFontPreset,
    exportBackupJson,
    importBackupJson,
    resetToStarter,
  };
}

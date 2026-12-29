import { CategoryKey, FontPresetId, ThemePresetId } from '../theme/presets';

export type PrimaryRoute = 'today' | 'plan' | 'learn' | 'vault' | 'you';

export type WeatherMoodId = 'sunny' | 'steady' | 'cloudy' | 'rainy' | 'stormy';

export type TaskBucket = 'today' | 'upcoming' | 'anytime';

export interface HabitItem {
  id: string;
  title: string;
  emoji: string;
  target: number;
  category: CategoryKey;
  isMvdEssential?: boolean;
  ifThenAnchor?: string;
  completionsByDate: Record<string, number>;
}

export interface TaskItem {
  id: string;
  title: string;
  bucket: TaskBucket;
  category: CategoryKey;
  completed: boolean;
  dueDate?: string;
  isMvdEssential?: boolean;
}

export interface GoalItem {
  id: string;
  title: string;
  horizon: 'Week' | 'Month' | 'Quarter' | 'Year';
  category: CategoryKey;
  whyMatters: string;
  progress: number;
}

export interface TimeBlockItem {
  id: string;
  title: string;
  category: CategoryKey;
  dateStr: string;
  startMinutes: number;
  durationMinutes: number;
  elapsedSeconds: number;
  status: 'planned' | 'active' | 'paused' | 'completed';
  notes?: string;
}

export interface RecallCardItem {
  id: string;
  domainTitle: string;
  prompt: string;
  answer: string;
  intervalDays: number;
  nextDueDate: string;
}

export interface SavedResource {
  id: string;
  title: string;
  kind: 'Book' | 'Course' | 'Guide' | 'Practice';
  topic: string;
  keyTakeaway?: string;
  status: 'saved' | 'reading' | 'completed';
}

export interface InboxItem {
  id: string;
  text: string;
  createdAt: string;
  status: 'inbox' | 'triaged' | 'archived';
}

export interface FieldbookNote {
  id: string;
  title: string;
  category: CategoryKey;
  summary: string;
  teachBackNote?: string;
  createdAt: string;
}

export interface JournalEntry {
  id: string;
  dateStr: string;
  mood: 1 | 2 | 3 | 4 | 5;
  text: string;
  gratitude: string[];
}

export interface PocketWin {
  id: string;
  text: string;
  dateStr: string;
}

export interface ThoughtReframeEntry {
  id: string;
  harshThought: string;
  trap: string;
  groundedReframe: string;
  dateStr: string;
}

export interface CairnSettings {
  userName: string;
  isDarkMode: boolean;
  lowEnergyMode: boolean;
  themePreset: ThemePresetId;
  fontPreset: FontPresetId;
  journalPrivacyVeil: boolean;
}

export interface CairnAppState {
  version: number;
  settings: CairnSettings;
  remindersCount: number;
  xp: number;
  coins: number;
  weatherByDate: Record<string, WeatherMoodId>;
  habits: HabitItem[];
  tasks: TaskItem[];
  goals: GoalItem[];
  timeBlocks: TimeBlockItem[];
  completedLessonIds: string[];
  completedExerciseIds: string[];
  recallCards: RecallCardItem[];
  resources: SavedResource[];
  inbox: InboxItem[];
  notes: FieldbookNote[];
  journalEntries: JournalEntry[];
  pocketWins: PocketWin[];
  thoughtReframes: ThoughtReframeEntry[];
}

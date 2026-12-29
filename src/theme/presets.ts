export type CategoryKey =
  | 'deep-work'
  | 'learning'
  | 'health'
  | 'relationships'
  | 'joy'
  | 'rest'
  | 'systems';

export type ThemePresetId =
  | 'ink_ember_default'
  | 'cozy_pastel'
  | 'editorial_paper'
  | 'nordic_slate'
  | 'solaris_warmth';

export type FontPresetId =
  | 'warm_editorial'
  | 'cozy_playful'
  | 'inter'
  | 'editorial_serif'
  | 'display_serif'
  | 'clean_sans'
  | 'jetbrains_mono';

export interface CairnThemeTokens {
  bg: string;
  surface: string;
  surfaceRaised: string;
  surfaceSunken: string;
  line: string;
  lineStrong: string;
  text: string;
  text2: string;
  text3: string;
  primary: string;
  onPrimary: string;
  ember: string;
  onEmber: string;
  emberText: string;
  emberSoft: string;
  ok: string;
  okSoft: string;
  warn: string;
  warnSoft: string;
  danger: string;
  dangerSoft: string;
}

export interface ThemePresetDefinition {
  id: ThemePresetId;
  name: string;
  subtitle: string;
  light: CairnThemeTokens;
  dark: CairnThemeTokens;
}

export interface FontPresetDefinition {
  id: FontPresetId;
  title: string;
  subtitle: string;
  specimen: string;
  bodyFont: string;
  displayFont: string;
}

const LIGHT_SEMANTIC = {
  ok: '#4A5B41',
  okSoft: '#DCE6D6',
  warn: '#735611',
  warnSoft: '#F6EBC6',
  danger: '#A6423E',
  dangerSoft: '#F6E6E4',
};

const DARK_SEMANTIC = {
  ok: '#9FB492',
  okSoft: '#283024',
  warn: '#E9CF83',
  warnSoft: '#342D1C',
  danger: '#E08C86',
  dangerSoft: '#362221',
};

export const THEME_PRESETS: ThemePresetDefinition[] = [
  {
    id: 'ink_ember_default',
    name: 'Ink & Ember',
    subtitle: 'Warm paper light & charcoal evening dark',
    light: {
      bg: '#F7F4EC',
      surface: '#FCFBF7',
      surfaceRaised: '#FFFFFF',
      surfaceSunken: '#EEE9DD',
      line: '#E0D9CB',
      lineStrong: '#C9C0AE',
      text: '#302F29',
      text2: '#5F5C52',
      text3: '#656256',
      primary: '#302F29',
      onPrimary: '#FCFBF7',
      ember: '#A5583E',
      onEmber: '#FCFBF7',
      emberText: '#944A32',
      emberSoft: '#F4E6DF',
      ...LIGHT_SEMANTIC,
    },
    dark: {
      bg: '#1D1B18',
      surface: '#25221E',
      surfaceRaised: '#2E2A25',
      surfaceSunken: '#191714',
      line: '#38332D',
      lineStrong: '#4B453C',
      text: '#EFEBE1',
      text2: '#B6B0A3',
      text3: '#968F82',
      primary: '#EFEBE1',
      onPrimary: '#1D1B18',
      ember: '#D9947A',
      onEmber: '#1D1B18',
      emberText: '#E2A38B',
      emberSoft: '#34241E',
      ...DARK_SEMANTIC,
    },
  },
  {
    id: 'cozy_pastel',
    name: 'Cozy Sanctuary',
    subtitle: 'Soft ivory & muted plum-charcoal',
    light: {
      bg: '#FBF7F0',
      surface: '#FFFDF9',
      surfaceRaised: '#FFFFFF',
      surfaceSunken: '#F2ECE2',
      line: '#E6DDD0',
      lineStrong: '#D3C7B6',
      text: '#2F2A36',
      text2: '#5E5668',
      text3: '#6B6375',
      primary: '#2F2A36',
      onPrimary: '#FFFDF9',
      ember: '#B85549',
      onEmber: '#FFFDF9',
      emberText: '#9A4137',
      emberSoft: '#FBEAE5',
      ...LIGHT_SEMANTIC,
    },
    dark: {
      bg: '#1E1C22',
      surface: '#27242C',
      surfaceRaised: '#312D37',
      surfaceSunken: '#19171C',
      line: '#3B3642',
      lineStrong: '#4F4959',
      text: '#F3EEF6',
      text2: '#BBB3C6',
      text3: '#9D95A8',
      primary: '#F3EEF6',
      onPrimary: '#1E1C22',
      ember: '#F0A899',
      onEmber: '#1E1C22',
      emberText: '#F5B8AB',
      emberSoft: '#3A2826',
      ...DARK_SEMANTIC,
    },
  },
  {
    id: 'editorial_paper',
    name: 'Editorial Paper',
    subtitle: 'Literary parchment & deep walnut ink',
    light: {
      bg: '#F9F6EF',
      surface: '#FCFBF8',
      surfaceRaised: '#FFFFFF',
      surfaceSunken: '#F0EBE0',
      line: '#E2DBCD',
      lineStrong: '#CBC2B0',
      text: '#2C2B25',
      text2: '#5D5950',
      text3: '#767266',
      primary: '#2C2B25',
      onPrimary: '#FCFBF8',
      ember: '#A5583E',
      onEmber: '#FCFBF8',
      emberText: '#944A32',
      emberSoft: '#F4E6DF',
      ...LIGHT_SEMANTIC,
    },
    dark: {
      bg: '#1F1D1A',
      surface: '#272420',
      surfaceRaised: '#302C27',
      surfaceSunken: '#1B1916',
      line: '#3A352F',
      lineStrong: '#4D473F',
      text: '#F1ECE2',
      text2: '#B8B2A5',
      text3: '#968F82',
      primary: '#F1ECE2',
      onPrimary: '#1F1D1A',
      ember: '#D9947A',
      onEmber: '#1F1D1A',
      emberText: '#E2A38B',
      emberSoft: '#33241E',
      ...DARK_SEMANTIC,
    },
  },
  {
    id: 'nordic_slate',
    name: 'Nordic Slate',
    subtitle: 'Cool mineral stone & crisp cobalt',
    light: {
      bg: '#F3F5F8',
      surface: '#FFFFFF',
      surfaceRaised: '#FFFFFF',
      surfaceSunken: '#E9EDF2',
      line: '#D6DCE4',
      lineStrong: '#BDC6D2',
      text: '#101824',
      text2: '#475569',
      text3: '#526072',
      primary: '#101824',
      onPrimary: '#FFFFFF',
      ember: '#2563EB',
      onEmber: '#FFFFFF',
      emberText: '#1D4ED8',
      emberSoft: '#E8EFFD',
      ...LIGHT_SEMANTIC,
    },
    dark: {
      bg: '#171D26',
      surface: '#1E2633',
      surfaceRaised: '#263040',
      surfaceSunken: '#131820',
      line: '#2B3547',
      lineStrong: '#3A495E',
      text: '#EEF2F6',
      text2: '#94A3B8',
      text3: '#8A9AB0',
      primary: '#EEF2F6',
      onPrimary: '#171D26',
      ember: '#60A5FA',
      onEmber: '#171D26',
      emberText: '#93C5FD',
      emberSoft: '#172338',
      ...DARK_SEMANTIC,
    },
  },
  {
    id: 'solaris_warmth',
    name: 'Solaris Warmth',
    subtitle: 'Sunlit linen & warm terracotta amber',
    light: {
      bg: '#FDF8F2',
      surface: '#FFFFFF',
      surfaceRaised: '#FFFFFF',
      surfaceSunken: '#F6ECE0',
      line: '#EADBC8',
      lineStrong: '#D7C2A8',
      text: '#1C140C',
      text2: '#6B5946',
      text3: '#6E5C4A',
      primary: '#1C140C',
      onPrimary: '#FFFFFF',
      ember: '#B45309',
      onEmber: '#FFFFFF',
      emberText: '#92400E',
      emberSoft: '#FEF3C7',
      ...LIGHT_SEMANTIC,
    },
    dark: {
      bg: '#1D1814',
      surface: '#26201B',
      surfaceRaised: '#302822',
      surfaceSunken: '#181410',
      line: '#3A3027',
      lineStrong: '#4F4135',
      text: '#F6EFE6',
      text2: '#B8A794',
      text3: '#A2907D',
      primary: '#F6EFE6',
      onPrimary: '#1D1814',
      ember: '#F59E0B',
      onEmber: '#1D1814',
      emberText: '#FBBF24',
      emberSoft: '#332614',
      ...DARK_SEMANTIC,
    },
  },
];

export const FONT_PRESETS: FontPresetDefinition[] = [
  {
    id: 'warm_editorial',
    title: 'Warm Editorial (Default)',
    subtitle: 'Noto Serif Display headings paired with crisp Inter body.',
    specimen: 'Quiet clarity · 08:30',
    bodyFont: '"Inter", ui-sans-serif, system-ui, sans-serif',
    displayFont: '"Noto Serif Display", Georgia, serif',
  },
  {
    id: 'cozy_playful',
    title: 'Cozy & Playful',
    subtitle: 'Welcoming Noto Sans humanist body with friendly display serif.',
    specimen: 'Small stones, steady days · 08:30',
    bodyFont: '"Noto Sans", ui-sans-serif, system-ui, sans-serif',
    displayFont: '"Noto Serif Display", Georgia, serif',
  },
  {
    id: 'inter',
    title: 'Inter Crisp',
    subtitle: 'Modern neo-grotesque for high legibility across dense lists.',
    specimen: 'Quiet clarity · 08:30',
    bodyFont: '"Inter", ui-sans-serif, system-ui, sans-serif',
    displayFont: '"Inter", ui-sans-serif, system-ui, sans-serif',
  },
  {
    id: 'editorial_serif',
    title: 'Editorial Serif',
    subtitle: 'Warm literary Noto Serif headings paired with clean Inter body.',
    specimen: 'Reflective journal · 08:30',
    bodyFont: '"Inter", ui-sans-serif, system-ui, sans-serif',
    displayFont: '"Noto Serif", Georgia, serif',
  },
  {
    id: 'display_serif',
    title: 'High-Contrast Serif',
    subtitle: 'Full Noto Serif body and expressive display headings.',
    specimen: 'Stoic evening review · 08:30',
    bodyFont: '"Noto Serif", Georgia, serif',
    displayFont: '"Noto Serif Display", Georgia, serif',
  },
  {
    id: 'clean_sans',
    title: 'Noto Humanist',
    subtitle: 'Open, calm humanist sans-serif for extended reading sessions.',
    specimen: 'Calm practice · 08:30',
    bodyFont: '"Noto Sans", ui-sans-serif, system-ui, sans-serif',
    displayFont: '"Noto Sans", ui-sans-serif, system-ui, sans-serif',
  },
  {
    id: 'jetbrains_mono',
    title: 'JetBrains Precision',
    subtitle: 'Technical monospace clarity for schedules & notes.',
    specimen: 'BLOCK_08:30 // +25M',
    bodyFont: '"JetBrains Mono", ui-monospace, monospace',
    displayFont: '"JetBrains Mono", ui-monospace, monospace',
  },
];

export function getThemeTokens(presetId: ThemePresetId, isDark: boolean): CairnThemeTokens {
  const preset = THEME_PRESETS.find((p) => p.id === presetId) ?? THEME_PRESETS[0];
  return isDark ? preset.dark : preset.light;
}

export function getFontPreset(fontId: FontPresetId): FontPresetDefinition {
  return FONT_PRESETS.find((f) => f.id === fontId) ?? FONT_PRESETS[0];
}

export interface CategoryPalette {
  key: CategoryKey;
  label: string;
  main: string;
  soft: string;
  border: string;
  ink: string;
}

export function canonicalCategoryKey(raw: string): CategoryKey {
  switch (raw.trim().toLowerCase()) {
    case 'deep-work':
    case 'work':
    case 'focus':
    case 'craft':
    case 'build':
      return 'deep-work';
    case 'learning':
    case 'learn':
    case 'study':
    case 'course':
    case 'books':
      return 'learning';
    case 'health':
    case 'body':
    case 'fitness':
    case 'vitality':
    case 'workout':
      return 'health';
    case 'relationships':
    case 'people':
    case 'care':
    case 'social':
    case 'family':
      return 'relationships';
    case 'joy':
    case 'wins':
    case 'gratitude':
    case 'kindness':
      return 'joy';
    case 'rest':
    case 'recovery':
    case 'sleep':
    case 'calm':
      return 'rest';
    default:
      return 'systems';
  }
}

export function getCategoryPalette(category: string, isDark: boolean): CategoryPalette {
  const key = canonicalCategoryKey(category);
  if (isDark) {
    switch (key) {
      case 'deep-work':
        return { key, label: 'Deep Craft', main: '#D9947A', soft: '#34241E', border: '#5B3F34', ink: '#F5D8CC' };
      case 'learning':
        return { key, label: 'Learning', main: '#B3A3CE', soft: '#282330', border: '#463D55', ink: '#E3DBF0' };
      case 'health':
        return { key, label: 'Vitality', main: '#99AA8E', soft: '#283024', border: '#42503B', ink: '#D5E2CC' };
      case 'relationships':
        return { key, label: 'Care', main: '#D496A3', soft: '#332327', border: '#583D43', ink: '#F2D6DC' };
      case 'joy':
        return { key, label: 'Joy & Wins', main: '#E9CF83', soft: '#342D1C', border: '#5E5130', ink: '#F6E7B9' };
      case 'rest':
        return { key, label: 'Rest', main: '#B0A99B', soft: '#2A2722', border: '#47423A', ink: '#E7E2D6' };
      default:
        return { key, label: 'Systems', main: '#8EAAC0', soft: '#212930', border: '#394752', ink: '#D2E1EC' };
    }
  }
  switch (key) {
    case 'deep-work':
      return { key, label: 'Deep Craft', main: '#A5583E', soft: '#F4E6DF', border: '#E2C3B5', ink: '#5C2E1E' };
    case 'learning':
      return { key, label: 'Learning', main: '#6B5B85', soft: '#ECE8F2', border: '#D0C6DE', ink: '#3A2F4D' };
    case 'health':
      return { key, label: 'Vitality', main: '#5E7353', soft: '#DCE6D6', border: '#BAC9B1', ink: '#2E3C27' };
    case 'relationships':
      return { key, label: 'Care', main: '#9C5E6B', soft: '#F5E9EC', border: '#DFC3C9', ink: '#562E37' };
    case 'joy':
      return { key, label: 'Joy & Wins', main: '#735611', soft: '#F6EBC6', border: '#E9CF83', ink: '#4F3B0B' };
    case 'rest':
      return { key, label: 'Rest', main: '#6E685C', soft: '#EEE9DD', border: '#D5CCB9', ink: '#3A362F' };
    default:
      return { key, label: 'Systems', main: '#546C7C', soft: '#E3EAEF', border: '#C0CFD9', ink: '#293B47' };
  }
}

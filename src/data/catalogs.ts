import { CategoryKey } from '../theme/presets';
import { WeatherMoodId } from '../types/cairn';

export interface WeatherOptionSpec {
  id: WeatherMoodId;
  emoji: string;
  label: string;
  note: string;
}

export const WEATHER_OPTIONS: WeatherOptionSpec[] = [
  { id: 'sunny', emoji: '☀️', label: 'Sunny', note: 'Clear & energized' },
  { id: 'steady', emoji: '🌤️', label: 'Steady', note: 'Grounded & curious' },
  { id: 'cloudy', emoji: '☁️', label: 'Cloudy', note: 'Scattered or foggy' },
  { id: 'rainy', emoji: '🌧️', label: 'Rainy', note: 'Low battery or heavy' },
  { id: 'stormy', emoji: '🌊', label: 'Turbulent', note: 'Overloaded — gentle pace' },
];

export interface DaySeasonSpec {
  id: string;
  title: string;
  greeting: string;
  poeticCue: string;
  suggestedRitualLabel: string;
}

export function getDaySeason(hour: number): DaySeasonSpec {
  if (hour >= 5 && hour <= 10) {
    return {
      id: 'first_light',
      title: 'First Light',
      greeting: 'Gentle morning',
      poeticCue: 'Lay one quiet cornerstone before the noise of the world wakes up.',
      suggestedRitualLabel: 'Breath Pacer',
    };
  }
  if (hour >= 11 && hour <= 13) {
    return {
      id: 'golden_hour',
      title: 'Golden Hour',
      greeting: 'Warm midday',
      poeticCue: 'Pause your shoulders, drink water, and honor what you already moved.',
      suggestedRitualLabel: 'Breath Pacer',
    };
  }
  if (hour >= 14 && hour <= 17) {
    return {
      id: 'steady_tide',
      title: 'Steady Tide',
      greeting: 'Easy afternoon',
      poeticCue: 'Depth beats speed. One unhurried block carries more weight than five frantic tabs.',
      suggestedRitualLabel: 'Thought Reframe',
    };
  }
  if (hour >= 18 && hour <= 21) {
    return {
      id: 'lantern_dusk',
      title: 'Lantern Dusk',
      greeting: 'Soft evening',
      poeticCue: 'Set down unfinished loops gently—tomorrow is allowed to hold what remains.',
      suggestedRitualLabel: 'Thought Reframe',
    };
  }
  return {
    id: 'quiet_hearth',
    title: 'Quiet Hearth',
    greeting: 'Peaceful night',
    poeticCue: 'Nothing left to prove tonight. You did enough to earn deep rest.',
    suggestedRitualLabel: 'Breath Pacer',
  };
}

export function formatTimeMinutes(totalMinutes: number): string {
  const safe = ((totalMinutes % 1440) + 1440) % 1440;
  const h = Math.floor(safe / 60);
  const m = safe % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export interface DomainLessonSpec {
  id: string;
  title: string;
  durationMinutes: number;
  epistemicTag: string;
  summary: string;
  keyPrinciples: string[];
  commonTrap: string;
  recallPrompt: string;
  recallAnswer: string;
}

export interface DomainExerciseSpec {
  id: string;
  prompt: string;
  options: string[];
  correctIndex: number;
  explanation: string;
}

export interface WholeLifeDomainSpec {
  id: string;
  order: number;
  title: string;
  shortTitle: string;
  category: CategoryKey;
  summary: string;
  whyItMatters: string;
  nonClinicalBoundaryNote: string;
  lessons: DomainLessonSpec[];
  exercise: DomainExerciseSpec;
}

export const WHOLE_LIFE_DOMAINS: WholeLifeDomainSpec[] = [
  {
    id: 'wl_physical_vitality',
    order: 1,
    title: 'Physical Vitality & Fitness',
    shortTitle: 'Vitality',
    category: 'health',
    summary: 'Progressive functional strength, aerobic capacity, and sustainable joint mobility without burnout.',
    whyItMatters: 'Physical capacity expands daily stamina, cognitive endurance, and stress buffering.',
    nonClinicalBoundaryNote: 'Educational fitness habits only — consult a qualified clinician before intense exertion after injury.',
    lessons: [
      {
        id: 'wl_l_01a',
        title: 'Floor-Over-Ceiling Training Volume',
        durationMinutes: 6,
        epistemicTag: 'practical framework',
        summary: 'Consistent moderate sessions compound strength faster than heroic bouts followed by two missed weeks.',
        keyPrinciples: [
          'Define a 12-minute fallback session for exhausted days so momentum stays unbroken.',
          'Add 1–2 reps or a slower eccentric tempo only when form stays clean.',
        ],
        commonTrap: 'Treating a 20-minute workout as worthless because it is not a 90-minute gym split.',
        recallPrompt: 'Why does a 12-minute fallback workout outperform skipping entirely?',
        recallAnswer: 'It preserves neuromuscular motor patterns and identity continuity without accruing soreness debt.',
      },
      {
        id: 'wl_l_01b',
        title: 'Zone 2 Aerobic Base & Joint Prep',
        durationMinutes: 6,
        epistemicTag: 'established finding',
        summary: 'Conversational-pace movement improves capillary density and recovery between intense efforts.',
        keyPrinciples: [
          'Aim for conversational nose-breathing cadence during low-intensity walks or cycling.',
          'Mobilize thoracic spine, hips, and ankles before loaded reps.',
        ],
        commonTrap: 'Turning every easy recovery walk into a breathlessly hard sprint.',
        recallPrompt: 'What is the simplest field gauge for Zone 2 aerobic effort?',
        recallAnswer: 'Being able to speak full sentences calmly without gasping between words.',
      },
    ],
    exercise: {
      id: 'wl_e_01',
      prompt: 'After three heavy workdays leave you drained, you only have 15 minutes before evening chores. What protects progress best?',
      options: [
        'Skip movement until next week when you have a full hour',
        'Run a crisp 15-minute mobility + two clean submaximal bodyweight sets',
        'Push to muscular failure as fast as possible without warm-up',
      ],
      correctIndex: 1,
      explanation: 'A submaximal 15-minute session keeps the habit groove alive while respecting recovery limits.',
    },
  },
  {
    id: 'wl_sleep_recovery',
    order: 2,
    title: 'Sleep & Circadian Recovery',
    shortTitle: 'Sleep',
    category: 'rest',
    summary: 'Circadian light timing, stable wake anchors, caffeine cutoffs, and calming evening transitions.',
    whyItMatters: 'Restorative sleep governs attention stability, emotional patience, and memory consolidation.',
    nonClinicalBoundaryNote: 'General sleep hygiene education — not medical care for chronic insomnia or sleep apnea.',
    lessons: [
      {
        id: 'wl_l_02a',
        title: 'Morning Light & Evening Darkness Contrast',
        durationMinutes: 6,
        epistemicTag: 'established finding',
        summary: 'Early outdoor daylight sets the circadian clock; bright screens late at night delay melatonin onset.',
        keyPrinciples: [
          'Seek 10–15 minutes of outdoor daylight within 45 minutes of waking.',
          'Dim overhead lights 60 minutes before target sleep.',
        ],
        commonTrap: 'Keeping bright overhead LEDs on at midnight while blaming racing thoughts.',
        recallPrompt: 'Which two circadian cues create the sharpest biological contrast?',
        recallAnswer: 'Outdoor daylight shortly after waking paired with dim, warm light during the last evening hour.',
      },
      {
        id: 'wl_l_02b',
        title: 'Revenge Bedtime Procrastination Triage',
        durationMinutes: 5,
        epistemicTag: 'practical framework',
        summary: 'Late-night scrolling often compensates for missing daytime autonomy rather than lack of tiredness.',
        keyPrinciples: [
          'Schedule a small guilt-free 20-minute leisure pocket earlier in the evening.',
          'Dock phones outside reach of the pillow.',
        ],
        commonTrap: 'Trying to force willpower at 23:45 while completely starved of leisure all day.',
        recallPrompt: 'What upstream change cuts late-night revenge scrolling fastest?',
        recallAnswer: 'Claiming an intentional 20-minute guilt-free recharge block earlier in the evening.',
      },
    ],
    exercise: {
      id: 'wl_e_02',
      prompt: 'You fell asleep 90 minutes late last night. What stabilizes tonight’s circadian rhythm most effectively?',
      options: [
        'Stay in bed 2 hours past your usual wake time and double afternoon coffee',
        'Wake near your normal anchor, get morning outdoor light, and protect a normal bedtime',
        'Take a 2-hour nap at 17:00 after heavy caffeine',
      ],
      correctIndex: 1,
      explanation: 'Holding the morning wake anchor with outdoor light builds clean sleep drive for tonight.',
    },
  },
  {
    id: 'wl_emotional_wellbeing',
    order: 6,
    title: 'Emotional Wellbeing & Regulation',
    shortTitle: 'Emotional Health',
    category: 'rest',
    summary: 'Affect labeling, cognitive reappraisal, urge-wave tolerance, and steady self-compassion.',
    whyItMatters: 'Observing spikes without automatic numbing restores conscious choice.',
    nonClinicalBoundaryNote: 'Educational self-regulation tools only — not therapy or clinical psychiatric care.',
    lessons: [
      {
        id: 'wl_l_06a',
        title: 'Name It to Tame It & Physiological Sigh',
        durationMinutes: 6,
        epistemicTag: 'established finding',
        summary: 'Putting neutral language on stress and lengthening the exhale shifts autonomic tone smoothly.',
        keyPrinciples: [
          'Say internally: "Notice tightness in shoulders — I am feeling overloaded right now."',
          'Run two double-inhale, long-exhale sighs before answering terse messages.',
        ],
        commonTrap: 'Treating first anxious thoughts as commands requiring instant action.',
        recallPrompt: 'How does affect labeling change emotional reactivity?',
        recallAnswer: 'Observing and naming an emotion moves processing from reactive alarm toward reflective awareness.',
      },
    ],
    exercise: {
      id: 'wl_e_06',
      prompt: 'A harsh critique hits your inbox and triggers instant defensiveness. What protects both clarity and dignity?',
      options: [
        'Reply within 30 seconds while heart rate is elevated to prove them wrong',
        'Pause, label the spike ("defensive tightness"), step away for 10 min, then draft a neutral response',
        'Ruminate silently for 3 hours without opening anything else',
      ],
      correctIndex: 1,
      explanation: 'Naming the physiological spike and creating a brief delay restores analytical clarity.',
    },
  },
  {
    id: 'wl_communication',
    order: 7,
    title: 'Communication & Expression',
    shortTitle: 'Communication',
    category: 'relationships',
    summary: 'Structured speaking, active listening, calm boundary scripts, and clear async writing.',
    whyItMatters: 'Clear communication resolves misalignment early and builds genuine trust.',
    nonClinicalBoundaryNote: 'General communication craft supporting clear, respectful expression.',
    lessons: [
      {
        id: 'wl_l_07a',
        title: 'BLUF Writing & PREP Speaking Structure',
        durationMinutes: 6,
        epistemicTag: 'practical framework',
        summary: 'Lead with the main point, give one reason, share one concrete example, and restate clearly.',
        keyPrinciples: [
          'Put ask + deadline at the very top of long emails or async updates.',
          'Paraphrase the other person’s point before presenting counter-arguments.',
        ],
        commonTrap: 'Burying your actual ask inside paragraph four of a chronological narrative.',
        recallPrompt: 'What does BLUF stand for in async work communication?',
        recallAnswer: 'Bottom Line Up Front — putting the core conclusion or request in sentence one.',
      },
    ],
    exercise: {
      id: 'wl_e_07',
      prompt: 'You need a teammate to review a short spec by Thursday 14:00. Clear opening line?',
      options: [
        'A 12-line backstory about last Tuesday ending with "let me know thoughts sometime"',
        '"Could you review Section 2 by Thu 14:00 so we lock scope? Here are the 2 open questions:"',
        '"Urgent!! Need this immediately thanks"',
      ],
      correctIndex: 1,
      explanation: 'Clear ask, specific scope, and explicit timestamp eliminate back-and-forth guessing.',
    },
  },
  {
    id: 'wl_career_craft',
    order: 9,
    title: 'Career, Deep Work & Craft',
    shortTitle: 'Career & Craft',
    category: 'deep-work',
    summary: 'Deliberate practice, proof-of-work portfolios, estimation hygiene, and peak-focus protection.',
    whyItMatters: 'Deep craft compounds professional autonomy, reliability, and earning leverage.',
    nonClinicalBoundaryNote: 'Evidence-backed craft & portfolio focus — no guaranteed promotion or income claims.',
    lessons: [
      {
        id: 'wl_l_09a',
        title: 'Deliberate Craft vs Busy Shallow Coordination',
        durationMinutes: 6,
        epistemicTag: 'practical framework',
        summary: 'Guarding 60–90 uninterrupted morning minutes compounds rare skill far more than 8 hours of chat reactivity.',
        keyPrinciples: [
          'Batch email/chat into explicit check windows rather than constant tabs.',
          'Define a single visible deliverable at the start of every focus block.',
        ],
        commonTrap: 'Feeling exhausted from constant message triage while shipping zero tangible artifacts.',
        recallPrompt: 'How do you measure a productive deep-work sprint cleanly?',
        recallAnswer: 'By one finished or measurably advanced tangible artifact, not hours spent online.',
      },
    ],
    exercise: {
      id: 'wl_e_09',
      prompt: 'You want to transition toward higher-skill technical or creative work within 6 months. Strongest weekly habit?',
      options: [
        'Spend 4h every Sunday rewriting bullet points on a resume with zero new artifacts',
        'Protect 4 morning blocks/week shipping concrete portfolio case studies + request honest peer critique',
        'Browse 50 job listings nightly without building samples',
      ],
      correctIndex: 1,
      explanation: 'Shipping verifiable artifacts plus structured critique compounds both real capability and visible proof.',
    },
  },
  {
    id: 'wl_money_ventures',
    order: 10,
    title: 'Money, Wealth Literacy & Ventures',
    shortTitle: 'Money & Ventures',
    category: 'systems',
    summary: 'Personal cash awareness, runway resilience, validation before overextension, and clean separation.',
    whyItMatters: 'Financial clarity reduces survival anxiety and converts skills into durable autonomy.',
    nonClinicalBoundaryNote: 'Educational financial literacy and tracking only — NOT licensed financial, tax, or investment advice.',
    lessons: [
      {
        id: 'wl_l_10a',
        title: 'Baseline Margin, Emergency Runway & Scope Boundaries',
        durationMinutes: 6,
        epistemicTag: 'practical framework',
        summary: 'Emergency months depend on actual essential burn rate and personal liquidity—not gross business revenue.',
        keyPrinciples: [
          'Track Cash vs Net Worth separately (debt/liabilities count in net worth).',
          'Keep Personal household accounts isolated from Business client deposits and tax reserves.',
        ],
        commonTrap: 'Treating incoming business revenue as disposable personal spending before taxes and expenses.',
        recallPrompt: 'Why must Business revenue never equal Personal take-home pay?',
        recallAnswer: 'Delivery costs, tools, taxes, and operating reserves must be subtracted before safe owner draws.',
      },
    ],
    exercise: {
      id: 'wl_e_10',
      prompt: 'Your freelance studio just collected a client retainer while you also want to launch two unrelated ideas this week. Soundest next step?',
      options: [
        'Spend the retainer personally and split focus equally across all 3 ventures',
        'Log retainer under Business scope, reserve tax/delivery buffer, keep 1–2 active focus, and validate next idea on paper',
        'Quit all client work immediately assuming passive revenue will cover rent month one',
      ],
      correctIndex: 1,
      explanation: 'Strict Personal/Business separation plus controlled WIP preserves cash stability and delivery trust.',
    },
  },
  {
    id: 'wl_knowledge_stem',
    order: 11,
    title: 'Knowledge, Logic & Critical Thinking',
    shortTitle: 'Logic & STEM',
    category: 'learning',
    summary: 'Base rates, scientific method, logical fallacies, and Feynman spaced retrieval.',
    whyItMatters: 'Clear reasoning prevents expensive blind spots and turns study into durable capability.',
    nonClinicalBoundaryNote: 'Conceptual & reasoning education built for active recall and clear judgment.',
    lessons: [
      {
        id: 'wl_l_11a',
        title: 'Feynman Gaps, Base Rates & Survivorship Bias',
        durationMinutes: 7,
        epistemicTag: 'established finding',
        summary: 'Highlighting feels fluent without proving memory; explaining simply reveals exact missing links.',
        keyPrinciples: [
          'Ask: "Which failed examples are invisible here?" (survivorship bias).',
          'Write a 4-sentence plain-English explanation without jargon before checking notes.',
        ],
        commonTrap: 'Copying success routines from extreme outliers while ignoring base failure rates.',
        recallPrompt: 'How do you spot survivorship bias in popular business or study stories?',
        recallAnswer: 'Notice whether you are only shown winners while the unsuccessful majority who tried the same tactic go uncounted.',
      },
    ],
    exercise: {
      id: 'wl_e_11',
      prompt: 'A viral post claims "90% of people who read 2h before dawn get rich." Which critical thinking flaw stands out first?',
      options: [
        'None — personal stories always prove causation',
        'Selection / survivorship bias plus missing comparison against people who woke early without succeeding',
        'Needs more exclamation marks',
      ],
      correctIndex: 1,
      explanation: 'Evaluating any success claim requires checking the uncounted baseline and confounding variables.',
    },
  },
  {
    id: 'wl_habits_systems',
    order: 13,
    title: 'Habits & Life Systems',
    shortTitle: 'Habits & Systems',
    category: 'systems',
    summary: 'Cue-routine-reward loops, Minimum/Standard/Stretch scaling, IF-THEN plans, and relapse recovery.',
    whyItMatters: 'Systems outlast fleeting motivation when energy dips.',
    nonClinicalBoundaryNote: 'Zero streak-shame framing — missed days signal friction to redesign, never moral failure.',
    lessons: [
      {
        id: 'wl_l_13a',
        title: 'Two-Day Recovery & Environment Friction',
        durationMinutes: 6,
        epistemicTag: 'established finding',
        summary: 'Missing once rarely alters habit trajectories; what breaks loops is all-or-nothing shame after a miss.',
        keyPrinciples: [
          'Use "Never miss twice" with a tiny 2-minute floor.',
          'Add steps before bad habits; remove steps before good ones.',
        ],
        commonTrap: 'Abandoning a whole routine on Wednesday because Tuesday slipped.',
        recallPrompt: 'What does a Minimum Viable version prevent?',
        recallAnswer: 'All-or-nothing abandonment on stressed or exhausted days.',
      },
    ],
    exercise: {
      id: 'wl_e_13',
      prompt: 'You broke a 12-day reading habit yesterday due to a late work emergency. Best response today?',
      options: [
        'Declare the streak ruined and drop reading for the month',
        'Run the 2-minute Minimum (read 1 crisp page after dinner) to restart continuity cleanly',
        'Read 3 hours tonight out of guilt to compensate',
      ],
      correctIndex: 1,
      explanation: 'A low-friction 2-minute restart protects continuity without creating burnout or shame.',
    },
  },
  {
    id: 'wl_values_purpose',
    order: 16,
    title: 'Values, Purpose & Character',
    shortTitle: 'Values & Character',
    category: 'joy',
    summary: 'Franklin virtues, quiet kindness deeds, and honest weekly course corrections.',
    whyItMatters: 'Direction without character creates hollow speed; values align daily effort with who you want to be.',
    nonClinicalBoundaryNote: 'Reflective character exploration supporting user autonomy — never ideological dogma.',
    lessons: [
      {
        id: 'wl_l_16a',
        title: 'Franklin One-Virtue-Per-Week Practice',
        durationMinutes: 6,
        epistemicTag: 'practical framework',
        summary: 'Concentrating attention on one concrete virtue per week makes abstract ideals actionable.',
        keyPrinciples: [
          'Pick one specific daily proof action for your focus virtue (e.g., Temperance, Sincerity, Order).',
          'Audit gently at dusk without harsh condemnation.',
        ],
        commonTrap: 'Listing 15 sweeping values in a journal yet changing zero Tuesday calendar blocks.',
        recallPrompt: 'Why focus deeply on one virtue each week rather than all 13 at maximum intensity?',
        recallAnswer: 'Single-theme practice focuses attention cleanly in real daily decisions without overwhelm.',
      },
    ],
    exercise: {
      id: 'wl_e_16',
      prompt: 'During Sunday review you realize all 55 weekly hours went into work metrics while family and health got zero margin. Best move?',
      options: [
        'Promise yourself you will fix balance only after hitting an arbitrary income target years away',
        'Protect 2 modest, concrete blocks for family + sleep gate right into Monday–Wednesday’s schedule',
        'Delete all ambition goals completely',
      ],
      correctIndex: 1,
      explanation: 'Embedding small concrete calendar protections turns stated values into real lived choices.',
    },
  },
];

export interface PlaybookScriptItem {
  id: string;
  title: string;
  category: string;
  situation: string;
  calmScript: string;
  avoidSaying: string;
  followUpTip: string;
}

export const PLAYBOOK_SCRIPTS: PlaybookScriptItem[] = [
  {
    id: 'pb-say-no-warmly',
    title: 'Decline a Request Warmly',
    category: 'Boundaries',
    situation: 'When your calendar or energy is full and saying yes would quietly build resentment.',
    calmScript:
      "Thank you for thinking of me for this. My plate is full this week, so I won't be able to take it on.",
    avoidSaying: 'Over-explaining or inventing fragile excuses that invite negotiation.',
    followUpTip: 'Offer a lighter alternative only if you genuinely want to.',
  },
  {
    id: 'pb-hard-conversation',
    title: 'Start a Tricky Conversation',
    category: 'Communication',
    situation: 'When something small has been bugging you for days and needs gentle honesty.',
    calmScript:
      'Hey, do you have ten quiet minutes? I care about how we work together and want to clear up one small thing early.',
    avoidSaying: 'Dropping criticism mid-rush or opening with "You always..."',
    followUpTip: 'Pair a neutral observation with your feeling and one concrete, doable request.',
  },
  {
    id: 'pb-unblock-procrastination',
    title: 'Break Through Starting Friction',
    category: 'Focus',
    situation: 'When a task keeps sliding forward because it feels vague or too big.',
    calmScript:
      'I am not finishing the whole project right now. I am only writing one rough paragraph for 12 minutes.',
    avoidSaying: 'Waiting until you feel fully motivated or ready to finish the whole thing.',
    followUpTip: 'Silence your phone in another room and give yourself permission to stop after 12 minutes.',
  },
  {
    id: 'pb-shutdown-ritual',
    title: 'End-of-Day Work Shutdown',
    category: 'Systems',
    situation: 'At the close of work so open loops stop humming through your evening.',
    calmScript: 'First brick tomorrow: [one 20-minute task]. Everything else is safely parked.',
    avoidSaying: 'Just one more quick email check at 22:00.',
    followUpTip: 'Tidy your desk surface for 60 seconds and close open tabs as a physical closing cue.',
  },
  {
    id: 'pb-overwhelm-triage',
    title: 'Calm an Overwhelmed Moment',
    category: 'Calm Mind',
    situation: 'When your chest feels tight, thoughts race, or everything feels urgent at once.',
    calmScript:
      'Not everything loud is urgent. I can handle the next single honest step and set the rest down for an hour.',
    avoidSaying: 'Trying to solve five problems simultaneously while heart rate is spiked.',
    followUpTip: 'Name 3 objects you see, feel both feet on the floor, and take 3 physiological sighs.',
  },
  {
    id: 'pb-self-compassion-after-slip',
    title: 'Reset Kindly After a Bad Day',
    category: 'Calm Mind',
    situation: 'After missing habits, breaking a boundary, or losing an afternoon.',
    calmScript: 'Yesterday was noisy, not permanent. My only job today is one small steady step.',
    avoidSaying: 'Declaring the week ruined and abandoning routines out of guilt.',
    followUpTip: 'Note one practical friction factor and choose a 2-minute comeback stone right away.',
  },
  {
    id: 'pb-warm-checkin',
    title: 'Reconnect With Someone You Miss',
    category: 'Relationships',
    situation: 'When it has been weeks since checking in on a friend or family member.',
    calmScript:
      'Hey! Just saw something that made me think of you and smiled. Hope your week has been gentle — no rush to reply.',
    avoidSaying: 'Long guilty apologies for being busy that put pressure on them to reassure you.',
    followUpTip: 'Short, zero-pressure sparks of warmth keep friendships alive across busy seasons.',
  },
  {
    id: 'pb-active-listening',
    title: 'Be a Calming Listener',
    category: 'Relationships',
    situation: 'When someone you care about is stressed or venting.',
    calmScript:
      'That sounds like a lot to carry. Right now, would it feel better to vent it out or brainstorm options together?',
    avoidSaying: 'Jumping in with quick fixes during the first 3 minutes while checking your phone.',
    followUpTip: 'Put your phone face down and briefly reflect back the feeling before asking how to help.',
  },
  {
    id: 'pb-admin-batch',
    title: 'Clear Dreaded Admin Paperwork',
    category: 'Money & Admin',
    situation: 'When emails, forms, appointments, or receipts pile up quietly.',
    calmScript:
      'Hi [Name], bubbling this back up gently whenever you have a moment. No rush — happy to adjust the timing if needed.',
    avoidSaying: 'Answering tiny errands mid-deep-work and losing 45 minutes of focus.',
    followUpTip: 'Handle the quickest 2-minute reply first inside a single 25-minute admin block.',
  },
  {
    id: 'pb-weekly-money-calm',
    title: '15-Minute Sunday Money Check',
    category: 'Money & Admin',
    situation: 'Once a week with tea or coffee so finances stay boring and calm.',
    calmScript:
      'Hi, I would like to cancel my subscription effective at the end of the current billing period. Please confirm by email.',
    avoidSaying: 'Avoiding account balances all month out of quiet anxiety.',
    followUpTip: 'Short weekly checks catch leaks early and turn avoidance into calm familiarity.',
  },
];

export const COGNITIVE_TRAPS = [
  {
    id: 'all_or_nothing',
    label: 'All-or-nothing',
    hint: 'What small 10% version still genuinely counted today?',
  },
  {
    id: 'should_rule',
    label: "Harsh 'should'",
    hint: "If you traded 'I should' for 'I choose' or 'It helps to', what shifts?",
  },
  {
    id: 'catastrophizing',
    label: 'Worst-case spiral',
    hint: 'What is the calmest, most likely next outcome this week?',
  },
  {
    id: 'discounting_good',
    label: 'Shrinking wins',
    hint: 'What proof from this week would a loyal friend point out?',
  },
  {
    id: 'mind_reading',
    label: 'Assuming judgment',
    hint: 'What is a kinder, equally plausible explanation for their silence?',
  },
  {
    id: 'emotional_proof',
    label: 'Feeling = fact',
    hint: 'Feelings are weather passing through—what is actually true right now?',
  },
];

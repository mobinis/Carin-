import { useState } from 'react';
import { BookOpen, Check, ChevronDown, ChevronUp, Plus, RotateCcw } from 'lucide-react';
import { WHOLE_LIFE_DOMAINS } from '../data/catalogs';
import { CairnThemeTokens } from '../theme/presets';
import { CairnAppState, SavedResource } from '../types/cairn';
import {
  CairnCard,
  CairnProgressTrack,
  CairnSelectChip,
  CairnTagBadge,
  CategoryIconTile,
} from '../components/CairnBrand';

export function LearnScreen({
  state,
  tokens,
  today,
  onCompleteLesson,
  onCompleteExercise,
  onReviewRecall,
  onAddResource,
  onCycleResourceStatus,
}: {
  state: CairnAppState;
  tokens: CairnThemeTokens;
  today: string;
  onCompleteLesson: (lessonId: string) => void;
  onCompleteExercise: (exerciseId: string) => void;
  onReviewRecall: (cardId: string, quality: 'again' | 'good') => void;
  onAddResource: (title: string, kind: SavedResource['kind'], topic: string, takeaway: string) => void;
  onCycleResourceStatus: (id: string) => void;
}) {
  const [section, setSection] = useState<'overview' | 'domains' | 'recall' | 'library'>('overview');
  const [expandedDomainId, setExpandedDomainId] = useState<string | null>(WHOLE_LIFE_DOMAINS[0].id);
  const [selectedOptions, setSelectedOptions] = useState<Record<string, number>>({});
  const [revealedCardId, setRevealedCardId] = useState<string | null>(null);
  const [resTitle, setResTitle] = useState('');
  const [resKind, setResKind] = useState<SavedResource['kind']>('Book');
  const [resTakeaway, setResTakeaway] = useState('');

  const isDark = state.settings.isDarkMode;
  const totalLessons = WHOLE_LIFE_DOMAINS.reduce((acc, d) => acc + d.lessons.length, 0);
  const dueCards = state.recallCards.filter((c) => c.nextDueDate <= today);
  const activeCard = dueCards[0] ?? state.recallCards[0];

  return (
    <div className="space-y-4">
      <div className="flex gap-1.5 overflow-x-auto pb-1">
        {(
          [
            ['overview', 'Overview'],
            ['domains', 'Domains'],
            ['recall', `Recall (${dueCards.length})`],
            ['library', 'Library'],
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
          <CairnCard tokens={tokens} className="space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="font-display text-base font-semibold">Whole-Life Curriculum</h2>
                <p style={{ color: tokens.text2 }} className="text-xs">
                  Practical frameworks with honest boundaries & active recall
                </p>
              </div>
              <CairnTagBadge
                text={`${state.completedLessonIds.length}/${totalLessons} lessons`}
                tokens={tokens}
                tone="ember"
              />
            </div>
            <CairnProgressTrack
              percent={Math.round((state.completedLessonIds.length / Math.max(1, totalLessons)) * 100)}
              tokens={tokens}
            />
          </CairnCard>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {WHOLE_LIFE_DOMAINS.map((domain) => {
              const doneLessons = domain.lessons.filter((l) => state.completedLessonIds.includes(l.id)).length;
              return (
                <CairnCard
                  key={domain.id}
                  tokens={tokens}
                  onClick={() => {
                    setExpandedDomainId(domain.id);
                    setSection('domains');
                  }}
                >
                  <div className="flex items-start gap-3">
                    <CategoryIconTile category={domain.category} isDark={isDark} />
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-sm font-semibold truncate">{domain.shortTitle}</span>
                        <span className="font-mono-num text-[11px]" style={{ color: tokens.text2 }}>
                          {doneLessons}/{domain.lessons.length}
                        </span>
                      </div>
                      <p style={{ color: tokens.text2 }} className="text-xs line-clamp-2 mt-1">
                        {domain.summary}
                      </p>
                    </div>
                  </div>
                </CairnCard>
              );
            })}
          </div>
        </div>
      )}

      {section === 'domains' && (
        <div className="space-y-3">
          {WHOLE_LIFE_DOMAINS.map((domain) => {
            const expanded = expandedDomainId === domain.id;
            const chosenIdx = selectedOptions[domain.exercise.id];
            const isCorrect = chosenIdx === domain.exercise.correctIndex;
            const exerciseDone = state.completedExerciseIds.includes(domain.exercise.id);

            return (
              <CairnCard key={domain.id} tokens={tokens} className="space-y-3">
                <button
                  type="button"
                  onClick={() => setExpandedDomainId(expanded ? null : domain.id)}
                  className="w-full flex items-center gap-3 text-left cursor-pointer"
                >
                  <CategoryIconTile category={domain.category} isDark={isDark} />
                  <div className="flex-1 min-w-0">
                    <div className="text-sm font-semibold">{domain.title}</div>
                    <div style={{ color: tokens.text2 }} className="text-xs truncate">
                      {domain.summary}
                    </div>
                  </div>
                  {expanded ? <ChevronUp size={17} /> : <ChevronDown size={17} />}
                </button>

                {expanded && (
                  <div className="space-y-4 pt-2 border-t" style={{ borderColor: tokens.line }}>
                    <div
                      style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
                      className="rounded-[12px] border p-3 text-xs space-y-1"
                    >
                      <div className="font-semibold">Why it matters</div>
                      <p style={{ color: tokens.text2 }}>{domain.whyItMatters}</p>
                      <p style={{ color: tokens.text3 }} className="italic pt-0.5">
                        {domain.nonClinicalBoundaryNote}
                      </p>
                    </div>

                    {domain.lessons.map((lesson) => {
                      const done = state.completedLessonIds.includes(lesson.id);
                      return (
                        <div
                          key={lesson.id}
                          style={{ backgroundColor: tokens.surface, borderColor: tokens.line }}
                          className="rounded-[12px] border p-3.5 space-y-2.5"
                        >
                          <div className="flex items-start justify-between gap-2">
                            <div>
                              <CairnTagBadge text={`${lesson.epistemicTag} · ${lesson.durationMinutes}m`} tokens={tokens} />
                              <h4 className="font-display text-base font-semibold mt-1.5">{lesson.title}</h4>
                            </div>
                            <button
                              type="button"
                              onClick={() => onCompleteLesson(lesson.id)}
                              style={{
                                backgroundColor: done ? tokens.okSoft : tokens.emberSoft,
                                color: done ? tokens.ok : tokens.emberText,
                                borderColor: done ? tokens.ok + '55' : tokens.ember + '55',
                              }}
                              className="px-3 py-1.5 rounded-[8px] border text-xs font-semibold inline-flex items-center gap-1 shrink-0 cursor-pointer"
                            >
                              <Check size={13} />
                              {done ? 'Completed' : 'Mark Read'}
                            </button>
                          </div>
                          <p style={{ color: tokens.text2 }} className="text-xs leading-relaxed">
                            {lesson.summary}
                          </p>
                          <ul className="space-y-1 text-xs list-disc pl-4" style={{ color: tokens.text }}>
                            {lesson.keyPrinciples.map((p) => (
                              <li key={p}>{p}</li>
                            ))}
                          </ul>
                          <div style={{ color: tokens.warn }} className="text-xs">
                            <strong>Common trap:</strong> {lesson.commonTrap}
                          </div>
                        </div>
                      );
                    })}

                    {/* Practice Check */}
                    <div
                      style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
                      className="rounded-[12px] border p-3.5 space-y-2.5"
                    >
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold">Practice Check</span>
                        {exerciseDone && <CairnTagBadge text="Verified" tokens={tokens} tone="ok" />}
                      </div>
                      <p className="text-xs font-medium leading-relaxed">{domain.exercise.prompt}</p>
                      <div className="space-y-1.5">
                        {domain.exercise.options.map((opt, idx) => {
                          const selected = chosenIdx === idx;
                          return (
                            <button
                              key={opt}
                              type="button"
                              onClick={() => {
                                setSelectedOptions((prev) => ({ ...prev, [domain.exercise.id]: idx }));
                                if (idx === domain.exercise.correctIndex) {
                                  onCompleteExercise(domain.exercise.id);
                                }
                              }}
                              style={{
                                backgroundColor: selected
                                  ? isCorrect
                                    ? tokens.okSoft
                                    : tokens.dangerSoft
                                  : tokens.surface,
                                borderColor: selected
                                  ? isCorrect
                                    ? tokens.ok
                                    : tokens.danger
                                  : tokens.line,
                              }}
                              className="w-full text-left p-2.5 rounded-[10px] border text-xs cursor-pointer"
                            >
                              {opt}
                            </button>
                          );
                        })}
                      </div>
                      {chosenIdx !== undefined && (
                        <p
                          style={{ color: isCorrect ? tokens.ok : tokens.danger }}
                          className="text-xs font-medium pt-1"
                        >
                          {isCorrect ? `Correct — ${domain.exercise.explanation}` : 'Not quite — try the option that protects steady progress.'}
                        </p>
                      )}
                    </div>
                  </div>
                )}
              </CairnCard>
            );
          })}
        </div>
      )}

      {section === 'recall' && (
        <CairnCard tokens={tokens} className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="font-display text-base font-semibold">Active Recall Queue</h2>
              <p style={{ color: tokens.text2 }} className="text-xs">
                {dueCards.length} card{dueCards.length === 1 ? '' : 's'} due today · SM-2 spaced intervals
              </p>
            </div>
            <CairnTagBadge text={`${state.recallCards.length} total`} tokens={tokens} />
          </div>

          {activeCard && (
            <div
              style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
              className="rounded-[14px] border p-4 space-y-3"
            >
              <div className="flex items-center justify-between">
                <CairnTagBadge text={activeCard.domainTitle} tokens={tokens} tone="ember" />
                <span className="font-mono-num text-[11px]" style={{ color: tokens.text3 }}>
                  Interval: {activeCard.intervalDays}d
                </span>
              </div>
              <p className="font-display text-base font-semibold leading-snug">{activeCard.prompt}</p>

              {revealedCardId === activeCard.id ? (
                <div className="space-y-3 pt-2 border-t" style={{ borderColor: tokens.line }}>
                  <p style={{ color: tokens.text2 }} className="text-sm leading-relaxed">
                    {activeCard.answer}
                  </p>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        setRevealedCardId(null);
                        onReviewRecall(activeCard.id, 'again');
                      }}
                      style={{ backgroundColor: tokens.surface, borderColor: tokens.line, color: tokens.text }}
                      className="flex-1 py-2 rounded-[10px] border text-xs font-semibold inline-flex items-center justify-center gap-1 cursor-pointer"
                    >
                      <RotateCcw size={13} /> Review Again (1d)
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setRevealedCardId(null);
                        onReviewRecall(activeCard.id, 'good');
                      }}
                      style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                      className="flex-1 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center justify-center gap-1 cursor-pointer"
                    >
                      <Check size={13} /> Recalled (+15 XP)
                    </button>
                  </div>
                </div>
              ) : (
                <button
                  type="button"
                  onClick={() => setRevealedCardId(activeCard.id)}
                  style={{ backgroundColor: tokens.primary, color: tokens.onPrimary }}
                  className="w-full py-2.5 rounded-[10px] text-xs font-semibold cursor-pointer"
                >
                  Show Answer
                </button>
              )}
            </div>
          )}
        </CairnCard>
      )}

      {section === 'library' && (
        <div className="space-y-4">
          <CairnCard tokens={tokens} className="space-y-3">
            <h2 className="font-display text-base font-semibold">Save to Library</h2>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!resTitle.trim()) return;
                onAddResource(resTitle, resKind, 'Whole Life', resTakeaway);
                setResTitle('');
                setResTakeaway('');
              }}
              className="space-y-2.5"
            >
              <div className="flex gap-2">
                <input
                  type="text"
                  value={resTitle}
                  onChange={(e) => setResTitle(e.target.value)}
                  placeholder="Book, course, or guide title…"
                  style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                  className="flex-1 rounded-[10px] border px-3 py-2 text-sm"
                />
                <select
                  value={resKind}
                  onChange={(e) => setResKind(e.target.value as SavedResource['kind'])}
                  style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                  className="rounded-[10px] border px-2.5 py-2 text-xs"
                >
                  <option value="Book">Book</option>
                  <option value="Course">Course</option>
                  <option value="Guide">Guide</option>
                  <option value="Practice">Practice</option>
                </select>
              </div>
              <input
                type="text"
                value={resTakeaway}
                onChange={(e) => setResTakeaway(e.target.value)}
                placeholder="Key takeaway or why you saved it…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="w-full rounded-[10px] border px-3 py-2 text-sm"
              />
              <button
                type="submit"
                style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                className="px-4 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
              >
                <Plus size={14} /> Add Resource
              </button>
            </form>
          </CairnCard>

          <div className="space-y-2.5">
            {state.resources.map((r) => (
              <CairnCard key={r.id} tokens={tokens}>
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-start gap-3 min-w-0">
                    <CategoryIconTile category="learning" isDark={isDark} size="sm" />
                    <div className="min-w-0">
                      <div className="text-sm font-semibold">{r.title}</div>
                      <div style={{ color: tokens.text2 }} className="text-xs mt-0.5">
                        {r.kind} · {r.topic}
                      </div>
                      {r.keyTakeaway && (
                        <p style={{ color: tokens.text2 }} className="text-xs mt-1.5 leading-relaxed">
                          {r.keyTakeaway}
                        </p>
                      )}
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => onCycleResourceStatus(r.id)}
                    style={{
                      backgroundColor: r.status === 'completed' ? tokens.okSoft : tokens.surfaceSunken,
                      borderColor: r.status === 'completed' ? tokens.ok + '55' : tokens.line,
                      color: r.status === 'completed' ? tokens.ok : tokens.text2,
                    }}
                    className="px-2.5 py-1 rounded-md border text-[11px] font-semibold capitalize shrink-0 cursor-pointer"
                  >
                    <BookOpen size={11} className="inline mr-1" />
                    {r.status}
                  </button>
                </div>
              </CairnCard>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

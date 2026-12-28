import { useState } from 'react';
import { Archive, BookMarked, Eye, EyeOff, FileText, Inbox, Plus } from 'lucide-react';
import { PLAYBOOK_SCRIPTS } from '../data/catalogs';
import { CairnThemeTokens, CategoryKey } from '../theme/presets';
import { CairnAppState, JournalEntry } from '../types/cairn';
import {
  CairnCard,
  CairnSelectChip,
  CairnTagBadge,
  CategoryIconTile,
} from '../components/CairnBrand';

export function VaultScreen({
  state,
  tokens,
  onAddInbox,
  onTriageInbox,
  onAddNote,
  onAddJournal,
  onToggleJournalVeil,
}: {
  state: CairnAppState;
  tokens: CairnThemeTokens;
  onAddInbox: (text: string) => void;
  onTriageInbox: (id: string, target: 'task' | 'note' | 'resource' | 'archive') => void;
  onAddNote: (title: string, category: CategoryKey, summary: string, teachBack: string) => void;
  onAddJournal: (mood: JournalEntry['mood'], text: string, gratitude: string) => void;
  onToggleJournalVeil: () => void;
}) {
  const [section, setSection] = useState<'overview' | 'inbox' | 'notes' | 'playbooks' | 'journal'>('overview');
  const [inboxText, setInboxText] = useState('');
  const [noteTitle, setNoteTitle] = useState('');
  const [noteSummary, setNoteSummary] = useState('');
  const [noteTeachBack, setNoteTeachBack] = useState('');
  const [journalMood, setJournalMood] = useState<JournalEntry['mood']>(4);
  const [journalText, setJournalText] = useState('');
  const [journalGratitude, setJournalGratitude] = useState('');

  const isDark = state.settings.isDarkMode;
  const openInbox = state.inbox.filter((i) => i.status === 'inbox');

  return (
    <div className="space-y-4">
      <div className="flex gap-1.5 overflow-x-auto pb-1">
        {(
          [
            ['overview', 'Overview'],
            ['inbox', `Inbox (${openInbox.length})`],
            ['notes', 'Fieldbook'],
            ['playbooks', 'Playbooks'],
            ['journal', 'Journal'],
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
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <CairnCard tokens={tokens} onClick={() => setSection('inbox')}>
            <div className="flex items-center gap-3">
              <CategoryIconTile category="systems" isDark={isDark} />
              <div className="flex-1">
                <div className="text-sm font-semibold">Quick Capture Inbox</div>
                <div style={{ color: tokens.text2 }} className="text-xs">
                  {openInbox.length} open item{openInbox.length === 1 ? '' : 's'} awaiting triage
                </div>
              </div>
              <Inbox size={16} style={{ color: tokens.emberText }} />
            </div>
          </CairnCard>

          <CairnCard tokens={tokens} onClick={() => setSection('notes')}>
            <div className="flex items-center gap-3">
              <CategoryIconTile category="learning" isDark={isDark} />
              <div className="flex-1">
                <div className="text-sm font-semibold">Fieldbook Notes</div>
                <div style={{ color: tokens.text2 }} className="text-xs">
                  {state.notes.length} note{state.notes.length === 1 ? '' : 's'} & Feynman summaries
                </div>
              </div>
              <FileText size={16} style={{ color: tokens.emberText }} />
            </div>
          </CairnCard>

          <CairnCard tokens={tokens} onClick={() => setSection('playbooks')}>
            <div className="flex items-center gap-3">
              <CategoryIconTile category="relationships" isDark={isDark} />
              <div className="flex-1">
                <div className="text-sm font-semibold">Calm Playbooks</div>
                <div style={{ color: tokens.text2 }} className="text-xs">
                  {PLAYBOOK_SCRIPTS.length} real-life boundary & repair scripts
                </div>
              </div>
              <BookMarked size={16} style={{ color: tokens.emberText }} />
            </div>
          </CairnCard>

          <CairnCard tokens={tokens} onClick={() => setSection('journal')}>
            <div className="flex items-center gap-3">
              <CategoryIconTile category="rest" isDark={isDark} />
              <div className="flex-1">
                <div className="text-sm font-semibold">Private Journal</div>
                <div style={{ color: tokens.text2 }} className="text-xs">
                  {state.journalEntries.length} local reflection{state.journalEntries.length === 1 ? '' : 's'}
                </div>
              </div>
              <CairnTagBadge
                text={state.settings.journalPrivacyVeil ? 'Veiled' : 'Local-first'}
                tokens={tokens}
              />
            </div>
          </CairnCard>
        </div>
      )}

      {section === 'inbox' && (
        <div className="space-y-4">
          <CairnCard tokens={tokens} className="space-y-2.5">
            <h2 className="font-display text-base font-semibold">Park an Open Loop</h2>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!inboxText.trim()) return;
                onAddInbox(inboxText);
                setInboxText('');
              }}
              className="flex gap-2"
            >
              <input
                type="text"
                value={inboxText}
                onChange={(e) => setInboxText(e.target.value)}
                placeholder="Capture a thought, errand, or idea…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="flex-1 rounded-[10px] border px-3 py-2 text-sm"
              />
              <button
                type="submit"
                style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                className="px-4 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
              >
                <Plus size={14} /> Park
              </button>
            </form>
          </CairnCard>

          <div className="space-y-2.5">
            {openInbox.length === 0 ? (
              <CairnCard tokens={tokens}>
                <p style={{ color: tokens.text2 }} className="text-xs text-center py-4">
                  Inbox clear. Your mind can rest.
                </p>
              </CairnCard>
            ) : (
              openInbox.map((item) => (
                <CairnCard key={item.id} tokens={tokens} className="space-y-2.5">
                  <div className="flex items-start justify-between gap-2">
                    <p className="text-sm font-medium">{item.text}</p>
                    <span className="font-mono-num text-[11px]" style={{ color: tokens.text3 }}>
                      {item.createdAt}
                    </span>
                  </div>
                  <div className="flex flex-wrap gap-1.5">
                    <button
                      type="button"
                      onClick={() => onTriageInbox(item.id, 'task')}
                      style={{ backgroundColor: tokens.emberSoft, color: tokens.emberText, borderColor: tokens.ember + '44' }}
                      className="px-2.5 py-1 rounded-md border text-xs font-semibold cursor-pointer"
                    >
                      → Today Task
                    </button>
                    <button
                      type="button"
                      onClick={() => onTriageInbox(item.id, 'note')}
                      style={{ backgroundColor: tokens.surfaceSunken, color: tokens.text, borderColor: tokens.line }}
                      className="px-2.5 py-1 rounded-md border text-xs font-medium cursor-pointer"
                    >
                      → Fieldbook Note
                    </button>
                    <button
                      type="button"
                      onClick={() => onTriageInbox(item.id, 'resource')}
                      style={{ backgroundColor: tokens.surfaceSunken, color: tokens.text, borderColor: tokens.line }}
                      className="px-2.5 py-1 rounded-md border text-xs font-medium cursor-pointer"
                    >
                      → Library
                    </button>
                    <button
                      type="button"
                      onClick={() => onTriageInbox(item.id, 'archive')}
                      style={{ color: tokens.text3 }}
                      className="px-2.5 py-1 rounded-md text-xs inline-flex items-center gap-1 cursor-pointer ml-auto"
                    >
                      <Archive size={12} /> Archive
                    </button>
                  </div>
                </CairnCard>
              ))
            )}
          </div>
        </div>
      )}

      {section === 'notes' && (
        <div className="space-y-4">
          <CairnCard tokens={tokens} className="space-y-2.5">
            <h2 className="font-display text-base font-semibold">Add Fieldbook Note</h2>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!noteTitle.trim()) return;
                onAddNote(noteTitle, 'learning', noteSummary, noteTeachBack);
                setNoteTitle('');
                setNoteSummary('');
                setNoteTeachBack('');
              }}
              className="space-y-2"
            >
              <input
                type="text"
                value={noteTitle}
                onChange={(e) => setNoteTitle(e.target.value)}
                placeholder="Concept or insight title…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="w-full rounded-[10px] border px-3 py-2 text-sm"
              />
              <input
                type="text"
                value={noteSummary}
                onChange={(e) => setNoteSummary(e.target.value)}
                placeholder="Core summary…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="w-full rounded-[10px] border px-3 py-2 text-sm"
              />
              <textarea
                rows={2}
                value={noteTeachBack}
                onChange={(e) => setNoteTeachBack(e.target.value)}
                placeholder="Feynman teach-back in plain words…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="w-full rounded-[10px] border px-3 py-2 text-sm"
              />
              <button
                type="submit"
                style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                className="px-4 py-2 rounded-[10px] text-xs font-semibold cursor-pointer"
              >
                Save Note (+20 XP)
              </button>
            </form>
          </CairnCard>

          <div className="space-y-2.5">
            {state.notes.map((note) => (
              <CairnCard key={note.id} tokens={tokens} className="space-y-1.5">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <CategoryIconTile category={note.category} isDark={isDark} size="sm" />
                    <h3 className="text-sm font-semibold">{note.title}</h3>
                  </div>
                  <span className="font-mono-num text-[11px]" style={{ color: tokens.text3 }}>
                    {note.createdAt}
                  </span>
                </div>
                <p style={{ color: tokens.text2 }} className="text-xs">
                  {note.summary}
                </p>
                {note.teachBackNote && (
                  <div
                    style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line }}
                    className="rounded-[10px] border p-2.5 text-xs"
                  >
                    <strong>Teach-back:</strong> {note.teachBackNote}
                  </div>
                )}
              </CairnCard>
            ))}
          </div>
        </div>
      )}

      {section === 'playbooks' && (
        <div className="space-y-3">
          {PLAYBOOK_SCRIPTS.map((pb) => (
            <CairnCard key={pb.id} tokens={tokens} className="space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <h3 className="font-display text-base font-semibold">{pb.title}</h3>
                <CairnTagBadge text={pb.category} tokens={tokens} tone="ember" />
              </div>
              <p style={{ color: tokens.text2 }} className="text-xs">
                <strong>Situation:</strong> {pb.situation}
              </p>
              <div
                style={{ backgroundColor: tokens.okSoft, borderColor: tokens.ok + '44', color: tokens.text }}
                className="rounded-[12px] border p-3 text-xs leading-relaxed"
              >
                <div className="font-semibold mb-1" style={{ color: tokens.ok }}>
                  Calm Script
                </div>
                {pb.calmScript}
              </div>
              <p style={{ color: tokens.text2 }} className="text-xs">
                <strong>Avoid:</strong> {pb.avoidSaying}
              </p>
              <p style={{ color: tokens.text3 }} className="text-xs">
                <strong>Tip:</strong> {pb.followUpTip}
              </p>
            </CairnCard>
          ))}
        </div>
      )}

      {section === 'journal' && (
        <div className="space-y-4">
          <div
            style={{ backgroundColor: tokens.surfaceRaised, borderColor: tokens.line }}
            className="rounded-[16px] border overflow-hidden"
          >
            <div className="relative h-32 overflow-hidden">
              <img
                src="/images/cairn_desk_journal.jpg"
                alt="Desk journal"
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/30 to-transparent" />
              <div className="absolute bottom-3 left-4 right-4 flex items-end justify-between text-white">
                <div>
                  <div className="text-[11px] uppercase tracking-wider opacity-85">Private local storage</div>
                  <h2 className="font-display text-lg font-semibold">Reflect & Journal</h2>
                </div>
                <button
                  type="button"
                  onClick={onToggleJournalVeil}
                  className="px-3 py-1.5 rounded-[8px] bg-black/50 text-xs font-medium inline-flex items-center gap-1.5 cursor-pointer"
                >
                  {state.settings.journalPrivacyVeil ? <Eye size={13} /> : <EyeOff size={13} />}
                  {state.settings.journalPrivacyVeil ? 'Reveal Entries' : 'Privacy Veil'}
                </button>
              </div>
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!journalText.trim()) return;
                onAddJournal(journalMood, journalText, journalGratitude);
                setJournalText('');
                setJournalGratitude('');
              }}
              className="p-4 space-y-3"
            >
              <div className="flex items-center gap-2">
                <span style={{ color: tokens.text2 }} className="text-xs font-medium">
                  Mood:
                </span>
                {([1, 2, 3, 4, 5] as const).map((m) => (
                  <button
                    key={m}
                    type="button"
                    onClick={() => setJournalMood(m)}
                    style={{
                      backgroundColor: journalMood === m ? tokens.emberSoft : tokens.surfaceSunken,
                      borderColor: journalMood === m ? tokens.ember : tokens.line,
                      color: journalMood === m ? tokens.emberText : tokens.text2,
                    }}
                    className="w-8 h-8 rounded-lg border text-xs font-semibold cursor-pointer"
                  >
                    {m}
                  </button>
                ))}
              </div>
              <textarea
                rows={3}
                value={journalText}
                onChange={(e) => setJournalText(e.target.value)}
                placeholder="Write honestly—stored only on this device…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="w-full rounded-[10px] border px-3 py-2 text-sm"
              />
              <input
                type="text"
                value={journalGratitude}
                onChange={(e) => setJournalGratitude(e.target.value)}
                placeholder="Gratitude notes (comma separated)…"
                style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                className="w-full rounded-[10px] border px-3 py-2 text-sm"
              />
              <button
                type="submit"
                style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                className="px-4 py-2 rounded-[10px] text-xs font-semibold cursor-pointer"
              >
                Save Reflection (+20 XP)
              </button>
            </form>
          </div>

          <div className="space-y-2.5">
            {state.journalEntries.map((entry) => (
              <CairnCard key={entry.id} tokens={tokens} className="space-y-2">
                <div className="flex items-center justify-between">
                  <CairnTagBadge text={`Mood ${entry.mood}/5`} tokens={tokens} tone="ember" />
                  <span className="font-mono-num text-[11px]" style={{ color: tokens.text3 }}>
                    {entry.dateStr}
                  </span>
                </div>
                <p
                  className={`text-sm leading-relaxed transition-all ${
                    state.settings.journalPrivacyVeil ? 'blur-sm select-none' : ''
                  }`}
                >
                  {entry.text}
                </p>
                {entry.gratitude.length > 0 && !state.settings.journalPrivacyVeil && (
                  <div className="flex flex-wrap gap-1.5">
                    {entry.gratitude.map((g) => (
                      <CairnTagBadge key={g} text={`✦ ${g}`} tokens={tokens} tone="ok" />
                    ))}
                  </div>
                )}
              </CairnCard>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

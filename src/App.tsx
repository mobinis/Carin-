import { useState } from 'react';
import { SanctuaryBottomBar, SanctuaryHeaderBar } from './components/AppShell';
import {
  BreathPacerModal,
  GlobalSearchModal,
  PocketWinsModal,
  QuickAddModal,
  ThoughtReframeModal,
} from './components/Modals';
import { LearnScreen } from './screens/LearnScreen';
import { PlanScreen } from './screens/PlanScreen';
import { TodayScreen } from './screens/TodayScreen';
import { VaultScreen } from './screens/VaultScreen';
import { YouScreen } from './screens/YouScreen';
import { useCairnStore } from './state/useCairnStore';
import { PrimaryRoute } from './types/cairn';

export function App() {
  const store = useCairnStore();
  const { state, tokens, today, toast, progression, livingCairnStones, sdtPulse } = store;

  const [route, setRoute] = useState<PrimaryRoute>('today');
  const [youInitialSection, setYouInitialSection] = useState<'overview' | 'appearance' | 'backup'>('overview');
  const [quickAddOpen, setQuickAddOpen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const [breathOpen, setBreathOpen] = useState(false);
  const [reframeOpen, setReframeOpen] = useState(false);
  const [winsOpen, setWinsOpen] = useState(false);

  return (
    <div
      style={{ backgroundColor: tokens.bg, color: tokens.text }}
      className="min-h-screen flex flex-col transition-colors duration-200"
    >
      <SanctuaryHeaderBar
        route={route}
        tokens={tokens}
        isDark={state.settings.isDarkMode}
        lowEnergyMode={state.settings.lowEnergyMode}
        remindersCount={state.remindersCount}
        onToggleLowEnergy={store.toggleLowEnergyMode}
        onToggleTheme={store.toggleTheme}
        onOpenSearch={() => setSearchOpen(true)}
        onOpenBreathPacer={() => setBreathOpen(true)}
        onOpenPocketWins={() => setWinsOpen(true)}
        onOpenThoughtReframe={() => setReframeOpen(true)}
        onOpenBackupTab={() => {
          setYouInitialSection('backup');
          setRoute('you');
        }}
        onSelectRoute={(next) => {
          setYouInitialSection('overview');
          setRoute(next);
        }}
      />

      <main className="flex-1 w-full max-w-[900px] mx-auto px-3 sm:px-4 pt-4 pb-28">
        {route === 'today' && (
          <TodayScreen
            state={state}
            tokens={tokens}
            today={today}
            stones={livingCairnStones}
            sdtPulse={sdtPulse}
            progression={progression}
            onSetWeather={store.setWeather}
            onToggleHabit={store.toggleHabitToday}
            onStartBlock={store.startTimeBlock}
            onPauseBlock={store.pauseTimeBlock}
            onCompleteBlock={store.completeTimeBlock}
            onToggleTask={store.toggleTask}
            onNavigate={setRoute}
            onOpenBreathPacer={() => setBreathOpen(true)}
            onOpenThoughtReframe={() => setReframeOpen(true)}
          />
        )}

        {route === 'plan' && (
          <PlanScreen
            state={state}
            tokens={tokens}
            today={today}
            onToggleTask={store.toggleTask}
            onAddTask={store.addTask}
            onAddGoal={store.addGoal}
            onUpdateGoalProgress={store.updateGoalProgress}
            onAddTimeBlock={store.addTimeBlock}
            onStartBlock={store.startTimeBlock}
            onCompleteBlock={store.completeTimeBlock}
            onDeleteBlock={store.deleteTimeBlock}
          />
        )}

        {route === 'learn' && (
          <LearnScreen
            state={state}
            tokens={tokens}
            today={today}
            onCompleteLesson={store.completeLesson}
            onCompleteExercise={store.completeExercise}
            onReviewRecall={store.reviewRecallCard}
            onAddResource={store.addResource}
            onCycleResourceStatus={store.cycleResourceStatus}
          />
        )}

        {route === 'vault' && (
          <VaultScreen
            state={state}
            tokens={tokens}
            onAddInbox={store.addInboxCapture}
            onTriageInbox={store.triageInboxItem}
            onAddNote={store.addFieldbookNote}
            onAddJournal={store.addJournalEntry}
            onToggleJournalVeil={store.toggleJournalVeil}
          />
        )}

        {route === 'you' && (
          <YouScreen
            key={youInitialSection}
            state={state}
            tokens={tokens}
            progression={progression}
            initialSection={youInitialSection}
            onSetUserName={store.setUserName}
            onSetThemePreset={store.setThemePreset}
            onSetFontPreset={store.setFontPreset}
            onToggleTheme={store.toggleTheme}
            onToggleLowEnergy={store.toggleLowEnergyMode}
            onExportBackup={store.exportBackupJson}
            onImportBackup={store.importBackupJson}
            onResetStarter={store.resetToStarter}
          />
        )}
      </main>

      <SanctuaryBottomBar
        route={route}
        tokens={tokens}
        isDark={state.settings.isDarkMode}
        onSelectRoute={(next) => {
          setYouInitialSection('overview');
          setRoute(next);
        }}
        onOpenQuickAdd={() => setQuickAddOpen(true)}
      />

      {toast && (
        <div
          style={{
            backgroundColor: tokens.primary,
            color: tokens.onPrimary,
          }}
          className="fixed bottom-20 left-1/2 -translate-x-1/2 z-40 px-4 py-2 rounded-full text-xs font-semibold shadow-lg pointer-events-none whitespace-nowrap"
        >
          {toast}
        </div>
      )}

      {quickAddOpen && (
        <QuickAddModal
          tokens={tokens}
          onClose={() => setQuickAddOpen(false)}
          onAddTask={store.addTask}
          onAddTimeBlock={store.addTimeBlock}
          onAddHabit={store.addHabit}
          onAddInbox={store.addInboxCapture}
          onAddJournal={store.addJournalEntry}
        />
      )}

      {searchOpen && (
        <GlobalSearchModal
          state={state}
          tokens={tokens}
          isDark={state.settings.isDarkMode}
          onClose={() => setSearchOpen(false)}
          onNavigate={setRoute}
        />
      )}

      {breathOpen && (
        <BreathPacerModal tokens={tokens} onClose={() => setBreathOpen(false)} />
      )}

      {reframeOpen && (
        <ThoughtReframeModal
          tokens={tokens}
          onClose={() => setReframeOpen(false)}
          onSave={store.addThoughtReframe}
        />
      )}

      {winsOpen && (
        <PocketWinsModal
          state={state}
          tokens={tokens}
          onClose={() => setWinsOpen(false)}
          onAddWin={store.addPocketWin}
        />
      )}
    </div>
  );
}

export default App;

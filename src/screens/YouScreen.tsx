import { useState } from 'react';
import { Download, RotateCcw, Shield, Upload } from 'lucide-react';
import { FONT_PRESETS, FontPresetId, THEME_PRESETS, ThemePresetId } from '../theme/presets';
import { CairnAppState } from '../types/cairn';
import {
  CairnCard,
  CairnProgressTrack,
  CairnSelectChip,
  CairnTagBadge,
} from '../components/CairnBrand';
import { CairnThemeTokens } from '../theme/presets';

export function YouScreen({
  state,
  tokens,
  progression,
  initialSection = 'overview',
  onSetUserName,
  onSetThemePreset,
  onSetFontPreset,
  onToggleTheme,
  onToggleLowEnergy,
  onExportBackup,
  onImportBackup,
  onResetStarter,
}: {
  state: CairnAppState;
  tokens: CairnThemeTokens;
  progression: { xp: number; coins: number; level: number; progressPercent: number; nextLevelXp: number };
  initialSection?: 'overview' | 'appearance' | 'backup';
  onSetUserName: (name: string) => void;
  onSetThemePreset: (preset: ThemePresetId) => void;
  onSetFontPreset: (font: FontPresetId) => void;
  onToggleTheme: () => void;
  onToggleLowEnergy: () => void;
  onExportBackup: () => void;
  onImportBackup: (json: string) => boolean;
  onResetStarter: () => void;
}) {
  const [section, setSection] = useState<'overview' | 'appearance' | 'backup'>(initialSection);
  const [importText, setImportText] = useState('');

  return (
    <div className="space-y-4">
      <div className="flex gap-1.5 overflow-x-auto pb-1">
        {(
          [
            ['overview', 'Profile & Balance'],
            ['appearance', 'Appearance'],
            ['backup', 'Backup & Reset'],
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
          <div
            style={{ backgroundColor: tokens.surfaceRaised, borderColor: tokens.line }}
            className="rounded-[16px] border overflow-hidden"
          >
            <div className="relative h-32 overflow-hidden">
              <img
                src="/images/cairn_self_love_garden.jpg"
                alt="Sanctuary garden"
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/30 to-transparent" />
              <div className="absolute bottom-3 left-4 right-4 text-white flex items-end justify-between">
                <div>
                  <div className="text-xs opacity-85">Level {progression.level} Sanctuary</div>
                  <h2 className="font-display text-xl font-semibold">{state.settings.userName}</h2>
                </div>
                <CairnTagBadge text={`${progression.xp} XP · ${progression.coins} coins`} tokens={tokens} tone="ember" />
              </div>
            </div>
            <div className="p-4 space-y-3">
              <div className="flex items-center justify-between text-xs">
                <span style={{ color: tokens.text2 }}>Progress to Level {progression.level + 1}</span>
                <span className="font-mono-num" style={{ color: tokens.text2 }}>
                  {progression.xp} / {progression.nextLevelXp} XP
                </span>
              </div>
              <CairnProgressTrack percent={progression.progressPercent} tokens={tokens} />

              <div className="pt-2">
                <label style={{ color: tokens.text2 }} className="block text-xs font-medium mb-1">
                  Display name
                </label>
                <input
                  type="text"
                  value={state.settings.userName}
                  onChange={(e) => onSetUserName(e.target.value)}
                  style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
                  className="w-full rounded-[10px] border px-3 py-2 text-sm"
                />
              </div>
            </div>
          </div>

          <CairnCard tokens={tokens} className="space-y-2.5">
            <h3 className="font-display text-base font-semibold">Sanctuary Snapshot</h3>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 text-xs">
              <div style={{ backgroundColor: tokens.surfaceSunken }} className="rounded-[10px] p-3">
                <div style={{ color: tokens.text2 }}>Habits</div>
                <div className="font-mono-num text-base font-semibold mt-0.5">{state.habits.length}</div>
              </div>
              <div style={{ backgroundColor: tokens.surfaceSunken }} className="rounded-[10px] p-3">
                <div style={{ color: tokens.text2 }}>Goals</div>
                <div className="font-mono-num text-base font-semibold mt-0.5">{state.goals.length}</div>
              </div>
              <div style={{ backgroundColor: tokens.surfaceSunken }} className="rounded-[10px] p-3">
                <div style={{ color: tokens.text2 }}>Fieldbook</div>
                <div className="font-mono-num text-base font-semibold mt-0.5">{state.notes.length}</div>
              </div>
              <div style={{ backgroundColor: tokens.surfaceSunken }} className="rounded-[10px] p-3">
                <div style={{ color: tokens.text2 }}>Pocket Wins</div>
                <div className="font-mono-num text-base font-semibold mt-0.5">{state.pocketWins.length}</div>
              </div>
            </div>
          </CairnCard>
        </div>
      )}

      {section === 'appearance' && (
        <div className="space-y-4">
          <CairnCard tokens={tokens} className="space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="font-display text-base font-semibold">Mode & Energy</h2>
                <p style={{ color: tokens.text2 }} className="text-xs">
                  Warm Light Paper or Evening Charcoal Dark
                </p>
              </div>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={onToggleTheme}
                  style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
                  className="px-3.5 py-2 rounded-[10px] text-xs font-semibold cursor-pointer"
                >
                  {state.settings.isDarkMode ? 'Dark Mode' : 'Light Mode'}
                </button>
                <button
                  type="button"
                  onClick={onToggleLowEnergy}
                  style={{
                    backgroundColor: state.settings.lowEnergyMode ? tokens.emberSoft : tokens.surfaceSunken,
                    borderColor: state.settings.lowEnergyMode ? tokens.ember : tokens.line,
                    color: state.settings.lowEnergyMode ? tokens.emberText : tokens.text,
                  }}
                  className="px-3.5 py-2 rounded-[10px] border text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
                >
                  <Shield size={13} />
                  {state.settings.lowEnergyMode ? 'Low-Energy On' : 'Low-Energy Off'}
                </button>
              </div>
            </div>
          </CairnCard>

          <CairnCard tokens={tokens} className="space-y-3">
            <h3 className="font-display text-base font-semibold">Theme Palette</h3>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {THEME_PRESETS.map((preset) => {
                const selected = state.settings.themePreset === preset.id;
                const preview = state.settings.isDarkMode ? preset.dark : preset.light;
                return (
                  <button
                    key={preset.id}
                    type="button"
                    onClick={() => onSetThemePreset(preset.id)}
                    style={{
                      backgroundColor: selected ? tokens.emberSoft : tokens.surfaceSunken,
                      borderColor: selected ? tokens.ember : tokens.line,
                    }}
                    className="rounded-[12px] border p-3 text-left flex items-center gap-3 cursor-pointer"
                  >
                    <div className="flex -space-x-1 shrink-0">
                      <span
                        className="w-5 h-5 rounded-full border"
                        style={{ backgroundColor: preview.bg, borderColor: preview.line }}
                      />
                      <span
                        className="w-5 h-5 rounded-full border"
                        style={{ backgroundColor: preview.ember, borderColor: preview.line }}
                      />
                    </div>
                    <div className="min-w-0">
                      <div className="text-xs font-semibold">{preset.name}</div>
                      <div style={{ color: tokens.text2 }} className="text-[11px] truncate">
                        {preset.subtitle}
                      </div>
                    </div>
                  </button>
                );
              })}
            </div>
          </CairnCard>

          <CairnCard tokens={tokens} className="space-y-3">
            <h3 className="font-display text-base font-semibold">Typography Pairing</h3>
            <div className="space-y-2">
              {FONT_PRESETS.map((font) => {
                const selected = state.settings.fontPreset === font.id;
                return (
                  <button
                    key={font.id}
                    type="button"
                    onClick={() => onSetFontPreset(font.id)}
                    style={{
                      backgroundColor: selected ? tokens.emberSoft : tokens.surfaceSunken,
                      borderColor: selected ? tokens.ember : tokens.line,
                    }}
                    className="w-full rounded-[12px] border p-3 text-left flex items-center justify-between gap-2 cursor-pointer"
                  >
                    <div className="min-w-0">
                      <div className="text-xs font-semibold">{font.title}</div>
                      <div style={{ color: tokens.text2 }} className="text-[11px] truncate">
                        {font.subtitle}
                      </div>
                    </div>
                    <span
                      style={{ fontFamily: font.displayFont, color: tokens.emberText }}
                      className="text-xs shrink-0"
                    >
                      {font.specimen}
                    </span>
                  </button>
                );
              })}
            </div>
          </CairnCard>
        </div>
      )}

      {section === 'backup' && (
        <div className="space-y-4">
          <CairnCard tokens={tokens} className="space-y-3">
            <h2 className="font-display text-base font-semibold">Export Local Backup</h2>
            <p style={{ color: tokens.text2 }} className="text-xs">
              All Cairn data stays in your browser’s localStorage. Download a JSON snapshot anytime.
            </p>
            <button
              type="button"
              onClick={onExportBackup}
              style={{ backgroundColor: tokens.ember, color: tokens.onEmber }}
              className="px-4 py-2.5 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer"
            >
              <Download size={14} /> Export JSON Backup
            </button>
          </CairnCard>

          <CairnCard tokens={tokens} className="space-y-3">
            <h3 className="font-display text-base font-semibold">Restore from JSON</h3>
            <textarea
              rows={3}
              value={importText}
              onChange={(e) => setImportText(e.target.value)}
              placeholder="Paste exported Cairn JSON backup here…"
              style={{ backgroundColor: tokens.surfaceSunken, borderColor: tokens.line, color: tokens.text }}
              className="w-full rounded-[10px] border px-3 py-2 text-xs font-mono-num"
            />
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => {
                  if (onImportBackup(importText)) setImportText('');
                }}
                style={{ backgroundColor: tokens.primary, color: tokens.onPrimary }}
                className="px-4 py-2 rounded-[10px] text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer"
              >
                <Upload size={14} /> Restore Backup
              </button>
              <button
                type="button"
                onClick={onResetStarter}
                style={{ backgroundColor: tokens.dangerSoft, color: tokens.danger, borderColor: tokens.danger + '44' }}
                className="px-4 py-2 rounded-[10px] border text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer"
              >
                <RotateCcw size={14} /> Reset to Starter
              </button>
            </div>
          </CairnCard>
        </div>
      )}
    </div>
  );
}

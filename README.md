# Advanced Keybind Manager (Fabric, client-only)

Minecraft **1.21.11** (targets **1.21.3 → 1.21.11**; this build is pinned to 1.21.11).

## Package layout (`com.keybindmanager`)

| Area | Purpose |
|------|---------|
| `core/` | `KeybindManager` — v2 JSON import/export, dry-run, backup-before-import |
| `profile/` | Profiles, v2 schema DTOs, validation |
| `backup/` | Timestamped backups (keeps last 50) |
| `sharing/` | Gzip + Base64 share codes |
| `macro/engine/` | Tick-scheduled macro queue (MVP) |
| `macro/scripting/` | Interpreter stub (extend for full language) |
| `ui/screens/` | `MainKeybindScreen`, `MacroEditorScreen` (stub) |
| `api/` | `KeybindAPI` for other mods |
| `compat/` | `VersionAdapter` |

Legacy folder-based presets remain under `dev.zanjin.keybindmanager` (F1–F4 slots, scan folder).

## MVP features

- **v2 JSON** (`"version": "2.0"`) import with **dry-run** validation and **backup** before apply (`examples/v2-profile-example.json`).
- **Export** current keybinds to v2 JSON (`profiles/export-current.json`).
- **F7** opens the main screen; **ModMenu** → Advanced Keybind Manager.
- **Legacy UI** button opens the older preset list screen.

## Build

```powershell
.\gradlew.bat build
```

Output: `build/libs/*.jar` (use the remapped jar in-game).

## Config paths

- `config/keybindmanager/presets/` — legacy `.json` presets
- `config/keybindmanager/profiles/` — v2 profiles + export
- `config/keybindmanager/backups/` — automatic backups
- `config/keybindmanager/settings/hotkeys.json` — F1–F4 legacy preset slots

## Notes

- Applying a profile **skips** keybinds for actions not present (e.g. missing mods). Partial apply is **safe**.
- Full macro scripting, QR, auto-profile conditions, and rich UI are **stubbed / incremental** — extend the classes under `com.keybindmanager`.

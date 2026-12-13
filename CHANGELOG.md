# Changelog

All notable changes are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Changed
- Ported to Minecraft 26.4, Java 25, Fabric Loader 0.20.1, Fabric API 0.169.4+26.4, and unobfuscated Fabric Loom 1.19.7.
- Migrated HUD overlay registration from `HudRenderCallback` to `HudElementRegistry` and GUI rendering to `GuiGraphicsExtractor`.
- Updated input/keybinding handling and mixins for Minecraft 26.4 (`InputConstants`, `KeyMappingHelper`, `KeyEvent`, `MouseHandler`).

### Fixed
- Fixed keybind category translation key (`key.category.justkeys.main`).

### Security
- Profile names are validated before they are used as file names. Previously a name such as `../options`
  typed into the "New Profile" / "Rename" fields could write or delete `.json` files outside the profile folder.

### Fixed
- A corrupt or empty profile file no longer crashes the game (it was an uncaught Gson exception inside the
  client tick) and is never overwritten or deleted.
- Profile files are written atomically (temporary file + move), so a crash cannot leave a truncated profile.
- Failed writes no longer mark the profile as active.
- The active profile is remembered across restarts (`config/justkeys-state.json`); before, edits made in the
  controls screen after a restart were not saved into any profile.
- Profile hotkeys no longer fire while typing in chat or other screens, and assigning a hotkey no longer
  immediately triggers a switch.
- `/keybinds save` on an existing profile keeps its switch key; `/keybinds load` reports an error for a missing profile.
- Renaming a profile can no longer delete it on case-insensitive file systems; case-only renames work.
- Unknown key names in a profile are skipped instead of throwing.
- Radial menu: swaps are always done against the hotbar slot selected when the menu opened, and the menu only
  records a swap as applied if the click was actually sent, so its state can no longer drift from the inventory.
- Error messages are localised (a Russian string was hard-coded).
- The built jar now contains the licence file (the build looked for `LICENSE`, the file was `LICENSE.txt`).

### Changed
- `/keybinds save|load` accept quoted names with spaces.
- Declared as a client-only mod (`"environment": "client"`).
- Fabric Loom `1.14-SNAPSHOT` -> `1.14`.
- License changed from "All rights reserved" to MIT.

### Removed
- Unused empty classes and configs: `Justkeys` (main entrypoint), `JustkeysClient`, `JustkeysDataGenerator`,
  empty `justkeys.mixins.json`, data-generation Gradle config, unused `maven-publish` setup.

### Added
- Unit tests for name validation, JSON storage, grouping and cycling logic.
- README, CONTRIBUTING, Code of Conduct, issue templates and a GitHub Actions build.

## [0.2.0]
- Initial development version (profiles, per-profile hotkeys, radial menu).

# JustKeys

A client-side Fabric mod for Minecraft that lets you keep several **keybind profiles**, switch between them with
hotkeys, and swap inventory items from a hotbar-centred **radial menu**.

> Status: pre-1.0 (`0.2.0`). Built and tested against **Minecraft 1.21.11** only.

## Features

- **Keybind profiles** – save your current controls as a named profile, apply it later, rename or delete it.
  Profiles are plain JSON files, one per profile.
- **Profile screen replaces the "Controls..." button** in *Options*. Click a profile to apply it and open the
  normal controls screen; changes you make there are saved back into the active profile.
- **Per-profile switch hotkey** – assign a key to a profile in the profile screen. Profiles that share the same key
  are cycled in alphabetical order each time you press it. Hotkeys work only while no screen is open.
- **Radial menu** – hold the radial-menu key (default `Left Alt`) and move the mouse. Three segments swap the
  selected hotbar slot with the item above it in the inventory (top, left, right segment = inventory rows 1, 2, 3
  of the selected hotbar column). Releasing the key keeps the swap. The camera and mouse wheel are locked while
  the menu is open.
- **Client commands** – `/keybinds save <name>`, `/keybinds load <name>`, `/keybinds list`
  (use quotes for names containing spaces).
- Languages: English, Russian.

<!-- TODO: add screenshots / GIFs -->
| Profile screen | Radial menu                                                                                              |
|---|----------------------------------------------------------------------------------------------------------|
| ![Profile screen](screenshots/1d9981f993783b86b89797a2043449106d677e7f.png) | ![Radial menu](screenshots/9bfdd7b5eff67f69fdfab05ef69803eeacced548.png) |

## Requirements

| | |
|---|---|
| Minecraft | 1.21.11 |
| Java | 21 |
| [Fabric Loader](https://fabricmc.net/use/) | 0.19.3 or newer |
| [Fabric API](https://modrinth.com/mod/fabric-api) | required |

JustKeys is client-only; do not install it on a server. Other Minecraft versions are not supported.

## Installation

1. Install Fabric Loader for Minecraft 1.21.11 and put Fabric API in your `mods` folder.
2. Download the JustKeys jar (see the repository's *Releases* or the *Actions* build artifacts) and put it in `mods`.

## Usage

1. *Options -> Controls...* (the vanilla button is redirected to the profile screen, its label is unchanged). On first open a profile called **Default** is created from your current controls.
2. **+ New Profile** stores your current controls under a new name (names: 1-64 characters, no `/ \ : * ? " < > |`,
   no leading/trailing dot or space).
3. Click a profile to apply it and edit controls; the pencil button renames or deletes it.
4. Click the key button next to a profile and press a key to set its switch hotkey (`Esc` cancels).
   Note: if you pick a key that the game already uses (for example `1`), both actions will happen.

### Where data is stored

- `config/keybindprofiles/<name>.json` – profiles (`name`, `bindings`, `switchKey`).
- `config/justkeys-state.json` – the active profile.

Corrupt profile files are reported in the log and left untouched, so you can repair them by hand.

### Known limitations

- The key binding **"Cycle Keybind Profile"** (default `F6`) is registered but currently does nothing; use
  per-profile hotkeys.
- The profile list does not scroll; with very many profiles the lower entries may not fit on screen.
- Switch hotkeys cannot be cleared from the UI yet (edit the profile JSON and remove `switchKey`).

## Building from source

Requires JDK 21.

```bash
./gradlew build        # compiles, runs unit tests, produces build/libs/Justkeys-<version>.jar
./gradlew runClient    # starts a development client (creates the local, git-ignored run/ folder)
```

## Project structure

```
src/main/java      Minecraft-independent logic (profile model, name validation, JSON store, grouping) + unit-tested
src/client/java    Fabric client code: entrypoint, profile manager, screens, radial menu, mixins
src/client/resources  Client mixin configuration
src/main/resources fabric.mod.json, icon, translations
src/test/java      Unit tests
```

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md). Changes are listed in
[CHANGELOG.md](CHANGELOG.md).

## License

[MIT](LICENSE) © 2026 Walfyd

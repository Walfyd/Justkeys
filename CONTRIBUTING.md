# Contributing to JustKeys

Thanks for your interest! Bug reports, fixes and small improvements are welcome.

## Getting started
1. Install JDK 21.
2. Fork and clone the repository.
3. `./gradlew build` – compile and run tests.
4. `./gradlew runClient` – start Minecraft 1.21.11 with the mod (data goes to the git-ignored `run/` folder).

## Guidelines
- Keep logic that does not need Minecraft classes in `src/main/java` and cover it with unit tests
  (`src/test/java`). Anything touching Minecraft/Fabric classes lives in `src/client/java`.
- Profile files are a user-facing format: do not rename fields of `KeybindProfile` without a migration.
- Never build a file path from user input without `ProfileNames` validation; all profile I/O goes through `ProfileStore`.
- Never delete or overwrite a profile file that could not be read.
- Keep changes focused; avoid unrelated reformatting.
- Only claim support for a Minecraft version after testing it in-game.
- Passing `./gradlew build` shows the code compiles and the unit tests pass. It does **not** prove the mod works in
  the game, so describe what you tried in-game in your pull request.

## Pull requests
Open an issue first for larger changes. Update `CHANGELOG.md` and fill in the pull-request template.
By contributing you agree your work is released under the [MIT License](LICENSE).

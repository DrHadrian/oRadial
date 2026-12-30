# Changelog

## 1.0.0 (2026-12-30)

Supported: Paper and Folia 26.3, Java 25.

### Changed
- **Chat colours: the o-net raspberry palette** (decided 24 Dec 2026), the same as the o-net website's dark mode: `<primary>` #F2798F, `<hl>` #EAEBEF (white), `<success>` #74D3B3, `<error>` #FFA474, `<warn>` #F2C14E, `<muted>` #909298, base text #BABDC6; `<separator>` stays #555555. Shared class `Palette` changed; the new shared `PaletteColoursTest` checks it against a copy of the website's `colours.json` (`src/test/resources/kit/`). Language files are unchanged.
- The hint while the menu is open names the click beside the icons instead of the drop key, which only works with an item in the hand. Existing language files keep the old text: delete `hint` under `oradial.menu` in `lang/en.yml` and `lang/de.yml`, then run `/radial reload`.

### Added
- Player menu: sneak and right-click a player to open a ring of up to 8 icons only you can see. Look at an icon and left-click to choose it.
- Built-in entries: Message (suggests `/msg <player> `), Copy name, Stats (opens the oStats profile when oStats is installed).
- Own entries in `config.yml` with the actions `command`, `suggest` and `copy`, optional `permission` and `requires-plugin`.
- `/radial help`, `info`, `version`, `reload`, `status`.
- English and German messages. Dimension names stay English for German players too ("Overworld", "The End"), as in every o-plugin.
- Shared `Lang`: the lists the status checks read (problems, languages) are volatile, so `/radial status` reads them safely on any thread (Folia).
- Client-mod feel: entries fly out one after another, smooth selection with a coloured frame and label chip, a pulse on the chosen entry, closing animation, constant size on screen at any distance; labels are selectable too.
- New shared sound `Sounds.HOVER` (a very quiet click when the selection moves onto an entry), switchable with `menu.hover-sound`.
- CI boots a real Paper and a real Folia server with the plugin and runs `/radial` commands from the console; `./gradlew runFolia` starts a local Folia test server.

### Fixed
- Folia: stopping the server with a menu open threw an error in `onDisable`. The menus are now only forgotten while the server stops (their entities are never saved, and Folia can't remove entities from its shutdown thread), and each step of `onDisable` runs on its own.


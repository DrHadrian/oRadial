# oRadial

Radial menus around players for our vanilla-like SMP: sneak and right-click another player, and a ring of icons appears in front of them that only you can see. Look at an icon, left-click, done. No client mod and no resource pack needed.

**Contents:** [Overview](#overview) · [Installation](#installation) · [How it works](#how-it-works) · [Commands](#commands) · [Permissions](#permissions) · [Configuration](#configuration) · [Messages & languages](#messages--languages) · [Status & troubleshooting](#status--troubleshooting) · [Upgrading](#upgrading) · [For developers](#for-developers)

## Overview

- A ring of up to 8 entries floats between you and the player you clicked, facing you. Each entry is an item icon on a dark panel with its name beside it, on the outside of the ring so the player in the middle stays visible. The top stays free for their name tag.
- The entry you look at grows and gets a coloured frame, its label turns into a coloured chip, and its name shows on your action bar. Left-click chooses it.
- It feels like a client-side menu: the entries fly out from the centre one after another, selection animates smoothly, a chosen entry pulses before the menu folds back in, and the ring keeps the same size on screen whether you open it from 2 or 5 blocks away.
- Only you see your menu. Other players and the target see nothing.
- Built-in entries: **Message** (a clickable `/msg <player> ` line), **Copy name** (a clickable line that copies the name), **Stats** (opens their oStats profile, shown only when oStats is installed and you may see other profiles).
- Admins can add their own entries in `config.yml`: any icon, a command run as the player, text to put into the chat box, or text to copy.
- Runs on Paper and Folia with the same jar. Stores no data.

## Installation

**Requirements:** Paper or Folia 26.3 (the same jar runs on both), Java 25. No other plugins needed. oStats is optional (for the Stats entry).

1. Put `oRadial-<version>.jar` into `plugins/` and start the server.
2. `plugins/oRadial/` now has `config.yml` and `lang/en.yml` and `lang/de.yml`.
3. Grant the permissions (see [Permissions](#permissions)). Every permission is `false` by default, operators included.

## How it works

1. **Open:** sneak and right-click a player within 5 blocks (permission `oradial.command.player-menu`). NPCs, vanished players and you yourself don't open a menu.
2. **Select:** look at an icon or its label. The icon grows, its panel gets a coloured frame, its label is highlighted, a very quiet tick plays, and the action bar names it (`Copy name · left-click to choose`).
3. **Choose:** left-click. A right-click on the player or a right-click with an item in your hand works too. Clicks in the first few ticks after opening are ignored, so the click that opened the menu never chooses something.
4. **Close without choosing:** left-click beside the icons, press the drop key with an item in your hand (with an empty hand nothing is dropped, so the server notices nothing), walk away, or wait (20 seconds by default).

While the menu is open your clicks don't break, place or use anything, and you can't hurt the player behind the menu by accident. The menu also closes when either player leaves, dies, changes world or is teleported, when the target walks away, and on `/radial reload`.

What the entries do:

| Action | What happens |
|---|---|
| `command` | Runs the command **as you, with your own permissions**, e.g. `profile Steve`. The other plugin answers as usual. |
| `suggest` | Sends you a chat line; clicking it puts the text into your chat box, e.g. `/msg Steve `. A plugin can't open the chat box itself. |
| `copy` | Sends you a chat line; clicking it copies the text, e.g. `Steve`. |

## Commands

| Command | Description | Permission |
|---|---|---|
| `/radial` | Same as `/radial help` | `oradial.command.help` |
| `/radial help` | Shows all commands you can use | `oradial.command.help` |
| `/radial info` | Shows what this plugin does | `oradial.command.info` |
| `/radial version` | Shows the plugin and server version | `oradial.admin.version` |
| `/radial reload` | Reloads `config.yml` and the language files; open menus close | `oradial.admin.reload` |
| `/radial status` | Shows the plugin's status and diagnostics | `oradial.admin.status` |

`/radial` is only visible to players with at least one oRadial permission.

## Permissions

| Permission | Description | Default |
|---|---|---|
| `oradial.command.help` | `/radial help` | false |
| `oradial.command.info` | `/radial info` | false |
| `oradial.command.player-menu` | Open the menu on another player | false |
| `oradial.admin.version` | `/radial version` | false |
| `oradial.admin.reload` | `/radial reload` | false |
| `oradial.admin.status` | `/radial status` | false |
| `oradial.command.*` | All of `oradial.command.…` | false |
| `oradial.admin.*` | All of `oradial.admin.…` | false |
| `oradial.*` | Everything | false |

Entries can have their own `permission` in `config.yml` (the built-in Stats entry uses oStats' `ostats.command.others`). They are only shown to players who have it, and it is checked again on the click.

**Recommended:** players get `oradial.command.*`, admins `oradial.*`.

## Configuration

`plugins/oRadial/config.yml`. After changing it, run `/radial reload`. Invalid values are reported in the console and in `/radial status`, and the default is used instead.

| Setting | Type | Default | Effect |
|---|---|---|---|
| `prefix-name` | text, 1-32 characters | `Radial` | Name in the chat prefix (`Radial » …`) |
| `menu.require-sneak` | true/false | `true` | Only sneak + right-click opens the menu (false: every right-click on a player) |
| `menu.radius` | 0.5-3 | `1.0` | Radius of the ring in blocks |
| `menu.icon-size` | 0.1-1.5 | `0.35` | Size of an icon in blocks |
| `menu.hover-radius` | 0.1-1.5 | `0.35` | How close your line of sight must pass an icon or its label to select it (blocks) |
| `menu.max-distance` | 2-10 | `5.0` | Furthest distance to open the menu; it closes when you move further away |
| `menu.timeout-seconds` | 3-300 | `20` | The menu closes by itself after this long |
| `menu.panels` | true/false | `true` | Dark panel behind each icon, highlighted when selected |
| `menu.hover-sound` | true/false | `true` | A very quiet tick when your selection moves onto an entry |
| `menu.labels` | true/false | `true` | Name beside each icon, on the outside of the ring (false: only on the action bar) |
| `menu.entries` | entries | Message, Copy name, Stats | The entries, clockwise from the top right, at most 8 |

Each entry under `menu.entries.<name>` (names: lowercase letters, digits, `-`):

| Setting | Required | Effect |
|---|---|---|
| `icon` | no (default `minecraft:paper`) | The item shown, e.g. `minecraft:emerald` |
| `action` | yes | `command`, `suggest` or `copy` (see [How it works](#how-it-works)) |
| `value` | yes | The command or text, one line, at most 256 characters. `<player>` is the target's name, `<uuid>` their UUID |
| `label` | yes, except for `message`, `copy-name` and `stats` | The name per language code, MiniMessage allowed, at most 64 characters |
| `permission` | no | Only shown to players with this permission |
| `requires-plugin` | no | Only shown while this plugin is installed and enabled |

An entry with a broken `permission` or `requires-plugin` is left out completely, so a typo can't show a staff entry to everyone.

Example entry:

```yaml
menu:
  entries:
    trade:
      icon: minecraft:emerald
      action: command
      value: "trade <player>"
      label:
        en: "Trade"
        de: "Handeln"
      requires-plugin: SomeTradePlugin
```

Only real player names are filled into `<player>`, so a name can never add words to a command.

Updates add new settings to your file with their comments and keep your values. Entries you removed stay removed. Your own entry names are not reported as unknown settings.

## Messages & languages

Messages are in `plugins/oRadial/lang/en.yml` and `de.yml`. The server picks the file that matches each player's client language; every other language uses English. You can add more languages by copying `en.yml` to e.g. `fr.yml`.

- Values are [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/). Use `<prefix>` and the palette tags `<primary> <separator> <hl> <success> <error> <warn> <muted>`.
- Message-specific values: `menu.hover` has `<entry>`, `action.suggest` and `action.copy` have `<text>` (the clickable part).
- The labels of the built-in entries are `entry.message`, `entry.copy-name` and `entry.stats`.
- Keys missing after an update are added automatically and your changes stay. A value that doesn't parse falls back to the default and shows up in `/radial status`.

## Status & troubleshooting

`/radial status` (also the console summary on startup and after a reload):

| Line | What it shows | Warning or failure |
|---|---|---|
| Version | Plugin and server version | ⚠ the server version wasn't tested with this release |
| Language files | Loaded languages | ⚠ keys were added, removed or replaced in your files: check the console |
| Config | Problems in `config.yml` | ⚠ invalid values or unknown settings (each one with the default used); ✖ the file can't be read, so the defaults are used |
| Dependencies | Plugins named by `requires-plugin`, with versions | ⚠ a named plugin is not installed, so its entries are hidden. Install it or remove the entry |
| Player menu | Entries and menus open right now | ⚠ no entries, so the menu can't open |

**The menu doesn't open:** check `oradial.command.player-menu`, that you are sneaking (or `require-sneak: false`), and that you are within `max-distance`. Another plugin that cancels the click (e.g. a protection plugin) also stops it.

**"The menu can't be shown here" (Folia):** the ring would cross into another region. Move a bit closer to the player.

**The panels look off:** the panel behind an icon is drawn from the background of a text display. Its size comes from the font, so a resource pack with a different font can stretch it. Set `menu.panels: false` if it bothers you.

## Upgrading

### 1.0.0

First release. Nothing to migrate.

## For developers

**Build:** `./gradlew build` (Java 25). It runs the JUnit tests (MockBukkit) and builds `build/libs/oRadial-<version>.jar`. `./gradlew runServer` starts a local Paper 26.3 test server with the plugin. `./gradlew runFolia` starts the same on Folia 26.3. CI (GitHub Actions) builds every push and publishes the results to the `ci-results` branch. CI also boots a **real Paper server** and a **real Folia server** with the plugin and runs `/radial` commands from the console (help, version, status (no failed check), reload; `.github/scripts/smoke.sh`). A failed check or a stack trace through the plugin fails the run; the Folia run is skipped with a warning while no Folia build for 26.3 is published. Both server logs go to the `ci-results` branch too.

**Release:** set `version` in `gradle.properties` and the date in `CHANGELOG.md`, merge, wait for a green CI on `main`, then tag that commit `v<version>` (with git, or by publishing a release for the new tag on GitHub). `.github/workflows/release.yml` builds, tests and publishes the jar with its SHA-256.

**How the menu is drawn:** per entry one `ItemDisplay` (the icon, billboard `CENTER`, GUI item transform, full brightness) and, depending on the settings, three `TextDisplay`s: the panel and the selection frame (each a scaled space with a background colour) and the label (padded text on the same dark background). All are spawned with `setVisibleByDefault(false)` and shown only to the viewer with `Player#showEntity`. They are not persistent (never saved with a chunk) and carry the PDC key `oradial:menu`.

Everything inside an entry is placed with display translations, which the client interpolates. That is what makes it feel client-side: entries fly out from the centre with one tick between them (interpolation delay), selection grows in 3 ticks, and closing pulls everything back in 4 ticks before the entities are removed. The whole menu is scaled by the distance from the viewer's eyes to the ring (1.0 at 2.5 blocks, between 0.7 and 1.6), so it looks the same size on screen. Selection is a ray from the viewer's eyes, checked every tick: each entry can be selected along its icon and its label, and the closest one within `hover-radius` (scaled too) wins.

**Code:** `menu.RadialLayout` (pure maths: ring positions, hover), `menu.MenuService` (open, tick, choose, close), `menu.DisplayMenuViews` (the entities, behind the `MenuViews` interface so tests can record instead), `menu.MenuListener` (events), `config.PluginConfig` (validation).

**Threads (Paper and Folia):**

| State | Thread |
|---|---|
| A menu (`MenuSession`): its entities, hover state, age | The viewer's thread. It is opened in the viewer's interact event and ticks with `Threads.laterOnPlayer(viewer, …, 1)`. |
| The map of open menus | `ConcurrentHashMap`: any thread may ask whether a player has a menu open (e.g. the damage event on the victim's thread). |
| Settings (`MenuSettings`) | A `volatile` snapshot, replaced as a whole on reload (global thread). |
| Commands, reload, status | Global thread. |

On Folia, the ring must lie in the viewer's region. A target in another region (it walked off) closes the menu, and entities are removed through `Threads.onEntity`, so removal works from any thread. While the server stops, open menus are only forgotten, not removed: Folia can't remove entities from its shutdown thread, and menu entities vanish anyway because they are not persistent.

**Logging:** oRadial changes no blocks and moves no items, so it logs nothing (the `o-plugin-logging` rules don't apply). Commands run by entries are logged by the plugins that own them.

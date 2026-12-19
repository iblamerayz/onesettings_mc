# OneSettings

A clean, lightweight Paper plugin giving every player personal control over social, visibility, chat, and UI preferences through an interactive 54-slot chest GUI and companion commands.

- **Author:** Rayz
- **Version:** `1.0.0`
- **Target Platform:** Paper `26.3` (`api-version: '26.3'`)
- **Java / Build:** Java 25, Gradle 9.1.0

---

## Overview

OneSettings provides five per-player toggles, persisted asynchronously per UUID and applied immediately without requiring reconnects:

1. **Private Messages** — Toggle incoming `/msg` and `/reply` messages.
2. **Teleport Requests** — Toggle incoming `/tpa` requests.
3. **Player Visibility** — Show or hide other players in the world using Paper's player visibility API.
4. **Public Chat** — Show or hide global chat messages from other players.
5. **UI Sounds** — Toggle subtle audio feedback in the settings menus and commands.

---

## Installation

1. Build the plugin JAR:
   ```bash
   ./gradlew build
   ```
2. Copy `build/libs/OneSettings-1.0.0.jar` into your Paper server's `plugins/` directory.
3. Start or restart the server to generate `plugins/OneSettings/config.yml` and `plugins/OneSettings/messages.yml`.

---

## Commands

| Command | Aliases | Description | Permission |
| --- | --- | --- | --- |
| `/settings` | — | Opens the 54-slot OneSettings GUI | `onesettings.use` |
| `/settings help` | — | Displays a clickable Adventure help menu | `onesettings.use` |
| `/settings reset` | — | Resets your preferences to server defaults | `onesettings.use` |
| `/settings reload` | — | Reloads `config.yml` and `messages.yml` | `onesettings.admin` |
| `/msg <player> <message>` | `/tell`, `/w`, `/pm` | Sends a private message to an online player | `onesettings.msg` |
| `/reply <message>` | `/r` | Replies to your last private message partner | `onesettings.msg` |
| `/tpa <player>` | — | Sends a teleport request to an online player | `onesettings.tpa` |
| `/tpaccept [player]` | — | Accepts a pending teleport request | `onesettings.tpa` |
| `/tpdeny [player]` | — | Denies a pending teleport request | `onesettings.tpa` |

Tab completion is permission-filtered and context-aware (online visible players for `/msg` and `/tpa`, pending requester names for `/tpaccept` and `/tpdeny`).

---

## Permissions

| Permission | Description | Default |
| --- | --- | --- |
| `onesettings.use` | Access `/settings`, `/settings help`, and `/settings reset` | `true` |
| `onesettings.msg` | Use `/msg` and `/reply` | `true` |
| `onesettings.tpa` | Use `/tpa`, `/tpaccept`, and `/tpdeny` | `true` |
| `onesettings.admin` | Use `/settings reload` | `op` |

---

## Configuration (`config.yml`)

```yaml
config-version: 1

defaults:
  private-messages: true
  teleport-requests: true
  player-visibility: true
  public-chat: true
  ui-sounds: true

teleport:
  expire-seconds: 60
  cooldown-seconds: 10

debug: false
```

### Reference & Defaults

- `config-version`: Schema version for `config.yml` (`1`).
- `defaults.private-messages`: Default PM preference for new players (`true`).
- `defaults.teleport-requests`: Default TPA preference for new players (`true`).
- `defaults.player-visibility`: Default player visibility preference (`true`).
- `defaults.public-chat`: Default public chat visibility (`true`).
- `defaults.ui-sounds`: Default GUI/command feedback sounds (`true`).
- `teleport.expire-seconds`: Lifetime of a pending `/tpa` request in seconds (`60`, clamped to `5..600`).
- `teleport.cooldown-seconds`: Per-player cooldown between `/tpa` requests in seconds (`10`, clamped to `0..300`).
- `debug`: Enables verbose diagnostic logging (`false`).

---

## Messages (`messages.yml`)

All user-facing messages in `messages.yml` use **MiniMessage** formatting with a pastel hex palette (`#7DD3FC`, `#BAE6FD`, `#C4B5FD`, `#6EE7B7`, `#FDE68A`, `#FDBA74`, `#FCA5A5`, `#CBD5E1`, `#94A3B8`, `#64748B`).

Dynamic placeholder values (such as player names and message text) are bound via Adventure `TagResolver` and `Placeholder.unparsed(...)` so player input can never inject MiniMessage formatting or click/hover events.

---

## Behavior Details

- **GUI Layout & Safety:**
  - `SettingsMenu` uses a 54-slot chest layout with a `CYAN_STAINED_GLASS_PANE` border, a player identity `PLAYER_HEAD` at slot `4`, five preference toggles at slots `20`–`24`, **Reset to Defaults** at slot `31` (opening `ConfirmationMenu` with a `RED_STAINED_GLASS_PANE` border), and **Close** at slot `49`.
  - Toggles re-render in-place without closing the inventory, and **Player Visibility** immediately invokes `VisibilityService.applyForViewer(player)`.
  - Controls are bound strictly by slot index (never display name). `MenuListener` cancels all clicks/drags, blocks shift-clicks, double-clicks, offhand swaps, number-key swaps, creative/middle/drop actions, enforces top-inventory bounds, and applies a 120ms per-player click debounce.
- **Persistence:**
  - Player preferences are stored in `plugins/OneSettings/players/<uuid>.yml` via a single-threaded `onesettings-io` executor using atomic temp-file + backup + move writes.
  - Missing or malformed YAML files safely fall back to server defaults.
- **Social & Chat:**
  - `/msg` and `/reply` check the target's `privateMessages` preference; `/reply` cannot bypass disabled PMs, handles offline targets cleanly, and never logs message contents.
  - `/tpa` enforces target `teleportRequests`, cooldowns, 1 active request per pair, expiration, clickable `[Accept]` / `[Deny]` chat buttons, and async teleportation (`teleportAsync`).
  - `PublicChatListener` filters `AsyncChatEvent` viewers using thread-safe reads from `PreferenceService`.

---

## Known Limitations

- **Vanish detection:** `/msg` and `/tpa` tab completion hides players carrying the `"vanished"` Bukkit metadata key (`MetadataValue::asBoolean`). Vanish plugins that do not set this metadata will still appear in tab completion.
- **Lazy TPA expiration:** Pending `/tpa` requests expire lazily on accept, deny, or new request checks rather than on a background timer, so `tpa.expired-sender` and `tpa.expired-target` in `messages.yml` are not proactively pushed when the timeout elapses.
- **Verification scope:** Automated unit tests run headlessly via JUnit 5 without a live Paper server; in-game GUI rendering and Paper runtime behavior were not executed in a live server environment.

---

## Architecture

```text
com.onesettings
├── OneSettingsPlugin          # Thin bootstrap wiring config, storage, services, listeners, commands
├── model/
│   └── PlayerPreferences      # Immutable preference record with withXxx(...) helpers
├── config/
│   ├── PluginConfig           # config.yml loader, validation, clamping, reload
│   └── MessagesConfig         # messages.yml MiniMessage loader with tag-escaped placeholders
├── storage/
│   ├── PreferenceStorage      # Async load/save/flush interface
│   ├── AtomicFiles            # Temp-file + .bak + atomic move helper
│   └── YamlPreferenceStorage  # Single-thread executor ('onesettings-io') YAML persistence
├── visual/
│   ├── Theme                  # Pastel palette, MiniMessage helpers, ItemStack builder
│   └── VisualEffects          # Sound feedback helpers respecting uiSounds
├── service/
│   ├── PreferenceService      # ConcurrentHashMap cache + async storage coordination
│   ├── VisibilityService      # Paper showPlayer/hidePlayer synchronization
│   ├── PrivateMessageService  # PM delivery, /reply partner tracking, privacy checks
│   └── TeleportRequestService # TPA lifecycle, cooldowns, expiration, clickable prompts
├── listener/
│   ├── PlayerLifecycleListener# Join async load + visibility sync; quit cleanup/flush
│   └── PublicChatListener     # AsyncChatEvent viewer filtering
├── gui/
│   ├── MenuHolder             # InventoryHolder base with slot-action dispatch
│   ├── SettingsMenu           # 54-slot main settings GUI
│   ├── ConfirmationMenu       # 54-slot reset confirmation modal
│   └── MenuListener           # Anti-dupe click/drag guard + 120ms debounce
└── command/
    ├── SettingsCommand        # /settings [help|reset|reload]
    ├── MsgCommand             # /msg <player> <message>
    ├── ReplyCommand           # /reply <message>
    ├── TpaCommand             # /tpa <player>
    ├── TpAcceptCommand        # /tpaccept [player]
    └── TpDenyCommand          # /tpdeny [player]
```

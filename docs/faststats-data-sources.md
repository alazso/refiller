# FastStats data sources: Refiller

Every custom value Refiller sends to the [Refiller project](https://faststats.dev/project/refiller).
The ids are registered in `src/main/java/so/alaz/refiller/metrics/RefillerFastStats.java`; each one
needs a data source with the same id on the dashboard before its values show up.

FastStats adds its own values to every report: a random install ID, `game_version`,
`plugin_version`, `platform_version`, `server_type`, `client`, the Java version and vendor, the
operating system name, version and architecture, the CPU core count, `player_count` and
`online_mode`. Error reports carry those values and, while additional metrics are allowed, every
custom value below.

## How counts are reported

Counters report what happened since the last accepted report. A report the server rejects keeps
its counts for the next one. Maps leave out keys whose count is zero.

One FastStats context covers the whole game. In singleplayer and on a LAN host, the client and its
integrated server share it, so the server counts below are reported with `client` true.

Custom values are sent only while additional metrics are allowed (`submitAdditionalMetrics` in
`config/faststats/config.properties`, or the matching box on the FastStats screen).

## Server counts (every context)

| id | type | counts |
| --- | --- | --- |
| `quickstack_results` | number map | QuickStack requests the server handled, keyed by result: `success`, `nothing_to_do`, `disabled`, `denied`, `rate_limited`, `stale`, `unsupported`, `malformed`, `failed` |
| `sort_results` | number map | Sort requests, keyed by the same results |
| `items_quickstacked` | number | Items moved by successful QuickStacks |
| `containers_quickstacked` | number | Containers that received items |
| `items_sorted` | number | Items in the slots a successful sort rewrote |
| `sorts_by_mode` | number map | Sorts that ran, keyed `name` or `category` |
| `sorts_by_target` | number map | Sorts that ran, keyed `player`, `container` or `both` |
| `quickstack_deposit_policies` | number map | QuickStacks that ran, keyed `matching_only` or `matching_or_empty_container` |
| `player_joins` | number map | Players joining, keyed `with_refiller` or `without_refiller` |
| `optional_mods` | string array | Which of `cloth-config`, `modmenu` and `common-protection-api` are installed |

## Client counts and settings (client contexts only)

| id | type | value |
| --- | --- | --- |
| `quickstack_triggers` | number map | QuickStack requests sent, keyed `key` or `button` |
| `sort_triggers` | number map | Sort requests sent, keyed `button`, `button_middle_click`, `slot_middle_click` or `slot_double_click` |
| `sort_mode_switches` | number | Right-clicks on a sort button |
| `server_missing` | number | Gestures refused because the server does not run this Refiller version |
| `sort_mode` | string | `sortMode` in `refiller.json`, lowercase |
| `sort_scope` | string | `sortScope`, lowercase |
| `deposit_policy` | string | `depositPolicy`, lowercase |
| `quickstack_range` | number | `range` |
| `quickstack_range_y` | number | `rangeY` |
| `refiller_enabled` | boolean | `enabled` |
| `keep_hotbar` | boolean | `ignoreHotbar` |
| `show_buttons` | boolean | `showButtons` |
| `double_click_sort` | boolean | `enableDoubleClickSort` |
| `middle_click_sort` | boolean | `enableMiddleClickSort` |
| `play_sound` | boolean | `playSound` |
| `show_messages` | boolean | `showToast` |

## Server limits (dedicated server contexts only)

| id | type | value in `refiller-server.json` |
| --- | --- | --- |
| `server_enabled` | boolean | `enabled` |
| `max_horizontal_range` | number | `maxHorizontalRange` |
| `max_vertical_range` | number | `maxVerticalRange` |
| `max_containers_per_operation` | number | `maxContainersPerOperation` |
| `request_cooldown_ticks` | number | `requestCooldownTicks` |
| `max_operations_per_tick` | number | `maxOperationsPerTick` |
| `allow_empty_container_deposit` | boolean | `allowEmptyContainerDeposit` |

## Error reports

Each source reports at most once per game or server start. Every report is marked handled and
carries a `source` attribute, the exception message and the stack trace. The game folder and the
home folder in file paths are replaced with `<game dir>` and `<home>` before FastStats' own masks
run. Reports raised while Refiller starts, before FastStats exists, are
held and sent once it starts, or dropped if metrics are off.

| source | raised when |
| --- | --- |
| `config:client:load` | `refiller.json` is not valid JSON |
| `config:client:read` | `refiller.json` exists but cannot be read |
| `config:client:migrate` | a 0.6 `refiller.json` cannot be backed up before migrating |
| `config:client:save` | `refiller.json` cannot be saved |
| `config:server:load` | `refiller-server.json` is not valid JSON |
| `config:server:read` | `refiller-server.json` exists but cannot be read |
| `config:server:write` | the default `refiller-server.json` cannot be written |
| `compat:common-protection-api` | Common Protection API is installed but cannot be called |
| `commit:quickstack:<outcome>`, `commit:sort:<outcome>` | a planned inventory change was refused (`stale`, `not_conserved` or `rejected`); the message names the container or menu class |
| `operation:quickstack`, `operation:sort` | an operation threw on the server |

Besides these, a thread that dies with a Refiller frame in its stack trace is reported automatically.
Errors without a Refiller frame are left out, since every Fabric mod shares one class loader.

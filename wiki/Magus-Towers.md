# Magus Towers

Generated towers with a Magus, his three Arcane blocks, loot and a greenhouse. There are five styles: plains, desert, savanna, taiga and snowy.

There are no stairs inside. The floors are linked by [Warp Pads](Warp-Pads-and-Lecterns).

`/locate structure codex_spellbrew:magus_tower` finds the nearest one. In land that was generated before the mod was added, it may have to place that tower first, which can lag the server for a few seconds.

## Settings

Under `[tower]` in `tower.toml`:

| Key | Default | What it does |
| --- | --- | --- |
| `enabled` | true | Magus towers in the world |
| `random_placement` | true | Towers stand on their own in the biomes that suit them, away from villages |
| `spacing` | 40 | Chunks between two such towers on average |
| `separation` | 16 | Chunks between two such towers at least |
| `near_villages` | false | Towers stand close to villages, in the village's style. For servers with villages of their own design |
| `villages_per_tower` | 1 to 3 | With `near_villages`: one tower for this many villages |
| `distance` | 70 to 88 | With `near_villages`: blocks from the middle of the village, at most 88 |
| `existing_land` | true | Also raises towers in land generated before the mod was added, as players come near |
| `runeleaf` | 9 | Most Runeleaf growing wild around a tower |

With `existing_land`, a tower never goes on claimed land or where anything has been built. See [Hooks](Hooks) for the claim mods it checks.

## Tags

- **Biomes for each style:** `codex_spellbrew:magus_tower/plains`, `desert`, `savanna`, `taiga` and `snowy`
- **Blocks that count as untouched land:** `codex_spellbrew:wild_land`

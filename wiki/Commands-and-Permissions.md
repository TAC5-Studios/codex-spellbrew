# Commands and Permissions

## Commands

| Command | Permission | Default |
| --- | --- | --- |
| `/spellbrew book <players> <enchant> [tier] [level]` | `spellbrew.give` | OP 2 |
| `/spellbrew tower <style> [seed]` | `spellbrew.tower` | OP 3 |
| `/spellbrew stars` | `spellbrew.stars` | OP 3 |
| `/spellbrew stars scatter` | `spellbrew.stars` | OP 3 |
| `/spellbrew stars gather` | `spellbrew.stars` | OP 3 |
| `/spellbrew wish [wish]` | `spellbrew.stars` | OP 3 |
| `/spellbrew wish clear` | `spellbrew.stars` | OP 3 |
| `/spellbrew reload` | `spellbrew.reload` | OP 3 |

- `book`: without a tier, the book gets the lowest rarity of its enchant. Without a level, the lowest level of that rarity. Tab completion lists the enchants and tiers.
- `tower`: raises a Magus tower where you stand. Styles are `plains`, `desert`, `savanna`, `taiga` and `snowy`. The same seed gives the same tower.
- `stars`: lists all seven stars. `scatter` hides them again. `gather` puts them in your inventory.
- `wish`: opens the wish screen, for one wish or a random choice. `clear` takes your permanent wishes off again.
- `reload`: reads every server file again except `features.toml`. If a file has a mistake, it keeps the settings already in use and names the file.

## Permissions

| Permission | What it allows | Default |
| --- | --- | --- |
| `spellbrew.give` | `/spellbrew book` | OP 2 |
| `spellbrew.tower` | `/spellbrew tower` | OP 3 |
| `spellbrew.stars` | `/spellbrew stars` and `/spellbrew wish` | OP 3 |
| `spellbrew.reload` | `/spellbrew reload` | OP 3 |
| `spellbrew.unattune` | Breaking other players' Arcane blocks in creative mode | OP 2 |

The nodes work with any permission mod that uses the NeoForge permission API. Without one, the defaults above apply.

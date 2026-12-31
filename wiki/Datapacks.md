# Datapacks

Recipes, loot tables, tags and advancements are datapack files under the `codex_spellbrew` namespace.

## Gear tags

Most modded gear is recognized by itself. If an item isn't, add it to the right item tag in `data/codex_spellbrew/tags/item/fits/`:

| Tag | Gear |
| --- | --- |
| `swords`, `axes`, `maces`, `tridents` | One weapon type |
| `blades` | Swords, daggers and knives |
| `melee` | All melee weapons |
| `bows`, `crossbows`, `bows_and_crossbows` | Ranged weapons |
| `swords_and_axes`, `swords_and_maces` | Two weapon types |
| `weapons` | All weapons |
| `weapons_and_tools` | All weapons and tools |
| `pickaxes`, `hoes`, `fishing_rods` | One tool type |
| `helmets`, `chestplates`, `leggings`, `boots` | One armor piece |
| `armor` | All armor |
| `shields` | Shields |
| `armor_and_shields` | All armor and shields |
| `any` | Everything |

An item needs every tag that applies to it. A modded sword, for example, would go in `swords`, `blades`, `melee` and `weapons`.

## Arcane Cauldron recipes

Put them in `data/<namespace>/recipe/` with the type `codex_spellbrew:arcane_brewing`. A recipe has nine ingredients, in any order, and one result.

On 1.21.1:

```json
{
  "type": "codex_spellbrew:arcane_brewing",
  "ingredients": [
    { "item": "minecraft:honey_bottle" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:sugar" },
    { "item": "codex_spellbrew:essence_of_magic" }
  ],
  "result": { "id": "codex_spellbrew:potion_surefoot", "count": 1 }
}
```

On 1.21.3 and newer, each ingredient is just the item's ID:

```json
{
  "type": "codex_spellbrew:arcane_brewing",
  "ingredients": [
    "minecraft:honey_bottle",
    "minecraft:sugar",
    "minecraft:sugar",
    "minecraft:sugar",
    "minecraft:sugar",
    "minecraft:sugar",
    "minecraft:sugar",
    "minecraft:sugar",
    "codex_spellbrew:essence_of_magic"
  ],
  "result": { "id": "codex_spellbrew:potion_surefoot", "count": 1 }
}
```

## Loot tables

Magus towers use `codex_spellbrew:chests/magus_tower`, `chests/magus_turret` and `chests/magus_pantry`.

## Other tags

- `codex_spellbrew:magus_tower/<style>` (biomes): where each tower style stands
- `codex_spellbrew:has_herb/<herb>` (biomes): where a herb grows wild
- `codex_spellbrew:wild_land` (blocks): what counts as untouched land
- `c:bosses` (entity types): mobs that use the boss weights for shards

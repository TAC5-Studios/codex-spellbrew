# Potions and Herbs

Twenty potions, brewed only in the [Arcane Cauldron](Arcane-Blocks). Vanilla potions stay in the brewing stand.

## Potions

| Potion | Rarity | Time | What it does |
| --- | --- | --- | --- |
| Stoneskin | Epic | 3 min | No knockback, 20% less damage |
| Magnetism | Epic | 5 min | Pulls in items and XP within 8 blocks |
| Calm | Epic | 3 min | Hostile mobs ignore you unless you hit them |
| Surefoot | Epic | 3 min | Cobwebs, powder snow, soul sand, honey and Slowness don't slow you |
| Windward | Epic | 3 min | Projectiles slide off you |
| Kinship | Epic | 5 min | Up to 5 tamed pets near you heal and deal double damage |
| Plunder | Legendary | 5 min | Double loot and XP from kills, except spawner mobs |
| Hunter's Sense | Legendary | 3 min | You see mobs within 30 blocks through walls |
| Prospector | Legendary | 3 min | Shows ores within 10 blocks |
| Purity | Legendary | 4 min | Immune to every negative effect |
| Shardcaller | Legendary | 5 min | Double chance of Essence and Ascension Shards from kills |
| Timeless | Legendary | 5 min | Your gear loses no durability |
| Undying | S Class | 30 s | Splash potion. Nothing takes you below half a heart |
| Renewal | S Class | | Clears the cooldown of one random Divine enchant you wear. Can be drunk every 30 min |
| Iron Gut | S Class | 5 min | No bad effects from food, and food fills 25% more |
| Titan | S Class | 1 min | Twice the size, reach, attack damage and health |
| Dragonheart | S Class | 2 min | Explosions, falls and lava can't hurt you |
| Wyrmblood | Divine | 30 s | No damage of any kind |
| Wyrmheart | Divine | Permanent | 3 extra hearts per drink, up to 3 drinks. Kept after death |
| Dominion | Divine | 1 min | Hostile mobs within 20 blocks fight for you, except bosses |

`/kill` and the void still work through Undying and Wyrmblood. Every number is in `potions.toml`, and tooltips show the server's own values.

## Learning recipes

- **Brewing:** the first time you brew a potion, its recipe goes into your Grimoire.
- **Potion Recipes:** papers dropped by mobs (1%) and found in loot chests (10%). Use one while carrying your Grimoire. By default you only find recipes you don't know yet.

## Herbs

Every potion needs its own herb: Ironroot, Ferrobloom, Hushpetal, Frostfern, Galefern, Hearthclover, Gildweed, Echomoss, Glintmoss, Saltbloom, Runeleaf, Agemoss, Soulvine, Dragonbloom, Sunroot, Giantcap, Emberroot, Elderbloom, Hollowroot and Crownthorn.

- Each grows wild in small patches in its own biome or structure.
- Right-click a grown herb to pick it. It can drop its seeds too.
- Herbs grow on any sturdy ground, and twice as fast on wet farmland. Hollowroot only grows on sculk.
- A herb you planted grows back after picking. A wild one can be picked once.

`wild` under `[herbs]` in `features.toml` turns wild herbs off. `existing_land` sows them in land that was generated before the mod was added.

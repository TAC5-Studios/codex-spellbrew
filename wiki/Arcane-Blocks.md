# Arcane Blocks

| Block | What it does |
| --- | --- |
| Arcane Table | Puts shards into enchant books |
| Arcane Anvil | Puts enchant books onto gear |
| Arcane Cauldron | Brews the [custom potions](Potions-and-Herbs) |

They are never sold. Their recipes are in the Grimoire, and a player has to open one before crafting them.

## Arcane Table

Put in a book and a shard, then press the button. An Essence Shard of the book's rarity always works. An Ascension Shard has to beat the ascension chance. If a shard can't be used, the button says why and nothing is used up.

## Arcane Anvil

Put in a book, the gear and one Essence of Magic. The 20 gems around the gear show the chance, 5% each. The anvil never wears out.

## Arcane Cauldron

Put in nine ingredients in any order. If they make a potion, the brew changes color. If they don't, nothing is used up. Take the potion out before starting the next one.

Closing any of the three menus early gives everything back.

## Attunement

An Arcane block belongs to the player who placed it. Anyone can use it, but only its owner can break it. The ones in a Magus tower belong to the Magus, so no player can take them.

Staff with `spellbrew.unattune` can break any of them in creative mode. `enabled = false` under `[attunement]` in `features.toml` turns attunement off.

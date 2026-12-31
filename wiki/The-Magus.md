# The Magus

A villager who sells enchant books, shards, the Grimoire and Divine Tomes.

## Making a Magus

Put the Arcane Anvil beside the Arcane Table and the Arcane Cauldron in front of it. A villager without a job becomes a Magus.

He needs all three blocks. If one is taken away, a Magus nobody has traded with loses the job. One with trades keeps them, but can't restock until the block is back.

The first Magus you meet is in a [Magus tower](Magus-Towers), since the block recipes are in the Grimoire he sells.

## Trades

| Level | Enchant book | Essence Shard | Also sells |
| --- | --- | --- | --- |
| Novice | Common, 8 | Common, 4 | |
| Apprentice | Rare, 20 | Rare, 8 | Grimoire: 64 and 1 Essence of Magic |
| Journeyman | Epic, 36 | Epic, 14 | |
| Expert | Legendary, 60 | Legendary, 24 | |
| Master | S Class, 96 | S Class, 40 | One random [Divine Tome](Divine-Tomes) for 5-8 Divine Shards |

Prices are in emeralds, for a book or shard with a 50% chance. A better chance costs more, a worse one less.

## Restocking

He restocks more often for players he likes, up to 6 times a day. Trading raises your reputation, and curing him as a zombie raises it much further. Discounts from curing and Hero of the Village work as with any villager.

## Changing the currency

- **Another item:** set `item` under `[currency]` in `magus.toml`.
- **The server's own currency:** set `server_currency = true` under `[magus]` in `features.toml` and restart. He then takes it from the player's balance. `worth` in `magus.toml` sets how much of it each 1 of a price costs. This needs Elements: Vault and an economy.

A Magus keeps the prices he had when he learned a trade. New trades use the current settings.

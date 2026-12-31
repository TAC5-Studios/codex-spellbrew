# Shards and Books

## Shards

| Shard | Rarities | What it does |
| --- | --- | --- |
| Essence Shard | Common to S Class | Raises the chance that a book of the same rarity goes onto gear |
| Ascension Shard | Rare to S Class | Raises a book's rarity, then its level |
| Divine Shard | Divine | Buys [Divine Tomes](Divine-Tomes) from a Master Magus |

Each Essence and Ascension Shard rolls its own bonus when it drops, from 5% to 100% in steps of 5. Shards only stack with others of the same rarity and bonus.

### Where they come from

- **Mobs:** each kill has a 10-30% chance to get a roll, and a roll has a 40% chance to drop a shard. Only player kills count.
- **Loot chests:** 40% chance of a shard.
- 1% of dropped shards are Divine Shards.

| Rarity | Normal mobs and chests | Minibosses | Bosses |
| --- | --- | --- | --- |
| Common | 60% | 25% | 10% |
| Rare | 25% | 30% | 25% |
| Epic | 10% | 25% | 30% |
| Legendary | 4% | 13% | 20% |
| S Class | 1% | 7% | 15% |

Minibosses are the Warden, Elder Guardian, Ravager, Evoker and Piglin Brute. All of these numbers are in `shards.toml`.

## Essence of Magic

Made from an Essence Shard in a stonecutter or an anvil.

| Essence Shard | Essence of Magic |
| --- | --- |
| Common | 1-2 |
| Rare | 2-3 |
| Epic | 3-4 |
| Legendary | 4-5 |
| S Class | 5-6 |

## Enchant books

Books come from the [Magus](The-Magus), Magus towers and the Archivist enchant. Each one shows:

- what it fits
- its chance to go onto gear
- its chance to ascend
- how many tries are left (3 on a new book)

### Putting a book on gear

Done at the Arcane Anvil. It costs one Essence of Magic every time, even at 100%, and no levels.

- A failed try uses up the Essence of Magic and one of the book's tries.
- When the last try fails, the book is gone. The gear is never harmed.
- A book replaces the same enchant on the gear only when its rarity or level is higher.

### Ascending a book

Done at the Arcane Table with an Ascension Shard. The shard's bonus is added to the book's ascension chance. If it fails, only the shard is lost.

Rarity and level take turns. A Rare level 1 book goes:

1. Epic shard: Epic level 1
2. Epic shard: Epic level 2
3. Legendary shard: Legendary level 2
4. Legendary shard: Legendary level 3

Every enchant has its own highest rarity and level. A book at its highest rarity takes shards of that rarity until its level is full too. S Class books can't become Divine.

## Vanilla blocks

- **Grindstone:** removes Common and Rare Spellbrew enchants. Epic and higher stay on.
- **Anvil:** gear with Spellbrew enchants can be repaired, but the enchants can't be moved or raised. The "Too Expensive!" limit is removed.
- **Enchanting table:** never gives Spellbrew enchants.

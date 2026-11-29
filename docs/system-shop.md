# System shop presentation and progression

The Player System Normal shop displays item icons from server-supplied ItemStacks,
including the spell or Epic Fight skill components. Hover an icon to inspect the
normal item tooltip. Purchases still use Player System's original offer IDs, coins,
discounts, rank requirements, stock limits and inventory checks. Icons are previews;
they do not grant items or make unavailable goods buyable.

Daily stock shows four rows at a time. Scroll over the listings to browse additional
offers; the range above the rows shows the current position. When more than four
offers are available, a scrollbar appears along the right edge. Its thumb shows
the visible share and position in the stock list. Drag the thumb to browse, or
click the track above/below it to move four offers at a time. The scrollbar and
mouse wheel share the same position. Closing the shop or changing its stock ends
an active drag. No scrollbar is shown for the original four-offer stock. Basics retains its
existing page buttons and also supports scrolling. Scrolling over the left menu
still uses Player System's original tab navigation. Purchase buttons belong to the
currently visible offers, including after a refresh or stock upgrade.

## Expanded Stock skill

Open **Skills → Learnable**, select **System** (or All), select **Expanded Stock**
and use **Buy**. After buying tier I, select the same skill in **Learned** and use
**Upgrade to II**, then **Upgrade to III**. There is one skill with three levels.

| Tier | Required grade | Coin cost | Daily offers |
| --- | --- | ---: | ---: |
| I | G+ | 1,656 | 8 |
| II | F+ | 3,312 | 12 |
| III | E+ | 6,624 | 16 |

These are grade requirements, not player-level requirements. Prices are fixed and
are not reduced by shop discounts. The server enforces grade, coin balance,
purchase location and the tier cap. Skill points, random rewards and ordinary
skill training cannot buy these levels. The native coin currency is used.

Existing purchases of Expanded Stock I/II/III migrate automatically to the highest
purchased level of the combined skill. Old definitions remain only to read saved
data; they are hidden from the catalogue and cannot be bought. Migration does not
charge coins, remove other skills or downgrade an already-owned combined level.
No new world is required.

The `riftfall:shop_stock` passive supplies four extra offers per level, capped at
16 total offers. Upgrades extend the existing seeded draw, preserving its existing
offers and purchase limits rather than rerolling it. Rarity weights and refresh
rules are unchanged. The wire limit is 16 offers; preview packets are bounded to
16 daily offers plus 18 Basics entries. Client caches clear on disconnect.

## Spell scroll stock

All of these offers have stock 1 and rotate alongside ordinary goods. Entries are
server-datapack configurable under `data/riftfall/playersystem/shop`.

| Offers | Base coin prices | Weight per entry | Minimum ranks |
| --- | --- | --- | --- |
| Iron's scrolls, level 1 | 160–300 | 3 | G− / F− |
| Advanced Iron's scrolls | 650–1,000 | 1 | D− / C− |
| Quintessence formulas | 1,200–2,600 | 2 | F− through B− |

Iron's uses the same scroll item for one-use casting and for inscription into its
spellbooks. The advanced offers contain Firebolt V, Heal V, Electrocute V,
Fireball V, Teleport III and Lightning Bolt III. There is no fabricated separate
page item. Normal Iron's spellbook capacity, casting and inscription rules apply.

Quintessence formulas include Blink, Doorway, Recall, Tame, Gate Anchor and Portal
Shot. Read their scrolls to learn them permanently, then use the Codex's Formulas
list and Grimoire. Buying a scroll does not bypass awakening or required cores.
They cost more than the Iron's offers and are rare, but have a slightly higher
weight than the advanced Iron's scrolls. More stock slots provide more draws, not a
guaranteed scroll or skill book.

## Read-only Luck

The Status tab shows the player's live Minecraft Luck attribute, including
passive skills, equipment and temporary effects. A small server update sends a new
total when it changes. Luck has no spend-point button and is not added to Player
System's five allocatable stats. Player System has no separate Charm/Charisma stat;
Lucky Charm is an item that adds Luck, rather than a second attribute.

Luck is not currently part of the shop sampler. Its proposed rarity-weight bonus
is a separate balancing decision, not part of the slot upgrades.

## Verification

Native checks buy all three levels through SkillShopService, verify exact plus-grade
requirements, insufficient-coin refusals, fixed charges, legacy migration, 4/8/12/16
stock and wire round trips, preserve the original offers, reject tree learning and ordinary training,
validate every scroll's spell component and purchase an offered scroll with coins.
Client checks cover item icons, scrolling to the last offer, matching purchase
buttons and read-only Luck updates. Temporary QA fixtures are excluded from the
release jar.

## Titles

Title rewards cannot be purchased. They are filtered from the authoritative shop
catalogue, including both stock tabs and purchase validation. Existing titles remain
owned. The [title inventory](player-system-titles.md) lists all 17 bundled Player
System titles for a later acquisition-design discussion.

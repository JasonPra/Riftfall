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

## Expanded Stock skills

Open **Skills → Learnable**, select the **System** category (or All), then select
Expanded Stock I, II or III and use its **Buy** button. Buy them in order.
The upgrades appear in this catalogue to expose the native coin-purchase button;
they have no skill-point Learn button. This works with existing saves.
They expand daily stock from 4 to 8, 12 and 16 offers. Their native rarities are
G, F and E, so Player System controls prices, rank gates and discounts. These are
single-level permanent system upgrades, with no attribute-point or skill-tree
purchase path and no random skill rewards. The native class-only exclusion is used
to keep them out of those pools, with a narrowly scoped skill-shop exception for
these three IDs. Mob use is disabled.

The `riftfall:shop_stock` passive effect supplies the extra offer count. Only the
highest active owned tier applies, so the upgrades do not stack to 28 slots. An upgrade
extends the existing seeded draw: the original four offers and their purchase
limits are retained. It does not upgrade the rarity weights or grant a free reroll.
Daily refreshes keep their original price and limits. The wire limit is 16 offers;
item preview packets are bounded to the 16 daily offers plus 18 Basics entries.
Both caches clear when the player disconnects.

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

Native checks buy all three upgrades through SkillShopService, verify 4/8/12/16
stock and wire round trips, preserve the original offers, reject tree learning,
validate every scroll's spell component and purchase an offered scroll with coins.
Client checks cover item icons, scrolling to the last offer, matching purchase
buttons and read-only Luck updates. Temporary QA fixtures are excluded from the
release jar.

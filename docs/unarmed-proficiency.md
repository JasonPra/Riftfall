# Unarmed proficiency

Find **Unarmed Proficiency** in Player System's Skills menu, in the Combat category. It is available after awakening with no parent skill or class requirement. Both first learning and subsequent upgrades offer two alternatives: one skill point or coin training. Coin training obeys the normal system-shop access restriction. Both routes advance the same saved skill level, from 0 to 100; each level represents one percentage point of proficiency. Mixing routes cannot stack separate benefits.

At level 0, empty-main-hand attacks have 55% normal attack speed and 50% normal damage. Those baseline multipliers rise linearly to 100% at mastery. The contribution of Player System Strength to melee damage and Agility to attack speed also scales from 0% to 100% with proficiency, before applying the baseline multiplier. Movement speed and mining speed remain unchanged. Equipped weapons retain their normal bonuses.

Coin cost for the next level `n` is `100 + 20n + 2n²`: 122 for level 1, 6,100 for level 50, and 22,100 for level 100. A player can instead invest 100 skill points across the entire path. Coin training and point upgrades both stop at mastery and charge nothing after the cap or when validation fails.

The native Player System JSON codec accepts a maximum of ten levels. The data file uses ten, with a targeted compatibility accessor exposing 100 only for this skill. Its native saved skill counter, UI view and upgrades use that effective cap; other skills retain their original caps. The passive is permanent training and has no on/off toggle.

# Reusable entity glow

`client.EntityGlow` adds a colored emissive shader overlay to an Epic Fight living
entity. It uses Minecraft's full-bright eye shader through Epic Fight's decoration
API, following the entity's animated mesh. It does not change gameplay state.

Call on the client after the entity patch exists:

```java
var effect = ResourceLocation.parse("riftfall:my_effect");
EntityGlow.apply(entity, effect, () -> myEffectIsActive());
// Optional ARGB color: alpha controls intensity. Default is 0x80FF2020 (red).
EntityGlow.apply(entity, effect, 0x800080FF, () -> myEffectIsActive());
EntityGlow.clear(entity, effect);
```

An effect ID owns one overlay; applying it again replaces that effect. Different
IDs can coexist. `apply` returns false if the entity has no Epic Fight patch yet;
call again after initialization in that case. The active predicate is evaluated
while rendering; inactive, dead and invisible entities do not show the overlay.
Overlays belong to their entity patch and disappear when that entity unloads.

The orc uses `riftfall:stomp_commit`. An explicit server commitment notification enables the
default red glow for the last two windup frames, then release or cancellation
clears it. The flash does not depend on estimating the deadline from packet arrival. Poise itself remains server-authoritative. The stomp's boot keeps
its sole facing the ground and toes facing forward during lift, contact and
recovery; the animation duration and attack cadence are unchanged.

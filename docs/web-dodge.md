# Webbing and Epic Fight dodges

A player whose body overlaps a cobweb cannot activate Epic Fight roll, step or
knockdown-recovery dodges. The skill's executable-state check runs on both client
and server, before the normal skill/resource execution path. Removing the web or
moving free restores the original dodge eligibility immediately.

The overlap check includes the entire current bounding box, including upper-body
webs. A neighboring web that does not overlap the body does not block dodging.
It checks loaded blocks only and recognizes vanilla `WebBlock` and subclasses.
Player System's spider traps place vanilla cobwebs, so they use this same rule.

If a dodge is already running when a web catches the actor, its animation-driven
movement becomes zero while the actor overlaps that web. The animation finishes
normally; a canceled input does not spend stamina. Ordinary web escape methods,
such as breaking the block or slowly walking free, keep their existing behavior.

Implementation: `WebDodgeRestriction`, `WebDodgeSkillMixin` and
`WebDodgeMotionMixin`. Other action-animation movement retains its native rules.

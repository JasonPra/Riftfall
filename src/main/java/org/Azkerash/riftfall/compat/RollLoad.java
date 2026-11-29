package org.Azkerash.riftfall.compat;

/** Weight is Epic Fight's equipped load above its default forty-unit body weight. */
public final class RollLoad {
    public enum Tier {
        LIGHT(1F, 1F, 1F, .10F, .30F),
        MEDIUM(.85F, .90F, 1.15F, .12F, .20F),
        HEAVY(.60F, .70F, 1.35F, .16F, .10F);
        public final float speed, distance, stamina, invulnerabilityStart, invulnerabilityDuration;

        Tier(float speed, float distance, float stamina, float start, float duration) {
            this.speed = speed;
            this.distance = distance;
            this.stamina = stamina;
            this.invulnerabilityStart = start;
            this.invulnerabilityDuration = duration;
        }

        public boolean invulnerable(float animationTime) {
            float seconds = animationTime / speed;
            return seconds >= invulnerabilityStart
                    && seconds < invulnerabilityStart + invulnerabilityDuration;
        }
    }

    public static Tier tier(double equipmentWeight) {
        double weight =
                Double.isFinite(equipmentWeight) ? Math.max(0, equipmentWeight) : Double.MAX_VALUE;
        return weight <= 20 ? Tier.LIGHT : weight <= 40 ? Tier.MEDIUM : Tier.HEAVY;
    }

    private RollLoad() {}
}

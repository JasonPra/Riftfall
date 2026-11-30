package org.Azkerash.riftfall.gathering;

/** Production targets, independent of recipes, storage layout or the job provider. */
public final class SmithingPolicy {
    public enum Role {
        BLACKSMITH,
        TOOLSMITH,
        ARMORER
    }

    public enum Material {
        IRON,
        STONE,
        WOOD,
        NONE
    }

    public record Stock(int usable, int reservedOutgoing, int inProduction, int incoming) {
        public Stock {
            if (usable < 0 || reservedOutgoing < 0 || inProduction < 0 || incoming < 0)
                throw new IllegalArgumentException("Negative production stock");
        }
    }

    public static int missing(Role role, boolean standardTool, int requested, Stock stock) {
        if (requested < 0) throw new IllegalArgumentException("Negative demand");
        int target = Math.max(role == Role.TOOLSMITH && standardTool ? 5 : 0, requested);
        long available =
                Math.max(0L, (long) stock.usable() - stock.reservedOutgoing())
                        + (long) stock.inProduction()
                        + stock.incoming();
        return (int) Math.max(0L, (long) target - available);
    }

    public static Material material(
            int iron, int stone, int planks, int heads, boolean stoneToolAllowed) {
        if (heads < 1 || iron < 0 || stone < 0 || planks < 0)
            throw new IllegalArgumentException("Invalid material quantity");
        if (iron >= heads) return Material.IRON;
        if (!stoneToolAllowed) return Material.NONE;
        if (stone >= heads) return Material.STONE;
        return planks >= heads ? Material.WOOD : Material.NONE;
    }

    public static int treeWorkTicks(int logs, boolean axe) {
        if (logs < 1) throw new IllegalArgumentException("Empty tree");
        return Math.multiplyExact(logs, axe ? 12 : 120);
    }

    private SmithingPolicy() {}
}

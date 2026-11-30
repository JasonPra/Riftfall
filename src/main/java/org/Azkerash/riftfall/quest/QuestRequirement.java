package org.Azkerash.riftfall.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;

/** Inventory and event-counter objectives share the same progress and receipt UI. */
public interface QuestRequirement {
    Item icon();

    int required();

    int current(Container inventory, CompoundTag progress);

    record ItemsOf(Item icon, int required) implements QuestRequirement {
        public ItemsOf {
            if (required < 1) {
                throw new IllegalArgumentException("Quantity must be positive");
            }
        }

        public int current(Container inventory, CompoundTag progress) {
            return count(inventory, icon);
        }
    }

    /** A profession-specific tool; worn-out or wrong tools do not satisfy supply orders. */
    record Equipment(Item icon, int minimumDurability) implements QuestRequirement {
        public Equipment {
            if (minimumDurability < 1)
                throw new IllegalArgumentException("Minimum durability must be positive");
        }

        public boolean accepts(ItemStack stack) {
            if (usable(stack) < minimumDurability) return false;
            if (stack.is(icon)) return true;
            if (icon == Items.WOODEN_AXE) return stack.getItem() instanceof AxeItem;
            if (!(stack.getItem() instanceof PickaxeItem)) return false;
            var block =
                    icon == Items.WOODEN_PICKAXE
                            ? net.minecraft.world.level.block.Blocks.STONE
                            : icon == Items.STONE_PICKAXE
                                    ? net.minecraft.world.level.block.Blocks.IRON_ORE
                                    : icon == Items.IRON_PICKAXE
                                            ? net.minecraft.world.level.block.Blocks.DIAMOND_ORE
                                            : icon == Items.DIAMOND_PICKAXE
                                                    ? net.minecraft.world.level.block.Blocks
                                                            .OBSIDIAN
                                                    : null;
            return block != null && stack.isCorrectToolForDrops(block.defaultBlockState());
        }

        public int required() {
            return 1;
        }

        public int current(Container inventory, CompoundTag progress) {
            for (int i = 0; i < slots(inventory); i++) {
                var s = inventory.getItem(i);
                if (accepts(s)) return 1;
            }
            return 0;
        }
    }

    /** A single replacement tool, rather than a project-wide durability budget. */
    record Tool(int minimumDurability) implements QuestRequirement {
        public Tool {
            if (minimumDurability < 1) {
                throw new IllegalArgumentException("Minimum durability must be positive");
            }
        }

        public Item icon() {
            return Items.IRON_PICKAXE;
        }

        public int required() {
            return 1;
        }

        public int current(Container inventory, CompoundTag progress) {
            for (int i = 0; i < slots(inventory); i++) {
                if (usable(inventory.getItem(i)) >= minimumDurability) {
                    return 1;
                }
            }
            return 0;
        }
    }

    record Durability(int required) implements QuestRequirement {
        public Durability {
            if (required < 1) {
                throw new IllegalArgumentException("Durability must be positive");
            }
        }

        public Item icon() {
            return Items.IRON_PICKAXE;
        }

        public int current(Container inventory, CompoundTag progress) {
            int value = 0;
            for (int i = 0; i < slots(inventory); i++) {
                value += usable(inventory.getItem(i));
            }
            return value;
        }
    }

    record Counter(Item icon, String key, int required) implements QuestRequirement {
        public Counter {
            if (required < 1) {
                throw new IllegalArgumentException("Counter target must be positive");
            }
        }

        public int current(Container inventory, CompoundTag progress) {
            return Math.max(0, progress.getInt(key));
        }
    }

    static int slots(Container inventory) {
        return inventory instanceof Inventory ? 36 : inventory.getContainerSize();
    }

    static int count(Container inventory, Item item) {
        int n = 0;
        for (int i = 0; i < slots(inventory); i++) {
            if (inventory.getItem(i).is(item)) {
                n += inventory.getItem(i).getCount();
            }
        }
        return n;
    }

    static int usable(ItemStack stack) {
        return stack.getItem() instanceof DiggerItem
                ? Math.max(0, stack.getMaxDamage() - stack.getDamageValue())
                : 0;
    }

    static boolean complete(
            java.util.List<QuestRequirement> objectives,
            Container inventory,
            CompoundTag progress) {
        return objectives.stream().allMatch(r -> r.current(inventory, progress) >= r.required());
    }
}

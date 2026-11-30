package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.settlement.SmithingWorkshop;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

public final class Smithing {
    public record House(
            long village, CompoundTag building, WorkshopStorage room, StockChest sales) {}

    public static int role(VillageResident n) {
        var p = n.getVillagerData().getProfession();
        return p == VillagerProfession.WEAPONSMITH
                ? 0
                : p == VillagerProfession.TOOLSMITH ? 1 : p == VillagerProfession.ARMORER ? 2 : -1;
    }

    public static boolean profession(VillageResident n) {
        return role(n) >= 0;
    }

    public static House workplace(VillageResident n) {
        if (!profession(n) || !(n.level() instanceof ServerLevel l)) return null;
        var job = n.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (job.isEmpty()
                || job.get().dimension() != l.dimension()
                || net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(
                                l.getBlockState(job.get().pos()))
                        .filter(n.getVillagerData().getProfession().heldJobSite())
                        .isEmpty()) return null;
        var data = VillageConstructionData.get(l);
        for (var e : data.records().entrySet()) {
            var b = e.getValue().getCompound("Buildings").getCompound("smithing_workshop");
            int[] a = b.getIntArray("Bounds");
            if (a.length != 6
                    || !new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5])
                            .isInside(job.get().pos())
                    || !ProductionWorkplaces.intact(l, b)) continue;
            var root = e.getValue();
            if (!root.hasUUID("SmithingStoresOwner")) {
                root.putUUID("SmithingStoresOwner", UUID.randomUUID());
                data.setDirty();
            }
            var room =
                    WorkshopStorage.at(
                            l, b, SmithingWorkshop.BINS, root.getUUID("SmithingStoresOwner"));
            var p = ArchitectProjects.worldPosition(b, SmithingWorkshop.SALES.get(role(n)));
            if (room == null
                    || !(l.getBlockEntity(p) instanceof StockChest sale)
                    || sale.owner() != null && !sale.owner().equals(n.getUUID())) return null;
            sale.claim(n.getUUID());
            n.getPersistentData().putLong("WorkerVillage", e.getKey());
            n.getPersistentData().putLong("MerchantStockPos", p.asLong());
            n.getPersistentData().putBoolean("MerchantStockSeeded", true);
            return new House(e.getKey(), b, room, sale);
        }
        var start = ArchitectProjects.start(l, job.get().pos());
        if (start.isValid()) {
            var r = data.village(start.getChunkPos().toLong());
            var req = r.getCompound("WorkplaceRequests");
            req.putBoolean("smithing_workshop", true);
            r.put("WorkplaceRequests", req);
            data.setDirty();
        }
        return null;
    }

    static final int IRON_RESERVE = 2 * 64;

    /** One reserve across the room, not a reserve duplicated in every chest. */
    static int reservedIron(StockChest stock) {
        if (!(stock.getLevel() instanceof ServerLevel l) || stock.owner() == null) return -1;
        for (var root : VillageConstructionData.get(l).records().values()) {
            if (!root.hasUUID("SmithingStoresOwner")
                    || !root.getUUID("SmithingStoresOwner").equals(stock.owner())) continue;
            var b = root.getCompound("Buildings").getCompound("smithing_workshop");
            if (b.getIntArray("Bounds").length != 6) continue;
            int remaining = IRON_RESERVE;
            for (var local : SmithingWorkshop.BINS) {
                var pos = ArchitectProjects.worldPosition(b, local);
                if (pos.equals(stock.getBlockPos()))
                    return Math.min(remaining, count(stock, Items.IRON_INGOT));
                if (l.hasChunkAt(pos)
                        && l.getBlockEntity(pos) instanceof StockChest bin
                        && stock.owner().equals(bin.owner()))
                    remaining = Math.max(0, remaining - count(bin, Items.IRON_INGOT));
            }
        }
        return -1;
    }

    static boolean usesSharedStore(VillageResident n, StockChest stock) {
        if (!profession(n) || !(n.level() instanceof ServerLevel l)) return false;
        var root =
                VillageConstructionData.get(l)
                        .village(n.getPersistentData().getLong("WorkerVillage"));
        if (!root.hasUUID("SmithingStoresOwner")
                || !root.getUUID("SmithingStoresOwner").equals(stock.owner())) return false;
        var job = n.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        var a =
                root.getCompound("Buildings")
                        .getCompound("smithing_workshop")
                        .getIntArray("Bounds");
        return a.length == 6
                && job.isPresent()
                && job.get().dimension() == l.dimension()
                && new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5]).isInside(job.get().pos());
    }

    static int count(Container c, Item item) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++)
            if (c.getItem(i).is(item)
                    && (!c.getItem(i).isDamageableItem()
                            || c.getItem(i).getMaxDamage() - c.getItem(i).getDamageValue() >= 32))
                n += c.getItem(i).getCount();
        return n;
    }

    static boolean tool(Item item) {
        return item instanceof DiggerItem
                || item == Items.SHEARS
                || item == Items.BUCKET
                || item == Items.FLINT_AND_STEEL;
    }

    static boolean owns(int role, Item item) {
        return role == 1
                ? tool(item)
                : role == 2
                        ? item instanceof ArmorItem
                                && ((ArmorItem) item).getMaterial()
                                        != net.minecraft.world.item.ArmorMaterials.LEATHER
                        : new ItemStack(item).is(net.neoforged.neoforge.common.Tags.Items.INGOTS)
                                || item instanceof SwordItem
                                || item instanceof ShieldItem
                                || item == Items.IRON_BARS
                                || item == Items.CHAIN
                                || item == Items.IRON_NUGGET
                                || item == Items.GOLD_NUGGET;
    }

    static List<Item> defaults(int role) {
        if (role == 0) {
            var out =
                    new ArrayList<Item>(
                            List.of(Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.SHIELD));
            var kite =
                    BuiltInRegistries.ITEM.get(
                            net.minecraft.resources.ResourceLocation.parse(
                                    "riftfall:guard_kite_shield"));
            if (kite != Items.AIR) out.add(kite);
            return out;
        }
        if (role == 2)
            return List.of(
                    Items.IRON_HELMET,
                    Items.IRON_CHESTPLATE,
                    Items.IRON_LEGGINGS,
                    Items.IRON_BOOTS,
                    Items.DIAMOND_HELMET,
                    Items.DIAMOND_CHESTPLATE,
                    Items.DIAMOND_LEGGINGS,
                    Items.DIAMOND_BOOTS);
        return List.of(
                Items.IRON_PICKAXE,
                Items.IRON_AXE,
                Items.IRON_SHOVEL,
                Items.IRON_HOE,
                Items.SHEARS,
                Items.BUCKET,
                Items.FLINT_AND_STEEL,
                Items.DIAMOND_PICKAXE,
                Items.DIAMOND_AXE,
                Items.DIAMOND_SHOVEL,
                Items.DIAMOND_HOE);
    }

    static boolean standard(Item item) {
        return item == Items.IRON_PICKAXE
                || item == Items.IRON_AXE
                || item == Items.IRON_SHOVEL
                || item == Items.IRON_HOE
                || item == Items.SHEARS
                || item == Items.BUCKET
                || item == Items.FLINT_AND_STEEL;
    }

    static Item canonical(Item item) {
        if (item == Items.WOODEN_PICKAXE || item == Items.STONE_PICKAXE) return Items.IRON_PICKAXE;
        if (item == Items.WOODEN_AXE || item == Items.STONE_AXE) return Items.IRON_AXE;
        if (item == Items.WOODEN_SHOVEL || item == Items.STONE_SHOVEL) return Items.IRON_SHOVEL;
        if (item == Items.WOODEN_HOE || item == Items.STONE_HOE) return Items.IRON_HOE;
        return item;
    }

    static int stockFamily(Container stock, Item item) {
        int n = 0;
        for (int i = 0; i < stock.getContainerSize(); i++) {
            var s = stock.getItem(i);
            if (canonical(s.getItem()) == canonical(item)
                    && (!s.isDamageableItem() || s.getMaxDamage() - s.getDamageValue() >= 32))
                n += s.getCount();
        }
        return n;
    }

    static Map<Item, Integer> demand(VillageResident n) {
        var out = new LinkedHashMap<Item, Integer>();
        var seen = new HashSet<CompoundTag>();
        for (var offer :
                QuestProviders.supplies(
                        QuestActor.npc(n, new SimpleContainer(9)),
                        n.getPersistentData().getLong("WorkerVillage"))) {
            if (!seen.add(offer.locator().copy())) continue;
            for (var r : offer.requirements())
                if (!(r instanceof QuestRequirement.Counter)
                        && !(r instanceof QuestRequirement.Durability)
                        && owns(role(n), r.icon()))
                    out.merge(canonical(r.icon()), r.required(), Integer::sum);
        }
        var orders = n.getPersistentData().getCompound("SmithRestock");
        for (String id : orders.getAllKeys()) {
            var item =
                    BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
            if (owns(role(n), item)) out.merge(item, orders.getInt(id), Math::max);
        }
        return out;
    }

    static Item substitute(Item item, Container stock) {
        if (!standard(item) || !(item instanceof DiggerItem)) return item;
        int heads =
                item == Items.IRON_PICKAXE || item == Items.IRON_AXE
                        ? 3
                        : item == Items.IRON_HOE ? 2 : 1;
        var tier =
                SmithingPolicy.material(
                        count(stock, Items.IRON_INGOT),
                        count(stock, Items.COBBLESTONE) + count(stock, Items.COBBLED_DEEPSLATE),
                        64,
                        heads,
                        true);
        if (tier == SmithingPolicy.Material.IRON) return item;
        boolean stone = tier == SmithingPolicy.Material.STONE;
        return item == Items.IRON_PICKAXE
                ? (stone ? Items.STONE_PICKAXE : Items.WOODEN_PICKAXE)
                : item == Items.IRON_AXE
                        ? (stone ? Items.STONE_AXE : Items.WOODEN_AXE)
                        : item == Items.IRON_HOE
                                ? (stone ? Items.STONE_HOE : Items.WOODEN_HOE)
                                : (stone ? Items.STONE_SHOVEL : Items.WOODEN_SHOVEL);
    }

    static CraftingPlan.Grid recipe(
            ServerLevel l, Container stock, Item item, Set<Item> seen, int depth) {
        if (depth > 4 || !seen.add(item)) return null;
        var recipes =
                l.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                        .filter(r -> r.value().getResultItem(l.registryAccess()).is(item))
                        .toList();
        for (var r : recipes) {
            var grid = CraftingPlan.grid(l, stock, r);
            if (grid != null) return grid;
        }
        for (var r : recipes) {
            // Count repeated ingredients against copies. One remaining stick must not block
            // making the second stick needed by a pickaxe or an axe.
            var remaining =
                    org.Azkerash.riftfall.inventory.InventoryTransactions.copy(
                            stock, stock.getContainerSize());
            for (var ing : r.value().getIngredients()) {
                if (ing.isEmpty()) continue;
                var found = remaining.stream().filter(s -> !s.isEmpty() && ing.test(s)).findFirst();
                if (found.isPresent()) {
                    found.get().shrink(1);
                    continue;
                }
                for (var s : ing.getItems())
                    if (s.is(net.minecraft.tags.ItemTags.PLANKS) || s.is(Items.STICK)) {
                        var grid = recipe(l, stock, s.getItem(), new HashSet<>(seen), depth + 1);
                        if (grid != null) return grid;
                    }
            }
        }
        return null;
    }

    public static boolean canMake(VillageResident n, Item item) {
        return profession(n)
                && owns(role(n), item)
                && n.level().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                        .anyMatch(r -> r.value().getResultItem(n.registryAccess()).is(item));
    }

    public static boolean request(VillageResident n, Item item, int count) {
        if (!profession(n)
                || !owns(role(n), item)
                || count < 1
                || count > 5
                || workplace(n) == null
                || !((ServerLevel) n.level())
                        .getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                                .anyMatch(
                                        r -> r.value().getResultItem(n.registryAccess()).is(item)))
            return false;
        var orders = n.getPersistentData().getCompound("SmithRestock");
        orders.putInt(
                BuiltInRegistries.ITEM.getKey(item).toString(),
                Math.max(count, orders.getInt(BuiltInRegistries.ITEM.getKey(item).toString())));
        n.getPersistentData().put("SmithRestock", orders);
        return true;
    }

    public static void offers(VillageResident n) {
        if (!profession(n)) return;
        var offers = n.getOffers();
        var items = new LinkedHashSet<Item>(defaults(role(n)));
        var h = workplace(n);
        if (h != null)
            for (int i = 0; i < h.sales().getContainerSize(); i++)
                if (!h.sales().getItem(i).isEmpty()) items.add(h.sales().getItem(i).getItem());
        for (var item : items)
            if (offers.stream()
                    .noneMatch(
                            o ->
                                    ItemStack.isSameItemSameComponents(
                                            o.getResult(), new ItemStack(item)))) {
                int price =
                        item instanceof ArmorItem
                                ? 8
                                : item instanceof DiggerItem
                                        ? 4
                                        : item instanceof SwordItem ? 5 : 2;
                offers.add(
                        new MerchantOffer(
                                new ItemCost(Items.EMERALD, price),
                                new ItemStack(item),
                                100000,
                                0,
                                0));
            }
    }

    private Smithing() {}
}

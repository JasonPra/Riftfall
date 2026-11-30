package org.Azkerash.riftfall.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import org.Azkerash.riftfall.association.AssociationReputation;
import org.Azkerash.riftfall.construction.*;

@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class ArchitectQuestScreen extends AbstractContainerScreen<ArchitectQuestMenu> {
    private final java.util.List<Button> orderButtons = new java.util.ArrayList<>();
    private int offset;
    private boolean factions, dragging;
    private Button accept, donate, begin, claim, hunting, appraisal, work;

    public ArchitectQuestScreen(ArchitectQuestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(ConstructionContent.QUEST.get(), ArchitectQuestScreen::new);
    }

    private Component text(String key, Object... args) {
        return Component.translatable("gui.riftfall.architect." + key, args);
    }

    private Button button(String key, int id, int x, int y, int w) {
        return addRenderableWidget(
                Button.builder(text(key), b -> send(id))
                        .bounds(leftPos + x, topPos + y, w, 20)
                        .build());
    }

    private void send(int id) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void init() {
        imageWidth = Math.min(390, width - 12);
        imageHeight = Math.min(240, height - 12);
        super.init();
        orderButtons.clear();
        for (int row = 0; row < rows(); row++) {
            final int index = row;
            orderButtons.add(
                    addRenderableWidget(
                            Button.builder(
                                            text("claim_order"),
                                            b -> {
                                                int selected = offset + index;
                                                if (selected < menu.count()) {
                                                    send(100 + menu.orderIndex(selected));
                                                }
                                            })
                                    .bounds(
                                            leftPos + imageWidth - 104,
                                            topPos + 59 + row * 20,
                                            78,
                                            18)
                                    .build()));
        }
        int half = (imageWidth - 30) / 2;
        work = button("work_rewards", 7, imageWidth - 190, 8, 74);
        accept = button("accept", 0, 10, imageHeight - 26, half);
        donate = button("donate", 1, 10, imageHeight - 26, half);
        begin = button("begin", 2, 20 + half, imageHeight - 26, half);
        claim = button("claim", 3, 10, imageHeight - 26, imageWidth - 20);
        hunting = button("hunting_letter", 5, 10, imageHeight - 50, half);
        appraisal = button("appraisal_letter", 6, 20 + half, imageHeight - 50, half);
        addRenderableWidget(
                Button.builder(
                                text("reputation"),
                                b -> {
                                    factions = !factions;
                                })
                        .bounds(leftPos + imageWidth - 108, topPos + 8, 98, 20)
                        .build());
    }

    private int rows() {
        return Math.max(1, (imageHeight - (menu.value(18) == 1 ? 150 : 108)) / 20);
    }

    private int maximum() {
        return Math.max(0, menu.count() - rows());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        offset = Math.clamp(offset, 0, maximum());
        int s = menu.stage();
        work.active = menu.value(0) == 1;
        accept.visible = !factions && s == 0;
        donate.visible = false;
        begin.visible = false;
        claim.visible = !factions && s == 3;
        claim.active = menu.value(12) >= menu.value(9);
        hunting.visible = appraisal.visible = claim.visible && !claim.active;
        for (int row = 0; row < orderButtons.size(); row++) {
            var button = orderButtons.get(row);
            int i = offset + row;
            button.visible = !factions && s <= 2 && row < rows() && i < menu.count();
            if (button.visible) {
                button.setMessage(
                        text(
                                menu.owned(i)
                                        ? menu.ready(i) ? "hand_in_order" : "open_ledger"
                                        : "claim_order"));
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff8cabb2);
        g.fill(
                leftPos + 2,
                topPos + 2,
                leftPos + imageWidth - 2,
                topPos + imageHeight - 2,
                0xff10232c);
        g.drawString(font, title, leftPos + 10, topPos + 12, 0xffead5a2, false);
        if (factions) {
            g.drawWordWrap(
                    font,
                    text("faction_intro"),
                    leftPos + 12,
                    topPos + 40,
                    imageWidth - 24,
                    0xffc4d3d7);
            var names = new String[] {"main", "architects", "hunting", "appraisal"};
            for (int i = 0; i < 4; i++) {
                int points = menu.value(13 + i);
                g.drawString(
                        font,
                        Component.translatable("faction.riftfall." + names[i]),
                        leftPos + 14 + (i == 0 ? 0 : 10),
                        topPos + 78 + i * 25,
                        i == 0 ? 0xffe8c98b : 0xffc8d9d2,
                        false);
                g.drawString(
                        font,
                        text(
                                "standing",
                                points,
                                Component.translatable(
                                        "faction.riftfall.standing."
                                                + AssociationReputation.standing(points))),
                        leftPos + imageWidth - 150,
                        topPos + 78 + i * 25,
                        0xffa8c6d2,
                        false);
            }
            g.drawString(
                    font,
                    text("reserve", menu.value(17)),
                    leftPos + 14,
                    topPos + imageHeight - 28,
                    0xffe0c08b,
                    false);
            return;
        }
        int s = menu.stage();
        String kind =
                switch (menu.value(3)) {
                    case 1 -> "association";
                    case 2 -> "jailhouse";
                    case 3 -> "repairs";
                    case 4 -> "forester";
                    case 5 -> "relocation";
                    case 6 -> "demolition";
                    default -> "workshop";
                };
        g.drawString(
                font,
                menu.value(3) == 6 && s == 2
                        ? text("demolition.phase." + menu.value(20))
                        : menu.value(3) == 5 && s == 2
                                ? text("relocation.phase." + menu.value(20))
                                : text("stage." + s, text("kind." + kind)),
                leftPos + 12,
                topPos + 37,
                0xffe4ce99,
                false);
        if (s <= 2) {
            offset = Math.clamp(offset, 0, maximum());
            int right = leftPos + imageWidth - 24;
            for (int row = 0; row < rows() && offset + row < menu.count(); row++) {
                int i = offset + row, y = topPos + 59 + row * 20;
                g.renderItem(menu.item(i), leftPos + 12, y);
                String name =
                        Component.translatable(
                                        "order.riftfall."
                                                + MaterialOrders.Category.values()[menu.category(i)]
                                                        .name()
                                                        .toLowerCase())
                                .getString();
                if (menu.foundation(i)) {
                    name = text("foundation_order", name).getString();
                }
                name = font.plainSubstrByWidth(name, imageWidth - 145);
                g.drawString(font, name, leftPos + 34, y + 4, 0xffdce3d5, false);
            }

            if (maximum() > 0) {
                int top = topPos + 58, bottom = top + rows() * 20;
                g.fill(right + 8, top, right + 12, bottom, 0xff263e4a);
                int size = Math.max(15, (bottom - top) * rows() / menu.count()),
                        thumb = top + (bottom - top - size) * offset / maximum();
                g.fill(right + 7, thumb, right + 13, thumb + size, 0xff8eb4c7);
            }
            g.drawString(
                    font,
                    s == 2
                            ? text("progress", menu.value(5), menu.value(6))
                            : text("tools", menu.value(7), menu.value(8)),
                    leftPos + 12,
                    topPos + imageHeight - 45,
                    0xffb6c9d2,
                    false);
            if (menu.value(18) == 1)
                g.drawWordWrap(
                        font,
                        text("empty_container"),
                        leftPos + 12,
                        topPos + imageHeight - 84,
                        imageWidth - 24,
                        0xffe2bf88);
        } else if (s == 3) {
            g.drawWordWrap(
                    font,
                    text(
                            menu.value(19) == 1 ? "partial_reward" : "return_reward",
                            menu.value(9),
                            menu.value(10),
                            menu.value(11)),
                    leftPos + 12,
                    topPos + 65,
                    imageWidth - 24,
                    0xffc7d6d7);
            g.drawWordWrap(
                    font,
                    text("purse", menu.value(12)),
                    leftPos + 12,
                    topPos + 115,
                    imageWidth - 24,
                    0xffe2bf88);
        } else {
            g.drawWordWrap(
                    font,
                    text(s == 5 ? "no_site" : "idle"),
                    leftPos + 12,
                    topPos + 65,
                    imageWidth - 24,
                    0xffc7d6d7);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int x, int y) {}

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (!factions && menu.stage() <= 2 && maximum() > 0) {
            offset = Math.clamp(offset - (int) Math.signum(dy), 0, maximum());
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    private void drag(double y) {
        offset =
                Math.clamp(
                        (int) Math.round((y - topPos - 58) / (rows() * 20.0) * maximum()),
                        0,
                        maximum());
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (!factions
                && button == 0
                && maximum() > 0
                && x >= leftPos + imageWidth - 22
                && x <= leftPos + imageWidth - 8
                && y >= topPos + 58
                && y <= topPos + 58 + rows() * 20) {
            dragging = true;
            drag(y);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging) {
            drag(y);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }
}

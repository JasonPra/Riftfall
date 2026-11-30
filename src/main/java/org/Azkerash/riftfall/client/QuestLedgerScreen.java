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

import org.Azkerash.riftfall.quest.*;

@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class QuestLedgerScreen extends AbstractContainerScreen<QuestLedgerMenu> {
    private int offset;
    private Button handIn;
    private boolean dragging;

    public QuestLedgerScreen(QuestLedgerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(QuestContent.LEDGER_MENU.get(), QuestLedgerScreen::new);
    }

    private int rows() {
        return Math.max(1, (imageHeight - 100) / 20);
    }

    private int max() {
        return Math.max(0, menu.value(1) - rows());
    }

    private void send(int id) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void init() {
        imageWidth = Math.min(370, width - 12);
        imageHeight = Math.min(230, height - 12);
        super.init();
        int half = (imageWidth - 30) / 2;
        handIn =
                addRenderableWidget(
                        Button.builder(
                                        Component.translatable("gui.riftfall.ledger.hand_in"),
                                        b -> send(0))
                                .bounds(leftPos + 10, topPos + imageHeight - 28, half, 20)
                                .build());
        addRenderableWidget(
                Button.builder(Component.translatable("gui.riftfall.ledger.abandon"), b -> send(1))
                        .bounds(leftPos + 20 + half, topPos + imageHeight - 28, half, 20)
                        .build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        handIn.active = menu.value(0) == 1 && menu.value(2) == 1 && menu.value(3) == 1;
        offset = Math.clamp(offset, 0, max());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff92764c);
        g.fill(
                leftPos + 2,
                topPos + 2,
                leftPos + imageWidth - 2,
                topPos + imageHeight - 2,
                0xffeadbb9);
        g.drawString(font, title, leftPos + 12, topPos + 12, 0xff493c2e, false);
        if (menu.value(0) == 0) {
            g.drawWordWrap(
                    font,
                    Component.translatable("gui.riftfall.ledger.closed"),
                    leftPos + 12,
                    topPos + 45,
                    imageWidth - 24,
                    0xff604b35);
            return;
        }
        for (int row = 0; row < rows() && offset + row < menu.value(1); row++) {
            int i = offset + row, yy = topPos + 40 + row * 20;
            g.renderItem(menu.item(i), leftPos + 12, yy);
            String name =
                    font.plainSubstrByWidth(
                            (menu.isTool(i)
                                            ? Component.translatable(
                                                    "gui.riftfall.ledger.building_tool")
                                            : menu.isDurability(i)
                                                    ? Component.translatable(
                                                            "gui.riftfall.ledger.tool_durability")
                                                    : menu.item(i).getHoverName())
                                    .getString(),
                            imageWidth - 155);
            g.drawString(font, name, leftPos + 34, yy + 4, 0xff493c2e, false);
            int have = menu.value(6 + i * 5), need = menu.value(5 + i * 5);
            Component quantity =
                    Component.translatable(
                            menu.isDurability(i)
                                    ? "gui.riftfall.ledger.durability_count"
                                    : "gui.riftfall.ledger.item_count",
                            have,
                            need);
            g.drawString(
                    font,
                    quantity,
                    leftPos + imageWidth - 24 - font.width(quantity),
                    yy + 4,
                    have >= need ? 0xff2f7042 : 0xff97502e,
                    false);
        }
        if (max() > 0) {
            int top = topPos + 39, height = rows() * 20;
            g.fill(
                    leftPos + imageWidth - 15,
                    top,
                    leftPos + imageWidth - 10,
                    top + height,
                    0xffbcaa83);
            int size = Math.max(16, height * rows() / menu.value(1)),
                    thumb = top + (height - size) * offset / max();
            g.fill(
                    leftPos + imageWidth - 16,
                    thumb,
                    leftPos + imageWidth - 9,
                    thumb + size,
                    0xff765c3b);
        }
        g.drawWordWrap(
                font,
                Component.translatable(
                        menu.value(3) == 1
                                ? "gui.riftfall.ledger.exact"
                                : "gui.riftfall.ledger.return"),
                leftPos + 12,
                topPos + imageHeight - 62,
                imageWidth - 24,
                0xff604b35);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        int row = (mouseY - topPos - 40) / 20;
        if (mouseY >= topPos + 40
                && row >= 0
                && row < rows()
                && offset + row < menu.value(1)
                && mouseX >= leftPos + 10
                && mouseX < leftPos + imageWidth - 20
                && (menu.isDurability(offset + row)
                        || menu.isTool(offset + row)
                        || menu.isEquipment(offset + row))) {
            if (menu.isTool(offset + row) || menu.isEquipment(offset + row)) {
                g.renderComponentTooltip(
                        font,
                        java.util.List.of(
                                Component.translatable(
                                        menu.isEquipment(offset + row)
                                                ? "gui.riftfall.ledger.equipment_help"
                                                : "gui.riftfall.ledger.replacement_help",
                                        menu.minimumToolDurability(offset + row))),
                        mouseX,
                        mouseY);
                return;
            }
            int needed = menu.value(5 + (offset + row) * 5);
            int perPickaxe =
                    new net.minecraft.world.item.ItemStack(
                                    net.minecraft.world.item.Items.IRON_PICKAXE)
                            .getMaxDamage();
            g.renderComponentTooltip(
                    font,
                    java.util.List.of(
                            Component.translatable("gui.riftfall.ledger.tool_help"),
                            Component.translatable(
                                    "gui.riftfall.ledger.tool_estimate",
                                    (needed + perPickaxe - 1) / perPickaxe)),
                    mouseX,
                    mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int x, int y) {}

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        offset = Math.clamp(offset - (int) Math.signum(dy), 0, max());
        return true;
    }

    private void drag(double y) {
        offset =
                Math.clamp((int) Math.round((y - topPos - 39) / (rows() * 20.0) * max()), 0, max());
    }

    @Override
    public boolean mouseClicked(double x, double y, int b) {
        if (b == 0
                && max() > 0
                && x >= leftPos + imageWidth - 20
                && x <= leftPos + imageWidth - 6
                && y >= topPos + 39
                && y <= topPos + 39 + rows() * 20) {
            dragging = true;
            drag(y);
            return true;
        }
        return super.mouseClicked(x, y, b);
    }

    @Override
    public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        if (dragging) {
            drag(y);
            return true;
        }
        return super.mouseDragged(x, y, b, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int b) {
        dragging = false;
        return super.mouseReleased(x, y, b);
    }
}

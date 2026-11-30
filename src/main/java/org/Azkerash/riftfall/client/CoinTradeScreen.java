package org.Azkerash.riftfall.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import org.Azkerash.riftfall.economy.*;

/** A wallet-based merchant ledger with real stock and a visible draggable scroll bar. */
@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class CoinTradeScreen extends AbstractContainerScreen<CoinTradeMenu> {
    private static final int ROWS = 4, ROW_HEIGHT = 38;
    private final Button[] actions = new Button[ROWS];
    private int scroll;

    public CoinTradeScreen(CoinTradeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 360;
        imageHeight = 220;
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(VillageEconomy.TRADE.get(), CoinTradeScreen::new);
    }

    @Override
    protected void init() {
        imageWidth = Math.min(360, width - 12);
        super.init();
        for (int i = 0; i < ROWS; i++) {
            final int row = i;
            actions[i] =
                    addRenderableWidget(
                            Button.builder(
                                            Component.translatable("gui.riftfall.trade"),
                                            b -> {
                                                if (minecraft.gameMode != null) {
                                                    minecraft.gameMode.handleInventoryButtonClick(
                                                            menu.containerId, scroll + row);
                                                }
                                            })
                                    .bounds(
                                            leftPos + imageWidth - 82,
                                            topPos + 47 + i * ROW_HEIGHT,
                                            65,
                                            20)
                                    .build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        scroll =
                Math.clamp(
                        scroll,
                        0,
                        Math.max(
                                0,
                                Math.min(CoinTradeMenu.MAX_OFFERS, menu.getOffers().size())
                                        - ROWS));
        for (int row = 0; row < ROWS; row++) {
            int index = scroll + row;
            boolean visible = index < Math.min(CoinTradeMenu.MAX_OFFERS, menu.getOffers().size());
            actions[row].visible = visible;
            actions[row].active = visible && (menu.status(index) == 0 || menu.status(index) == 9);
            actions[row].setMessage(
                    Component.translatable(
                            menu.status(index) == 9
                                    ? "gui.riftfall.request_stock"
                                    : menu.status(index) == 10
                                            ? "gui.riftfall.stock_requested"
                                            : "gui.riftfall.trade"));
        }
        super.render(g, mouseX, mouseY, partial);
        for (int row = 0; row < ROWS; row++) {
            int index = scroll + row;
            if (index >= Math.min(CoinTradeMenu.MAX_OFFERS, menu.getOffers().size())) {
                break;
            }
            if (mouseX >= leftPos + 8
                    && mouseX < leftPos + imageWidth - 90
                    && mouseY >= topPos + 43 + row * ROW_HEIGHT
                    && mouseY < topPos + 77 + row * ROW_HEIGHT) {
                var offer = menu.getOffers().get(index);
                var shown =
                        offer.getResult().is(Items.EMERALD) ? offer.getCostA() : offer.getResult();
                if (mouseX < leftPos + 32) {
                    g.renderTooltip(font, shown, mouseX, mouseY);
                } else if (menu.status(index) != 0) {
                    g.renderTooltip(
                            font,
                            Component.translatable(
                                    "message.riftfall.trade_status." + menu.status(index)),
                            mouseX,
                            mouseY);
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff6e8c9b);
        g.fill(
                leftPos + 2,
                topPos + 2,
                leftPos + imageWidth - 2,
                topPos + imageHeight - 2,
                0xff0c1c2b);
        g.fill(leftPos + 6, topPos + 6, leftPos + imageWidth - 6, topPos + 37, 0xff183346);
        g.drawString(
                font,
                font.plainSubstrByWidth(title.getString(), 210),
                leftPos + 12,
                topPos + 11,
                0xf0e2bc,
                false);
        drawBalance(
                g, "gui.riftfall.wallet_owner", menu.wallet(), leftPos + 12, topPos + 25, 0xffd76a);
        drawBalance(
                g,
                "gui.riftfall.merchant_owner",
                menu.purse(),
                leftPos + imageWidth / 2,
                topPos + 25,
                0xb7c9d2);
        for (int row = 0; row < ROWS; row++) {
            int index = scroll + row;
            if (index >= Math.min(CoinTradeMenu.MAX_OFFERS, menu.getOffers().size())) {
                break;
            }
            MerchantOffer offer = menu.getOffers().get(index);
            int y = topPos + 43 + row * ROW_HEIGHT;
            g.fill(
                    leftPos + 7,
                    y,
                    leftPos + imageWidth - 14,
                    y + 34,
                    menu.status(index) == 0 ? 0xff223e50 : 0xff172b3b);
            boolean sale = offer.getResult().is(Items.EMERALD);
            ItemStack shown = sale ? offer.getCostA() : offer.getResult();
            g.renderItem(shown, leftPos + 12, y + 5);
            g.renderItemDecorations(font, shown, leftPos + 12, y + 5);
            g.drawString(
                    font,
                    font.plainSubstrByWidth(shown.getHoverName().getString(), imageWidth - 194),
                    leftPos + 34,
                    y + 4,
                    0xe5e5d3,
                    false);
            Component price =
                    menu.price(index) == 0
                            ? Component.translatable("gui.riftfall.barter")
                            : Component.translatable(
                                    sale ? "gui.riftfall.sell_amount" : "gui.riftfall.buy_amount",
                                    menu.price(index));
            g.drawString(font, price, leftPos + 34, y + 16, 0xffd76a, false);
            if (menu.price(index) != 0) {
                coin(g, leftPos + 37 + font.width(price), y + 14);
            }
            g.drawString(
                    font,
                    Component.translatable("gui.riftfall.stock", menu.stock(index)),
                    leftPos + imageWidth - 156,
                    y + 4,
                    0xb5c8d2,
                    false);
            if (!sale && !offer.getCostA().is(Items.EMERALD)) {
                g.renderItem(offer.getCostA(), leftPos + imageWidth - 134, y + 14);
                g.renderItemDecorations(font, offer.getCostA(), leftPos + imageWidth - 134, y + 14);
            }
            if (!sale && !offer.getCostB().isEmpty() && !offer.getCostB().is(Items.EMERALD)) {
                g.renderItem(offer.getCostB(), leftPos + imageWidth - 116, y + 14);
                g.renderItemDecorations(font, offer.getCostB(), leftPos + imageWidth - 116, y + 14);
            }
        }
        int max = Math.max(0, Math.min(CoinTradeMenu.MAX_OFFERS, menu.getOffers().size()) - ROWS);
        if (max > 0) {
            int track = ROWS * ROW_HEIGHT - 4;
            int thumb =
                    Math.max(
                            18,
                            track
                                    * ROWS
                                    / Math.min(CoinTradeMenu.MAX_OFFERS, menu.getOffers().size()));
            int y = topPos + 43 + (track - thumb) * scroll / max;
            g.fill(
                    leftPos + imageWidth - 11,
                    topPos + 43,
                    leftPos + imageWidth - 5,
                    topPos + 43 + track,
                    0xff050d17);
            g.fill(leftPos + imageWidth - 11, y, leftPos + imageWidth - 5, y + thumb, 0xffa4c9dc);
        }
    }

    private void drawBalance(GuiGraphics g, String owner, long amount, int x, int y, int color) {
        Component label = Component.translatable(owner);
        g.drawString(font, label, x, y, color, false);
        int iconX = x + font.width(label) + 3;
        coin(g, iconX, y - 2);
        g.drawString(font, Long.toString(amount), iconX + 14, y, color, false);
    }

    private static void coin(GuiGraphics g, int x, int y) {
        int index = dev.kubas.playersystem.panel.PanelIcons.COIN;
        int grid = dev.kubas.playersystem.panel.PanelIcons.GRID;
        g.setColor(1f, .82f, .25f, 1f);
        g.blit(
                net.minecraft.resources.ResourceLocation.parse(
                        "player_system:textures/gui/icons.png"),
                x,
                y,
                12,
                12,
                (index % grid) * 16f,
                (index / grid) * 16f,
                16,
                16,
                64,
                64);
        g.setColor(1f, 1f, 1f, 1f);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll =
                Math.clamp(
                        scroll - (int) Math.signum(vertical),
                        0,
                        Math.max(
                                0,
                                Math.min(CoinTradeMenu.MAX_OFFERS, menu.getOffers().size())
                                        - ROWS));
        return true;
    }

    private boolean scrollbar(double x, double y) {
        if (x < leftPos + imageWidth - 13
                || x > leftPos + imageWidth - 2
                || y < topPos + 43
                || y > topPos + 193) {
            return false;
        }
        scroll =
                (int)
                        Math.round(
                                Math.clamp((y - topPos - 43) / 150, 0, 1)
                                        * Math.max(
                                                0,
                                                Math.min(
                                                                CoinTradeMenu.MAX_OFFERS,
                                                                menu.getOffers().size())
                                                        - ROWS));
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return button == 0 && scrollbar(x, y) || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return button == 0 && scrollbar(x, y) || super.mouseDragged(x, y, button, dx, dy);
    }
}

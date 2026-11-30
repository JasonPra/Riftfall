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

import org.Azkerash.riftfall.justice.*;

@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class JusticeScreens {
    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(JusticeContent.SURRENDER.get(), Surrender::new);
        event.register(JusticeContent.REST.get(), Rest::new);
    }

    public static final class Surrender extends AbstractContainerScreen<SurrenderMenu> {
        public Surrender(SurrenderMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            imageWidth = 340;
            imageHeight = 210;
        }

        @Override
        protected void init() {
            imageWidth = Math.min(340, width - 12);
            super.init();
            addRenderableWidget(
                    Button.builder(
                                    Component.translatable("gui.riftfall.surrender_yes"),
                                    b -> send(0))
                            .bounds(leftPos + 12, topPos + 157, imageWidth - 24, 20)
                            .build());
            addRenderableWidget(
                    Button.builder(
                                    Component.translatable("gui.riftfall.surrender_no"),
                                    b -> send(1))
                            .bounds(leftPos + 12, topPos + 182, imageWidth - 24, 20)
                            .build());
        }

        private void send(int id) {
            if (minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            }
        }

        @Override
        protected void renderBg(GuiGraphics g, float partial, int x, int y) {
            g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff7a887f);
            g.fill(
                    leftPos + 2,
                    topPos + 2,
                    leftPos + imageWidth - 2,
                    topPos + imageHeight - 2,
                    0xff14232b);
            g.drawString(font, title, leftPos + 12, topPos + 12, 0xffdfaa, false);
            g.drawWordWrap(
                    font,
                    Component.translatable("gui.riftfall.surrender_dialogue"),
                    leftPos + 12,
                    topPos + 34,
                    imageWidth - 24,
                    0xffe1e6e4);
            g.drawWordWrap(
                    font,
                    Component.translatable("gui.riftfall.surrender_warning"),
                    leftPos + 12,
                    topPos + 98,
                    imageWidth - 24,
                    0xffcfac8b);
        }

        @Override
        protected void renderLabels(GuiGraphics g, int x, int y) {}
    }

    public static final class Rest extends AbstractContainerScreen<PrisonRestMenu> {
        public Rest(PrisonRestMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            imageWidth = 330;
            imageHeight = 160;
        }

        @Override
        protected void init() {
            imageWidth = Math.min(330, width - 12);
            super.init();
            addRenderableWidget(
                    Button.builder(
                                    Component.translatable("gui.riftfall.wake"),
                                    b -> {
                                        if (minecraft.gameMode != null) {
                                            minecraft.gameMode.handleInventoryButtonClick(
                                                    menu.containerId, 0);
                                        }
                                    })
                            .bounds(leftPos + (imageWidth - 150) / 2, topPos + 126, 150, 20)
                            .build());
        }

        @Override
        protected void renderBg(GuiGraphics g, float partial, int x, int y) {
            g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff121525);
            g.drawString(font, title, leftPos + 12, topPos + 14, 0xffd5c6a0, false);
            g.drawWordWrap(
                    font,
                    Component.translatable("gui.riftfall.prison_rest_warning"),
                    leftPos + 12,
                    topPos + 38,
                    imageWidth - 24,
                    0xffbcc1cf);
            g.drawString(
                    font,
                    Component.translatable(
                            "message.riftfall.sentence_remaining", menu.remaining() / 20),
                    leftPos + 12,
                    topPos + 99,
                    0xffd5c6a0,
                    false);
        }

        @Override
        protected void renderLabels(GuiGraphics g, int x, int y) {}
    }

    private JusticeScreens() {}
}

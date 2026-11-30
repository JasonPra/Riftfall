package org.Azkerash.riftfall.client.wheel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.*;
import net.minecraft.network.chat.Component;

/** Readable onboarding whose route follows both the current key and the user's wheel grouping. */
public final class CodexWheelHint implements Toast {
    public static Component route() {
        if (ActionWheels.OPEN.isUnbound()) {
            return Component.translatable("hint.riftfall.wheel_unbound");
        }
        var settings = ActionWheels.settings();
        var group =
                settings == null
                        ? "Magic"
                        : settings.wheels.stream()
                                .filter(g -> g.bindings.contains("key.quintessence.codex"))
                                .map(g -> g.name)
                                .findFirst()
                                .orElse("");
        return group.isEmpty()
                ? Component.translatable(
                        "hint.riftfall.codex_add", ActionWheels.OPEN.getTranslatedKeyMessage())
                : Component.translatable(
                        "hint.riftfall.codex_route",
                        ActionWheels.OPEN.getTranslatedKeyMessage(),
                        group,
                        ActionWheels.label("key.quintessence.codex"));
    }

    public static Component shortRoute() {
        return ActionWheels.OPEN.isUnbound()
                ? Component.translatable("hint.riftfall.discovery_unbound")
                : Component.translatable(
                        "hint.riftfall.discovery_wheel",
                        ActionWheels.OPEN.getTranslatedKeyMessage());
    }

    public static void show() {
        var mc = Minecraft.getInstance();
        mc.getToasts().addToast(new CodexWheelHint());
        if (mc.player != null) {
            mc.player.displayClientMessage(
                    Component.translatable("hint.riftfall.codex_title")
                            .append(": ")
                            .append(route()),
                    false);
        }
    }

    @Override
    public int width() {
        return 300;
    }

    @Override
    public int height() {
        return 76;
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent component, long time) {
        var font = component.getMinecraft().font;
        g.fill(0, 0, width(), height(), 0xff7e6998);
        g.fill(2, 2, width() - 2, height() - 2, 0xff20192e);
        g.drawString(
                font, Component.translatable("hint.riftfall.codex_title"), 12, 10, 0xffdf9b, false);
        g.drawWordWrap(font, route(), 12, 27, width() - 24, 0xffefedf5);
        return time < 15000 * component.getNotificationDisplayTimeMultiplier()
                ? Visibility.SHOW
                : Visibility.HIDE;
    }
}

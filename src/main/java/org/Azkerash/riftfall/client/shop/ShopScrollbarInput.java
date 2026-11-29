package org.Azkerash.riftfall.client.shop;

import dev.kubas.playersystem.client.ClientData;
import dev.kubas.playersystem.client.panel.PanelInput;
import dev.kubas.playersystem.client.panel.PanelRenderer;
import dev.kubas.playersystem.panel.PanelTabs;
import dev.kubas.playersystem.panel.PanelWidget;
import dev.kubas.playersystem.panel.TabSections;

import net.minecraft.client.Minecraft;

import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Captures only scrollbar clicks, leaving native offer buttons and menu navigation intact. */
public final class ShopScrollbarInput {
    private static boolean dragging;
    private static double grabOffset;
    private static List<String> dragEntries = List.of();

    private static boolean available() {
        return PanelInput.isOpen()
                && Minecraft.getInstance().screen == null
                && PanelInput.tab() == PanelTabs.indexOf(PanelTabs.SHOP)
                && TabSections.current(PanelTabs.SHOP, 2) == 0
                && ClientData.view().shop().offers().size() > ShopScroll.VISIBLE;
    }

    public static boolean mouse(int button, int action) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (action == GLFW.GLFW_RELEASE) {
            boolean captured = dragging;
            reset();
            return captured;
        }
        if (action != GLFW.GLFW_PRESS || !available()) {
            return false;
        }
        var mc = Minecraft.getInstance();
        var frame = PanelRenderer.lastFrame();
        if (frame.isEmpty()) {
            return false;
        }
        var hit =
                frame.get()
                        .ray()
                        .hit(
                                mc.mouseHandler.xpos(),
                                mc.mouseHandler.ypos(),
                                mc.getWindow().getScreenWidth(),
                                mc.getWindow().getScreenHeight());
        var track = track(frame.get().widgets());
        int count = ClientData.view().shop().offers().size();
        if (hit.isEmpty()
                || track == null
                || !ShopScrollbar.contains(
                        localX(track, hit.get().x()), localY(track, hit.get().y()), count)) {
            return false;
        }
        double y = localY(track, hit.get().y()), top = ShopScrollbar.thumbTop(count);
        if (y >= top && y <= top + ShopScrollbar.thumbHeight(count)) {
            dragging = true;
            grabOffset = y - top;
            dragEntries = ClientData.view().shop().offers().stream().map(o -> o.entry()).toList();
        } else {
            ShopScroll.setOffset(
                    ShopScroll.offset() + (y < top ? -ShopScroll.VISIBLE : ShopScroll.VISIBLE),
                    count);
        }
        return true;
    }

    public static void tick() {
        if (!dragging) {
            return;
        }
        var mc = Minecraft.getInstance();
        if (!available()
                || GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), 0) != GLFW.GLFW_PRESS
                || !dragEntries.equals(
                        ClientData.view().shop().offers().stream().map(o -> o.entry()).toList())) {
            reset();
            return;
        }
        PanelRenderer.lastFrame()
                .ifPresent(
                        frame -> {
                            var track = track(frame.widgets());
                            if (track == null) {
                                reset();
                                return;
                            }
                            frame.ray()
                                    .hit(
                                            mc.mouseHandler.xpos(),
                                            mc.mouseHandler.ypos(),
                                            mc.getWindow().getScreenWidth(),
                                            mc.getWindow().getScreenHeight())
                                    .ifPresent(
                                            hit ->
                                                    ShopScroll.setOffset(
                                                            ShopScrollbar.offsetAt(
                                                                    localY(track, hit.y()),
                                                                    grabOffset,
                                                                    dragEntries.size()),
                                                            dragEntries.size()));
                        });
    }

    // Player System reflows tab contents beside its navigation rail. Use the final rendered
    // track bounds for input so panel scale and layout changes keep drawing and hit tests aligned.
    private static PanelWidget.Tip track(List<PanelWidget> widgets) {
        for (var widget : widgets) {
            if (widget instanceof PanelWidget.Tip tip
                    && tip.lines().stream()
                            .anyMatch(line -> line.key().equals("shop.riftfall.scrollbar"))) {
                return tip;
            }
        }
        return null;
    }

    private static double localX(PanelWidget.Tip track, double x) {
        return ShopScrollbar.X + (x - track.x()) * ShopScrollbar.WIDTH / track.w();
    }

    private static double localY(PanelWidget.Tip track, double y) {
        return ShopScrollbar.TOP + (y - track.y()) * ShopScrollbar.HEIGHT / track.h();
    }

    public static void reset() {
        dragging = false;
        dragEntries = List.of();
    }

    private ShopScrollbarInput() {}
}

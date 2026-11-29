package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.client.ClientData;
import dev.kubas.playersystem.client.panel.*;
import dev.kubas.playersystem.panel.*;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;

import org.Azkerash.riftfall.client.shop.ShopScroll;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.client.panel.PanelInput", remap = false)
public abstract class ShopScrollInputMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private static void riftfall$scrollStock(
            InputEvent.MouseScrollingEvent event, CallbackInfo callback) {
        var mc = Minecraft.getInstance();
        if (!PanelInput.isOpen()
                || mc.screen != null
                || PanelInput.tab() != PanelTabs.indexOf(PanelTabs.SHOP)) {
            return;
        }
        var frame = PanelRenderer.lastFrame();
        if (frame.isEmpty()) {
            return;
        }
        var hit =
                frame.get()
                        .ray()
                        .hit(
                                mc.mouseHandler.xpos(),
                                mc.mouseHandler.ypos(),
                                mc.getWindow().getScreenWidth(),
                                mc.getWindow().getScreenHeight());
        if (hit.isEmpty()
                || hit.get().x() < .95
                || hit.get().x() > 3.9
                || hit.get().y() < .6
                || hit.get().y() > 2.15) {
            return;
        }
        var shop = ClientData.view().shop();
        int section = TabSections.current(PanelTabs.SHOP, 2);
        if (section == 0) {
            ShopScroll.scroll(event.getScrollDeltaY(), shop.offers().size());
        } else {
            int page = BasicsTabState.page() + (event.getScrollDeltaY() < 0 ? 1 : -1);
            BasicsTabState.setPage(BasicsTabState.clamp(page, shop.basics().size()));
        }
        event.setCanceled(true);
        callback.cancel();
    }
}

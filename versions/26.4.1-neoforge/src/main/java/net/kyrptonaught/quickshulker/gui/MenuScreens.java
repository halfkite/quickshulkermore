package net.kyrptonaught.quickshulker.gui;

import net.kyrptonaught.quickshulker.QuickShulker;
import net.kyrptonaught.quickshulker.gui.screen.BundleItemScreen;
import net.kyrptonaught.quickshulker.gui.screen.CompactStorageScreen;
import net.kyrptonaught.quickshulker.gui.screen.PortableCrafterScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

public final class MenuScreens {
    public static void registerMenuScreens(IEventBus bus) {
        var screens = DependentDeferredRegister.createMenuScreens(QuickShulker.MOD_ID);
        screens.registerScreen(MenuTypes.BUNDLE_ITEM, BundleItemScreen::new);
        screens.registerScreen(MenuTypes.POT, CompactStorageScreen::new);
        screens.registerScreen(MenuTypes.SHELF, CompactStorageScreen::new);
        screens.registerScreen(MenuTypes.PORTABLE_CRAFTER, PortableCrafterScreen::new);
        screens.register(bus);
    }
}

package net.kyrptonaught.quickshulker;

import carpetamsaddition.CarpetAMSAdditionSettings;
import carpetamsaddition.helpers.rule.largeBundle.LargeBundleInventory;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.kyrptonaught.quickshulker.api.Util;
import net.kyrptonaught.quickshulker.container.PortableStorageHandler;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AmsBundleTests {
    @GameTest(maxTicks = 100)
    public void largeBundleRoundTrip(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var inventory = player.getInventory();
        var bag = new ItemStack(Items.DYED_BUNDLE.red());
        inventory.setItem(0, bag);
        String old = CarpetAMSAdditionSettings.largeBundle;
        try {
            CarpetAMSAdditionSettings.largeBundle = "9x6";
            var ams = new LargeBundleInventory(bag);
            ams.setItem(53, new ItemStack(Items.EMERALD, 13));
            ams.setChanged();
            CarpetAMSAdditionSettings.largeBundle = "9x3";
            Util.openItem(player, 36, 0);
            var menu = player.containerMenu;
            if (!(menu instanceof PortableStorageHandler) || menu.slots.size() != 63)
                throw new AssertionError("Expected three-row AMS menu");
            if (menu.getSlot(54).mayPickup(player)) throw new AssertionError("Unlocked host");
            inventory.setItem(9, new ItemStack(Items.DIAMOND, 7));
            if (menu.quickMoveStack(player, 27).isEmpty() || !inventory.getItem(9).isEmpty())
                throw new AssertionError("Shift-click failed");
            player.closeContainer();
            ams = new LargeBundleInventory(bag);
            if (ams.getItem(0).getCount() != 7 || ams.getItem(53).getCount() != 13)
                throw new AssertionError("AMS could not recover both rows");
            CarpetAMSAdditionSettings.largeBundle = "9x6";
            Util.openItem(player, 36, 0);
            if (player.containerMenu.slots.size() != 90 || player.containerMenu.getSlot(53).getItem().getCount() != 13)
                throw new AssertionError("Expected restored sixth row");
            player.closeContainer();
        } finally {
            CarpetAMSAdditionSettings.largeBundle = old;
        }
        helper.succeed();
    }
}

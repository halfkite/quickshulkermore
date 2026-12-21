package net.kyrptonaught.quickshulker.container;

import net.kyrptonaught.quickshulker.api.ItemInventoryContainer;
import net.kyrptonaught.shulkerutils.ItemStackInventory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import java.util.Arrays;

/** Vanilla menu wire layouts, with storage-only slot restrictions on the server. */
public final class PortableStorageHandler extends AbstractContainerMenu {
    private final ItemStackInventory contents;
    private final int menuSlots;

    public PortableStorageHandler(int id, Inventory player, ItemStack host, PortableContainers.Layout layout) {
        super(layout.type(), id);
        this.contents = new ItemStackInventory(host, layout.storageSlots());
        this.menuSlots = layout.menuSlots();
        var data = host.get(DataComponents.BLOCK_ENTITY_DATA);
        int[] disabled = host.is(Blocks.CRAFTER.asItem()) && data != null
            ? data.copyTagWithoutId().getIntArray("disabled_slots").orElse(new int[0]) : new int[0];
        int columns = menuSlots >= 27 ? 9 : menuSlots == 9 ? 3 : 5;
        for (int i = 0; i < menuSlots; i++) {
            final int index = i;
            addSlot(new Slot(contents, i, 8 + i % columns * 18, 18 + i / columns * 18, Slot.Section.CONTAINER) {
                private boolean active() {
                    return index < layout.storageSlots() && Arrays.stream(disabled).noneMatch(x -> x == index);
                }
                @Override public boolean mayPlace(ItemStack stack) {
                    if (host.getItem() instanceof BundleItem) {
                        return active() && !stack.isEmpty() && !(stack.getItem() instanceof BundleItem)
                            && !(Block.byItem(stack.getItem()) instanceof ShulkerBoxBlock);
                    }
                    // Do not allow recursive nesting of this host type or editing padding slots.
                    return active() && stack.getItem() != host.getItem()
                        && (!net.kyrptonaught.shulkerutils.ShulkerUtils.isShulkerItem(host)
                            || !net.kyrptonaught.shulkerutils.ShulkerUtils.isShulkerItem(stack));
                }
                @Override public boolean mayPickup(Player player) { return active(); }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(player, col + row * 9 + 9, 8 + col * 18, 84 + row * 18, Slot.Section.INVENTORY));
        for (int col = 0; col < 9; col++) addSlot(new Slot(player, col, 8 + col * 18, 142, Slot.Section.HOTBAR));
    }

    @Override public boolean stillValid(Player player) {
        return ((ItemInventoryContainer) (Object) this).isSourceValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack moving = slot.getItem();
        ItemStack copy = moving.copy();
        if (index < menuSlots) {
            if (!moveItemStackTo(moving, menuSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(moving, 0, menuSlots, false)) return ItemStack.EMPTY;
        if (moving.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override public void removed(Player player) {
        contents.setChanged();
        super.removed(player);
    }
}

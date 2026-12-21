package net.kyrptonaught.quickshulker;

import io.netty.buffer.Unpooled;
import net.kyrptonaught.quickshulker.container.PortableContainers;
import net.kyrptonaught.quickshulker.network.OpenShulkerPacket;
import net.kyrptonaught.quickshulker.network.OpenContainerShulkerPacket;
import net.kyrptonaught.shulkerutils.ItemStackInventory;
import net.minecraft.server.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.core.NonNullList;

/** Real component and wire-format regression checks, independent of a running world. */
public final class ContainerRegressionTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // Fabric does not promise entrypoint invocation order between separate mods.
        if (QuickShulkerMod.getConfig() == null) new QuickShulkerMod().onInitialize();
        var lookup = net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
        net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookup)
            .forEach(net.minecraft.core.component.DataComponentInitializers.PendingComponents::apply);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        OpenShulkerPacket.CODEC.encode(buf, new OpenShulkerPacket(45));
        check(buf.readableBytes() == Integer.BYTES, "Legacy protocol must contain exactly one int");
        check(OpenShulkerPacket.CODEC.decode(buf).invSlot() == 45 && !buf.isReadable(), "Original server consumes the complete packet");
        buf.clear();
        OpenContainerShulkerPacket.CODEC.encode(buf, new OpenContainerShulkerPacket(12, 53));
        check(OpenContainerShulkerPacket.CODEC.decode(buf).equals(new OpenContainerShulkerPacket(12, 53)), "Extended protocol round-trip");
        check(!OpenShulkerPacket.OPEN_SHULKER_PACKET.equals(OpenContainerShulkerPacket.OPEN_CONTAINER_SHULKER_PACKET), "Protocols must use separate channels");
        buf.release();

        ItemStack empty = new ItemStack(Items.CHEST);
        empty.set(DataComponents.CUSTOM_NAME, Component.literal("Keep my name"));
        ItemStackInventory chest = new ItemStackInventory(empty, 27);
        check(chest.isEmpty(), "A chest without a container component opens empty");
        chest.setItem(26, new ItemStack(Items.DIAMOND, 7));
        chest.setChanged();
        check(new ItemStackInventory(empty, 27).getItem(26).getCount() == 7, "Last chest slot persists");
        check(empty.getHoverName().getString().equals("Keep my name"), "Unrelated components are preserved");

        ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
        NonNullList<ItemStack> saved = NonNullList.withSize(54, ItemStack.EMPTY);
        saved.set(53, new ItemStack(Items.EMERALD, 13));
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(saved));
        ItemStackInventory recovered = new ItemStackInventory(shulker, 27);
        check(recovered.getContainerSize() == 54, "Existing high slots must not be truncated");
        recovered.setItem(0, new ItemStack(Items.STONE));
        recovered.setChanged();
        check(new ItemStackInventory(shulker, 54).getItem(53).getCount() == 13, "Editing low slots preserves slot 54");
        ItemContainerContents before = shulker.get(DataComponents.CONTAINER);
        recovered.setWriteAllowed(() -> false);
        recovered.setItem(53, ItemStack.EMPTY);
        recovered.setChanged();
        check(shulker.get(DataComponents.CONTAINER).equals(before), "Invalid source session cannot overwrite host");
        check(PortableContainers.layout(new ItemStack(Items.DECORATED_POT)).storageSlots() == 1, "Pot has exactly one storage slot");
        check(PortableContainers.layout(new ItemStack(Items.HOPPER)).storageSlots() == 5, "Hopper has five slots");
        check(PortableContainers.layout(new ItemStack(Items.CRAFTER)).storageSlots() == 9, "Crafter has nine slots");
        check(!PortableContainers.supports(new ItemStack(Items.STONE)), "Noncontainers are rejected");
        var playerInventory = new net.minecraft.world.entity.player.Inventory(null, new net.minecraft.world.entity.EntityEquipment());
        check(PortableContainers.largeBundleLayout("false") == null && PortableContainers.largeBundleLayout(null) == null
            && PortableContainers.largeBundleLayout("unknown") == null, "Disabled or unknown rules retain vanilla storage");
        ItemStack bag = new ItemStack(Items.DYED_BUNDLE.red());
        var vanillaContents = bag.get(DataComponents.BUNDLE_CONTENTS);
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(saved));
        var small = new net.kyrptonaught.quickshulker.container.PortableStorageHandler(2, playerInventory, bag,
            PortableContainers.largeBundleLayout("9x3"));
        check(small.slots.size() == 27 + 36 && small.getSlot(0).mayPlace(new ItemStack(Items.STONE))
            && !small.getSlot(0).mayPlace(new ItemStack(Items.DYED_BUNDLE.blue()))
            && !small.getSlot(0).mayPlace(new ItemStack(Items.DYED_SHULKER_BOX.red())), "AMS 3 rows and nesting rules");
        small.getSlot(26).set(new ItemStack(Items.STONE, 21));
        var large = new net.kyrptonaught.quickshulker.container.PortableStorageHandler(3, playerInventory, bag,
            PortableContainers.largeBundleLayout("9x6"));
        check(large.slots.size() == 54 + 36 && large.getSlot(53).getItem().getCount() == 13
            && large.getSlot(26).getItem().getCount() == 21 && bag.get(DataComponents.BUNDLE_CONTENTS) == vanillaContents,
            "AMS resizing preserves hidden rows and vanilla contents");
        ItemStack pot = new ItemStack(Items.DECORATED_POT);
        var potMenu = new net.kyrptonaught.quickshulker.container.CompactStorageMenu(1, playerInventory, new ItemStackInventory(pot, 1), 1);
        check(potMenu.slots.size() == 37 && potMenu.storageSlots() == 1, "Pot exposes only one real slot plus player inventory");
        check(potMenu.getSlot(0).mayPlace(new ItemStack(Items.DIAMOND)), "Pot storage accepts items");
        var shelfMenu = new net.kyrptonaught.quickshulker.container.CompactStorageMenu(2, playerInventory, 3);
        check(shelfMenu.slots.size() == 39 && shelfMenu.storageSlots() == 3, "Shelf exposes three real slots without hopper padding");
        check(PortableContainers.layout(new ItemStack(Items.FURNACE)).storageSlots() == 3
            && PortableContainers.layout(new ItemStack(Items.FURNACE)).type() == net.minecraft.world.inventory.MenuType.FURNACE, "Furnace uses native three-slot layout");
        check(PortableContainers.layout(new ItemStack(Items.BLAST_FURNACE)).type() == net.minecraft.world.inventory.MenuType.BLAST_FURNACE, "Blast furnace is not a hopper");
        check(PortableContainers.layout(new ItemStack(Items.SMOKER)).type() == net.minecraft.world.inventory.MenuType.SMOKER, "Smoker is not a hopper");
        check(PortableContainers.layout(new ItemStack(Items.BREWING_STAND)).type() == net.minecraft.world.inventory.MenuType.BREWING_STAND, "Brewing slots use native semantics");
        for (var block : net.minecraft.world.level.block.Blocks.COPPER_CHEST.asList())
            check(PortableContainers.kind(new ItemStack(block)) == net.kyrptonaught.quickshulker.config.ContainerKind.COPPER_CHEST, "Every oxidation and wax variant is supported");
        int shelves = 0;
        for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK)
            if (block instanceof net.minecraft.world.level.block.ShelfBlock) {
                shelves++;
                check(PortableContainers.kind(new ItemStack(block)) == net.kyrptonaught.quickshulker.config.ContainerKind.SHELF, "Every shelf wood type is supported");
            }
        check(shelves >= 13, "All 26.3 shelf variants covered");
        var defaults = new net.kyrptonaught.quickshulker.config.ConfigOptions();
        check(defaults.quickContainers && defaults.quickContainersCreativeOnly, "Master defaults to creative-only");
        check(defaults.quickLoom, "Loom defaults to survival-accessible workstation");
        for (var kind : net.kyrptonaught.quickshulker.config.ContainerKind.values()) {
            check(kind.enabled(defaults), "Every container child defaults on");
            kind.set(defaults, false);
            check(!kind.enabled(defaults) && (net.kyrptonaught.quickshulker.config.ContainerKind.mask(defaults) & kind.bit()) == 0, "Each child is individually toggleable");
            kind.set(defaults, true);
        }
        net.kyrptonaught.quickshulker.config.ContainerKind.applyMask(defaults, 0);
        check(net.kyrptonaught.quickshulker.config.ContainerKind.mask(defaults) == 0, "All child policies can be disabled");
        net.kyrptonaught.quickshulker.config.ContainerKind.applyMask(defaults, net.kyrptonaught.quickshulker.config.ContainerKind.allMask());
        check(net.kyrptonaught.quickshulker.config.ContainerKind.mask(defaults) == net.kyrptonaught.quickshulker.config.ContainerKind.allMask(), "Policy mask round trip");
        var policyBuffer = new FriendlyByteBuf(Unpooled.buffer());
        net.kyrptonaught.quickshulker.network.ContainerPolicyPacket.CODEC.encode(policyBuffer, new net.kyrptonaught.quickshulker.network.ContainerPolicyPacket(true, true));
        check(policyBuffer.readableBytes() == 2, "Legacy policy remains exactly two bytes");
        policyBuffer.clear();
        var detailed = new net.kyrptonaught.quickshulker.network.DetailedContainerPolicyPacket(true, false, 73);
        net.kyrptonaught.quickshulker.network.DetailedContainerPolicyPacket.CODEC.encode(policyBuffer, detailed);
        check(policyBuffer.readableBytes() == 10 && net.kyrptonaught.quickshulker.network.DetailedContainerPolicyPacket.CODEC.decode(policyBuffer).equals(detailed), "Versioned policy round trip");
        check(!net.kyrptonaught.quickshulker.network.ContainerPolicyPacket.ID.equals(net.kyrptonaught.quickshulker.network.DetailedContainerPolicyPacket.ID), "Old and new policies have separate channels");
        policyBuffer.release();
        for(var kind:net.kyrptonaught.quickshulker.config.ContainerKind.values()){
            check(kind.mode(defaults)==1,"Legacy enabled child remains unrestricted below master");
            kind.setMode(defaults,0);
            check(kind.enabled(defaults)&&kind.creativeOnly(defaults)&&kind.mode(defaults)==0,"Child creative-only mode persists");
            kind.setMode(defaults,2);
            check(!kind.enabled(defaults)&&!kind.creativeOnly(defaults),"Disabled clears creative restriction");
            kind.setMode(defaults,1);
            check(kind.enabled(defaults)&&!kind.creativeOnly(defaults),"True removes child creative restriction");
        }
        var quietClient=new net.kyrptonaught.quickshulker.config.ConfigOptions();
        var loudClient=new net.kyrptonaught.quickshulker.config.ConfigOptions();
        quietClient.silentShulker=true;
        check(!quietClient.shouldPlayQuickSound(true)&&loudClient.shouldPlayQuickSound(true),"Listeners independently choose shulker sound");
        check(quietClient.shouldPlayQuickSound(false),"Shulker-only mute preserves other quick sounds");
        quietClient.playSound=false;
        check(!quietClient.shouldPlayQuickSound(false)&&loudClient.shouldPlayQuickSound(false),"Total mute stays on the selected client");
        for(boolean enabled:new boolean[]{false,true})for(boolean silent:new boolean[]{false,true})for(boolean isShulker:new boolean[]{false,true}){
            quietClient.playSound=enabled;quietClient.silentShulker=silent;
            check(quietClient.shouldPlayQuickSound(isShulker)==(enabled&&(!isShulker||!silent)),"Local sound matrix");
        }
        var soundWire=new FriendlyByteBuf(Unpooled.buffer());
        var soundPacket=new net.kyrptonaught.quickshulker.network.QuickSoundPacket(net.minecraft.sounds.SoundEvents.SHULKER_BOX_OPEN,1.25,70.5,-2.75,42L,true);
        net.kyrptonaught.quickshulker.network.QuickSoundPacket.CODEC.encode(soundWire,soundPacket);
        check(net.kyrptonaught.quickshulker.network.QuickSoundPacket.CODEC.decode(soundWire).equals(soundPacket)&&!soundWire.isReadable(),"Tagged sound payload round trip");
        soundWire.release();
        check(net.kyrptonaught.quickshulker.network.QuickSoundPacket.inRange(0,16)&&!net.kyrptonaught.quickshulker.network.QuickSoundPacket.inRange(256,16),"Vanilla sound range boundary");
        var originalInventory = java.util.List.of(new ItemStack(Items.OAK_PLANKS, 63), ItemStack.EMPTY);
        var planned = net.kyrptonaught.quickshulker.container.PortableCrafterMenu.planInsert(originalInventory, java.util.List.of(new ItemStack(Items.OAK_PLANKS, 4)), i -> false);
        check(planned.get(0).getCount() == 64 && planned.get(1).getCount() == 3, "Craft output merges then uses empty slots");
        check(originalInventory.get(0).getCount() == 63 && originalInventory.get(1).isEmpty(), "Reservation does not mutate caller stacks");
        check(net.kyrptonaught.quickshulker.container.PortableCrafterMenu.planInsert(originalInventory, java.util.List.of(new ItemStack(Items.OAK_PLANKS, 4)), i -> i == 1) == null, "Locked source slots are never output destinations");
        check(net.kyrptonaught.quickshulker.container.PortableCrafterMenu.planInsert(java.util.List.of(ItemStack.EMPTY), java.util.List.of(new ItemStack(Items.CAKE), new ItemStack(Items.BUCKET, 3)), i -> false) == null, "Space must also exist for all crafting remainders");
        var source = new net.minecraft.world.SimpleContainer(1);
        source.setItem(0, shulker);
        var largeMenu = new net.kyrptonaught.quickshulker.container.PortableStorageHandler(3, playerInventory, shulker,
            new PortableContainers.Layout(54, 54, net.minecraft.world.inventory.MenuType.GENERIC_9x6));
        var tracked = (net.kyrptonaught.quickshulker.api.ItemInventoryContainer) (Object) largeMenu;
        tracked.setSourceSlot(null, source, 0, shulker);
        check(largeMenu.stillValid(null), "Mixin source tracking accepts the original shulker reference");
        source.setItem(0, shulker.copy());
        check(!largeMenu.stillValid(null), "Even an identical replacement invalidates the original session");
        var outerSource = new net.minecraft.world.SimpleContainer(2);
        outerSource.setItem(0, empty);
        var outerMenu = new net.kyrptonaught.quickshulker.container.PortableStorageHandler(4, playerInventory, empty, PortableContainers.layout(empty));
        var outerTracked = (net.kyrptonaught.quickshulker.api.ItemInventoryContainer) (Object) outerMenu;
        outerTracked.setSourceSlot(null, outerSource, 0, empty);
        var outerContents = (ItemStackInventory) outerMenu.getSlot(0).container;
        outerContents.bindSourceSession(outerTracked);
        outerContents.setItem(0, shulker);
        tracked.setSourceSlot(null, outerContents, 0, shulker);
        check(tracked.isSourceSlot(outerSource, 0), "A nested menu also locks the outer host slot against shift moves");
        check(!tracked.isSourceSlot(outerSource, 1), "Ancestor protection does not lock unrelated slots");
        // Exercise the persisted 26.3 format, not just an in-memory disabled-slot tag.
        var crafterItem = new ItemStack(Items.CRAFTER);
        var crafterTag = new net.minecraft.nbt.CompoundTag();
        crafterTag.putIntArray("disabled_slots", new int[]{4});
        crafterItem.set(DataComponents.BLOCK_ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(
            net.minecraft.world.level.block.entity.BlockEntityTypes.CRAFTER, crafterTag));
        var ops = lookup.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var encodedCrafter = ItemStack.CODEC.encodeStart(ops, crafterItem).getOrThrow();
        var decodedCrafter = ItemStack.CODEC.parse(ops, encodedCrafter).getOrThrow();
        var restoredData = decodedCrafter.get(DataComponents.BLOCK_ENTITY_DATA);
        check(restoredData != null && restoredData.type() == net.minecraft.world.level.block.entity.BlockEntityTypes.CRAFTER,
            "Crafter entity type survives real item serialization");
        check(restoredData.copyTagWithoutId().getIntArray("disabled_slots").orElseThrow()[0] == 4,
            "Crafter locked slots survive real item serialization");
        check(ItemStack.isSameItemSameComponents(crafterItem, decodedCrafter),
            "Crafter item components round trip without alteration");
        checks += MixedWireRegression.run();
        check(net.kyrptonaught.kyrptconfig.keybinding.MouseButtonState.isPressed(1, 1), "SDL left button is detected");
        check(net.kyrptonaught.kyrptconfig.keybinding.MouseButtonState.isPressed(5, 3), "Right button stays pressed while left is held");
        check(!net.kyrptonaught.kyrptconfig.keybinding.MouseButtonState.isPressed(1, 3), "Other buttons do not activate right");
        check(!net.kyrptonaught.kyrptconfig.keybinding.MouseButtonState.isPressed(0, 3), "Released mouse does not activate binding");
        check(!net.kyrptonaught.kyrptconfig.keybinding.MouseButtonState.isPressed(-1, 0), "Zero is not an SDL button ID");
        check(!net.kyrptonaught.kyrptconfig.keybinding.MouseButtonState.isPressed(-1, Integer.SIZE + 1), "Invalid shifts cannot wrap to another button");
        check(net.kyrptonaught.kyrptconfig.keybinding.MouseButtonState.isPressed(Integer.MIN_VALUE, Integer.SIZE), "Highest mask bit is supported");
        check(!net.kyrptonaught.kyrptconfig.keybinding.MouseButtonState.isPressed(-1, -1), "Negative button IDs are rejected");
        System.out.println("QuickShulkerMore regression checks passed: " + checks);
    }
}

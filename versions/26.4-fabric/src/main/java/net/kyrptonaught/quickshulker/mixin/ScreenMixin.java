package net.kyrptonaught.quickshulker.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.kyrptonaught.quickshulker.QuickShulkerMod;
import net.kyrptonaught.quickshulker.client.ClientUtil;
import net.kyrptonaught.quickshulker.client.QuickShulkerModClient;
import net.kyrptonaught.quickshulker.util.MouseDraggedHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.sdl.SDLMouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
@Environment(EnvType.CLIENT)
public abstract class ScreenMixin {
    @Shadow
    protected abstract net.minecraft.client.gui.components.inventory.SlotWidget getHoveredSlot();

    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Shadow private boolean skipNextRelease;

    @Inject(method = "init", at = @At("TAIL"))
    private void fixMouse(CallbackInfo ci) {
        if (QuickShulkerMod.lastMouseX != 0 && QuickShulkerMod.lastMouseY != 0) {
            SDLMouse.SDL_WarpMouseInWindow(Minecraft.getInstance().getWindow().handle(), (float) QuickShulkerMod.lastMouseX, (float) QuickShulkerMod.lastMouseY);
            QuickShulkerMod.lastMouseY = 0;
            QuickShulkerMod.lastMouseX = 0;
        }
    }


    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void QS$keyPressed(KeyEvent input, CallbackInfoReturnable<Boolean> cir) {
        if (QuickShulkerMod.getConfig().keybingInInv) {
            if (QuickShulkerModClient.getKeybinding().matches(input.input(), InputConstants.Type.KEYBOARD)) {
                if (handleTrigger(true, false))
                    cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void QS$mousePressed(MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if (QuickShulkerMod.getConfig().rightClickInv || QuickShulkerMod.getConfig().rightClickContainerShulker) {
            if (this.menu.getCarried().isEmpty() && click.button() == SDLMouse.SDL_BUTTON_RIGHT && getHoveredSlot() != null) {
                if (handleTrigger(QuickShulkerMod.getConfig().rightClickInv, QuickShulkerMod.getConfig().rightClickContainerShulker)) {
                    this.skipNextRelease = true;
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
        if (QuickShulkerMod.getConfig().keybingInInv) {
            if (QuickShulkerModClient.getKeybinding().matches(click.button(), InputConstants.Type.MOUSE)) {
                if (handleTrigger(true, false)) {
                    this.skipNextRelease = true;
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
    }

    @Inject(
            method = "extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void QS$drawForeground(GuiGraphicsExtractor context, CallbackInfo ci){
        AbstractContainerScreen<?> screen  = (AbstractContainerScreen<?>) (Object) this;
        MouseDraggedHandler.beforeDrawForeground(screen, context, context.mouseX(), context.mouseY());
    }

    @Unique
    private boolean handleTrigger(boolean allowPlayerInventory, boolean allowExternalShulker) {
        if (getHoveredSlot() != null && this.menu.getCarried().isEmpty()) {
            return isValid(getHoveredSlot().slot().getItem(), ClientUtil.getSlotId(menu, getHoveredSlot().slot()), allowPlayerInventory, allowExternalShulker);
        }
        return false;
    }

    @Unique
    private boolean isValid(ItemStack stack, int id, boolean allowPlayerInventory, boolean allowExternalShulker) {
        boolean playerSlot = allowPlayerInventory
            && getHoveredSlot().slot().container == Minecraft.getInstance().player.getInventory();
        boolean external = allowExternalShulker
            && getHoveredSlot().slot().container != Minecraft.getInstance().player.getInventory()
            && !ClientUtil.isCreativeScreen(Minecraft.getInstance().player)
            && stack.getCount() == 1
            && net.kyrptonaught.shulkerutils.ShulkerUtils.isShulkerItem(stack)
            && getHoveredSlot().slot().mayPlace(stack);
        if (playerSlot || external)
            if (ClientUtil.CheckAndSend(stack, id, external)) {
                var window = Minecraft.getInstance().getWindow();
                QuickShulkerMod.lastMouseX = Minecraft.getInstance().mouseHandler.getScaledXPos(window) * window.getScreenWidth() / window.getGuiScaledWidth();
                QuickShulkerMod.lastMouseY = Minecraft.getInstance().mouseHandler.getScaledYPos(window) * window.getScreenHeight() / window.getGuiScaledHeight();
                return true;
            }
        return false;
    }
}

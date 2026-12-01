package dev.mctechasc.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.mctechasc.AetherCoreBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class CoreUseMixin {
    // handleKeybinds calls startUseItem first for fresh presses, then for held-key repeats.
    @WrapWithCondition(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;startUseItem()V", ordinal = 1))
    private boolean allowRepeatedUse(Minecraft client) {
        return !(client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && client.level != null && client.player != null
                && AetherCoreBlock.requiresFreshUse(client.level, hit.getBlockPos(), client.player));
    }
}

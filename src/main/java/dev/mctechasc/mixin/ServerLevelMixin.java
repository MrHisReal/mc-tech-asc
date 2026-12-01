package dev.mctechasc.mixin;

import dev.mctechasc.AetherCoreRoutes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "onBlockStateChange", at = @At("TAIL"))
    private void invalidatePassage(BlockPos pos, BlockState before, BlockState after, CallbackInfo ci) {
        if (before.isAir() != after.isAir()) AetherCoreRoutes.blockChanged((ServerLevel)(Object)this, pos);
    }
}

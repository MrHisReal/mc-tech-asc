package dev.mctechasc.mixin;

import dev.mctechasc.BaseLamp;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RedstoneLampBlock.class)
abstract class RedstoneLampMixin extends Block {
    private RedstoneLampMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void addRetention(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(BaseLamp.RETAINED);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void defaultRetention(Properties properties, CallbackInfo ci) {
        registerDefaultState(defaultBlockState().setValue(BaseLamp.RETAINED, false));
    }

    // Vanilla delays switching off by four ticks, including after unrelated neighbor updates.
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void retainLight(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (state.getValue(BaseLamp.RETAINED)) {
            ci.cancel();
        }
    }
}

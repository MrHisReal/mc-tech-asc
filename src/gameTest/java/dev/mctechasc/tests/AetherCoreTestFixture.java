package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class AetherCoreTestFixture {
    static final BlockPos CORE = new BlockPos(3, 2, 3);
    static final int MATTER = 0;
    static final int LIQUID = 1;
    static final int GAS = 2;

    static ServerPlayer placeCore(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var standing = test.absolutePos(CORE.south(2));
        test.setBlock(CORE.south(2).below(), Blocks.SMOOTH_STONE);
        player.teleportTo(standing.getX() + 0.5, standing.getY(), standing.getZ() + 0.5);
        test.setBlock(CORE.below(), Blocks.SMOOTH_STONE);
        var core = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mctechasc:aether_core"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(core));
        CableTestFixture.use(player, test.absolutePos(CORE.below()), Direction.UP);
        test.assertBlockPresent(core, CORE);
        return player;
    }

    static void absorb(GameTestHelper test, GameTestSequence sequence, ServerPlayer player, BlockPos stone) {
        sequence.thenExecute(() -> {
            test.assertBlockPresent(Blocks.STONE, stone);
            deposit(test, player, aether(MATTER, 1));
            test.assertTrue(player.getMainHandItem().isEmpty(), "Core should accept Matter for stone at " + stone);
            test.assertBlockPresent(Blocks.STONE, stone);
        }).thenWaitUntil(() -> {
            test.assertBlockPresent(Blocks.AIR, stone);
            assertWaiting(test);
        });
    }

    static void tryUnreachableDeposit(GameTestHelper test, ServerPlayer player) {
        deposit(test, player, aether(MATTER, 1));
        test.assertTrue(player.getMainHandItem().getCount() == 1, "Matter must stay in hand when no stone is reachable");
        assertWaiting(test);
    }

    static ItemStack aether(int form, int count) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether")), count);
        if (form != MATTER) stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(form));
        return stack;
    }

    static void deposit(GameTestHelper test, ServerPlayer player, ItemStack stack) {
        deposit(test, player, CORE, stack);
    }

    static void deposit(GameTestHelper test, ServerPlayer player, BlockPos core, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        CableTestFixture.use(player, test.absolutePos(core), Direction.NORTH);
    }

    static void assertWaiting(GameTestHelper test) {
        test.assertBlockState(CORE, state -> !state.getValue(BlockStateProperties.LIT),
                () -> "The Core rail must return to its waiting state");
    }
}

package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class AetherCoreTestFixture {
    static final BlockPos CORE = new BlockPos(3, 2, 3);

    static ServerPlayer placeCore(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var standing = test.absolutePos(CORE.south(2));
        player.teleportTo(standing.getX() + 0.5, standing.getY(), standing.getZ() + 0.5);
        test.setBlock(CORE.south(2).below(), Blocks.SMOOTH_STONE);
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
            offerMatter(test, player);
            test.assertTrue(player.getMainHandItem().isEmpty(), "Core should accept Matter for stone at " + stone);
            test.assertBlockPresent(Blocks.STONE, stone);
        }).thenWaitUntil(() -> {
            test.assertBlockPresent(Blocks.AIR, stone);
            test.assertBlockProperty(CORE, BlockStateProperties.LIT, false);
        });
    }

    static void tryUnreachableDeposit(GameTestHelper test, ServerPlayer player) {
        offerMatter(test, player);
        test.assertTrue(player.getMainHandItem().getCount() == 1, "Matter must stay in hand when no stone is reachable");
        test.assertBlockProperty(CORE, BlockStateProperties.LIT, false);
    }

    static void offerMatter(GameTestHelper test, ServerPlayer player) {
        offerMatter(test, player, CORE);
    }

    static void offerMatter(GameTestHelper test, ServerPlayer player, BlockPos core) {
        var matter = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(matter));
        CableTestFixture.use(player, test.absolutePos(core), Direction.SOUTH);
    }
}

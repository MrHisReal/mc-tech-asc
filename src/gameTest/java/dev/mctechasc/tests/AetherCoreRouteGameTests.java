package dev.mctechasc.tests;

import static dev.mctechasc.AetherForm.*;
import static dev.mctechasc.tests.AetherCoreTestFixture.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherCoreRouteGameTests {
    @GameTest(template = "cable_room", timeoutTicks = 900)
    public static void depositsClearForkOneFaceLayerAtATime(GameTestHelper test) {
        var player = placeCore(test);
        var order = new BlockPos[]{CORE.north(), CORE.east(), CORE.south(), CORE.west(), CORE.above(), CORE.below(),
                CORE.north(2), CORE.east(2), CORE.east(3)};
        for (var stone : order) test.setBlock(stone, Blocks.STONE);

        var sequence = test.startSequence();
        for (int i = 0; i < order.length; i++) {
            absorb(test, sequence, player, order[i]);
            int firstRemaining = i + 1;
            sequence.thenExecute(() -> {
                for (int j = firstRemaining; j < order.length; j++) test.assertBlockPresent(Blocks.STONE, order[j]);
            });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 700)
    public static void playerBuiltDetourReachesStoneAcrossAnOriginalGap(GameTestHelper test) {
        var player = placeCore(test);
        var first = CORE.east();
        var second = CORE.east(2);
        var gap = CORE.east(3);
        var beyond = CORE.east(4);
        var level = test.getLevel();
        var stone = new SimpleBlockConfiguration(BlockStateProvider.simple(Blocks.STONE));
        for (var pos : new BlockPos[]{first, second, beyond}) {
            Feature.SIMPLE_BLOCK.place(stone, level, level.getChunkSource().getGenerator(), level.random,
                    test.absolutePos(pos));
        }
        test.assertBlockPresent(Blocks.AIR, gap);
        var sequence = test.startSequence();
        absorb(test, sequence, player, first);
        absorb(test, sequence, player, second);
        sequence.thenExecute(() -> {
            tryUnreachableDeposit(test, player);
            test.assertBlockPresent(Blocks.STONE, beyond);

            // Build a bridge one block above the gap, with a short upward branch in its middle.
            placeStone(test, player, beyond, Direction.UP);
            placeStone(test, player, beyond.above(), Direction.WEST);
            placeStone(test, player, gap.above(), Direction.WEST);
            placeStone(test, player, gap.above(), Direction.UP);
        });
        absorb(test, sequence, player, second.above());
        absorb(test, sequence, player, gap.above());
        absorb(test, sequence, player, beyond.above());
        // Five face steps reach the top of the branch. The stone across the gap takes six.
        absorb(test, sequence, player, gap.above(2));
        absorb(test, sequence, player, beyond);
        sequence.thenSucceed();
    }

    private static void placeStone(GameTestHelper test, ServerPlayer player, BlockPos support, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.STONE));
        CableTestFixture.use(player, test.absolutePos(support), face);
        test.assertBlockPresent(Blocks.STONE, support.relative(face));
    }

    @GameTest(template = "cable_room", timeoutTicks = 300)
    public static void earlierSavedPassagesStillCarryTheNextDeposit(GameTestHelper test) {
        var player = placeCore(test);
        var pos = test.absolutePos(CORE);
        test.setBlock(CORE, Blocks.AIR);
        var source = player.createCommandSourceStack().withPermission(2);
        var legacy = "mctechasc:aether_core{has_absorbed_stone:1b,cleared_offsets:[L;"
                + BlockPos.ZERO.east().asLong() + "L]}";
        test.getLevel().getServer().getCommands().performPrefixedCommand(source,
                "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + legacy);
        var beyond = CORE.east(2);
        test.setBlock(beyond, Blocks.STONE);
        deposit(test, player, GAS.stack(1));
        test.assertTrue(player.getMainHandItem().isEmpty(), "The loaded Core must accept Gas across its saved passage");
        test.startSequence().thenWaitUntil(() -> test.assertBlockPresent(Blocks.AIR, beyond)).thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 300)
    public static void unloadedCoreReleasesItsMarkAcrossAChunkBoundary(GameTestHelper test) {
        var player = placeCore(test);
        var level = test.getLevel();
        // Outside the GameTest's forced chunks, a one-time block edit lets both chunks unload normally.
        var chunk = new ChunkPos(test.absolutePos(CORE).east(1024));
        var first = chunk.getBlockAt(15, 200, 8);
        var stone = first.east();
        var second = stone.east();
        var core = test.getBlockState(CORE);
        level.setBlockAndUpdate(first, core);
        level.setBlockAndUpdate(second, core);
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, MATTER.stack(1));
        CableTestFixture.use(player, first, Direction.NORTH);
        test.assertTrue(player.getMainHandItem().isEmpty(), "The first Core must mark the shared stone");
        test.startSequence().thenWaitUntil(() ->
                test.assertTrue(!level.isLoaded(first) && !level.isLoaded(second), "Both edited chunks must unload")
        ).thenExecute(() -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, MATTER.stack(1));
            CableTestFixture.use(player, second, Direction.NORTH);
            test.assertTrue(player.getMainHandItem().isEmpty(), "An unloaded Core must release its mark");
            test.assertFalse(level.isLoaded(first), "Searching for stone must leave the first Core's chunk unloaded");
            level.removeBlock(second, false);
            level.removeBlock(first, false);
            level.removeBlock(stone, false);
        }).thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 300)
    public static void nearbyCoresCannotShareAMarkOrInheritTheOthersPassage(GameTestHelper test) {
        var player = placeCore(test);
        var passage = CORE.east();
        var other = passage.north();
        var beyond = passage.east();
        test.setBlock(other, test.getBlockState(CORE));
        test.setBlock(passage, Blocks.STONE);
        var sequence = test.startSequence();
        absorb(test, sequence, player, passage);
        sequence.thenExecute(() -> {
            placeStone(test, player, other, Direction.SOUTH);
            deposit(test, player, MATTER.stack(1));
            deposit(test, player, other, MATTER.stack(1));
            test.assertTrue(player.getMainHandItem().getCount() == 1, "The second Core must decline a shared mark");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            CableTestFixture.use(player, test.absolutePos(CORE), Direction.NORTH);
        }).thenIdle(80).thenExecute(() -> {
            test.assertBlockPresent(Blocks.STONE, passage);
            deposit(test, player, other, MATTER.stack(1));
        }).thenWaitUntil(() -> {
            test.assertBlockPresent(Blocks.AIR, passage);
            test.assertBlockProperty(other, BlockStateProperties.LIT, false);
        }).thenExecute(() -> {
            test.setBlock(beyond, Blocks.STONE);
            tryUnreachableDeposit(test, player);
            deposit(test, player, other, MATTER.stack(1));
        }).thenWaitUntil(() -> test.assertBlockPresent(Blocks.AIR, beyond)).thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 300)
    public static void miningARefilledFootprintCutsTheRoute(GameTestHelper test) {
        var player = placeCore(test);
        var passage = CORE.east();
        var beyond = passage.east();
        test.setBlock(passage, Blocks.STONE);
        test.setBlock(beyond, Blocks.STONE);
        var sequence = test.startSequence();
        absorb(test, sequence, player, passage);
        sequence.thenExecute(() -> {
            placeStone(test, player, beyond, Direction.WEST);
            player.gameMode.destroyBlock(test.absolutePos(passage));
            test.assertBlockPresent(Blocks.AIR, passage);
            tryUnreachableDeposit(test, player);
            test.assertBlockPresent(Blocks.STONE, beyond);
        }).thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 300)
    public static void minedGapsExcludedBlocksAndDiagonalContactsStopBranches(GameTestHelper test) {
        var player = placeCore(test);
        test.setBlock(CORE.north(), Blocks.STONE_BRICKS);
        test.setBlock(CORE.east(), Blocks.DEEPSLATE);
        test.setBlock(CORE.above(), Blocks.IRON_ORE);
        var isolated = new BlockPos[]{CORE.north(2), CORE.east(2), CORE.above(2), CORE.south().east(), CORE.west(3)};
        for (var pos : isolated) test.setBlock(pos, Blocks.STONE);
        test.setBlock(CORE.west(), Blocks.STONE);
        test.setBlock(CORE.west(2), Blocks.STONE);

        var sequence = test.startSequence();
        absorb(test, sequence, player, CORE.west());
        sequence.thenExecute(() -> {
            player.gameMode.destroyBlock(test.absolutePos(CORE.west(2)));
            test.assertBlockPresent(Blocks.AIR, CORE.west(2));
            tryUnreachableDeposit(test, player);
            for (var pos : isolated) test.assertBlockPresent(Blocks.STONE, pos);

            // The old footprint can carry the route only while it is open.
            test.setBlock(CORE.west(), Blocks.STONE_BRICKS);
            placeStone(test, player, CORE.west(3), Direction.EAST);
            tryUnreachableDeposit(test, player);
            test.assertBlockPresent(Blocks.STONE, CORE.west(2));
        }).thenSucceed();
    }
}

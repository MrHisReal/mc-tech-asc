package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherCoreRouteGameTests {
    private static final BlockPos CORE = new BlockPos(3, 2, 3);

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

    private static ServerPlayer placeCore(GameTestHelper test) {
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

    private static void absorb(GameTestHelper test, GameTestSequence sequence, ServerPlayer player, BlockPos stone) {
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

    private static void tryUnreachableDeposit(GameTestHelper test, ServerPlayer player) {
        offerMatter(test, player);
        test.assertTrue(player.getMainHandItem().getCount() == 1, "Matter must stay in hand when no stone is reachable");
        test.assertBlockProperty(CORE, BlockStateProperties.LIT, false);
    }

    private static void offerMatter(GameTestHelper test, ServerPlayer player) {
        var matter = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(matter));
        CableTestFixture.use(player, test.absolutePos(CORE), Direction.SOUTH);
    }
}

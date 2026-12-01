package dev.mctechasc.tests;

import static dev.mctechasc.tests.AetherCoreTestFixture.*;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherCoreCancellationGameTests {
    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void cancelFirstMatterDepositProtectsStoneUntilFreshDeposit(GameTestHelper test) {
        var player = placeCore(test);
        var stone = CORE.east();
        test.setBlock(stone, Blocks.STONE);
        deposit(test, player, aether(MATTER, 1));
        test.startSequence()
                .thenIdle(15)
                .thenExecute(() -> cancelMarkedStone(test, player, stone, MATTER))
                .thenIdle(100)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, stone);
                    assertWaiting(test);
                    deposit(test, player, aether(MATTER, 1));
                })
                .thenWaitUntil(() -> test.assertBlockPresent(Blocks.AIR, stone))
                .thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void cancelLiquidDepositPreservesEarlierDrops(GameTestHelper test) {
        cancelAfterAbsorption(test, LIQUID);
    }

    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void cancelGasDepositPreservesEarlierDrops(GameTestHelper test) {
        cancelAfterAbsorption(test, GAS);
    }

    private static void cancelAfterAbsorption(GameTestHelper test, int form) {
        var player = placeCore(test);
        var footprint = CORE.east();
        var stone = footprint.south();
        test.setBlock(footprint.below(), Blocks.SMOOTH_STONE);
        test.setBlock(footprint, Blocks.STONE);
        deposit(test, player, aether(MATTER, 1));
        Map<String, Integer> earlierDrops = new HashMap<>();
        test.startSequence()
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, footprint);
                    assertWaiting(test);
                })
                .thenExecute(() -> {
                    earlierDrops.putAll(dropsAt(test, footprint));
                    test.assertTrue(earlierDrops.size() >= 2, "Both forms must be at the first stone's footprint");
                    test.setBlock(stone, Blocks.STONE);
                    deposit(test, player, aether(form, 1));
                })
                .thenIdle(15)
                .thenExecute(() -> cancelMarkedStone(test, player, stone, form))
                .thenIdle(100)
                .thenExecute(() -> {
                    assertWaiting(test);
                    test.assertBlockPresent(Blocks.STONE, stone);
                    test.assertTrue(earlierDrops.equals(dropsAt(test, footprint)),
                            "Earlier drops must stay at their original footprint after cancellation");
                    test.assertTrue(dropsAt(test, stone).isEmpty(), "The protected stone must produce no drops");
                })
                .thenSucceed();
    }

    private static Map<String, Integer> dropsAt(GameTestHelper test, BlockPos footprint) {
        Map<String, Integer> counts = new HashMap<>();
        var bounds = new AABB(test.absolutePos(footprint));
        for (var drop : test.getLevel().getEntitiesOfClass(ItemEntity.class, bounds)) {
            var stack = drop.getItem();
            counts.merge(stack.getDescriptionId(), stack.getCount(), Integer::sum);
        }
        return counts;
    }

    private static void cancelMarkedStone(GameTestHelper test, ServerPlayer player, BlockPos stone, int form) {
        test.assertBlockState(CORE, state -> state.getValue(BlockStateProperties.LIT),
                () -> "The rail must be active before cancellation");
        test.assertBlockPresent(Blocks.STONE, stone);
        test.assertTrue(player.getMainHandItem().isEmpty(), "The deposit must leave the player's hand empty");
        CableTestFixture.use(player, test.absolutePos(CORE), Direction.NORTH);
        assertWaiting(test);
        test.assertBlockPresent(Blocks.STONE, stone);
        var expected = aether(form, 1);
        int refunded = 0;
        for (var stack : player.getInventory().items) {
            if (!stack.is(expected.getItem())) continue;
            test.assertTrue(ItemStack.isSameItemSameComponents(stack, expected),
                    "The Core must return the deposited form");
            refunded += stack.getCount();
        }
        test.assertTrue(refunded == 1, "The player must recover exactly one unit of Aether");
    }
}

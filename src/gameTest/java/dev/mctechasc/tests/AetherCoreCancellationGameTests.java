package dev.mctechasc.tests;

import static dev.mctechasc.AetherForm.*;
import static dev.mctechasc.tests.AetherCoreTestFixture.*;

import dev.mctechasc.AetherForm;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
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
    @GameTest(template = "cable_room", timeoutTicks = 160)
    public static void breakingAMarkedCoreReturnsPaymentAndReleasesTheStone(GameTestHelper test) {
        var depositor = placeCore(test);
        var builder = playerAtCore(test);
        var stone = CORE.east();
        var other = stone.north();
        test.setBlock(other, test.getBlockState(CORE));
        test.setBlock(stone, Blocks.STONE);
        var paid = MATTER.stack(1);
        paid.set(DataComponents.CUSTOM_NAME, Component.literal("Break refund"));
        deposit(test, depositor, paid.copy());
        builder.gameMode.destroyBlock(test.absolutePos(CORE));
        test.assertBlockPresent(Blocks.AIR, CORE);
        test.assertBlockPresent(Blocks.STONE, stone);
        test.assertTrue(ItemStack.matches(paid, depositor.getMainHandItem()), "Breaking a mark must return its payment");
        deposit(test, depositor, other, paid.copy());
        test.assertTrue(depositor.getMainHandItem().isEmpty(), "The other Core must be able to mark the released stone");
        test.startSequence().thenWaitUntil(() -> test.assertBlockPresent(Blocks.AIR, stone)).thenExecute(() -> {
            builder.gameMode.destroyBlock(test.absolutePos(other));
            test.assertTrue(depositor.getMainHandItem().isEmpty(), "A folding Core has already spent the payment");
            test.assertTrue(dropsAt(test, stone).size() == 2, "Breaking during the fold must release its output");
        }).thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 100)
    public static void anOfflineDepositorsRefundWaitsAtTheCore(GameTestHelper test) {
        var depositor = placeCore(test);
        var builder = playerAtCore(test);
        var stone = CORE.east();
        test.setBlock(stone, Blocks.STONE);
        var paid = MATTER.stack(1);
        paid.set(DataComponents.CUSTOM_NAME, Component.literal("Return on login"));
        deposit(test, depositor, paid.copy());
        test.getLevel().getServer().getPlayerList().remove(depositor);
        CableTestFixture.use(builder, test.absolutePos(CORE), Direction.NORTH);
        assertWaiting(test);
        var pickup = test.absolutePos(CORE.above());
        builder.teleportTo(pickup.getX() + 0.5, pickup.getY(), pickup.getZ() + 0.5);
        test.startSequence().thenIdle(20).thenExecute(() -> {
            builder.doTick();
            test.assertTrue(builder.getInventory().findSlotMatchingItem(paid) == -1,
                    "A builder must not collect the offline depositor's refund");
            var refunds = test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pickup),
                    item -> ItemStack.matches(item.getItem(), paid));
            test.assertTrue(refunds.size() == 1, "One exact refund must remain at the Core");
            test.assertBlockPresent(Blocks.STONE, stone);
        }).thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 150)
    public static void builderCanCancelAndReturnTheExactItemToItsDepositor(GameTestHelper test) {
        var depositor = placeCore(test);
        var builder = playerAtCore(test);
        var stone = CORE.east();
        test.setBlock(stone, Blocks.STONE);
        var paid = MATTER.stack(1);
        paid.set(DataComponents.CUSTOM_NAME, Component.literal("Alice's Matter"));
        deposit(test, depositor, paid.copyWithCount(2));
        test.assertTrue(depositor.getMainHandItem().getCount() == 1, "One named Matter must be held by the Core");
        CableTestFixture.use(builder, test.absolutePos(CORE), Direction.NORTH);
        assertWaiting(test);
        test.assertTrue(ItemStack.matches(depositor.getMainHandItem(), paid.copyWithCount(2)),
                "The exact Matter must return to the depositor");
        test.assertTrue(builder.getMainHandItem().isEmpty(), "Cancelling must leave the builder's hand empty");
        test.startSequence().thenIdle(80).thenExecute(() -> test.assertBlockPresent(Blocks.STONE, stone)).thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void cancelFirstMatterDepositProtectsStoneUntilFreshDeposit(GameTestHelper test) {
        var player = placeCore(test);
        var stone = CORE.east();
        test.setBlock(stone, Blocks.STONE);
        deposit(test, player, MATTER.stack(1));
        test.startSequence()
                .thenIdle(15)
                .thenExecute(() -> cancelMarkedStone(test, player, stone, MATTER))
                .thenIdle(100)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, stone);
                    assertWaiting(test);
                    deposit(test, player, MATTER.stack(1));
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

    private static void cancelAfterAbsorption(GameTestHelper test, AetherForm form) {
        var player = placeCore(test);
        var footprint = CORE.east();
        var stone = footprint.south();
        test.setBlock(footprint.below(), Blocks.SMOOTH_STONE);
        test.setBlock(footprint, Blocks.STONE);
        Map<String, Integer> earlierDrops = new HashMap<>();
        var sequence = test.startSequence();
        absorb(test, sequence, player, footprint);
        sequence.thenExecute(() -> {
                    earlierDrops.putAll(dropsAt(test, footprint));
                    test.assertTrue(earlierDrops.size() >= 2, "Both forms must be at the first stone's footprint");
                    test.setBlock(stone, Blocks.STONE);
                    deposit(test, player, form.stack(1));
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

    private static void cancelMarkedStone(GameTestHelper test, ServerPlayer player, BlockPos stone, AetherForm form) {
        test.assertBlockState(CORE, state -> state.getValue(BlockStateProperties.LIT),
                () -> "The rail must be active before cancellation");
        test.assertBlockPresent(Blocks.STONE, stone);
        test.assertTrue(player.getMainHandItem().isEmpty(), "The deposit must leave the player's hand empty");
        CableTestFixture.use(player, test.absolutePos(CORE), Direction.NORTH);
        assertWaiting(test);
        test.assertBlockPresent(Blocks.STONE, stone);
        var expected = form.stack(1);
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

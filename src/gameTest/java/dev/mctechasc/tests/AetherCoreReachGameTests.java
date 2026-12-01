package dev.mctechasc.tests;

import static dev.mctechasc.AetherCoreBlock.REACH;
import static dev.mctechasc.AetherForm.*;
import static dev.mctechasc.tests.AetherCoreTestFixture.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherCoreReachGameTests {
    @GameTest(template = "cable_room", timeoutTicks = 300)
    public static void miningMarkedStoneMovesTheDepositToTheNextStone(GameTestHelper test) {
        var player = placeCore(test);
        var marked = CORE.north();
        var next = CORE.east();
        var spare = CORE.west();
        for (var pos : new BlockPos[]{marked, next, spare}) test.setBlock(pos.below(), Blocks.SMOOTH_STONE);
        test.setBlock(marked, Blocks.STONE);
        deposit(test, player, MATTER.stack(1));
        test.assertTrue(player.getMainHandItem().isEmpty(), "The marked stone must already have a deposit");
        test.assertBlockProperty(CORE, BlockStateProperties.LIT, true);
        test.setBlock(spare, Blocks.STONE);
        test.setBlock(next, Blocks.STONE);
        player.gameMode.destroyBlock(test.absolutePos(marked));
        test.assertBlockPresent(Blocks.AIR, marked);

        test.startSequence()
                .thenIdle(15)
                .thenExecute(() -> {
                    test.assertBlockProperty(CORE, BlockStateProperties.LIT, true);
                    test.assertBlockPresent(Blocks.STONE, next);
                    test.assertFalse(hasAetherDrops(test, marked), "Mining the marked stone must not yield Aether");
                })
                .thenWaitUntil(() -> {
                    test.assertTrue(hasAetherDrops(test, next), "The original deposit must yield Aether at the east stone");
                    test.assertBlockPresent(Blocks.AIR, next);
                    test.assertBlockProperty(CORE, BlockStateProperties.LIT, false);
                })
                .thenIdle(80)
                .thenExecute(() -> {
                    test.assertFalse(hasAetherDrops(test, marked), "Player-mined stone must produce no Aether");
                    test.assertBlockPresent(Blocks.STONE, spare);
                })
                .thenSucceed();
    }

    private static boolean hasAetherDrops(GameTestHelper test, BlockPos pos) {
        var aether = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether"));
        return !test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(test.absolutePos(pos)),
                drop -> drop.getItem().is(aether)).isEmpty();
    }

    @GameTest(template = "cable_room", timeoutTicks = 200)
    public static void refillingAMinedMarkBeforeTheNextTickRechecksRouteOrder(GameTestHelper test) {
        var player = placeCore(test);
        var marked = CORE.east();
        var nearerInOrder = CORE.north();
        test.setBlock(marked, Blocks.STONE);
        deposit(test, player, MATTER.stack(1));
        test.startSequence().thenIdle(35).thenExecute(() -> {
            test.setBlock(nearerInOrder, Blocks.STONE);
            player.gameMode.destroyBlock(test.absolutePos(marked));
            test.setBlock(marked, Blocks.STONE);
        }).thenWaitUntil(() -> {
            assertWaiting(test);
            test.assertBlockPresent(Blocks.STONE, marked);
            test.assertTrue(hasAetherDrops(test, nearerInOrder), "The new mark must follow route order");
        }).thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 200)
    public static void cancellingTheReplacementMarkReturnsTheOriginalDeposit(GameTestHelper test) {
        var player = placeCore(test);
        var marked = CORE.north();
        var replacement = CORE.east();
        test.setBlock(marked, Blocks.STONE);
        test.setBlock(replacement, Blocks.STONE);
        var paid = MATTER.stack(1);
        paid.set(DataComponents.CUSTOM_NAME, Component.literal("First deposit"));
        deposit(test, player, paid.copy());
        player.gameMode.destroyBlock(test.absolutePos(marked));
        test.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    test.assertTrue(player.getMainHandItem().isEmpty(), "The original deposit must be in the Core");
                    CableTestFixture.use(player, test.absolutePos(CORE), Direction.NORTH);
                    test.assertTrue(ItemStack.matches(paid, player.getMainHandItem()),
                            "Cancelling the replacement must return the original stack");
                    assertWaiting(test);
                })
                .thenIdle(80)
                .thenExecute(() -> test.assertBlockPresent(Blocks.STONE, replacement))
                .thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 300)
    public static void blockingTheRouteProtectsAnIntactMarkAndMovesTheDeposit(GameTestHelper test) {
        var player = placeCore(test);
        var passage = CORE.east();
        var distant = passage.east();
        var alternate = CORE.west();
        test.setBlock(passage, Blocks.STONE);
        test.setBlock(distant, Blocks.STONE);
        test.setBlock(alternate.below(), Blocks.SMOOTH_STONE);
        var sequence = test.startSequence();
        absorb(test, sequence, player, passage);
        sequence.thenExecute(() -> {
                    deposit(test, player, LIQUID.stack(1));
                    test.assertTrue(player.getMainHandItem().isEmpty(), "The distant stone must receive the deposit");
                    test.setBlock(passage, Blocks.STONE_BRICKS);
                    test.setBlock(alternate, Blocks.STONE);
                })
                .thenWaitUntil(() -> {
                    assertWaiting(test);
                    test.assertBlockPresent(Blocks.STONE, distant);
                    test.assertBlockPresent(Blocks.AIR, alternate);
                    test.assertTrue(hasAetherDrops(test, alternate), "Only the reachable replacement should yield Aether");
                })
                .thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 250)
    public static void anAlternateStoneRouteKeepsTheOriginalMark(GameTestHelper test) {
        var player = placeCore(test);
        var passage = CORE.east();
        var distant = passage.east();
        test.setBlock(passage, Blocks.STONE);
        test.setBlock(distant, Blocks.STONE);
        var sequence = test.startSequence();
        absorb(test, sequence, player, passage);
        sequence.thenExecute(() -> {
                    deposit(test, player, MATTER.stack(1));
                    test.setBlock(passage, Blocks.STONE_BRICKS);
                    for (var pos : new BlockPos[]{CORE.north(), passage.north(), distant.north()}) {
                        test.setBlock(pos, Blocks.STONE);
                    }
                })
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, distant);
                    assertWaiting(test);
                    test.assertBlockPresent(Blocks.STONE, CORE.north());
                })
                .thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 300)
    public static void miningTheLastCandidateReturnsThePaidGasAtTheCore(GameTestHelper test) {
        var player = placeCore(test);
        var first = CORE.west();
        var marked = CORE.north();
        var replacement = CORE.east();
        var gas = GAS.stack(1);
        gas.set(DataComponents.CUSTOM_NAME, Component.literal("Reserved gas"));
        test.setBlock(first, Blocks.STONE);
        var sequence = test.startSequence();
        absorb(test, sequence, player, first);
        sequence.thenExecute(() -> {
                    test.setBlock(marked, Blocks.STONE);
                    test.setBlock(replacement, Blocks.STONE);
                    deposit(test, player, gas.copyWithCount(3));
                    test.assertTrue(player.getMainHandItem().getCount() == 2, "One Gas must pay for the mark");
                    player.gameMode.destroyBlock(test.absolutePos(marked));
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    test.assertBlockProperty(CORE, BlockStateProperties.LIT, true);
                    player.gameMode.destroyBlock(test.absolutePos(replacement));
                })
                .thenWaitUntil(() -> {
                    assertWaiting(test);
                    var atCore = new AABB(test.absolutePos(CORE)).expandTowards(0, 1, 0);
                    var refunds = test.getLevel().getEntitiesOfClass(ItemEntity.class, atCore,
                            drop -> ItemStack.isSameItemSameComponents(gas, drop.getItem()));
                    test.assertTrue(refunds.size() == 1 && refunds.getFirst().getItem().getCount() == 1,
                            "The last mined mark must return exactly the deposited Gas at the Core");
                })
                .thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = (REACH + 4) * 100)
    public static void movingCoreRenewsReachAtTheEndOfABentRoute(GameTestHelper test) {
        var player = placeCore(test);
        var sequence = test.startSequence();
        for (int step = 1; step <= REACH; step++) {
            var stone = bentRouteStep(step);
            test.setBlock(stone, Blocks.STONE);
            absorb(test, sequence, player, stone);
        }
        var beyond = bentRouteStep(REACH + 1);
        test.setBlock(beyond, Blocks.STONE);
        var coreBlock = test.getBlockState(CORE).getBlock();
        var moved = beyond.east();
        sequence.thenExecute(() -> tryUnreachableDeposit(test, player))
                .thenIdle(80)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, beyond);
                    player.gameMode.destroyBlock(test.absolutePos(CORE));
                    test.assertBlockPresent(Blocks.AIR, CORE);
                    var pickup = test.absolutePos(CORE);
                    player.teleportTo(pickup.getX() + 0.5, pickup.getY(), pickup.getZ() + 0.5);
                })
                .thenWaitUntil(() -> {
                    player.doTick();
                    int slot = player.getInventory().findSlotMatchingItem(new ItemStack(coreBlock));
                    test.assertTrue(slot >= 0, "The player must recover the mined Core");
                    player.getInventory().pickSlot(slot);
                })
                .thenExecute(() -> {
                    var standing = test.absolutePos(beyond.south(2));
                    test.setBlock(beyond.south(2).below(), Blocks.SMOOTH_STONE);
                    player.teleportTo(standing.getX() + 0.5, standing.getY(), standing.getZ() + 0.5);
                    CableTestFixture.use(player, test.absolutePos(beyond), Direction.EAST);
                    test.assertBlockPresent(coreBlock, moved);
                    deposit(test, player, moved, MATTER.stack(1));
                })
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, beyond);
                    test.assertBlockProperty(moved, BlockStateProperties.LIT, false);
                })
                .thenSucceed();
    }

    private static BlockPos bentRouteStep(int step) {
        // Go east, climb twice, then turn west over the original gap and continue upward.
        return step <= 3 ? CORE.east().above(step - 1) : CORE.above(step - 2);
    }
}

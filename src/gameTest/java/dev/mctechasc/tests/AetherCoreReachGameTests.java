package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.mctechasc.AetherCoreBlock.REACH;
import static dev.mctechasc.tests.AetherCoreTestFixture.*;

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
        deposit(test, player, aether(MATTER, 1));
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
                    deposit(test, player, moved, aether(MATTER, 1));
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

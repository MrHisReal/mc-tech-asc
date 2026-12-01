package dev.mctechasc.tests;

import static dev.mctechasc.AetherForm.MATTER;
import static dev.mctechasc.tests.AetherCoreTestFixture.*;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherCoreGameTests {
    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void oneMatterDepositAbsorbsOneStone(GameTestHelper test) {
        var footprint = CORE.east();
        var player = placeCore(test);
        var level = test.getLevel();
        var base = test.absolutePos(CORE);
        test.setBlock(footprint.below(), Blocks.AIR);
        test.setBlock(footprint, Blocks.STONE);

        var aether = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether"));
        deposit(test, player, MATTER.stack(3));
        test.assertTrue(player.getMainHandItem().getCount() == 2, "One deposit must spend one Matter");
        test.assertBlockPresent(Blocks.STONE, footprint);
        test.setBlock(CORE.south(), Blocks.STONE);
        var drops = new AABB(test.absolutePos(footprint));
        test.startSequence()
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, footprint);
                    test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, drops).size() >= 2,
                            "Both forms must fall in the cleared footprint");
                })
                .thenExecute(() -> test.setBlock(CORE.west(), Blocks.STONE))
                .thenIdle(100)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, CORE.south());
                    test.assertBlockPresent(Blocks.STONE, CORE.west());
                    test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, drops).size() >= 2,
                            "Both drops must still be collectible inside the unsupported footprint");
                    var pickup = test.absolutePos(footprint);
                    player.teleportTo(pickup.getX() + 0.5, pickup.getY(), pickup.getZ() + 0.5);
                    // Mock connections have no client movement loop to drive the player's pickup tick.
                    player.doTick();
                })
                .thenWaitUntil(() -> {
                    int matter = 0;
                    int surplus = 0;
                    for (var stack : player.getInventory().items) {
                        if (!stack.is(aether)) continue;
                        switch (stack.getDescriptionId()) {
                            case "item.mctechasc.aether" -> matter += stack.getCount();
                            case "item.mctechasc.aether.liquid", "item.mctechasc.aether.gas" -> surplus += stack.getCount();
                        }
                    }
                    test.assertTrue(matter >= 3 && surplus >= 1, "Walking into the gap must collect Matter and surplus");
                })
                .thenExecute(() -> {
                    int held = player.getMainHandItem().getCount();
                    CableTestFixture.use(player, base, Direction.EAST);
                    test.assertTrue(player.getMainHandItem().getCount() == held - 1, "A second deposit costs one Matter");
                })
                .thenWaitUntil(() -> test.assertTrue(level.isEmptyBlock(base.south()) != level.isEmptyBlock(base.west()),
                        "A fresh deposit must clear one of the two adjacent stones"))
                .thenIdle(100)
                .thenExecute(() -> test.assertTrue(level.getBlockState(base.south()).is(Blocks.STONE)
                                != level.getBlockState(base.west()).is(Blocks.STONE),
                        "The remaining stone must stay intact after the second absorption"))
                .thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 200)
    public static void refillingAClearedFootprintLeavesTheCoreWaiting(GameTestHelper test) {
        var player = placeCore(test);
        var stone = CORE.east();
        test.setBlock(stone, Blocks.STONE);
        var sequence = test.startSequence();
        absorb(test, sequence, player, stone);
        sequence.thenExecute(() -> test.setBlock(stone, Blocks.STONE))
                .thenIdle(100)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, stone);
                    assertWaiting(test);
                }).thenSucceed();
    }
}

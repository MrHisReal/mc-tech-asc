package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherCoreGameTests {
    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void oneMatterDepositAbsorbsOneStone(GameTestHelper test) {
        var core = new BlockPos(3, 2, 3);
        var footprint = core.east();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var level = test.getLevel();
        var base = test.absolutePos(core);
        test.setBlock(core.below(), Blocks.SMOOTH_STONE);
        test.setBlock(footprint.below(), Blocks.SMOOTH_STONE);
        test.setBlock(footprint, Blocks.STONE);
        var standing = base.north(2);
        player.teleportTo(standing.getX() + 0.5, standing.getY(), standing.getZ() + 0.5);
        test.setBlock(core.north(2).below(), Blocks.SMOOTH_STONE);
        var coreItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether_core"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(coreItem));
        CableTestFixture.use(player, base.below(), Direction.UP);
        test.assertTrue(level.getBlockState(base).getBlock().asItem() == coreItem && !level.isEmptyBlock(base),
                "The player must be able to place an Aether Core");

        var aether = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(aether, 3));
        CableTestFixture.use(player, base, Direction.NORTH);
        test.assertTrue(player.getMainHandItem().getCount() == 2, "One deposit must spend one Matter");
        test.assertBlockPresent(Blocks.STONE, footprint);
        test.setBlock(core.south(), Blocks.STONE);
        var drops = new AABB(test.absolutePos(footprint));
        test.startSequence()
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, footprint);
                    test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, drops).size() >= 2,
                            "Both forms must fall in the cleared footprint");
                })
                .thenExecute(() -> test.setBlock(core.west(), Blocks.STONE))
                .thenIdle(100)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, core.south());
                    test.assertBlockPresent(Blocks.STONE, core.west());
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
                        "The remaining stone must stay intact after the second conversion"))
                .thenSucceed();
    }
}

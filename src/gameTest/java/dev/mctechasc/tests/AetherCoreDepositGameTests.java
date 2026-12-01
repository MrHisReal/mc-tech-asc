package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherCoreDepositGameTests {
    private static final BlockPos CORE = new BlockPos(3, 2, 3);
    private static final int MATTER = 0;
    private static final int LIQUID = 1;
    private static final int GAS = 2;

    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void waitingCoreAcceptsMatter(GameTestHelper test) {
        verifyRepeatDeposit(test, MATTER);
    }

    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void waitingCoreAcceptsLiquid(GameTestHelper test) {
        verifyRepeatDeposit(test, LIQUID);
    }

    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void waitingCoreAcceptsGas(GameTestHelper test) {
        verifyRepeatDeposit(test, GAS);
    }

    private static void verifyRepeatDeposit(GameTestHelper test, int form) {
        var player = placeCore(test);
        var first = CORE.east();
        var next = CORE.south();
        var spare = CORE.west();
        test.setBlock(first, Blocks.STONE);
        deposit(test, player, aether(MATTER, 1));
        test.startSequence()
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, first);
                    assertWaiting(test);
                })
                .thenExecute(() -> {
                    test.setBlock(next, Blocks.STONE);
                    var chosen = aether(form, 3);
                    deposit(test, player, chosen.copy());
                    var held = player.getMainHandItem();
                    test.assertTrue(held.getCount() == 2 && ItemStack.isSameItemSameComponents(held, chosen),
                            "A repeat deposit must spend one unit of the chosen form");
                    test.setBlock(spare, Blocks.STONE);
                })
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, next);
                    assertWaiting(test);
                })
                .thenIdle(100)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, spare);
                    assertWaiting(test);
                })
                .thenSucceed();
    }

    @GameTest(template = "cable_room", timeoutTicks = 400)
    public static void newlyPlacedCoreRequiresMatter(GameTestHelper test) {
        var player = placeCore(test);
        var stone = CORE.east();
        test.setBlock(stone, Blocks.STONE);
        for (int form : new int[] {LIQUID, GAS}) {
            var offered = aether(form, 3);
            deposit(test, player, offered.copy());
            test.assertTrue(ItemStack.matches(player.getMainHandItem(), offered),
                    "A newly placed Core must leave the offered " + offered.getDescriptionId() + " stack intact");
            assertWaiting(test);
        }
        test.startSequence()
                .thenIdle(100)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, stone);
                    deposit(test, player, aether(MATTER, 1));
                    test.assertTrue(player.getMainHandItem().isEmpty(), "Starting the Core must spend one Matter");
                })
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, stone);
                    assertWaiting(test);
                })
                .thenSucceed();
    }

    private static ServerPlayer placeCore(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var standing = test.absolutePos(CORE.north(2));
        test.setBlock(CORE.north(2).below(), Blocks.SMOOTH_STONE);
        player.teleportTo(standing.getX() + 0.5, standing.getY(), standing.getZ() + 0.5);
        test.setBlock(CORE.below(), Blocks.SMOOTH_STONE);
        var coreItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether_core"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(coreItem));
        CableTestFixture.use(player, test.absolutePos(CORE.below()), Direction.UP);
        return player;
    }

    private static ItemStack aether(int form, int count) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mctechasc:aether")), count);
        if (form != MATTER) stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(form));
        return stack;
    }

    private static void deposit(GameTestHelper test, ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        CableTestFixture.use(player, test.absolutePos(CORE), Direction.NORTH);
    }

    private static void assertWaiting(GameTestHelper test) {
        test.assertBlockState(CORE, state -> !state.getValue(BlockStateProperties.LIT),
                () -> "The Core rail must return to its waiting state");
    }
}

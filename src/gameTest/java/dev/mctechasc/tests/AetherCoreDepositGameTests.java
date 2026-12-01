package dev.mctechasc.tests;

import static dev.mctechasc.AetherForm.*;
import static dev.mctechasc.tests.AetherCoreTestFixture.*;

import dev.mctechasc.AetherForm;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherCoreDepositGameTests {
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

    private static void verifyRepeatDeposit(GameTestHelper test, AetherForm form) {
        var player = placeCore(test);
        var first = CORE.east();
        var next = CORE.south();
        var spare = CORE.west();
        test.setBlock(first, Blocks.STONE);
        var sequence = test.startSequence();
        absorb(test, sequence, player, first);
        sequence.thenExecute(() -> {
                    test.setBlock(next, Blocks.STONE);
                    var chosen = form.stack(3);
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
        for (AetherForm form : new AetherForm[] {LIQUID, GAS}) {
            var offered = form.stack(3);
            deposit(test, player, offered.copy());
            test.assertTrue(ItemStack.matches(player.getMainHandItem(), offered),
                    "A newly placed Core must leave the offered " + offered.getDescriptionId() + " stack intact");
            assertWaiting(test);
        }
        test.startSequence()
                .thenIdle(100)
                .thenExecute(() -> {
                    test.assertBlockPresent(Blocks.STONE, stone);
                    deposit(test, player, MATTER.stack(1));
                    test.assertTrue(player.getMainHandItem().isEmpty(), "Starting the Core must spend one Matter");
                })
                .thenWaitUntil(() -> {
                    test.assertBlockPresent(Blocks.AIR, stone);
                    assertWaiting(test);
                })
                .thenSucceed();
    }
}

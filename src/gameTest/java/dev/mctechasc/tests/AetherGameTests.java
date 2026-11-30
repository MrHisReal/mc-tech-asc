package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class AetherGameTests {
    @GameTest(template = "cable_room")
    public static void givenFormsStayDistinctInStorage(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var source = player.createCommandSourceStack().withPermission(2);
        var commands = test.getLevel().getServer().getCommands();
        commands.performPrefixedCommand(source, "give @s mctechasc:aether");
        commands.performPrefixedCommand(source, "give @s mctechasc:aether[minecraft:custom_model_data=1]");
        commands.performPrefixedCommand(source, "give @s mctechasc:aether[minecraft:custom_model_data=2]");

        var pos = new BlockPos(2, 2, 2);
        test.setBlock(pos, Blocks.CHEST);
        var chest = (ChestBlockEntity) test.getLevel().getBlockEntity(test.absolutePos(pos));
        for (int slot = 0; slot < 3; slot++) {
            chest.setItem(slot, player.getInventory().removeItemNoUpdate(slot));
        }
        var registries = test.getLevel().registryAccess();
        var stored = chest.saveWithoutMetadata(registries);
        chest.clearContent();
        chest.loadWithComponents(stored, registries);
        var expectedKeys = new String[] {"item.mctechasc.aether", "item.mctechasc.aether.liquid", "item.mctechasc.aether.gas"};
        for (int slot = 0; slot < expectedKeys.length; slot++) {
            var stack = chest.getItem(slot);
            test.assertTrue(stack.getCount() == 1 && expectedKeys[slot].equals(stack.getDescriptionId()),
                    "Expected one " + expectedKeys[slot] + " after loading the chest, got " + stack);
        }
        test.succeed();
    }
}

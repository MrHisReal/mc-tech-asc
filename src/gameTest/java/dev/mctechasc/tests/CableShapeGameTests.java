package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.mctechasc.tests.CableTestFixture.*;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class CableShapeGameTests {
    @GameTest(template = "cable_room")
    public static void cableOutlineFollowsFaceNeighbors(GameTestHelper test) {
        var pos = new BlockPos(3, 4, 3);
        test.setBlock(pos, cable());
        checkOutline(test, pos, 5, 5, 5, 11, 11, 11);
        test.setBlock(pos.north(), cable());
        test.setBlock(pos.south(), cable());
        checkOutline(test, pos, 5, 5, 0, 11, 11, 16);
        test.setBlock(pos.above(), Blocks.REDSTONE_LAMP);
        checkOutline(test, pos, 5, 5, 0, 11, 16, 16);
        test.setBlock(pos.north(), Blocks.AIR);
        checkOutline(test, pos, 5, 5, 5, 11, 16, 16);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void cableSeatsOnlyInRearSocket(GameTestHelper test) {
        placeComputer(test);
        var pos = COMPUTER.east();
        test.setBlock(pos, cable());
        checkOutline(test, pos, 0, 4, 4, 11, 12, 12);
        test.setBlock(COMPUTER, test.getBlockState(COMPUTER).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        checkOutline(test, pos, 5, 5, 5, 11, 11, 11);
        test.succeed();
    }

    private static void checkOutline(GameTestHelper test, BlockPos pos, int x, int y, int z, int x2, int y2, int z2) {
        var bounds = test.getBlockState(pos).getShape(test.getLevel(), test.absolutePos(pos)).bounds();
        test.assertTrue(bounds.minX * 16 == x && bounds.minY * 16 == y && bounds.minZ * 16 == z
                        && bounds.maxX * 16 == x2 && bounds.maxY * 16 == y2 && bounds.maxZ * 16 == z2,
                "Cable outline at " + pos + " has unexpected bounds " + bounds);
    }
}

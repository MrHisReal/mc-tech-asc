package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.mctechasc.tests.CableTestFixture.*;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class CableShapeGameTests {
    @GameTest(template = "cable_room")
    public static void lightingAtChunkEdgeNeedsOnlyTheCableChunk(GameTestHelper test) {
        var chunk = test.getLevel().getChunkAt(test.absolutePos(BlockPos.ZERO));
        var pos = chunk.getPos().getBlockAt(15, test.absolutePos(BlockPos.ZERO).getY(), 15);
        var cable = cable().defaultBlockState();
        var lighting = new LightingChunk(chunk);
        test.assertTrue(cable.propagatesSkylightDown(lighting, pos), "Narrow cable should pass skylight");
        test.assertTrue(cable.getLightBlock(lighting, pos) == 0, "Narrow cable should pass block light");
        test.assertTrue(cable.getFaceOcclusionShape(lighting, pos, Direction.EAST).isEmpty(),
                "The cable should leave the chunk edge open to light");
        test.succeed();
    }

    private record LightingChunk(LevelChunk chunk) implements BlockGetter {
        @Override
        public BlockState getBlockState(BlockPos pos) {
            if (!chunk.getPos().equals(new ChunkPos(pos))) {
                throw new IllegalStateException("Cable lighting requested an unavailable neighboring chunk at " + pos);
            }
            return chunk.getBlockState(pos);
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return chunk.getBlockEntity(pos);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return chunk.getFluidState(pos);
        }

        @Override
        public int getMinBuildHeight() {
            return chunk.getMinBuildHeight();
        }

        @Override
        public int getHeight() {
            return chunk.getHeight();
        }
    }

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

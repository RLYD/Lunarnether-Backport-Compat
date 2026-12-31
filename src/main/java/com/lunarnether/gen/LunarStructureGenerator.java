package com.lunarnether.gen;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * 1.12.2 backport of the original 1.20.1 abandoned_observatory structure.
 *
 * <p>The original uses the 1.20 jigsaw structure system with a single template
 * (lunarnether:abandoned_observatory), spacing 37 chunks, separation 7 and salt
 * 69420. 1.12.2 has no jigsaw system, so this generator reproduces the same
 * random-spread placement: each 37x37-chunk region picks one chunk, and the
 * template is placed only when that chunk is generated. The template itself is
 * the converted original NBT shipped in assets/lunarnether/structures.</p>
 *
 * <p>Placement writes directly to the chunk being populated. It deliberately
 * does not call {@code World.setBlockState}, which would notify neighbours and
 * can recursively load/populate chunks during generation.</p>
 */
public class LunarStructureGenerator implements IWorldGenerator {
    private static final ResourceLocation TEMPLATE = new ResourceLocation("lunarnether", "abandoned_observatory");
    private static final int SPACING = 37;
    private static final int SEPARATION = 7;
    private static final long SALT = 69420L;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator,
                         IChunkProvider chunkProvider) {
        if (world.isRemote || world.provider.getDimension() != -1) {
            return;
        }
        Chunk chunk = chunkProvider.getLoadedChunk(chunkX, chunkZ);
        if (chunk == null || !LunarTerrainGenerator.hasLunarSurface(chunk, chunkX, chunkZ, world)) {
            return;
        }
        int regionX = Math.floorDiv(chunkX, SPACING);
        int regionZ = Math.floorDiv(chunkZ, SPACING);
        for (int rx = regionX - 1; rx <= regionX + 1; rx++) {
            for (int rz = regionZ - 1; rz <= regionZ + 1; rz++) {
                int[] target = spreadPosition(world.getSeed(), rx, rz);
                if (target[0] != chunkX || target[1] != chunkZ) {
                    continue;
                }
                placeObservatory(world, chunk, chunkX, chunkZ, target[2], target[3]);
                return;
            }
        }
    }

    /** Deterministic random-spread: one candidate chunk per region. */
    private static int[] spreadPosition(long worldSeed, int regionX, int regionZ) {
        Random r = new Random(worldSeed + SALT + (long) regionX * 341873128712L + (long) regionZ * 132897987541L);
        int baseX = regionX * SPACING + SEPARATION;
        int baseZ = regionZ * SPACING + SEPARATION;
        int span = SPACING - SEPARATION;
        int chunkX = baseX + r.nextInt(span);
        int chunkZ = baseZ + r.nextInt(span);
        // Template is 11x13x11; offset 5 keeps it inside local x/z 5..15 of this chunk.
        return new int[]{chunkX, chunkZ, 5, 5};
    }

    private static void placeObservatory(World world, Chunk chunk, int chunkX, int chunkZ, int offX, int offZ) {
        NBTTagCompound root = loadTemplate();
        if (root == null) {
            return;
        }
        int surfaceY = findLunarSurface(chunk, offX, offZ);
        if (surfaceY < LunarTerrainGenerator.DEFAULT_CEILING_Y + 2) {
            return;
        }
        int baseY = surfaceY + 1;
        int ceilingY = LunarTerrainGenerator.detectCeilingY(
                new WorldBlockAccessor(world, chunk, chunkX, chunkZ));
        NBTTagList paletteTag = root.getTagList("palette", 10);
        NBTTagList blocksTag = root.getTagList("blocks", 10);
        IBlockState[] palette = new IBlockState[paletteTag.tagCount()];
        for (int i = 0; i < palette.length; i++) {
            palette[i] = stateFromNbt(paletteTag.getCompoundTagAt(i));
        }
        for (int i = 0; i < blocksTag.tagCount(); i++) {
            NBTTagCompound blockTag = blocksTag.getCompoundTagAt(i);
            int stateIndex = blockTag.getInteger("state");
            IBlockState state = stateIndex >= 0 && stateIndex < palette.length ? palette[stateIndex] : null;
            if (state == null || state.getBlock() == Blocks.AIR) {
                continue;
            }
            NBTTagList posTag = blockTag.getTagList("pos", 3);
            if (posTag.tagCount() < 3) {
                continue;
            }
            int localX = offX + posTag.getIntAt(0);
            int localY = baseY + posTag.getIntAt(1);
            int localZ = offZ + posTag.getIntAt(2);
            if (localX < 0 || localX > 15 || localZ < 0 || localZ > 15 || localY < 0 || localY > 255) {
                continue;
            }
            int bx = (chunkX << 4) + localX;
            int bz = (chunkZ << 4) + localZ;
            IBlockState existing = chunk.getBlockState(localX, localY, localZ);
            Block existingBlock = existing.getBlock();
            // Never overwrite another mod's blocks or existing structures.
            if (existingBlock != Blocks.AIR && !LunarTerrainGenerator.isLunarBlock(existing)) {
                continue;
            }
            // Keep the moon's bedrock ceiling intact.
            if (localY <= ceilingY) {
                continue;
            }
            chunk.setBlockState(new BlockPos(bx, localY, bz), state);
        }
        chunk.markDirty();
    }

    private static NBTTagCompound loadTemplate() {
        ResourceLocation location = new ResourceLocation(TEMPLATE.getNamespace(),
                "structures/" + TEMPLATE.getPath() + ".nbt");
        try (InputStream in = LunarStructureGenerator.class.getClassLoader()
                .getResourceAsStream("assets/" + location.getNamespace() + "/" + location.getPath())) {
            if (in == null) {
                return null;
            }
            return CompressedStreamTools.readCompressed(in);
        } catch (Exception e) {
            return null;
        }
    }

    private static IBlockState stateFromNbt(NBTTagCompound tag) {
        String name = tag.getString("Name");
        Block block = Block.getBlockFromName(name);
        if (block == null) {
            return Blocks.STONE.getDefaultState();
        }
        IBlockState state = block.getDefaultState();
        if (tag.hasKey("Properties", 10)) {
            NBTTagCompound props = tag.getCompoundTag("Properties");
            for (String key : props.getKeySet()) {
                IProperty<?> property = findProperty(block, key);
                if (property != null) {
                    state = withProperty(state, property, props.getString(key));
                }
            }
        }
        return state;
    }

    @SuppressWarnings("unchecked")
    private static IProperty<?> findProperty(Block block, String name) {
        for (IProperty<?> property : block.getBlockState().getProperties()) {
            if (property.getName().equals(name)) {
                return property;
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static IBlockState withProperty(IBlockState state, IProperty property, String value) {
        for (Object allowed : property.getAllowedValues()) {
            if (property.getName((Comparable) allowed).equals(value)) {
                return state.withProperty(property, (Comparable) allowed);
            }
        }
        return state;
    }

    private static int findLunarSurface(Chunk chunk, int localX, int localZ) {
        for (int y = 255; y >= LunarTerrainGenerator.DEFAULT_CEILING_Y; y--) {
            IBlockState state = chunk.getBlockState(localX, y, localZ);
            if (state.getBlock() == Blocks.AIR) {
                continue;
            }
            return LunarTerrainGenerator.isLunarBlock(state) ? y : -1;
        }
        return -1;
    }
}

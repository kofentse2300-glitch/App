package dev.clay.crown.clay;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The smooth terrain. You can walk on it: collision follows the surface in quarter-block steps. */
public class ClayBlock extends BaseEntityBlock {
    private static final Map<Long, VoxelShape> CACHE = new ConcurrentHashMap<>();

    public ClayBlock() {
        super(Properties.of().mapColor(MapColor.CLAY).strength(0.6f).sound(SoundType.MUD).noOcclusion()
                .dynamicShape().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false));
    }

    static VoxelShape shape(long corners) {
        VoxelShape cached = CACHE.get(corners);
        if (cached != null) return cached;
        VoxelShape out = Shapes.empty();
        // merge each column into runs so the shape stays cheap
        for (int x = 0; x < 4; x++)
            for (int z = 0; z < 4; z++) {
                int start = -1;
                for (int y = 0; y <= 4; y++) {
                    boolean in = y < 4 && sample(corners, (x + .5) / 4, (y + .5) / 4, (z + .5) / 4) >= 127.5;
                    if (in && start < 0) start = y;
                    if (!in && start >= 0) {
                        out = Shapes.or(out, Shapes.box(x / 4.0, start / 4.0, z / 4.0, (x + 1) / 4.0, y / 4.0, (z + 1) / 4.0));
                        start = -1;
                    }
                }
            }
        out = out.optimize();
        if (CACHE.size() > 20000) CACHE.clear();
        CACHE.put(corners, out);
        return out;
    }

    private static double sample(long c, double x, double y, double z) {
        double v = 0;
        for (int i = 0; i < 8; i++)
            v += ClayBlockEntity.corner(c, i) * ((i & 1) != 0 ? x : 1 - x) * ((i & 2) != 0 ? y : 1 - y) * ((i & 4) != 0 ? z : 1 - z);
        return v;
    }

    private static VoxelShape at(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ClayBlockEntity be ? shape(be.corners()) : Shapes.empty();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return at(level, pos);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return at(level, pos);
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) { return Shapes.empty(); }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return Shapes.empty(); }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ClayBlockEntity(pos, state); }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ClayBlockEntity be
                ? List.of(new ItemStack(be.material().getBlock())) : List.of();
    }
}

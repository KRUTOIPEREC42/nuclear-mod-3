package com.example.nuclearmod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class NukeBlock extends Block {
    public static final IntegerProperty FUSE = IntegerProperty.create("fuse", 0, 10);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);
    private final int tier;

    public NukeBlock(int tier) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(5.0F, 12.0F).sound(SoundType.METAL).noOcclusion());
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FUSE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FUSE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack s = player.getItemInHand(hand);
        if (s.is(Items.FLINT_AND_STEEL) || s.is(Items.FIRE_CHARGE)) {
            if (!level.isClientSide) {
                ignite(level, pos, state);
                if (!player.getAbilities().instabuild) {
                    if (s.is(Items.FLINT_AND_STEEL)) s.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                    else s.shrink(1);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!old.is(state.getBlock()) && !level.isClientSide && level.hasNeighborSignal(pos)) ignite(level, pos, state);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.hasNeighborSignal(pos)) ignite(level, pos, state);
    }

    private void ignite(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(FUSE) != 0) return;
        level.setBlock(pos, state.setValue(FUSE, 1), 3);
        level.scheduleTick(pos, this, 20);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 2.0F, 0.6F);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int f = state.getValue(FUSE);
        if (f == 0) return;
        if (f >= NukeConfig.FUSE_SECONDS.get()) {
            level.removeBlock(pos, false);
            BlastManager.start(level, pos, NukeConfig.radiusFor(tier));
        } else {
            level.setBlock(pos, state.setValue(FUSE, f + 1), 3);
            level.scheduleTick(pos, this, 20);
            level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 3.0F, 0.6F + 0.12F * f);
        }
    }
}

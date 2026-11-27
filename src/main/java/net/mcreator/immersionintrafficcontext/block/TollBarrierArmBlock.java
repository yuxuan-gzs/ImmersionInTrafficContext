package net.mcreator.immersionintrafficcontext.block;

import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;

/**
 * Invisible collision segment for the toll barrier arm.
 *
 * <p>One of these blocks is placed in every cell the arm crosses. It has no
 * outline shape ({@link #getShape} is empty), so the player's ray passes
 * straight through it and still hits the long outline shape of the post block.
 * It does, however, expose a thin collision shape, which is what lets the arm
 * actually stop players and vehicles along its whole length.</p>
 *
 * <p>{@code DISTANCE} counts from the post: 0 is the cell right next to it.
 * The owning post is therefore {@code pos - FACING * (DISTANCE + 1)}. A segment
 * whose post has gone away (or is open) has no collision, so orphan segments
 * can never block the road.</p>
 */
public class TollBarrierArmBlock extends Block {
	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final IntegerProperty DISTANCE = IntegerProperty.create("distance", 0, 7);
	public static final BooleanProperty OPEN = TollBarrierBlock.OPEN;

	private static final VoxelShape SHAPE_X = Shapes.box(0, 25.25 / 16.0, 7.25 / 16.0, 1, 26.75 / 16.0, 8.75 / 16.0);
	private static final VoxelShape SHAPE_Z = Shapes.box(7.25 / 16.0, 25.25 / 16.0, 0, 8.75 / 16.0, 26.75 / 16.0, 1);

	public TollBarrierArmBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(3.15f, 29f)
				.noOcclusion().isRedstoneConductor((bs, br, bp) -> false).pushReaction(PushReaction.BLOCK));
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DISTANCE, 0).setValue(OPEN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FACING, DISTANCE, OPEN);
	}

	/** Segments must not intercept the ray used to trigger the barrier. */
	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected VoxelShape getVisualShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		if (state.getValue(OPEN))
			return Shapes.empty();
		Direction facing = state.getValue(FACING);
		BlockPos postPos = pos.relative(facing.getOpposite(), state.getValue(DISTANCE) + 1);
		BlockState post = world.getBlockState(postPos);
		if (!(post.getBlock() instanceof TollBarrierBlock) || post.getValue(TollBarrierBlock.OPEN))
			return Shapes.empty();
		return facing.getAxis() == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
		return true;
	}

	@Override
	public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
		return 0;
	}

	/** The post at {@code pos}; used by the renderer and GUI code. */
	public static BlockPos postPos(BlockPos pos, Direction facing, int distance) {
		return pos.relative(facing.getOpposite(), distance + 1);
	}

	/** True when {@code state} is one of this block's segments owned by the post at {@code postPos}. */
	public static boolean isSegmentOf(BlockState state, BlockPos pos, BlockPos postPos, Direction facing) {
		if (!(state.getBlock() instanceof TollBarrierArmBlock) || state.getValue(FACING) != facing)
			return false;
		return postPos(pos, facing, state.getValue(DISTANCE)).equals(postPos);
	}

	/** Creates the block state for segment {@code distance} of a post facing {@code facing}. */
	public static BlockState segmentState(Direction facing, int distance, boolean open) {
		return net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModBlocks.TOLL_BARRIER_ARM.get().defaultBlockState()
				.setValue(FACING, facing).setValue(DISTANCE, Math.max(0, Math.min(7, distance))).setValue(OPEN, open);
	}

	/** The number of collision segments needed for an arm of the given length (in blocks). */
	public static int segmentCount(double length) {
		// the arm starts at 11.5/16 of the post cell, so its tip is at that offset + length
		return Math.max(1, Math.min(8, (int) Math.ceil(11.5 / 16.0 + length)));
	}
}

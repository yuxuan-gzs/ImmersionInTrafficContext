package net.mcreator.immersionintrafficcontext.block;

import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;

import net.mcreator.immersionintrafficcontext.world.inventory.TollBarrierConfigGUIMenu;
import net.mcreator.immersionintrafficcontext.block.entity.TollBarrierBlockEntity;
import net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModItems;

import java.util.Map;

import io.netty.buffer.Unpooled;

public class TollBarrierBlock extends Block implements EntityBlock {
	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty OPEN = BooleanProperty.create("open");
	/** Default time (in seconds) the arm stays up after being triggered. */
	public static final int DEFAULT_OPEN_SECONDS = 10;
	/** Default arm length in blocks; the original OBJ arm is 3.5 blocks long. */
	public static final double DEFAULT_ARM_LENGTH = 3.5D;
	public static final double MIN_ARM_LENGTH = 1.0D;
	public static final double MAX_ARM_LENGTH = 7.0D;
	private final Map<BlockState, VoxelShape> shapes = this.makeShapes();

	public TollBarrierBlock() {
		super(BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(3.15f, 29f).requiresCorrectToolForDrops().noOcclusion().isRedstoneConductor((bs, br, bp) -> false).instrument(NoteBlockInstrument.IRON_XYLOPHONE));
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
	}

	private Map<BlockState, VoxelShape> makeShapes() {
		return this.getShapeForEachState(state -> shapeFor(state.getValue(FACING), state.getValue(OPEN), DEFAULT_ARM_LENGTH));
	}

	private static VoxelShape shapeFor(Direction facing, boolean open, double length) {
		// base + column + motor housing + hinge pin (the post never changes)
		VoxelShape post = Shapes.or(box(4.5, 0, 4.5, 12.5, 29, 11.5));
		if (open)
			return post; // the arm is vertical while open, only the post blocks the road

		// The arm pivots at (11.5, 26, 8) in model space and can be lengthened by the admin.
		// VoxelShape uses 1/16 of a block per unit, so the far end is well outside this block.
		// It must be part of getShape(): BlockGetter.clip uses ClipContext.Block.OUTLINE
		// (BlockStateBase::getShape) for the player's ray trace, so a shape truncated at the
		// block border makes the outer part of the arm impossible to right-click.
		int tip = (int) Math.round(11.5 + 16.0 * length);
		int capStart = tip - 2;
		VoxelShape arm = switch (facing) {
			case SOUTH -> Shapes.or(box(7.25, 25.25, 8, 8.75, 26.75, tip), box(7, 25, capStart, 9, 27, tip));
			case WEST -> Shapes.or(box(11.5 - 16.0 * length, 25.25, 7.25, 11.5, 26.75, 8.75),
					box(11.5 - 16.0 * length, 25, 7, 11.5 - 16.0 * length + 2, 27, 9));
			case NORTH -> Shapes.or(box(7.25, 25.25, 16 - tip, 8.75, 26.75, 8), box(7, 25, 16 - tip, 9, 27, 16 - capStart));
			default -> Shapes.or(box(11.5, 25.25, 7.25, tip, 26.75, 8.75), box(capStart, 25, 7, tip, 27, 9));
		};
		return Shapes.or(post, arm);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		double length = DEFAULT_ARM_LENGTH;
		if (world.getBlockEntity(pos) instanceof TollBarrierBlockEntity blockEntity)
			length = blockEntity.getArmLength();
		if (Math.abs(length - DEFAULT_ARM_LENGTH) < 0.001D)
			return shapes.get(state);
		return shapeFor(state.getValue(FACING), state.getValue(OPEN), length);
	}

	/** Only the post blocks at its own cell; the invisible arm segments cover the rest. */
	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return Shapes.box(4.5 / 16.0, 0, 4.5 / 16.0, 12.5 / 16.0, 29.0 / 16.0, 11.5 / 16.0);
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
		return true;
	}

	@Override
	public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
		return 0;
	}

	@Override
	public VoxelShape getVisualShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FACING, OPEN);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return super.getStateForPlacement(context).setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(OPEN, false);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rot) {
		return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirrorIn) {
		return state.rotate(mirrorIn.getRotation(state.getValue(FACING)));
	}

	// ------------------------------------------------------------------ raising / lowering

	/**
	 * Raises the arm and schedules it to fall back down after {@code seconds}.
	 * Always call this on the server side.
	 */
	public static void raiseArm(Level world, BlockPos pos, int seconds) {
		if (world.isClientSide())
			return;
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof TollBarrierBlock))
			return;
		int duration = Math.max(1, seconds);
		if (!state.getValue(OPEN)) {
			BlockState opened = state.setValue(OPEN, true);
			world.setBlock(pos, opened, 3);
			setArmOpen(world, pos, opened, true);
		}
		if (world.getBlockEntity(pos) instanceof TollBarrierBlockEntity blockEntity)
			blockEntity.setOpenUntil(world.getGameTime() + duration * 20L);
	}

	/** Places or removes the invisible collision cells that make the whole arm solid. */
	public static void rebuildSegments(Level world, BlockPos pos, BlockState state, double length) {
		if (world.isClientSide() || !(state.getBlock() instanceof TollBarrierBlock))
			return;
		clearSegments(world, pos, state.getValue(FACING));
		Direction facing = state.getValue(FACING);
		boolean open = state.getValue(OPEN);
		int count = TollBarrierArmBlock.segmentCount(length);
		for (int i = 0; i < count; i++) {
			BlockPos target = pos.relative(facing, i + 1);
			BlockState existing = world.getBlockState(target);
			// only fill free cells. Replacing a solid block would destroy it permanently when
			// the barrier is removed. The road surface below the arm is never touched.
			if (!existing.canBeReplaced())
				break;
			world.setBlock(target, TollBarrierArmBlock.segmentState(facing, i, open), 3);
		}
	}

	/** Removes every segment owned by this post, including stale ones beyond the current length. */
	public static void clearSegments(Level world, BlockPos pos, Direction facing) {
		if (world.isClientSide())
			return;
		for (int i = 0; i <= 7; i++) {
			BlockPos target = pos.relative(facing, i + 1);
			if (TollBarrierArmBlock.isSegmentOf(world.getBlockState(target), target, pos, facing))
				world.removeBlock(target, false);
		}
	}

	/** Flips the collision of every segment together with the post. */
	public static void setArmOpen(Level world, BlockPos pos, BlockState state, boolean open) {
		if (world.isClientSide())
			return;
		Direction facing = state.getValue(FACING);
		for (int i = 0; i <= 7; i++) {
			BlockPos target = pos.relative(facing, i + 1);
			BlockState segment = world.getBlockState(target);
			if (TollBarrierArmBlock.isSegmentOf(segment, target, pos, facing) && segment.getValue(TollBarrierArmBlock.OPEN) != open)
				world.setBlock(target, segment.setValue(TollBarrierArmBlock.OPEN, open), 3);
		}
	}

	@Override
	protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean isMoving) {
		super.onPlace(state, world, pos, oldState, isMoving);
		if (oldState.getBlock() != state.getBlock()) {
			double length = world.getBlockEntity(pos) instanceof TollBarrierBlockEntity blockEntity ? blockEntity.getArmLength() : DEFAULT_ARM_LENGTH;
			rebuildSegments(world, pos, state, length);
		}
	}

	@Override
	protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
		if (!state.is(newState.getBlock()))
			clearSegments(world, pos, state.getValue(FACING));
		super.onRemove(state, world, pos, newState, isMoving);
	}

	// ------------------------------------------------------------------ interaction

	@Override
	public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player entity, InteractionHand hand, BlockHitResult hit) {
		if (stack.getItem() == ImmersionInTrafficContextModItems.WRENCH.get()) {
			// admins configure the open duration and the price per block with the wrench
			if (entity instanceof ServerPlayer player && !world.isClientSide()) {
				player.openMenu(new MenuProvider() {
					@Override
					public Component getDisplayName() {
						return Component.translatable("block.immersion_in_traffic_context.toll_barrier");
					}

					@Override
					public AbstractContainerMenu createMenu(int id, Inventory inventory, Player menuPlayer) {
						return new TollBarrierConfigGUIMenu(id, inventory, new FriendlyByteBuf(Unpooled.buffer()).writeBlockPos(pos));
					}
				}, pos);
			}
			return ItemInteractionResult.SUCCESS;
		}
		return super.useItemOn(stack, state, world, pos, entity, hand, hit);
	}

	// ------------------------------------------------------------------ block entity

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TollBarrierBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide())
			return null;
		return (lvl, pos, blockState, blockEntity) -> {
			if (blockEntity instanceof TollBarrierBlockEntity barrier)
				TollBarrierBlockEntity.serverTick(lvl, pos, blockState, barrier);
		};
	}

	@Override
	public boolean triggerEvent(BlockState state, Level world, BlockPos pos, int eventID, int eventParam) {
		super.triggerEvent(state, world, pos, eventID, eventParam);
		BlockEntity blockEntity = world.getBlockEntity(pos);
		return blockEntity != null && blockEntity.triggerEvent(eventID, eventParam);
	}

	@Override
	public MenuProvider getMenuProvider(BlockState state, Level worldIn, BlockPos pos) {
		BlockEntity tileEntity = worldIn.getBlockEntity(pos);
		return tileEntity instanceof MenuProvider menuProvider ? menuProvider : null;
	}
}

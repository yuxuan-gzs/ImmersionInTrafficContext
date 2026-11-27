package net.mcreator.immersionintrafficcontext.block.entity;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.BlockPos;

import net.mcreator.immersionintrafficcontext.block.TollBarrierBlock;
import net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModBlockEntities;

public class TollBarrierBlockEntity extends BlockEntity {
	/** How long the arm stays up once triggered, in seconds. */
	private int openSeconds = TollBarrierBlock.DEFAULT_OPEN_SECONDS;
	/** Toll price for a single block of distance, in yuan. */
	private double pricePerBlock = 0.02D;
	/** Length of the arm in blocks. */
	private double armLength = TollBarrierBlock.DEFAULT_ARM_LENGTH;
	/** Game time at which the arm falls back down, 0 when the arm is idle. */
	private long openUntil = 0L;
	/**
	 * Client-side animation state, stored per block entity so each barrier swings independently.
	 * BlockEntityRenderer instances are shared by every entity of the same type, keeping this
	 * value in the renderer would animate all barriers at once. Never serialized.
	 */
	private float animationProgress = -1.0F;

	public TollBarrierBlockEntity(BlockPos position, BlockState state) {
		super(ImmersionInTrafficContextModBlockEntities.TOLL_BARRIER.get(), position, state);
	}

	@Override
	public void loadAdditional(CompoundTag compound, HolderLookup.Provider lookupProvider) {
		super.loadAdditional(compound, lookupProvider);
		this.openSeconds = compound.contains("OpenSeconds") ? compound.getInt("OpenSeconds") : TollBarrierBlock.DEFAULT_OPEN_SECONDS;
		this.pricePerBlock = compound.contains("PricePerBlock") ? compound.getDouble("PricePerBlock") : 0.02D;
		this.armLength = compound.contains("ArmLength") ? compound.getDouble("ArmLength") : TollBarrierBlock.DEFAULT_ARM_LENGTH;
		this.openUntil = compound.getLong("OpenUntil");
	}

	@Override
	public void saveAdditional(CompoundTag compound, HolderLookup.Provider lookupProvider) {
		super.saveAdditional(compound, lookupProvider);
		compound.putInt("OpenSeconds", this.openSeconds);
		compound.putDouble("PricePerBlock", this.pricePerBlock);
		compound.putDouble("ArmLength", this.armLength);
		compound.putLong("OpenUntil", this.openUntil);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider lookupProvider) {
		return this.saveWithFullMetadata(lookupProvider);
	}

	public int getOpenSeconds() {
		return Math.max(1, this.openSeconds);
	}

	public void setOpenSeconds(int seconds) {
		this.openSeconds = Math.max(1, Math.min(3600, seconds));
		this.setChanged();
	}

	public double getPricePerBlock() {
		return this.pricePerBlock <= 0.0D ? 0.02D : this.pricePerBlock;
	}

	public void setPricePerBlock(double price) {
		this.pricePerBlock = Math.max(0.0D, Math.min(1000.0D, price));
		this.setChanged();
	}

	public double getArmLength() {
		return this.armLength > 0.0D ? this.armLength : TollBarrierBlock.DEFAULT_ARM_LENGTH;
	}

	public void setArmLength(double length) {
		this.armLength = Math.max(TollBarrierBlock.MIN_ARM_LENGTH, Math.min(TollBarrierBlock.MAX_ARM_LENGTH, length));
		this.setChanged();
	}

	public float getAnimationProgress() {
		return this.animationProgress;
	}

	public void setAnimationProgress(float progress) {
		this.animationProgress = progress;
	}

	public long getOpenUntil() {
		return this.openUntil;
	}

	public void setOpenUntil(long gameTime) {
		this.openUntil = Math.max(0L, gameTime);
		this.setChanged();
		if (this.level != null)
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
	}

	/** Pushes the current settings to every client tracking this block. */
	public void syncToClient() {
		this.setChanged();
		if (this.level != null)
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
	}

	public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, TollBarrierBlockEntity blockEntity) {
		if (!state.getValue(TollBarrierBlock.OPEN)) {
			if (blockEntity.openUntil != 0L)
				blockEntity.setOpenUntil(0L);
			return;
		}
		if (blockEntity.openUntil <= 0L) {
			// the arm was set open by something else, give it the default duration
			blockEntity.setOpenUntil(level.getGameTime() + blockEntity.getOpenSeconds() * 20L);
			return;
		}
		if (level.getGameTime() >= blockEntity.openUntil) {
			blockEntity.openUntil = 0L;
			BlockState closed = state.setValue(TollBarrierBlock.OPEN, false);
			level.setBlock(pos, closed, 3);
			TollBarrierBlock.setArmOpen(level, pos, closed, false);
			blockEntity.setChanged();
		}
	}
}

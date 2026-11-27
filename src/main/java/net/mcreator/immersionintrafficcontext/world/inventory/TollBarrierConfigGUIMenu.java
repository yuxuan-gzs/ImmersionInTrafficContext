package net.mcreator.immersionintrafficcontext.world.inventory;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.BlockPos;

import net.mcreator.immersionintrafficcontext.block.TollBarrierBlock;
import net.mcreator.immersionintrafficcontext.block.entity.TollBarrierBlockEntity;
import net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModMenus;

import java.util.Map;
import java.util.HashMap;
import java.util.Collections;

public class TollBarrierConfigGUIMenu extends AbstractContainerMenu implements ImmersionInTrafficContextModMenus.MenuAccessor {
	public final Map<String, Object> menuState = new HashMap<>() {
		@Override
		public Object put(String key, Object value) {
			if (!this.containsKey(key) && this.size() >= 8)
				return null;
			return super.put(key, value);
		}
	};
	public final Level world;
	public final Player entity;
	public int x, y, z;
	private final BlockPos pos;
	private ContainerLevelAccess access = ContainerLevelAccess.NULL;
	private final Map<Integer, Slot> customSlots = new HashMap<>();

	public TollBarrierConfigGUIMenu(int id, Inventory inv, FriendlyByteBuf extraData) {
		super(ImmersionInTrafficContextModMenus.TOLL_BARRIER_CONFIG_GUI.get(), id);
		this.entity = inv.player;
		this.world = inv.player.level();
		BlockPos blockPos = BlockPos.containing(0, 0, 0);
		if (extraData != null) {
			blockPos = extraData.readBlockPos();
			this.x = blockPos.getX();
			this.y = blockPos.getY();
			this.z = blockPos.getZ();
		}
		this.pos = blockPos;
		this.access = ContainerLevelAccess.create(this.world, blockPos);
	}

	public TollBarrierBlockEntity getBarrier() {
		BlockEntity blockEntity = this.world.getBlockEntity(this.pos);
		return blockEntity instanceof TollBarrierBlockEntity barrier ? barrier : null;
	}

	public int getOpenSeconds() {
		TollBarrierBlockEntity barrier = this.getBarrier();
		return barrier != null ? barrier.getOpenSeconds() : 10;
	}

	public double getPricePerBlock() {
		TollBarrierBlockEntity barrier = this.getBarrier();
		return barrier != null ? barrier.getPricePerBlock() : 0.02D;
	}

	public double getArmLength() {
		TollBarrierBlockEntity barrier = this.getBarrier();
		return barrier != null ? barrier.getArmLength() : TollBarrierBlock.DEFAULT_ARM_LENGTH;
	}

	@Override
	public boolean stillValid(Player player) {
		TollBarrierBlockEntity barrier = this.getBarrier();
		if (barrier == null)
			return false;
		return AbstractContainerMenu.stillValid(this.access, player, barrier.getBlockState().getBlock());
	}

	@Override
	public ItemStack quickMoveStack(Player playerIn, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public Map<Integer, Slot> getSlots() {
		return Collections.unmodifiableMap(customSlots);
	}

	@Override
	public Map<String, Object> getMenuState() {
		return menuState;
	}
}

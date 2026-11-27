package net.mcreator.immersionintrafficcontext.world.inventory;

import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.BlockPos;

import net.mcreator.immersionintrafficcontext.item.ETCData;
import net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModMenus;
import net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModItems;

import java.util.Map;
import java.util.HashMap;
import java.util.Collections;

public class ETCExchangeGUIMenu extends AbstractContainerMenu implements ImmersionInTrafficContextModMenus.MenuAccessor {
	public final Map<String, Object> menuState = new HashMap<>() {
		@Override
		public Object put(String key, Object value) {
			if (!this.containsKey(key) && this.size() >= 16)
				return null;
			return super.put(key, value);
		}
	};
	public final Level world;
	public final Player entity;
	public int x, y, z;
	private final InteractionHand hand;
	private final Map<Integer, Slot> customSlots = new HashMap<>();
	private final DataSlot balanceSlot;

	public ETCExchangeGUIMenu(int id, Inventory inv, FriendlyByteBuf extraData) {
		super(ImmersionInTrafficContextModMenus.ETC_EXCHANGE_GUI.get(), id);
		this.entity = inv.player;
		this.world = inv.player.level();
		byte hand = 0;
		if (extraData != null) {
			BlockPos pos = extraData.readBlockPos();
			this.x = pos.getX();
			this.y = pos.getY();
			this.z = pos.getZ();
			if (extraData.readableBytes() >= 1)
				hand = extraData.readByte();
		}
		this.hand = hand == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		// player inventory, the exchange takes the materials straight out of it
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				int index = col + row * 9 + 9;
				this.customSlots.put(index, this.addSlot(new Slot(inv, index, 8 + col * 18, 157 + row * 18)));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.customSlots.put(col, this.addSlot(new Slot(inv, col, 8 + col * 18, 215)));
		}
		this.balanceSlot = new DataSlot() {
			private int clientValue;

			@Override
			public int get() {
				if (world.isClientSide())
					return this.clientValue;
				return (int) Math.round(ETCData.getBalance(getETCStack()) * 100.0D);
			}

			@Override
			public void set(int value) {
				this.clientValue = value;
			}
		};
		this.addDataSlot(this.balanceSlot);
	}

	public ItemStack getETCStack() {
		ItemStack stack = this.entity.getItemInHand(this.hand);
		return stack.getItem() == ImmersionInTrafficContextModItems.ETC.get() ? stack : ItemStack.EMPTY;
	}

	/** Balance of the card in cents, kept in sync by the data slot. */
	public int getBalanceCents() {
		return this.balanceSlot.get();
	}

	@Override
	public boolean stillValid(Player player) {
		return player.getItemInHand(this.hand).getItem() == ImmersionInTrafficContextModItems.ETC.get();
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

package net.mcreator.immersionintrafficcontext.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Persistent state stored on an ETC card.
 * <ul>
 * <li>{@code balance} - money left on the card (in yuan)</li>
 * <li>{@code state} - 0 = waiting for an entry barrier, 1 = inside a toll section</li>
 * <li>{@code pos}/{@code dim}/{@code time}/{@code price} - record of the barrier where the current trip started</li>
 * </ul>
 */
public final class ETCData {
	public static final String BALANCE = "etc_balance";
	public static final String STATE = "etc_state";
	public static final String ENTRY_X = "etc_entry_x";
	public static final String ENTRY_Y = "etc_entry_y";
	public static final String ENTRY_Z = "etc_entry_z";
	public static final String ENTRY_DIM = "etc_entry_dim";
	public static final String ENTRY_TIME = "etc_entry_time";
	public static final String ENTRY_PRICE = "etc_entry_price";

	private ETCData() {
	}

	private static CompoundTag tag(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	private static void store(ItemStack stack, CompoundTag tag) {
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
	}

	public static double getBalance(ItemStack stack) {
		return tag(stack).getDouble(BALANCE);
	}

	public static void setBalance(ItemStack stack, double value) {
		CompoundTag tag = tag(stack);
		tag.putDouble(BALANCE, Math.max(0.0D, round(value)));
		store(stack, tag);
	}

	public static void addBalance(ItemStack stack, double value) {
		setBalance(stack, getBalance(stack) + value);
	}

	public static int getState(ItemStack stack) {
		return tag(stack).getInt(STATE);
	}

	public static void setState(ItemStack stack, int state) {
		CompoundTag tag = tag(stack);
		tag.putInt(STATE, state);
		store(stack, tag);
	}

	public static void clearTrip(ItemStack stack) {
		CompoundTag tag = tag(stack);
		tag.remove(ENTRY_X);
		tag.remove(ENTRY_Y);
		tag.remove(ENTRY_Z);
		tag.remove(ENTRY_DIM);
		tag.remove(ENTRY_TIME);
		tag.remove(ENTRY_PRICE);
		tag.putInt(STATE, 0);
		store(stack, tag);
	}

	public static boolean hasTrip(ItemStack stack) {
		CompoundTag tag = tag(stack);
		return tag.contains(ENTRY_X) && tag.contains(ENTRY_Y) && tag.contains(ENTRY_Z);
	}

	public static void setTrip(ItemStack stack, String dimension, int x, int y, int z, long gameTime, double pricePerBlock) {
		CompoundTag tag = tag(stack);
		tag.putInt(STATE, 1);
		tag.putString(ENTRY_DIM, dimension);
		tag.putInt(ENTRY_X, x);
		tag.putInt(ENTRY_Y, y);
		tag.putInt(ENTRY_Z, z);
		tag.putLong(ENTRY_TIME, gameTime);
		tag.putDouble(ENTRY_PRICE, pricePerBlock);
		store(stack, tag);
	}

	public static int[] getTripPos(ItemStack stack) {
		CompoundTag tag = tag(stack);
		return new int[]{tag.getInt(ENTRY_X), tag.getInt(ENTRY_Y), tag.getInt(ENTRY_Z)};
	}

	public static String getTripDimension(ItemStack stack) {
		return tag(stack).getString(ENTRY_DIM);
	}

	public static long getTripTime(ItemStack stack) {
		return tag(stack).getLong(ENTRY_TIME);
	}

	public static double getTripPrice(ItemStack stack) {
		return tag(stack).getDouble(ENTRY_PRICE);
	}

	/** Rounds a money value to the cent, which is the smallest unit used by the mod. */
	public static double round(double value) {
		return Math.round(value * 100.0D) / 100.0D;
	}
}

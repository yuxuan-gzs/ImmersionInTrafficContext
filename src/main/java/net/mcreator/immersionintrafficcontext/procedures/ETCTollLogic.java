package net.mcreator.immersionintrafficcontext.procedures;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;

import net.mcreator.immersionintrafficcontext.block.TollBarrierBlock;
import net.mcreator.immersionintrafficcontext.block.entity.TollBarrierBlockEntity;
import net.mcreator.immersionintrafficcontext.item.ETCData;

/**
 * The ETC state machine. An ETC card is either waiting for an entry barrier (state 0) or driving
 * inside a toll section (state 1).
 * <ul>
 * <li>state 0: right clicking a barrier records it together with the time and the price of the
 * barrier, raises the arm for free and switches the card to state 1.</li>
 * <li>state 1: right clicking a <b>different</b> barrier charges the distance fee (blocks between the
 * two barriers multiplied by the price stored on the card) plus the time fee (0.001 yuan per second,
 * waived while it is below 1 yuan), raises the arm and switches back to state 0.</li>
 * </ul>
 */
public class ETCTollLogic {
	/** Default price for one block of distance, in yuan. */
	public static final double DEFAULT_PRICE_PER_BLOCK = 0.02D;
	/** Price for one second of travel, in yuan. */
	public static final double TIME_RATE_PER_SECOND = 0.001D;
	/** Time fees below this amount are not charged at all. */
	public static final double TIME_FEE_MINIMUM = 1.0D;

	public static void execute(Level world, Player player, ItemStack etc, BlockPos pos) {
		if (world.isClientSide() || player == null)
			return;
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof TollBarrierBlock))
			return;
		int openSeconds = TollBarrierBlock.DEFAULT_OPEN_SECONDS;
		double pricePerBlock = DEFAULT_PRICE_PER_BLOCK;
		if (world.getBlockEntity(pos) instanceof TollBarrierBlockEntity barrier) {
			openSeconds = barrier.getOpenSeconds();
			pricePerBlock = barrier.getPricePerBlock();
		}
		if (ETCData.getState(etc) == 0) {
			enter(world, player, etc, pos, openSeconds, pricePerBlock);
		} else {
			exit(world, player, etc, pos, openSeconds, pricePerBlock);
		}
	}

	private static void enter(Level world, Player player, ItemStack etc, BlockPos pos, int openSeconds, double pricePerBlock) {
		TollBarrierBlock.raiseArm(world, pos, openSeconds);
		ETCData.setTrip(etc, world.dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ(), world.getGameTime(), pricePerBlock);
		player.displayClientMessage(Component.translatable("message.immersion_in_traffic_context.etc.entered", pos.getX() + " " + pos.getY() + " " + pos.getZ(), openSeconds), true);
	}

	private static void exit(Level world, Player player, ItemStack etc, BlockPos pos, int openSeconds, double exitPricePerBlock) {
		if (!ETCData.hasTrip(etc)) {
			// the card claims to be inside a section but has no record, reset it and treat this as a new entry
			ETCData.clearTrip(etc);
			player.displayClientMessage(Component.translatable("message.immersion_in_traffic_context.etc.norecord"), true);
			return;
		}
		int[] entry = ETCData.getTripPos(etc);
		BlockPos entryPos = new BlockPos(entry[0], entry[1], entry[2]);
		if (entryPos.equals(pos)) {
			player.displayClientMessage(Component.translatable("message.immersion_in_traffic_context.etc.samebarrier"), true);
			return;
		}
		double distance = 0.0D;
		if (ETCData.getTripDimension(etc).equals(world.dimension().location().toString())) {
			double dx = pos.getX() - entryPos.getX();
			double dy = pos.getY() - entryPos.getY();
			double dz = pos.getZ() - entryPos.getZ();
			distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
		}
		// the price is the one recorded when the trip started, so a later edit cannot change a running trip
		double pricePerBlock = ETCData.getTripPrice(etc);
		if (pricePerBlock <= 0.0D)
			pricePerBlock = exitPricePerBlock;
		double distanceFee = ETCData.round(distance * pricePerBlock);
		long elapsedTicks = Math.max(0L, world.getGameTime() - ETCData.getTripTime(etc));
		double seconds = elapsedTicks / 20.0D;
		double timeFee = ETCData.round(seconds * TIME_RATE_PER_SECOND);
		if (timeFee < TIME_FEE_MINIMUM)
			timeFee = 0.0D;
		double total = ETCData.round(distanceFee + timeFee);
		double balance = ETCData.getBalance(etc);
		if (total > balance) {
			player.displayClientMessage(Component.translatable("message.immersion_in_traffic_context.etc.insufficient", money(total), money(balance)), false);
			return;
		}
		ETCData.setBalance(etc, balance - total);
		ETCData.clearTrip(etc);
		TollBarrierBlock.raiseArm(world, pos, openSeconds);
		player.displayClientMessage(Component.translatable("message.immersion_in_traffic_context.etc.paid", money(total), trim(distance), trim(pricePerBlock), money(distanceFee), trim(seconds), money(timeFee),
				money(ETCData.getBalance(etc))), false);
	}

	public static String money(double value) {
		return String.format(java.util.Locale.ROOT, "%.2f", value);
	}

	public static String trim(double value) {
		if (Math.abs(value - Math.rint(value)) < 0.0001D)
			return String.valueOf((long) Math.rint(value));
		return String.format(java.util.Locale.ROOT, "%.2f", value);
	}
}

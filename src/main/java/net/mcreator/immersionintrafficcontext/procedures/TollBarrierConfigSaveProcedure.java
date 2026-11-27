package net.mcreator.immersionintrafficcontext.procedures;

import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;

import net.mcreator.immersionintrafficcontext.block.TollBarrierBlock;
import net.mcreator.immersionintrafficcontext.block.entity.TollBarrierBlockEntity;
import net.mcreator.immersionintrafficcontext.world.inventory.TollBarrierConfigGUIMenu;

public class TollBarrierConfigSaveProcedure {
	public static void execute(Level world, double x, double y, double z, Entity entity) {
		if (world.isClientSide() || !(entity instanceof Player player))
			return;
		BlockPos pos = BlockPos.containing(x, y, z);
		if (!(world.getBlockEntity(pos) instanceof TollBarrierBlockEntity barrier))
			return;
		if (!(player.containerMenu instanceof TollBarrierConfigGUIMenu menu))
			return;
		String durationText = menu.getMenuState(0, "duration", "");
		String priceText = menu.getMenuState(0, "price", "");
		String lengthText = menu.getMenuState(0, "length", "");
		int seconds = parseInt(durationText, barrier.getOpenSeconds());
		double price = parseDouble(priceText, barrier.getPricePerBlock());
		double length = parseDouble(lengthText, barrier.getArmLength());
		barrier.setOpenSeconds(seconds);
		barrier.setPricePerBlock(price);
		barrier.setArmLength(length);
		TollBarrierBlock.rebuildSegments(world, pos, barrier.getBlockState(), barrier.getArmLength());
		barrier.syncToClient();
		player.displayClientMessage(Component.translatable("message.immersion_in_traffic_context.config.saved", barrier.getOpenSeconds(), ETCTollLogic.money(barrier.getPricePerBlock()), ETCTollLogic.trim(barrier.getArmLength())), true);
	}

	private static int parseInt(String text, int fallback) {
		try {
			return Integer.parseInt(text.trim());
		} catch (NumberFormatException exception) {
			return fallback;
		}
	}

	private static double parseDouble(String text, double fallback) {
		try {
			double value = Double.parseDouble(text.trim().replace(',', '.'));
			return Double.isFinite(value) ? value : fallback;
		} catch (NumberFormatException exception) {
			return fallback;
		}
	}
}

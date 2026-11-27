package net.mcreator.immersionintrafficcontext.procedures;

import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;

public class ETCExchangeButtonProcedure {
	public static void execute(Level world, int index, Entity entity, ItemStack etc) {
		if (world.isClientSide() || !(entity instanceof Player player))
			return;
		if (etc.isEmpty())
			return;
		ETCExchangeLogic.exchange(player, etc, index);
	}
}

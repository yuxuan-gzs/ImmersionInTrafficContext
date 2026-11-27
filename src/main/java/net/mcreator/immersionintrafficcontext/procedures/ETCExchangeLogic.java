package net.mcreator.immersionintrafficcontext.procedures;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.ItemTags;
import net.minecraft.network.chat.Component;

import net.mcreator.immersionintrafficcontext.item.ETCData;

/**
 * Exchange table of the ETC exchange GUI: {@code 1 item -> price in yuan}.
 */
public class ETCExchangeLogic {
	/** Item keys, they are also used as the language key suffix of the GUI buttons. */
	public static final String[] ITEM_KEYS = {"emerald", "diamond", "netherite_ingot", "coal", "iron_ingot", "gold_ingot", "copper_ingot", "log"};
	public static final double[] PRICES = {60.0D, 55.0D, 230.0D, 0.5D, 22.0D, 50.0D, 17.0D, 0.1D};

	public static int count() {
		return ITEM_KEYS.length;
	}

	public static boolean matches(int index, ItemStack stack) {
		if (stack.isEmpty())
			return false;
		return switch (index) {
			case 0 -> stack.is(Items.EMERALD);
			case 1 -> stack.is(Items.DIAMOND);
			case 2 -> stack.is(Items.NETHERITE_INGOT);
			case 3 -> stack.is(Items.COAL);
			case 4 -> stack.is(Items.IRON_INGOT);
			case 5 -> stack.is(Items.GOLD_INGOT);
			case 6 -> stack.is(Items.COPPER_INGOT);
			case 7 -> stack.is(ItemTags.LOGS);
			default -> false;
		};
	}

	/** Stack used to look up the display name of the exchanged item. */
	public static ItemStack icon(int index) {
		Item item = switch (index) {
			case 0 -> Items.EMERALD;
			case 1 -> Items.DIAMOND;
			case 2 -> Items.NETHERITE_INGOT;
			case 3 -> Items.COAL;
			case 4 -> Items.IRON_INGOT;
			case 5 -> Items.GOLD_INGOT;
			case 6 -> Items.COPPER_INGOT;
			default -> Items.OAK_LOG;
		};
		return new ItemStack(item);
	}

	/**
	 * Takes a single matching item out of the player inventory and adds its price to the card.
	 *
	 * @return true when an item was exchanged
	 */
	public static boolean exchange(Player player, ItemStack etc, int index) {
		if (index < 0 || index >= count())
			return false;
		for (int i = 0; i < player.getInventory().items.size(); i++) {
			ItemStack stack = player.getInventory().items.get(i);
			if (matches(index, stack)) {
				stack.shrink(1);
				player.getInventory().setChanged();
				ETCData.addBalance(etc, PRICES[index]);
				notify(player, Component.translatable("message.immersion_in_traffic_context.etc.exchanged", icon(index).getHoverName(), ETCTollLogic.money(PRICES[index]),
						ETCTollLogic.money(ETCData.getBalance(etc))));
				return true;
			}
		}
		ItemStack offhand = player.getOffhandItem();
		if (matches(index, offhand)) {
			offhand.shrink(1);
			player.getInventory().setChanged();
			ETCData.addBalance(etc, PRICES[index]);
			notify(player, Component.translatable("message.immersion_in_traffic_context.etc.exchanged", icon(index).getHoverName(), ETCTollLogic.money(PRICES[index]), ETCTollLogic.money(ETCData.getBalance(etc))));
			return true;
		}
		notify(player, Component.translatable("message.immersion_in_traffic_context.etc.noitem", icon(index).getHoverName()));
		return false;
	}

	private static void notify(Player player, Component message) {
		player.displayClientMessage(message, true);
	}
}

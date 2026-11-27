package net.mcreator.immersionintrafficcontext.item;

import net.minecraft.world.level.Level;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.BlockPos;

import net.mcreator.immersionintrafficcontext.world.inventory.ETCExchangeGUIMenu;
import net.mcreator.immersionintrafficcontext.procedures.ETCTollLogic;
import net.mcreator.immersionintrafficcontext.block.TollBarrierBlock;

import java.util.List;

import io.netty.buffer.Unpooled;

public class ETCItem extends Item {
	public ETCItem() {
		super(new Item.Properties().stacksTo(1));
	}

	/** Right clicking a toll barrier runs the toll state machine, everything else is ignored. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level world = context.getLevel();
		Player player = context.getPlayer();
		BlockPos pos = context.getClickedPos();
		if (player != null && world.getBlockState(pos).getBlock() instanceof TollBarrierBlock) {
			ETCTollLogic.execute(world, player, context.getItemInHand(), pos);
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	/** Right clicking the air opens the exchange GUI. */
	@Override
	public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
		ItemStack stack = entity.getItemInHand(hand);
		if (entity instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
			serverPlayer.openMenu(new MenuProvider() {
				@Override
				public Component getDisplayName() {
					return Component.translatable("gui.immersion_in_traffic_context.etc_exchange_gui.label_title");
				}

				@Override
				public AbstractContainerMenu createMenu(int id, Inventory inventory, Player menuPlayer) {
					return new ETCExchangeGUIMenu(id, inventory, new FriendlyByteBuf(Unpooled.buffer()).writeBlockPos(entity.blockPosition()).writeByte(hand == InteractionHand.MAIN_HAND ? 0 : 1));
				}
			}, buf -> {
				buf.writeBlockPos(entity.blockPosition());
				buf.writeByte(hand == InteractionHand.MAIN_HAND ? 0 : 1);
			});
		}
		return InteractionResultHolder.success(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("item.immersion_in_traffic_context.etc.balance", ETCTollLogic.money(ETCData.getBalance(stack))));
		tooltip.add(Component.translatable(ETCData.getState(stack) == 1 ? "item.immersion_in_traffic_context.etc.state_inside" : "item.immersion_in_traffic_context.etc.state_outside"));
		tooltip.add(Component.translatable("item.immersion_in_traffic_context.etc.usage"));
	}
}

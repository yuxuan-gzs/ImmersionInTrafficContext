package net.mcreator.immersionintrafficcontext.client.gui;

import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;

import net.mcreator.immersionintrafficcontext.world.inventory.ETCExchangeGUIMenu;
import net.mcreator.immersionintrafficcontext.procedures.ETCExchangeLogic;
import net.mcreator.immersionintrafficcontext.network.ETCExchangeButtonMessage;
import net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModScreens;

import com.mojang.blaze3d.systems.RenderSystem;

public class ETCExchangeGUIScreen extends AbstractContainerScreen<ETCExchangeGUIMenu> implements ImmersionInTrafficContextModScreens.ScreenAccessor {
	private final Level world;
	private final int x, y, z;
	private final Player entity;
	private boolean menuStateUpdateActive = false;
	private static final String LANG = "gui.immersion_in_traffic_context.etc_exchange_gui.";
	private static final ResourceLocation BACKGROUND = ResourceLocation.parse("immersion_in_traffic_context:textures/screens/etc_exchange_gui.png");

	public ETCExchangeGUIScreen(ETCExchangeGUIMenu container, Inventory inventory, Component text) {
		super(container, inventory, text);
		this.world = container.world;
		this.x = container.x;
		this.y = container.y;
		this.z = container.z;
		this.entity = container.entity;
		this.imageWidth = 176;
		this.imageHeight = 239;
	}

	@Override
	public void updateMenuState(int elementType, String name, Object elementState) {
		menuStateUpdateActive = true;
		menuStateUpdateActive = false;
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
		super.render(guiGraphics, mouseX, mouseY, partialTicks);
		this.renderTooltip(guiGraphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
		RenderSystem.setShaderColor(1, 1, 1, 1);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		guiGraphics.blit(BACKGROUND, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
		RenderSystem.disableBlend();
	}

	@Override
	protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_title"), 8, 7, -12566464, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_balance", String.format(java.util.Locale.ROOT, "%.2f", this.menu.getBalanceCents() / 100.0D)), 8, 19, 0xFF156B15, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_desc1"), 8, 114, -12566464, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_desc2"), 8, 124, -12566464, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_desc3"), 8, 134, -12566464, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_inventory"), 8, 146, -12566464, false);
	}

	@Override
	public boolean keyPressed(int key, int b, int c) {
		if (key == 256) {
			this.minecraft.player.closeContainer();
			return true;
		}
		return super.keyPressed(key, b, c);
	}

	@Override
	public void init() {
		super.init();
		for (int index = 0; index < ETCExchangeLogic.count(); index++) {
			int buttonIndex = index;
			int column = buttonIndex % 2;
			int row = buttonIndex / 2;
			this.addRenderableWidget(Button.builder(Component.translatable(LANG + "button_" + ETCExchangeLogic.ITEM_KEYS[buttonIndex]), e -> {
				PacketDistributor.sendToServer(new ETCExchangeButtonMessage(buttonIndex, x, y, z));
			}).bounds(this.leftPos + 8 + column * 84, this.topPos + 36 + row * 18, 76, 16).build());
		}
	}
}

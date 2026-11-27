package net.mcreator.immersionintrafficcontext.client.gui;

import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;

import net.mcreator.immersionintrafficcontext.world.inventory.TollBarrierConfigGUIMenu;
import net.mcreator.immersionintrafficcontext.network.TollBarrierConfigButtonMessage;
import net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModScreens;

import com.mojang.blaze3d.systems.RenderSystem;

public class TollBarrierConfigGUIScreen extends AbstractContainerScreen<TollBarrierConfigGUIMenu> implements ImmersionInTrafficContextModScreens.ScreenAccessor {
	private final Level world;
	private final int x, y, z;
	private final Player entity;
	private boolean menuStateUpdateActive = false;
	private EditBox durationField;
	private EditBox priceField;
	private EditBox lengthField;
	private static final String LANG = "gui.immersion_in_traffic_context.toll_barrier_config_gui.";
	private static final ResourceLocation BACKGROUND = ResourceLocation.parse("immersion_in_traffic_context:textures/screens/toll_barrier_config_gui.png");

	public TollBarrierConfigGUIScreen(TollBarrierConfigGUIMenu container, Inventory inventory, Component text) {
		super(container, inventory, text);
		this.world = container.world;
		this.x = container.x;
		this.y = container.y;
		this.z = container.z;
		this.entity = container.entity;
		this.imageWidth = 176;
		this.imageHeight = 156;
	}

	@Override
	public void updateMenuState(int elementType, String name, Object elementState) {
		menuStateUpdateActive = true;
		if (elementType == 0 && elementState instanceof String stringState) {
			if (name.equals("duration"))
				durationField.setValue(stringState);
			else if (name.equals("price"))
				priceField.setValue(stringState);
			else if (name.equals("length"))
				lengthField.setValue(stringState);
		}
		menuStateUpdateActive = false;
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
		super.render(guiGraphics, mouseX, mouseY, partialTicks);
		durationField.render(guiGraphics, mouseX, mouseY, partialTicks);
		priceField.render(guiGraphics, mouseX, mouseY, partialTicks);
		lengthField.render(guiGraphics, mouseX, mouseY, partialTicks);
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
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_duration"), 8, 32, -12566464, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_price"), 8, 66, -12566464, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_length"), 8, 100, -12566464, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_hint"), 76, 42, -8355712, false);
		guiGraphics.drawString(this.font, Component.translatable(LANG + "label_length_hint"), 76, 110, -8355712, false);
	}

	@Override
	public boolean keyPressed(int key, int b, int c) {
		if (key == 256) {
			this.minecraft.player.closeContainer();
			return true;
		}
		if (durationField.isFocused())
			return durationField.keyPressed(key, b, c);
		if (priceField.isFocused())
			return priceField.keyPressed(key, b, c);
		if (lengthField.isFocused())
			return lengthField.keyPressed(key, b, c);
		return super.keyPressed(key, b, c);
	}

	@Override
	public void resize(Minecraft minecraft, int width, int height) {
		String durationValue = durationField.getValue();
		String priceValue = priceField.getValue();
		String lengthValue = lengthField.getValue();
		super.resize(minecraft, width, height);
		durationField.setValue(durationValue);
		priceField.setValue(priceValue);
		lengthField.setValue(lengthValue);
	}

	@Override
	public void init() {
		super.init();
		durationField = new EditBox(this.font, this.leftPos + 8, this.topPos + 42, 62, 18, Component.translatable(LANG + "label_duration"));
		durationField.setMaxLength(6);
		durationField.setValue(String.valueOf(this.menu.getOpenSeconds()));
		durationField.setHint(Component.translatable(LANG + "label_duration"));
		durationField.setResponder(content -> {
			if (!menuStateUpdateActive)
				menu.sendMenuStateUpdate(entity, 0, "duration", content, false);
		});
		this.addWidget(durationField);
		priceField = new EditBox(this.font, this.leftPos + 8, this.topPos + 76, 62, 18, Component.translatable(LANG + "label_price"));
		priceField.setMaxLength(6);
		priceField.setValue(String.format(java.util.Locale.ROOT, "%.2f", this.menu.getPricePerBlock()));
		priceField.setHint(Component.translatable(LANG + "label_price"));
		priceField.setResponder(content -> {
			if (!menuStateUpdateActive)
				menu.sendMenuStateUpdate(entity, 0, "price", content, false);
		});
		this.addWidget(priceField);
		lengthField = new EditBox(this.font, this.leftPos + 8, this.topPos + 110, 62, 18, Component.translatable(LANG + "label_length"));
		lengthField.setMaxLength(6);
		lengthField.setValue(String.format(java.util.Locale.ROOT, "%.1f", this.menu.getArmLength()));
		lengthField.setHint(Component.translatable(LANG + "label_length"));
		lengthField.setResponder(content -> {
			if (!menuStateUpdateActive)
				menu.sendMenuStateUpdate(entity, 0, "length", content, false);
		});
		this.addWidget(lengthField);
		// seed the server side menu state with the current values
		menu.sendMenuStateUpdate(entity, 0, "duration", durationField.getValue(), false);
		menu.sendMenuStateUpdate(entity, 0, "price", priceField.getValue(), false);
		menu.sendMenuStateUpdate(entity, 0, "length", lengthField.getValue(), false);
		this.addRenderableWidget(Button.builder(Component.translatable(LANG + "button_save"), e -> {
			PacketDistributor.sendToServer(new TollBarrierConfigButtonMessage(0, x, y, z));
		}).bounds(this.leftPos + 8, this.topPos + 132, 160, 20).build());
	}
}

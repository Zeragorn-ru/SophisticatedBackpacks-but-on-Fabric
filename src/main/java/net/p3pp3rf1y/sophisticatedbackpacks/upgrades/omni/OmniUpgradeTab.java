package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackTranslationHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.CompositeWidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.PageButton;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.WidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.SlotPositionHelper;

import java.util.List;

public class OmniUpgradeTab extends UpgradeSettingsTab<OmniUpgradeContainer> {
	private final OmniSlotsControl slotsControl;

	public OmniUpgradeTab(OmniUpgradeContainer upgradeContainer, Position position, StorageScreenBase<?> screen) {
		super(upgradeContainer, position, screen, BackpackTranslationHelper.INSTANCE.translUpgrade("omni"),
				BackpackTranslationHelper.INSTANCE.translUpgradeTooltip("omni"));
		slotsControl = addHideableChild(new OmniSlotsControl(new Position(x + 3, y + 24), upgradeContainer.getSlots(), upgradeContainer::getSlotItem, this::moveSlotsToTab));
	}

	@Override
	protected void moveSlotsToTab() {
		slotsControl.moveSlotsToView(screen.getGuiLeft(), screen.getGuiTop());
	}

	private static class OmniSlotsControl extends CompositeWidgetBase<WidgetBase> {
		private static final int COLUMNS = 9;
		private static final int ROWS = 4;
		private static final int PER_PAGE = COLUMNS * ROWS;
		private static final int SLOT_SIZE = 18;
		private static final int PAGE_ROW_Y = ROWS * SLOT_SIZE + 4;
		/** kept between tab rebuilds (inserting an upgrade rebuilds the upgrade controls) so that the player stays on the page he works with */
		private static int currentPage = 0;

		private final List<Slot> slots;
		private final java.util.function.IntFunction<net.minecraft.world.item.Item> slotItems;
		private final Runnable onPageChanged;

		private OmniSlotsControl(Position position, List<Slot> slots, java.util.function.IntFunction<net.minecraft.world.item.Item> slotItems,
				Runnable onPageChanged) {
			super(position, new Dimension(COLUMNS * SLOT_SIZE, slots.size() > PER_PAGE ? PAGE_ROW_Y + 12 : visibleRows(slots.size()) * SLOT_SIZE));
			this.slotItems = slotItems;
			this.slots = slots;
			this.onPageChanged = onPageChanged;
			currentPage = Math.clamp(currentPage, 0, getPageCount() - 1);
			if (slots.size() > PER_PAGE) {
				addChild(new PageButton(new Position(x, y + PAGE_ROW_Y), "<", button -> changePage(-1)));
				addChild(new PageButton(new Position(x + COLUMNS * SLOT_SIZE - 12, y + PAGE_ROW_Y), ">", button -> changePage(1)));
			}
		}

		private static int visibleRows(int slotCount) {
			return Math.min(ROWS, (slotCount + COLUMNS - 1) / COLUMNS);
		}

		private int getPageCount() {
			return Math.max(1, (slots.size() + PER_PAGE - 1) / PER_PAGE);
		}

		private void changePage(int diff) {
			int newPage = Math.clamp(currentPage + diff, 0, getPageCount() - 1);
			if (newPage != currentPage) {
				currentPage = newPage;
				onPageChanged.run();
			}
		}

		void moveSlotsToView(int screenGuiLeft, int screenGuiTop) {
			int first = currentPage * PER_PAGE;
			for (int i = 0; i < slots.size(); i++) {
				Slot slot = slots.get(i);
				if (i >= first && i < first + PER_PAGE) {
					int index = i - first;
					SlotPositionHelper.setX(slot, x - screenGuiLeft + (index % COLUMNS) * SLOT_SIZE + 1);
					SlotPositionHelper.setY(slot, y - screenGuiTop + (index / COLUMNS) * SLOT_SIZE + 1);
				} else {
					slot.x = StorageScreenBase.DISABLED_SLOT_X_POS;
				}
			}
		}

		@Override
		protected void extractBg(GuiGraphicsExtractor guiGraphics, Minecraft minecraft, int mouseX, int mouseY) {
			int visible = Math.min(PER_PAGE, slots.size() - currentPage * PER_PAGE);
			GuiHelper.renderSlotsBackground(guiGraphics, x, y, COLUMNS, visible / COLUMNS, visible % COLUMNS);
			int first = currentPage * PER_PAGE;
			for (int i = 0; i < visible; i++) {
				// ghost icon of the upgrade the empty slot is for
				if (slots.get(first + i).getItem().isEmpty()) {
					int slotX = x + (i % COLUMNS) * SLOT_SIZE + 1;
					int slotY = y + (i / COLUMNS) * SLOT_SIZE + 1;
					GuiHelper.renderItemInGUI(guiGraphics, minecraft, new net.minecraft.world.item.ItemStack(slotItems.apply(first + i)), slotX, slotY);
					guiGraphics.fill(slotX, slotY, slotX + 16, slotY + 16, 0xB08B8B8B);
				}
			}
			if (getPageCount() > 1) {
				Component pageText = Component.translatable("gui.sophisticatedbackpacks.upgrades.omni.page", currentPage + 1, getPageCount());
				guiGraphics.text(font, pageText, x + (COLUMNS * SLOT_SIZE - font.width(pageText)) / 2, y + PAGE_ROW_Y + 2, ARGB.opaque(0xFF404040), false);
			}
		}

		@Override
		public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
			if (mouseX >= x && mouseX < x + COLUMNS * SLOT_SIZE && mouseY >= y && mouseY < y + PAGE_ROW_Y && scrollY != 0) {
				changePage(scrollY > 0 ? -1 : 1);
				return true;
			}
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}

		@Override
		public void updateNarration(NarrationElementOutput narrationElementOutput) {
			// noop
		}
	}
}

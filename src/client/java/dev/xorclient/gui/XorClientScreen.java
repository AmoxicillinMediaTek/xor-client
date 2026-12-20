package dev.xorclient.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.gui.component.Button;
import dev.xorclient.gui.component.Card;
import dev.xorclient.gui.component.Divider;
import dev.xorclient.gui.component.Dropdown;
import dev.xorclient.gui.component.IconTile;
import dev.xorclient.gui.component.Keybind;
import dev.xorclient.gui.component.Label;
import dev.xorclient.gui.component.ScrollView;
import dev.xorclient.gui.component.SearchBox;
import dev.xorclient.gui.component.Slider;
import dev.xorclient.gui.component.Tab;
import dev.xorclient.gui.component.Toggle;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.BooleanSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import dev.xorclient.module.setting.NumberSetting;
import dev.xorclient.module.setting.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class XorClientScreen extends Screen {
	private static final double DRAG_THRESHOLD = 4.0;
	private static final String FOOTER_TEXT = "Left click toggle \u00B7 Right click settings \u00B7 Type to search";

	private final ModuleManager manager;
	private ModuleTab activeTab;
	private boolean settingsOpen;
	private Module settingsModule;
	private boolean gridView;
	private String query = "";

	// Panel and header geometry
	private float panelX;
	private float panelY;
	private float panelW;
	private float panelH;
	private float panelRadius;
	private float sidebarX;
	private float sidebarW;
	private float sidebarCenterX;
	private boolean iconOnly;
	private float logoSize;
	private float logoCenterY;
	private float titleY;
	private float tabStartY;
	private float tabHeight;
	private float tabGap;
	private float contentX;
	private float contentRight;
	private float contentW;
	private float contentTop;
	private float contentBottom;
	private float headerTile;
	private float backX;
	private float backY;
	private float backSize;
	private float searchX;
	private float searchY;
	private float searchW;
	private float searchH;
	private float pillX;
	private float pillY;
	private float pillW;
	private float pillH;
	private float headerToggleX;
	private float headerToggleY;
	private float headerToggleW;
	private float headerToggleH;
	private float dividerY;
	private float sectionY;
	private float footerY;

	// Components
	private final List<Tab> tabs = new ArrayList<>();
	private final Button listViewButton = new Button();
	private final Button gridViewButton = new Button();
	private final Button backButton = new Button();
	private final Divider contentDivider = new Divider();
	private final IconTile headerIconTile = new IconTile(Icon.PERSON, Theme.ACCENT_SOFT, Theme.ACCENT_BORDER,
			Theme.ACCENT);
	private final ScrollView scrollView = new ScrollView();
	private final Map<Module, Toggle> moduleToggles = new HashMap<>();
	private SearchBox searchBox;

	// Content models
	private final List<MainEntry> mainEntries = new ArrayList<>();
	private final List<SettingEntry> settingEntries = new ArrayList<>();
	private Dropdown openDropdown;
	private Keybind activeKeybind;
	private Slider draggingSlider;

	// Pointer state
	private boolean pointerDownInList;
	private boolean draggingList;
	private double pressY;
	private float pressScroll;
	private MainEntry pressedMain;
	private SettingEntry pressedSetting;
	private boolean pressOnSettingsButton;
	private boolean pressOnSettingWidget;
	private boolean scrollbarDragging;
	private float scrollbarGrabOffset;

	// Key suppression while binding
	private int suppressedKey = -1;
	private boolean swallowNextChar;

	public XorClientScreen(ModuleManager manager) {
		super(Component.literal("XOR Client"));
		this.manager = manager;
		List<ModuleTab> available = manager.getTabs();
		this.activeTab = available.isEmpty() ? ModuleTab.PLAYER : available.get(0);
	}

	private static final class MainEntry {
		final Module module;
		final Card card = new Card();
		final Toggle toggle;
		final IconTile iconTile;
		float settingsX;
		float settingsY;
		float settingsW;
		float settingsH;
		float iconX;
		float iconY;
		float iconSize;

		MainEntry(Module module, Toggle toggle) {
			this.module = module;
			this.toggle = toggle;
			this.iconTile = new IconTile(module.getTab().getIcon(), Theme.ICON_TILE_BG, Theme.ICON_TILE_BORDER,
					Theme.ICON_LIGHT);
			this.iconTile.setIconScale(0.52f);
		}
	}

	private static final class SettingEntry {
		final Setting setting;
		final Card card = new Card();
		Object widget;
		float widgetLeft;

		SettingEntry(Setting setting) {
			this.setting = setting;
		}
	}

	@Override
	protected void init() {
		openDropdown = null;
		cancelKeybindListening();
		draggingSlider = null;
		scrollbarDragging = false;
		clearPointer();

		List<ModuleTab> available = manager.getTabs();
		if (activeTab == null || !available.contains(activeTab)) {
			activeTab = available.isEmpty() ? ModuleTab.PLAYER : available.get(0);
		}
		if (settingsOpen) {
			if (settingsModule == null || !manager.getModules().contains(settingsModule)) {
				settingsOpen = false;
				settingsModule = null;
				settingEntries.clear();
			} else {
				if (settingEntries.isEmpty()) {
					buildSettingEntries();
				} else {
					for (SettingEntry entry : settingEntries) {
						if (entry.widget instanceof Dropdown dropdown) {
							dropdown.setOpen(false);
						} else if (entry.widget instanceof Keybind keybind) {
							keybind.setListening(false);
						}
					}
				}
			}
		}

		computeLayout();
		rebuildTabs();
		if (searchBox == null) {
			searchBox = new SearchBox(query);
		} else {
			searchBox.setQuery(query);
		}
		if (searchBox != null) {
			searchBox.setBounds(searchX, searchY, searchW, searchH);
		}
		if (!settingsOpen) {
			layoutMain();
		} else {
			layoutSettings();
		}
	}

	private void computeLayout() {
		float t = Draw.clamp((width - 360f) / (1100f - 360f), 0f, 1f);
		float widthPercent = Draw.lerp(0.94f, 0.60f, t);
		panelW = width * widthPercent;
		panelH = height * 0.82f;
		panelX = (width - panelW) / 2f;
		panelY = (height - panelH) / 2f;
		panelRadius = Draw.clamp(Math.min(panelW, panelH) * 0.035f, 10f, 20f);

		sidebarX = panelX;
		sidebarW = panelW * 0.24f;
		sidebarCenterX = sidebarX + sidebarW / 2f;
		iconOnly = sidebarW < 92f;

		float sidePad = Draw.clamp(sidebarW * 0.10f, 8f, 18f);
		float contentPad = Draw.clamp(panelW * 0.022f, 12f, 28f);
		contentX = panelX + sidebarW + contentPad;
		contentRight = panelX + panelW - contentPad;
		contentW = Math.max(40f, contentRight - contentX);
		contentTop = panelY + panelH * 0.052f;
		contentBottom = panelY + panelH - panelH * 0.045f;
		headerTile = Draw.clamp(panelH * 0.074f, 30f, 46f);
		headerTile = Math.min(headerTile, contentW * 0.20f);

		logoSize = Draw.clamp(Math.min(sidebarW, panelH) * 0.13f, 20f, 34f);
		logoCenterY = panelY + panelH * 0.050f + logoSize * 0.5f + 2f;
		titleY = logoCenterY + logoSize * 0.5f + Draw.clamp(panelH * 0.014f, 6f, 10f);
		tabHeight = panelH * 0.065f;
		tabGap = panelH * 0.018f;
		tabStartY = titleY + font.lineHeight + Draw.clamp(panelH * 0.050f, 14f, 24f);

		headerTile = Math.min(headerTile, Math.max(26f, contentW * 0.16f));
		searchH = Draw.clamp(headerTile * 0.72f, 24f, 32f);
		searchW = Draw.clamp(contentW * 0.27f, 74f, 220f);
		searchW = Math.min(searchW, Math.max(72f, contentW * 0.36f));
		searchX = contentRight - searchW;
		searchY = contentTop + (headerTile - searchH) / 2f;

		pillH = searchH;
		float innerBtn = Math.max(16f, pillH - 4f);
		float pillPad = 2f;
		float btnGap = 2f;
		pillW = pillPad * 2f + innerBtn * 2f + btnGap;
		pillX = searchX - Draw.clamp(contentW * 0.012f, 4f, 10f) - pillW;
		pillY = searchY;

		listViewButton.setBounds(pillX + pillPad, pillY + 2f, innerBtn, innerBtn);
		gridViewButton.setBounds(pillX + pillPad + innerBtn + btnGap, pillY + 2f, innerBtn, innerBtn);
		styleViewButton(listViewButton, Icon.LIST, innerBtn, false);
		styleViewButton(gridViewButton, Icon.GRID, innerBtn, true);

		backX = contentX;
		backY = contentTop;
		backSize = headerTile;
		backButton.setBounds(backX, backY, backSize, backSize);
		backButton.setColors(Theme.FIELD, Theme.FIELD_HOVER, Theme.FIELD_BORDER, Theme.CARD_BORDER_HOVER);
		backButton.setRadius(headerTile * 0.28f);
		backButton.setIcon(Icon.BACK, Theme.TEXT, headerTile * 0.52f);

		headerToggleH = Draw.clamp(headerTile * 0.48f, 16f, 22f);
		headerToggleW = headerToggleH * 1.9f;
		headerToggleX = contentRight - headerToggleW;
		headerToggleY = contentTop + (headerTile - headerToggleH) / 2f;

		float headerBottom = contentTop + Math.max(headerTile, backSize);
		dividerY = headerBottom + panelH * 0.028f;
		sectionY = dividerY + panelH * 0.026f;
		float listTop = sectionY + font.lineHeight + panelH * 0.024f;
		float listBottom = contentBottom;
		scrollView.setBounds(contentX, listTop, contentW, Math.max(12f, listBottom - listTop));
		contentDivider.setBounds(contentX, dividerY, contentW);
		footerY = panelY + panelH + Draw.clamp(height * 0.016f, 6f, 13f);
	}

	private void styleViewButton(Button button, Icon icon, float size, boolean grid) {
		button.setColors(0, 0x14FFFFFF, 0, 0);
		button.setActiveColors(Theme.ACCENT_SOFT, Theme.ACCENT_BORDER, Theme.ACCENT);
		button.setRadius(Math.max(4f, size * 0.34f));
		button.setIcon(icon, Theme.TEXT_MUTED, size * 0.58f);
		if (grid) {
			button.setAction(() -> setGridView(true));
		} else {
			button.setAction(() -> setGridView(false));
		}
	}

	private void rebuildTabs() {
		tabs.clear();
		for (ModuleTab tab : manager.getTabs()) {
			Tab ui = new Tab(tab);
			ui.setSelected(tab == activeTab);
			ui.setIconOnly(iconOnly);
			tabs.add(ui);
		}
		positionTabs();
	}

	private void positionTabs() {
		float sidePad = Draw.clamp(sidebarW * 0.10f, 8f, 18f);
		float tabWidth = Math.max(10f, sidebarW - sidePad * 2f);
		float y = tabStartY;
		for (Tab tab : tabs) {
			tab.setBounds(sidebarX + sidePad, y, tabWidth, tabHeight);
			tab.setIconOnly(iconOnly);
			y += tabHeight + tabGap;
		}
	}

	private void setGridView(boolean grid) {
		if (gridView != grid) {
			gridView = grid;
			scrollView.setScroll(0f);
		}
	}

	private Toggle toggleFor(Module module) {
		Toggle toggle = moduleToggles.get(module);
		if (toggle == null) {
			toggle = new Toggle(module.isEnabled());
			moduleToggles.put(module, toggle);
		}
		toggle.setValue(module.isEnabled());
		return toggle;
	}

	private float rowGap() {
		return panelH * 0.016f;
	}

	private List<Module> filteredModules() {
		List<Module> result = new ArrayList<>();
		String needle = query.trim().toLowerCase(Locale.ROOT);
		for (Module module : manager.getModules(activeTab)) {
			if (needle.isEmpty()
					|| module.getName().toLowerCase(Locale.ROOT).contains(needle)
					|| module.getDescription().toLowerCase(Locale.ROOT).contains(needle)) {
				result.add(module);
			}
		}
		return result;
	}

	private void layoutMain() {
		mainEntries.clear();
		if (settingsOpen) {
			return;
		}
		List<Module> visible = filteredModules();
		int count = visible.size();
		float gap = rowGap();
		float cardH = gridView ? panelH * 0.125f : panelH * 0.092f;
		int rows = gridView ? (count + 1) / 2 : count;
		float contentHeight = rows <= 0 ? 0f : rows * cardH + (rows - 1) * gap;
		scrollView.setContentHeight(contentHeight);

		float gutter = scrollView.overflows() ? 8f : 0f;
		float availW = Math.max(20f, scrollView.getWidth() - gutter);
		float columnGap = 8f;
		float cardW = gridView ? Math.max(20f, (availW - columnGap) / 2f) : availW;
		float startY = scrollView.getY() - scrollView.getScroll();

		for (int i = 0; i < count; i++) {
			Module module = visible.get(i);
			float x;
			float y;
			if (gridView) {
				int col = i % 2;
				int row = i / 2;
				x = scrollView.getX() + col * (cardW + columnGap);
				y = startY + row * (cardH + gap);
			} else {
				x = scrollView.getX();
				y = startY + i * (cardH + gap);
			}
			MainEntry entry = new MainEntry(module, toggleFor(module));
			entry.card.setBounds(x, y, cardW, cardH);
			entry.card.setRadius(8f);
			if (gridView) {
				layoutGridEntry(entry);
			} else {
				layoutListEntry(entry);
			}
			mainEntries.add(entry);
		}
	}

	private void layoutListEntry(MainEntry entry) {
		float x = entry.card.getX();
		float y = entry.card.getY();
		float w = entry.card.getWidth();
		float h = entry.card.getHeight();
		float pad = Math.min(h * 0.18f, 14f);
		float iconSize = h * 0.60f;
		entry.iconSize = iconSize;
		entry.iconX = x + pad;
		entry.iconY = y + (h - iconSize) / 2f;
		entry.iconTile.setBounds(entry.iconX, entry.iconY, iconSize, iconSize * 0.28f);

		float btnSize = Math.min(h * 0.62f, 30f);
		entry.settingsW = btnSize;
		entry.settingsH = btnSize;
		entry.settingsX = x + w - pad - btnSize;
		entry.settingsY = y + (h - btnSize) / 2f;

		float toggleH = Draw.clamp(h * 0.36f, 12f, 18f);
		float toggleW = toggleH * 1.9f;
		float toggleX = entry.settingsX - Draw.clamp(h * 0.26f, 8f, 14f) - toggleW;
		entry.toggle.setBounds(toggleX, y + (h - toggleH) / 2f, toggleW, toggleH);
	}

	private void layoutGridEntry(MainEntry entry) {
		float x = entry.card.getX();
		float y = entry.card.getY();
		float w = entry.card.getWidth();
		float h = entry.card.getHeight();
		float pad = Math.max(7f, h * 0.15f);
		float iconSize = h * 0.34f;
		entry.iconSize = iconSize;
		entry.iconX = x + pad;
		entry.iconY = y + pad;
		entry.iconTile.setBounds(entry.iconX, entry.iconY, iconSize, iconSize * 0.28f);

		float btnSize = Math.max(16f, h * 0.30f);
		entry.settingsW = btnSize;
		entry.settingsH = btnSize;
		entry.settingsX = x + w - pad - btnSize;
		entry.settingsY = y + h - pad - btnSize;

		float toggleH = Draw.clamp(h * 0.26f, 12f, 16f);
		float toggleW = toggleH * 1.9f;
		float toggleX = x + w - pad - toggleW;
		float toggleY = y + pad + (iconSize - toggleH) / 2f;
		entry.toggle.setBounds(toggleX, toggleY, toggleW, toggleH);
	}

	private void openSettings(Module module) {
		settingsOpen = true;
		settingsModule = module;
		openDropdown = null;
		cancelKeybindListening();
		draggingSlider = null;
		scrollbarDragging = false;
		clearPointer();
		scrollView.setScroll(0f);
		buildSettingEntries();
		layoutSettings();
	}

	private void closeSettings() {
		settingsOpen = false;
		settingsModule = null;
		openDropdown = null;
		cancelKeybindListening();
		draggingSlider = null;
		scrollbarDragging = false;
		clearPointer();
		scrollView.setScroll(0f);
		settingEntries.clear();
	}

	private void switchTab(ModuleTab tab) {
		activeTab = tab;
		closeSettings();
		scrollView.setScroll(0f);
		for (Tab ui : tabs) {
			ui.setSelected(ui.getTab() == activeTab);
		}
	}

	private void cancelKeybindListening() {
		if (activeKeybind != null) {
			activeKeybind.setListening(false);
			activeKeybind = null;
		}
	}

	private void clearPointer() {
		pointerDownInList = false;
		draggingList = false;
		pressedMain = null;
		pressedSetting = null;
		pressOnSettingsButton = false;
		pressOnSettingWidget = false;
	}

	private void buildSettingEntries() {
		settingEntries.clear();
		if (settingsModule == null) {
			return;
		}
		for (Setting setting : settingsModule.getSettings()) {
			SettingEntry entry = new SettingEntry(setting);
			if (setting instanceof BooleanSetting booleanSetting) {
				entry.widget = new Toggle(booleanSetting.isEnabled());
			} else if (setting instanceof ModeSetting modeSetting) {
				Dropdown dropdown = new Dropdown(modeSetting.getOptions(),
						Math.max(0, modeSetting.getOptions().indexOf(modeSetting.getMode())));
				dropdown.setOnSelect(index -> {
					if (index >= 0 && index < modeSetting.getOptions().size()) {
						modeSetting.setMode(modeSetting.getOptions().get(index));
					}
				});
				entry.widget = dropdown;
			} else if (setting instanceof KeybindSetting keybindSetting) {
				Keybind keybind = new Keybind(keybindSetting.getKeyCode());
				keybind.setOnBind(keybindSetting::setKeyCode);
				entry.widget = keybind;
			} else if (setting instanceof NumberSetting numberSetting) {
				Slider slider = new Slider(numberSetting.getMin(), numberSetting.getMax(), numberSetting.getStep(),
						numberSetting.getValue());
				slider.setOnValue(numberSetting::setValue);
				entry.widget = slider;
			}
			settingEntries.add(entry);
		}
	}

	private float settingCardHeight() {
		return panelH * 0.095f;
	}

	private void layoutSettings() {
		if (!settingsOpen) {
			return;
		}
		int count = settingEntries.size();
		float cardH = settingCardHeight();
		float gap = rowGap();
		float contentHeight = count <= 0 ? 0f : count * cardH + (count - 1) * gap;
		scrollView.setContentHeight(contentHeight);

		float gutter = scrollView.overflows() ? 8f : 0f;
		float cardW = Math.max(20f, scrollView.getWidth() - gutter);
		float startY = scrollView.getY() - scrollView.getScroll();
		for (int i = 0; i < count; i++) {
			SettingEntry entry = settingEntries.get(i);
			float cardY = startY + i * (cardH + gap);
			entry.card.setBounds(scrollView.getX(), cardY, cardW, cardH);
			entry.card.setRadius(8f);
			layoutSettingWidget(entry, cardH);
		}
	}

	private void layoutSettingWidget(SettingEntry entry, float cardH) {
		float cardX = entry.card.getX();
		float cardY = entry.card.getY();
		float cardW = entry.card.getWidth();
		float padX = Draw.clamp(cardH * 0.28f, 10f, 16f);
		float right = cardX + cardW - padX;
		float widgetH = Draw.clamp(cardH * 0.54f, 20f, 28f);
		float widgetY = cardY + (cardH - widgetH) / 2f;
		entry.widgetLeft = right;
		Object widget = entry.widget;
		if (widget instanceof Toggle toggle) {
			float th = Draw.clamp(cardH * 0.42f, 14f, 20f);
			float tw = th * 1.9f;
			float tx = right - tw;
			float ty = cardY + (cardH - th) / 2f;
			toggle.setBounds(tx, ty, tw, th);
			entry.widgetLeft = tx;
		} else if (widget instanceof Dropdown dropdown) {
			float dw = Draw.clamp(cardW * 0.30f, 104f, 190f);
			dw = Math.min(dw, Math.max(60f, cardW - padX * 2f));
			float dx = right - dw;
			dropdown.setBounds(dx, widgetY, dw, widgetH);
			entry.widgetLeft = dx;
		} else if (widget instanceof Keybind keybind) {
			float kw = Draw.clamp(cardW * 0.26f, 96f, 160f);
			kw = Math.min(kw, Math.max(60f, cardW - padX * 2f));
			float kx = right - kw;
			keybind.setBounds(kx, widgetY, kw, widgetH);
			entry.widgetLeft = kx;
		} else if (widget instanceof Slider slider) {
			float sw = Draw.clamp(cardW * 0.36f, 130f, 230f);
			sw = Math.min(sw, Math.max(80f, cardW - padX * 2f));
			float sx = right - sw;
			slider.setBounds(sx, widgetY, sw, widgetH);
			entry.widgetLeft = sx;
		}
	}

	private boolean isInsidePanel(double mx, double my) {
		return mx >= panelX && mx < panelX + panelW && my >= panelY && my < panelY + panelH;
	}

	private static boolean pointInRect(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private MainEntry findMainEntry(double mx, double my) {
		for (MainEntry entry : mainEntries) {
			if (entry.card.contains(mx, my)) {
				return entry;
			}
		}
		return null;
	}

	private SettingEntry findSettingEntry(double mx, double my) {
		for (SettingEntry entry : settingEntries) {
			if (entry.card.contains(mx, my)) {
				return entry;
			}
		}
		return null;
	}

	private boolean widgetContains(Object widget, double mx, double my) {
		if (widget instanceof Toggle toggle) {
			return toggle.contains(mx, my);
		}
		if (widget instanceof Dropdown dropdown) {
			return dropdown.contains(mx, my);
		}
		if (widget instanceof Keybind keybind) {
			return keybind.contains(mx, my);
		}
		if (widget instanceof Slider slider) {
			return slider.contains(mx, my);
		}
		return false;
	}

	private boolean startScrollbarDrag(double mx, double my) {
		float[] thumb = scrollView.thumbRect();
		if (thumb == null) {
			return false;
		}
		float zoneX = scrollView.getX() + scrollView.getWidth() - 8f;
		if (mx < zoneX || mx >= scrollView.getX() + scrollView.getWidth()) {
			return false;
		}
		if (my < scrollView.getY() || my >= scrollView.getY() + scrollView.getHeight()) {
			return false;
		}
		float thumbY = thumb[1];
		float thumbH = thumb[3];
		float trackY = thumb[4];
		float trackH = thumb[5];
		if (my >= thumbY && my <= thumbY + thumbH) {
			scrollbarGrabOffset = (float) my - thumbY;
		} else {
			float newThumbY = Draw.clamp((float) my - thumbH / 2f, trackY, trackY + trackH - thumbH);
			float t = trackH - thumbH <= 0f ? 0f : (newThumbY - trackY) / (trackH - thumbH);
			scrollView.setScroll(t * scrollView.getMaxScroll());
			scrollbarGrabOffset = (float) my - newThumbY;
		}
		scrollbarDragging = true;
		return true;
	}

	private void updateScrollbarDrag(double my) {
		float[] thumb = scrollView.thumbRect();
		if (thumb == null) {
			scrollbarDragging = false;
			return;
		}
		float thumbH = thumb[3];
		float trackY = thumb[4];
		float trackH = thumb[5];
		float newThumbY = Draw.clamp((float) my - scrollbarGrabOffset, trackY, trackY + trackH - thumbH);
		float t = trackH - thumbH <= 0f ? 0f : (newThumbY - trackY) / (trackH - thumbH);
		scrollView.setScroll(t * scrollView.getMaxScroll());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		if (settingsOpen) {
			layoutSettings();
		} else {
			layoutMain();
		}
		renderPanel(graphics);
		renderSidebar(graphics, mouseX, mouseY);
		if (settingsOpen) {
			renderSettings(graphics, mouseX, mouseY);
		} else {
			renderMain(graphics, mouseX, mouseY);
		}
		renderFooter(graphics);
		if (openDropdown != null) {
			openDropdown.renderPopup(graphics, font, mouseX, mouseY, width, height);
		}
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0x66000000);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private void renderPanel(GuiGraphics graphics) {
		Draw.roundedRect(graphics, panelX, panelY, panelW, panelH, panelRadius, Theme.PANEL_BORDER);
		float innerRadius = Math.max(0f, panelRadius - 1f);
		Draw.roundedRect(graphics, panelX + 1f, panelY + 1f, panelW - 2f, panelH - 2f, innerRadius, Theme.PANEL);
		Draw.roundedRect(graphics, panelX + 1f, panelY + 1f, Math.max(0f, sidebarW - 1f), panelH - 2f, innerRadius,
				Theme.SIDEBAR, true, false, true, false);
		int edgeLeft = Math.round(panelX + panelRadius);
		int edgeRight = Math.round(panelX + panelW - panelRadius);
		int edgeY = Math.round(panelY + 1f);
		if (edgeRight > edgeLeft) {
			graphics.fill(edgeLeft, edgeY, edgeRight, edgeY + 1, Theme.TOP_EDGE);
		}
	}

	private void renderSidebar(GuiGraphics graphics, int mouseX, int mouseY) {
		Icons.xLogo(graphics, sidebarCenterX, logoCenterY, logoSize, Theme.ACCENT, Theme.TEXT);
		float titleMax = Math.max(20f, sidebarW - Draw.clamp(sidebarW * 0.18f, 10f, 22f));
		Draw.centeredTruncated(graphics, font, "XOR Client", sidebarCenterX, titleY, titleMax, Theme.TEXT, true);
		for (Tab tab : tabs) {
			tab.render(graphics, font, mouseX, mouseY);
		}
	}

	private void renderMain(GuiGraphics graphics, int mouseX, int mouseY) {
		headerIconTile.setIcon(activeTab.getIcon());
		headerIconTile.setColors(Theme.ACCENT_SOFT, Theme.ACCENT_BORDER, Theme.ACCENT);
		headerIconTile.setBounds(contentX, contentTop, headerTile, headerTile * 0.28f);
		headerIconTile.setIconScale(0.52f);
		headerIconTile.render(graphics);

		float titleX = contentX + headerTile + Draw.clamp(headerTile * 0.20f, 5f, 9f);
		float titleMax = Math.max(24f, pillX - Draw.clamp(headerTile * 0.18f, 5f, 8f) - titleX);
		String fullTitle = activeTab.getTitle();
		float titleScale = fitTitleScale(fullTitle, titleMax);
		float scaledTitleH = font.lineHeight * titleScale;
		float blockH = scaledTitleH + 2f + font.lineHeight;
		float blockY = contentTop + (headerTile - blockH) / 2f;
		String shownTitle = Draw.truncate(font, fullTitle, titleMax / titleScale, true);
		new Label(shownTitle, Theme.TEXT, true).renderScaled(graphics, font, titleX, blockY, titleScale);
		Draw.textTruncated(graphics, font, activeTab.getSubtitle(), titleX, blockY + scaledTitleH + 2f, titleMax,
				Theme.TEXT_MUTED, false);

		Draw.roundedBorder(graphics, pillX, pillY, pillW, pillH, pillH / 2f, 1f, Theme.FIELD_BORDER, Theme.FIELD);
		listViewButton.setActive(!gridView);
		gridViewButton.setActive(gridView);
		listViewButton.render(graphics, font, mouseX, mouseY);
		gridViewButton.render(graphics, font, mouseX, mouseY);
		if (searchBox != null) {
			searchBox.render(graphics, font, mouseX, mouseY);
		}

		contentDivider.render(graphics);

		float dotRadius = Math.max(2.5f, font.lineHeight * 0.20f);
		float sectionCenterY = sectionY + font.lineHeight / 2f;
		Draw.fillCircle(graphics, contentX + dotRadius + 1f, sectionCenterY, dotRadius, Theme.ACCENT);
		float sectionTextX = contentX + dotRadius * 2f + 8f;
		String sectionTitle = "All modules";
		float sectionTitleW = Draw.textWidth(font, sectionTitle, true);
		Draw.text(graphics, font, sectionTitle, sectionTextX, sectionY, Theme.TEXT, true);
		drawBadge(graphics, sectionTextX + sectionTitleW + 8f, sectionY, String.valueOf(mainEntries.size()));

		if (mainEntries.isEmpty()) {
			String message = query.isEmpty() ? "No modules in this tab." : "No modules match your search.";
			Draw.centeredTruncated(graphics, font, message, scrollView.getX() + scrollView.getWidth() / 2f,
					scrollView.getY() + scrollView.getHeight() / 2f - font.lineHeight / 2f,
					Math.max(20f, scrollView.getWidth() - 16f), Theme.TEXT_MUTED, false);
			return;
		}

		float viewTop = scrollView.getY();
		float viewBottom = scrollView.getY() + scrollView.getHeight();
		graphics.enableScissor((int) Math.floor(scrollView.getX()), (int) Math.floor(viewTop),
				(int) Math.ceil(scrollView.getX() + scrollView.getWidth()), (int) Math.ceil(viewBottom));
		try {
			for (MainEntry entry : mainEntries) {
				float cardY = entry.card.getY();
				if (cardY + entry.card.getHeight() < viewTop - 2f || cardY > viewBottom + 2f) {
					continue;
				}
				if (gridView) {
					renderGridEntry(graphics, entry, mouseX, mouseY);
				} else {
					renderListEntry(graphics, entry, mouseX, mouseY);
				}
			}
		} finally {
			graphics.disableScissor();
		}
		scrollView.renderScrollbar(graphics);
	}

	private void renderListEntry(GuiGraphics graphics, MainEntry entry, int mouseX, int mouseY) {
		entry.card.renderBackground(graphics, mouseX, mouseY);
		entry.iconTile.render(graphics);
		float h = entry.card.getHeight();
		float textX = entry.iconX + entry.iconSize + Draw.clamp(h * 0.22f, 8f, 12f);
		float rightBound = entry.toggle.getX() - Draw.clamp(h * 0.22f, 8f, 12f);
		float maxTextW = Math.max(20f, rightBound - textX);
		float lineGap = 1.5f;
		float blockH = font.lineHeight * 2f + lineGap;
		float nameY = entry.card.getY() + (h - blockH) / 2f;
		Draw.textTruncated(graphics, font, entry.module.getName(), textX, nameY, maxTextW, Theme.TEXT, true);
		Draw.textTruncated(graphics, font, entry.module.getDescription(), textX, nameY + font.lineHeight + lineGap,
				maxTextW, Theme.TEXT_MUTED, false);
		entry.toggle.render(graphics);
		renderSettingsButton(graphics, entry.settingsX, entry.settingsY, entry.settingsW, entry.settingsH, mouseX,
				mouseY);
	}

	private void renderGridEntry(GuiGraphics graphics, MainEntry entry, int mouseX, int mouseY) {
		entry.card.renderBackground(graphics, mouseX, mouseY);
		entry.iconTile.render(graphics);
		float h = entry.card.getHeight();
		float pad = Math.max(7f, h * 0.15f);
		float nameX = entry.iconX + entry.iconSize + Draw.clamp(h * 0.10f, 5f, 8f);
		float nameMax = Math.max(12f, entry.toggle.getX() - Draw.clamp(h * 0.06f, 4f, 6f) - nameX);
		float nameY = entry.iconY + (entry.iconSize - font.lineHeight) / 2f;
		Draw.textTruncated(graphics, font, entry.module.getName(), nameX, nameY, nameMax, Theme.TEXT, true);

		float descX = entry.card.getX() + pad;
		float descY = entry.iconY + entry.iconSize + Draw.clamp(h * 0.10f, 4f, 7f);
		float descMax = Math.max(20f, entry.settingsX - Draw.clamp(h * 0.10f, 4f, 6f) - descX);
		Draw.textTruncated(graphics, font, entry.module.getDescription(), descX, descY, descMax, Theme.TEXT_MUTED,
				false);
		entry.toggle.render(graphics);
		renderSettingsButton(graphics, entry.settingsX, entry.settingsY, entry.settingsW, entry.settingsH, mouseX,
				mouseY);
	}

	private void renderSettingsButton(GuiGraphics graphics, float x, float y, float w, float h, int mouseX,
			int mouseY) {
		boolean hovered = pointInRect(mouseX, mouseY, x, y, w, h);
		int fillColor = hovered ? Theme.FIELD_HOVER : Theme.FIELD;
		int borderColor = hovered ? Theme.CARD_BORDER_HOVER : Theme.FIELD_BORDER;
		Draw.roundedBorder(graphics, x, y, w, h, 6f, 1f, borderColor, fillColor);
		Icons.draw(graphics, Icon.SLIDERS, x + w / 2f, y + h / 2f, Math.min(w, h) * 0.58f,
				hovered ? Theme.TEXT : Theme.TEXT_SOFT);
	}

	private void drawBadge(GuiGraphics graphics, float x, float y, String text) {
		float h = Math.max(14f, font.lineHeight + 4f);
		float w = Draw.textWidth(font, text, true) + 14f;
		float by = y + (font.lineHeight - h) / 2f;
		Draw.roundedRect(graphics, x, by, w, h, h * 0.36f, Theme.ACCENT_BADGE);
		Draw.centered(graphics, font, text, x + w / 2f, by + (h - font.lineHeight) / 2f, Theme.ACCENT, true);
	}

	private void renderSettings(GuiGraphics graphics, int mouseX, int mouseY) {
		if (settingsModule == null) {
			return;
		}
		backButton.render(graphics, font, mouseX, mouseY);
		float titleX = backX + backSize + Draw.clamp(headerTile * 0.20f, 5f, 9f);
		float maxTitleArea = Math.max(24f,
				headerToggleX - Draw.clamp(headerTile * 0.18f, 5f, 8f) - titleX);
		String fullTitle = settingsModule.getName();
		float titleScale = fitTitleScale(fullTitle, maxTitleArea);
		float scaledTitleH = font.lineHeight * titleScale;
		float blockH = scaledTitleH + 2f + font.lineHeight;
		float blockY = contentTop + (headerTile - blockH) / 2f;
		String shownTitle = Draw.truncate(font, fullTitle, maxTitleArea / titleScale, true);
		new Label(shownTitle, Theme.TEXT, true).renderScaled(graphics, font, titleX, blockY, titleScale);
		Draw.textTruncated(graphics, font, settingsModule.getDescription(), titleX, blockY + scaledTitleH + 2f,
				maxTitleArea, Theme.TEXT_MUTED, false);

		Toggle headerToggle = toggleFor(settingsModule);
		headerToggle.setBounds(headerToggleX, headerToggleY, headerToggleW, headerToggleH);
		headerToggle.render(graphics);

		contentDivider.render(graphics);

		float dotRadius = Math.max(2.5f, font.lineHeight * 0.20f);
		float sectionCenterY = sectionY + font.lineHeight / 2f;
		Draw.fillCircle(graphics, contentX + dotRadius + 1f, sectionCenterY, dotRadius, Theme.ACCENT);
		float sectionTextX = contentX + dotRadius * 2f + 8f;
		String sectionTitle = "Settings";
		float sectionTitleW = Draw.textWidth(font, sectionTitle, true);
		Draw.text(graphics, font, sectionTitle, sectionTextX, sectionY, Theme.TEXT, true);
		drawBadge(graphics, sectionTextX + sectionTitleW + 8f, sectionY, String.valueOf(settingEntries.size()));

		if (settingEntries.isEmpty()) {
			Draw.centeredTruncated(graphics, font, "No settings available.", scrollView.getX() + scrollView.getWidth() / 2f,
					scrollView.getY() + scrollView.getHeight() / 2f - font.lineHeight / 2f,
					Math.max(20f, scrollView.getWidth() - 16f), Theme.TEXT_MUTED, false);
			return;
		}

		float viewTop = scrollView.getY();
		float viewBottom = scrollView.getY() + scrollView.getHeight();
		graphics.enableScissor((int) Math.floor(scrollView.getX()), (int) Math.floor(viewTop),
				(int) Math.ceil(scrollView.getX() + scrollView.getWidth()), (int) Math.ceil(viewBottom));
		try {
			for (SettingEntry entry : settingEntries) {
				float cardY = entry.card.getY();
				if (cardY + entry.card.getHeight() < viewTop - 2f || cardY > viewBottom + 2f) {
					continue;
				}
				renderSettingEntry(graphics, entry, mouseX, mouseY);
			}
		} finally {
			graphics.disableScissor();
		}
		scrollView.renderScrollbar(graphics);
	}

	private void renderSettingEntry(GuiGraphics graphics, SettingEntry entry, int mouseX, int mouseY) {
		entry.card.renderBackground(graphics, mouseX, mouseY);
		float cardH = entry.card.getHeight();
		float padX = Draw.clamp(cardH * 0.28f, 10f, 16f);
		float nameX = entry.card.getX() + padX;
		float maxNameW = Math.max(20f, entry.widgetLeft - Draw.clamp(cardH * 0.15f, 6f, 10f) - nameX);
		Draw.textTruncated(graphics, font, entry.setting.getName(), nameX,
				entry.card.getY() + (cardH - font.lineHeight) / 2f, maxNameW, Theme.TEXT, true);
		Object widget = entry.widget;
		if (widget instanceof Toggle toggle) {
			if (entry.setting instanceof BooleanSetting booleanSetting) {
				toggle.setValue(booleanSetting.isEnabled());
			}
			toggle.render(graphics);
		} else if (widget instanceof Dropdown dropdown) {
			dropdown.renderButton(graphics, font, mouseX, mouseY);
		} else if (widget instanceof Keybind keybind) {
			keybind.render(graphics, font, mouseX, mouseY);
		} else if (widget instanceof Slider slider) {
			if (entry.setting instanceof NumberSetting numberSetting) {
				slider.setValue(numberSetting.getValue());
			}
			slider.render(graphics, font, mouseX, mouseY);
		}
	}

	private float fitTitleScale(String text, float maxWidth) {
		float natural = Draw.textWidth(font, text, true);
		if (natural <= 0f) {
			return 1.6f;
		}
		return Math.max(0.85f, Math.min(1.6f, maxWidth / natural));
	}

	private void renderFooter(GuiGraphics graphics) {
		Draw.centeredTruncated(graphics, font, FOOTER_TEXT, width / 2f, footerY, Math.max(20f, width - 16f),
				Theme.TEXT_MUTED, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();

		if (openDropdown != null) {
			Dropdown dropdown = openDropdown;
			dropdown.mouseClicked(mx, my, button, width, height);
			if (!dropdown.isOpen()) {
				openDropdown = null;
			}
			return true;
		}
		if (activeKeybind != null) {
			cancelKeybindListening();
			return true;
		}
		if (button == 0) {
			for (Tab tab : tabs) {
				if (tab.contains(mx, my)) {
					switchTab(tab.getTab());
					return true;
				}
			}
		}
		if (settingsOpen) {
			return mouseClickedSettings(mx, my, button);
		}
		return mouseClickedMain(mx, my, button);
	}

	private boolean mouseClickedMain(double mx, double my, int button) {
		if (button == 0) {
			if (listViewButton.contains(mx, my)) {
				setGridView(false);
				return true;
			}
			if (gridViewButton.contains(mx, my)) {
				setGridView(true);
				return true;
			}
			if (searchBox != null && searchBox.contains(mx, my)) {
				return true;
			}
		}
		if (!scrollView.contains(mx, my)) {
			return isInsidePanel(mx, my);
		}
		if (startScrollbarDrag(mx, my)) {
			return true;
		}
		if (button == 0 || button == 1) {
			MainEntry hit = findMainEntry(mx, my);
			if (button == 1) {
				if (hit != null) {
					openSettings(hit.module);
				}
				return true;
			}
			pointerDownInList = true;
			draggingList = false;
			pressY = my;
			pressScroll = scrollView.getScroll();
			pressedMain = hit;
			pressOnSettingsButton = hit != null
					&& pointInRect(mx, my, hit.settingsX, hit.settingsY, hit.settingsW, hit.settingsH);
			return true;
		}
		return true;
	}

	private boolean mouseClickedSettings(double mx, double my, int button) {
		if (button == 0) {
			if (backButton.contains(mx, my)) {
				closeSettings();
				return true;
			}
			if (settingsModule != null
					&& pointInRect(mx, my, headerToggleX, headerToggleY, headerToggleW, headerToggleH)) {
				settingsModule.toggle();
				toggleFor(settingsModule).setValue(settingsModule.isEnabled());
				return true;
			}
		}
		if (!scrollView.contains(mx, my)) {
			return isInsidePanel(mx, my);
		}
		if (startScrollbarDrag(mx, my)) {
			return true;
		}
		if (button == 0 || button == 1) {
			if (button == 1) {
				return true;
			}
			SettingEntry row = findSettingEntry(mx, my);
			pointerDownInList = true;
			draggingList = false;
			pressY = my;
			pressScroll = scrollView.getScroll();
			pressedSetting = row;
			pressOnSettingWidget = row != null && row.widget != null && widgetContains(row.widget, mx, my);
			if (pressOnSettingWidget && row.widget instanceof Slider slider) {
				slider.mousePressed(mx, my, button);
				draggingSlider = slider;
				pressedSetting = null;
			}
			return true;
		}
		return true;
	}

	private void activateSettingWidget(SettingEntry entry, double mx, double my, int button) {
		Object widget = entry.widget;
		if (widget instanceof Toggle toggle && entry.setting instanceof BooleanSetting booleanSetting) {
			if (toggle.contains(mx, my)) {
				booleanSetting.setEnabled(!booleanSetting.isEnabled());
				toggle.setValue(booleanSetting.isEnabled());
			}
		} else if (widget instanceof Dropdown dropdown) {
			if (dropdown.contains(mx, my)) {
				if (dropdown.mouseClicked(mx, my, button, width, height)) {
					if (dropdown.isOpen()) {
						cancelKeybindListening();
						openDropdown = dropdown;
					} else if (openDropdown == dropdown) {
						openDropdown = null;
					}
				}
			}
		} else if (widget instanceof Keybind keybind) {
			if (keybind.mouseClicked(mx, my, button)) {
				cancelKeybindListening();
				openDropdown = null;
				activeKeybind = keybind;
			}
		}
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();

		if (scrollbarDragging) {
			scrollbarDragging = false;
			return true;
		}
		if (draggingSlider != null) {
			draggingSlider.mouseReleased();
			draggingSlider = null;
			clearPointer();
			return true;
		}
		if (!pointerDownInList) {
			return false;
		}
		boolean wasDragging = draggingList;
		if (!wasDragging && button == 0) {
			if (settingsOpen) {
				if (pressedSetting != null && pressOnSettingWidget) {
					activateSettingWidget(pressedSetting, mx, my, button);
				}
			} else if (pressedMain != null) {
				boolean onSettingsBtn = pointInRect(mx, my, pressedMain.settingsX, pressedMain.settingsY,
						pressedMain.settingsW, pressedMain.settingsH);
				if (pressOnSettingsButton) {
					if (onSettingsBtn) {
						openSettings(pressedMain.module);
					}
				} else if (pressedMain.card.contains(mx, my) && !onSettingsBtn) {
					pressedMain.module.toggle();
					pressedMain.toggle.setValue(pressedMain.module.isEnabled());
				}
			}
		}
		clearPointer();
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		double mx = event.x();
		double my = event.y();
		if (scrollbarDragging) {
			updateScrollbarDrag(my);
			return true;
		}
		if (draggingSlider != null) {
			draggingSlider.mouseDragged(mx);
			return true;
		}
		if (pointerDownInList) {
			double deltaY = my - pressY;
			if (!draggingList && Math.abs(deltaY) > DRAG_THRESHOLD) {
				draggingList = true;
			}
			if (draggingList) {
				float next = Draw.clamp(pressScroll - (float) deltaY, 0f, scrollView.getMaxScroll());
				scrollView.setScroll(next);
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (openDropdown != null) {
			openDropdown.setOpen(false);
			openDropdown = null;
			return true;
		}
		if (!scrollView.contains(mouseX, mouseY) || scrollY == 0.0) {
			return false;
		}
		float step = Math.max(24f, panelH * 0.095f);
		scrollView.scrollBy((float) -scrollY * step);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();

		if (suppressedKey >= 0 && key == suppressedKey) {
			return true;
		}
		if (suppressedKey >= 0 && key != suppressedKey) {
			suppressedKey = -1;
			swallowNextChar = false;
		}

		if (activeKeybind != null) {
			Keybind keybind = activeKeybind;
			keybind.keyPressed(key);
			activeKeybind = null;
			suppressedKey = key;
			swallowNextChar = true;
			return true;
		}

		if (openDropdown != null) {
			if (key == InputConstants.KEY_ESCAPE) {
				openDropdown.setOpen(false);
				openDropdown = null;
				return true;
			}
			if (key == InputConstants.KEY_RSHIFT) {
				onClose();
				return true;
			}
			return true;
		}

		if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RSHIFT) {
			onClose();
			return true;
		}

		if (!settingsOpen && key == InputConstants.KEY_BACKSPACE) {
			if (searchBox != null && !searchBox.getQuery().isEmpty()) {
				searchBox.deleteLastChar();
				query = searchBox.getQuery();
				scrollView.setScroll(0f);
				return true;
			}
			return false;
		}
		return false;
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (event.key() == suppressedKey) {
			suppressedKey = -1;
			swallowNextChar = false;
			return true;
		}
		return false;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (swallowNextChar) {
			swallowNextChar = false;
			return true;
		}
		if (suppressedKey >= 0) {
			return true;
		}
		if (activeKeybind != null || openDropdown != null || settingsOpen) {
			return false;
		}
		if (searchBox != null && event.isAllowedChatCharacter()) {
			searchBox.append(event.codepointAsString());
			query = searchBox.getQuery();
			scrollView.setScroll(0f);
			return true;
		}
		return false;
	}

	@Override
	public void onClose() {
		cancelKeybindListening();
		openDropdown = null;
		if (minecraft != null) {
			minecraft.setScreen(null);
		}
	}
}

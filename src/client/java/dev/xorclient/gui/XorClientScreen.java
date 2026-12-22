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
import dev.xorclient.gui.component.MultiDropdown;
import dev.xorclient.gui.component.Popup;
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
import dev.xorclient.module.setting.MultiSelectSetting;
import dev.xorclient.module.setting.NumberSetting;
import dev.xorclient.module.setting.Setting;
import dev.xorclient.util.XorKeyHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.FormattedCharSequence;

public final class XorClientScreen extends Screen {
	private static final double DRAG_THRESHOLD = 4.0;
	private static final float TITLE_MAX_SCALE = 1.45f;
	private static final long TOOLTIP_DELAY_NANOS = 300_000_000L;

	private final ModuleManager manager;
	private final Screen parent;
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
	private float sectionH;
	private int lineHeight = 9;
	private final Runnable fontListener = this::onActiveFontChanged;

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
	private Popup openDropdown;
	private Keybind activeKeybind;
	private Slider draggingSlider;
	private Module tooltipModule;
	private long tooltipHoverStartNanos;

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
	// Fallback mode: the open key was physically released since this screen opened
	private boolean openKeyReleased;
	// Draggable panel, the offset is a fraction of the screen size
	private float panelOffsetX;
	private float panelOffsetY;
	private boolean draggingPanel;
	private float dragGrabX;
	private float dragGrabY;
	private boolean lastDraggable;

	public XorClientScreen(ModuleManager manager) {
		this(manager, null);
	}

	public XorClientScreen(ModuleManager manager, Screen parent) {
		super(Theme.text("XOR Client"));
		this.manager = manager;
		this.parent = parent;
		this.panelOffsetX = manager.getPanelOffsetX();
		this.panelOffsetY = manager.getPanelOffsetY();
		this.lastDraggable = manager.isGuiDraggable();
		this.activeTab = defaultTab();
	}

	/**
	 * The screen the GUI returns to when it closes, null when it was opened in a world.
	 */
	public Screen getParent() {
		return parent;
	}

	private ModuleTab defaultTab() {
		List<ModuleTab> available = manager.getTabs();
		String lastTabId = manager.getLastTabId();
		if (lastTabId != null && !lastTabId.isEmpty()) {
			for (ModuleTab tab : available) {
				if (tab.getId().equals(lastTabId)) {
					return tab;
				}
			}
		}
		if (available.contains(ModuleTab.PLAYER)) {
			return ModuleTab.PLAYER;
		}
		return available.isEmpty() ? ModuleTab.PLAYER : available.get(0);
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
		float textX;
		float textMaxW;
		float nameY;
		float descY;

		MainEntry(Module module, Toggle toggle) {
			this.module = module;
			this.toggle = toggle;
			this.iconTile = new IconTile(module.getIcon(), Theme.ICON_TILE_BG, Theme.ICON_TILE_BORDER,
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
		Theme.setFontChangeListener(fontListener);
		openDropdown = null;
		cancelKeybindListening();
		draggingSlider = null;
		scrollbarDragging = false;
		resetTooltip();
		clearPointer();

		List<ModuleTab> available = manager.getTabs();
		if (activeTab == null || !available.contains(activeTab)) {
			activeTab = defaultTab();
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
						if (entry.widget instanceof Popup popup) {
							popup.setOpen(false);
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
		lineHeight = font.lineHeight;
		float t = Draw.clamp((width - 360f) / (1100f - 360f), 0f, 1f);
		float widthPercent = Draw.lerp(0.94f, 0.60f, t);
		panelW = width * widthPercent;
		panelH = height * 0.82f;
		panelX = (width - panelW) / 2f;
		panelY = (height - panelH) / 2f;
		panelRadius = Draw.clamp(Math.min(panelW, panelH) * 0.035f, 10f, 20f);
		applyPanelOffset();

		sidebarX = panelX;
		sidebarW = panelW * 0.24f;
		sidebarCenterX = sidebarX + sidebarW / 2f;
		iconOnly = sidebarW < 92f;

		float contentPad = Draw.clamp(panelW * 0.022f, 12f, 28f);
		contentX = panelX + sidebarW + contentPad;
		contentRight = panelX + panelW - contentPad;
		contentW = Math.max(40f, contentRight - contentX);
		contentTop = panelY + panelH * 0.052f;
		contentBottom = panelY + panelH - panelH * 0.045f;
		float headerTextMin = lineHeight * TITLE_MAX_SCALE + 2f + lineHeight + 2f * Theme.PAD;
		headerTile = Draw.clamp(panelH * 0.074f, 30f, 46f);
		headerTile = Math.min(headerTile, Math.max(26f, contentW * 0.16f));
		headerTile = Math.max(headerTile, headerTextMin);

		logoSize = Draw.clamp(Math.min(sidebarW, panelH) * 0.13f, 20f, 34f);
		logoCenterY = panelY + panelH * 0.050f + logoSize * 0.5f + 2f;
		titleY = logoCenterY + logoSize * 0.5f + Draw.clamp(panelH * 0.014f, 6f, 10f);
		tabHeight = Math.max(panelH * 0.065f, Theme.textBoxHeight(lineHeight));
		tabGap = panelH * 0.018f;
		tabStartY = titleY + lineHeight + Draw.clamp(panelH * 0.050f, 14f, 24f);

		searchH = Math.max(Draw.clamp(headerTile * 0.72f, 24f, 32f), Theme.textBoxHeight(lineHeight));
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
		pillY = contentTop + (headerTile - pillH) / 2f;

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

		headerToggleH = Math.max(Draw.clamp(headerTile * 0.48f, 18f, 24f), lineHeight);
		headerToggleW = headerToggleH * 1.9f;
		headerToggleX = contentRight - headerToggleW;
		headerToggleY = contentTop + (headerTile - headerToggleH) / 2f;

		float headerBottom = contentTop + headerTile;
		dividerY = headerBottom + panelH * 0.028f;
		sectionH = Theme.textBoxHeight(lineHeight);
		sectionY = dividerY + Math.max(4f, panelH * 0.020f);
		float listTop = sectionY + sectionH + Math.max(4f, panelH * 0.020f);
		float listBottom = contentBottom;
		scrollView.setBounds(contentX, listTop, contentW, Math.max(12f, listBottom - listTop));
		contentDivider.setBounds(contentX, dividerY, contentW);
		if (searchBox != null) {
			searchBox.setBounds(searchX, searchY, searchW, searchH);
		}
	}

	/**
	 * Moves the panel to the stored offset, the panel always stays on the screen.
	 */
	private void applyPanelOffset() {
		if (!isDraggable()) {
			return;
		}
		float offsetX = panelOffsetX * width;
		float offsetY = panelOffsetY * height;
		panelX = Draw.clamp(panelX + offsetX, 0f, Math.max(0f, width - panelW));
		panelY = Draw.clamp(panelY + offsetY, 0f, Math.max(0f, height - panelH));
	}

	private boolean isDraggable() {
		return manager.isGuiDraggable();
	}

	/**
	 * The sidebar top block and the header row are drag handles. The view buttons, the
	 * search box, the back button and the enable toggle keep their own behavior.
	 */
	private boolean isDragHandle(double mx, double my) {
		if (!isDraggable()) {
			return false;
		}
		if (mx >= sidebarX && mx < sidebarX + sidebarW && my >= panelY && my < titleY + lineHeight) {
			return true;
		}
		if (my < contentTop || my >= contentTop + headerTile) {
			return false;
		}
		if (mx < contentX || mx >= contentRight) {
			return false;
		}
		if (mx >= pillX && mx < pillX + pillW) {
			return false;
		}
		if (searchBox != null && mx >= searchX && mx < searchX + searchW) {
			return false;
		}
		if (settingsOpen) {
			if (mx >= backX && mx < backX + backSize) {
				return false;
			}
			if (mx >= headerToggleX && mx < headerToggleX + headerToggleW) {
				return false;
			}
		}
		return true;
	}

	private void startPanelDrag(double mx, double my) {
		draggingPanel = true;
		dragGrabX = (float) mx - panelX;
		dragGrabY = (float) my - panelY;
		openDropdown = null;
		resetTooltip();
	}

	private void updatePanelDrag(double mx, double my) {
		float centeredX = (width - panelW) / 2f;
		float centeredY = (height - panelH) / 2f;
		float minOffsetX = -centeredX;
		float maxOffsetX = (width - panelW) - centeredX;
		float minOffsetY = -centeredY;
		float maxOffsetY = (height - panelH) - centeredY;
		float offsetX = Draw.clamp((float) mx - dragGrabX - centeredX, minOffsetX, Math.max(minOffsetX, maxOffsetX));
		float offsetY = Draw.clamp((float) my - dragGrabY - centeredY, minOffsetY, Math.max(minOffsetY, maxOffsetY));
		if (Math.abs(offsetX - panelOffsetX * width) < 0.01f && Math.abs(offsetY - panelOffsetY * height) < 0.01f) {
			return;
		}
		panelOffsetX = offsetX / Math.max(1f, width);
		panelOffsetY = offsetY / Math.max(1f, height);
		computeLayout();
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
		return Math.max(Theme.PAD, panelH * 0.016f);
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
		float cardH = Theme.cardHeight(panelH, lineHeight);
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
			layoutMainEntry(entry);
			mainEntries.add(entry);
		}
	}

	private void layoutMainEntry(MainEntry entry) {
		float x = entry.card.getX();
		float y = entry.card.getY();
		float w = entry.card.getWidth();
		float h = entry.card.getHeight();
		float pad = Theme.PAD;
		float gap = Theme.PAD;
		float control = Math.max(8f, h - 2f * pad);
		// Keep a usable text column on very narrow grid cards.
		float maxControlForText = (w - 2f * pad - 3f * gap - 12f) / 3.9f;
		if (maxControlForText > 8f && control > maxControlForText) {
			control = maxControlForText;
		}

		float controlY = y + (h - control) / 2f;
		entry.iconSize = control;
		entry.iconX = x + pad;
		entry.iconY = controlY;
		entry.iconTile.setBounds(entry.iconX, entry.iconY, control, Math.max(2f, control * 0.28f));

		entry.settingsW = control;
		entry.settingsH = control;
		entry.settingsX = x + w - pad - control;
		entry.settingsY = controlY;

		float toggleH = control;
		float toggleW = toggleH * 1.9f;
		float toggleX = entry.settingsX - gap - toggleW;
		entry.toggle.setBounds(toggleX, controlY, toggleW, toggleH);

		entry.textX = entry.iconX + control + gap;
		entry.textMaxW = Math.max(0f, toggleX - gap - entry.textX);
		float lineGap = 2f;
		float blockH = lineHeight * 2f + lineGap;
		float blockY = y + (h - blockH) / 2f;
		entry.nameY = blockY;
		entry.descY = blockY + lineHeight + lineGap;
	}

	private void openSettings(Module module) {
		settingsOpen = true;
		settingsModule = module;
		openDropdown = null;
		cancelKeybindListening();
		draggingSlider = null;
		scrollbarDragging = false;
		resetTooltip();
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
		resetTooltip();
		clearPointer();
		scrollView.setScroll(0f);
		settingEntries.clear();
	}

	private void switchTab(ModuleTab tab) {
		activeTab = tab;
		manager.setLastTabId(tab.getId());
		manager.save();
		closeSettings();
		resetTooltip();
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
				Keybind keybind = new Keybind(keybindSetting.getKeyCode(), keybindSetting.isAllowNone(),
						keybindSetting.getDefaultKeyCode());
				keybind.setOnBind(keybindSetting::setKeyCode);
				entry.widget = keybind;
			} else if (setting instanceof NumberSetting numberSetting) {
				Slider slider = new Slider(numberSetting.getMin(), numberSetting.getMax(), numberSetting.getStep(),
						numberSetting.getValue());
				slider.setZeroLabel(numberSetting.getZeroLabel());
				slider.setSuffix(numberSetting.getSuffix());
				slider.setOnValue(numberSetting::setValue);
				entry.widget = slider;
			} else if (setting instanceof MultiSelectSetting multiSetting) {
				MultiDropdown multi = new MultiDropdown(multiSetting.getOptions(), multiSetting.getSelected());
				multi.setOnToggle(multiSetting::toggle);
				entry.widget = multi;
			}
			settingEntries.add(entry);
		}
	}

	private float settingCardHeight() {
		return Theme.cardHeight(panelH, lineHeight);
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
		float widgetH = Math.max(8f, cardH - 2f * Theme.PAD);
		float widgetY = cardY + (cardH - widgetH) / 2f;
		entry.widgetLeft = right;
		Object widget = entry.widget;
		if (widget instanceof Toggle toggle) {
			float th = widgetH;
			float tw = th * 1.9f;
			float tx = right - tw;
			float ty = widgetY;
			toggle.setBounds(tx, ty, tw, th);
			entry.widgetLeft = tx;
		} else if (widget instanceof Dropdown dropdown) {
			float dw = Draw.clamp(cardW * 0.30f, 104f, 190f);
			dw = Math.min(dw, Math.max(60f, cardW - padX * 2f));
			float dx = right - dw;
			dropdown.setBounds(dx, widgetY, dw, widgetH);
			entry.widgetLeft = dx;
		} else if (widget instanceof MultiDropdown multi) {
			float dw = Draw.clamp(cardW * 0.30f, 104f, 190f);
			dw = Math.min(dw, Math.max(60f, cardW - padX * 2f));
			float dx = right - dw;
			multi.setBounds(dx, widgetY, dw, widgetH);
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
		if (widget instanceof Popup popup) {
			return popup.contains(mx, my);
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
		updateDisabledStates();
		boolean draggable = isDraggable();
		if (draggable != lastDraggable) {
			lastDraggable = draggable;
			computeLayout();
		}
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
		if (openDropdown != null) {
			openDropdown.renderPopup(graphics, font, mouseX, mouseY, width, height);
		}
		MainEntry hoverEntry = null;
		if (!settingsOpen && openDropdown == null && !draggingList && !scrollbarDragging && draggingSlider == null
				&& scrollView.contains(mouseX, mouseY)) {
			hoverEntry = findMainEntry(mouseX, mouseY);
		}
		Module hoverModule = hoverEntry == null ? null : hoverEntry.module;
		if (hoverModule != tooltipModule) {
			tooltipModule = hoverModule;
			tooltipHoverStartNanos = System.nanoTime();
		}
		if (hoverEntry != null && !draggingPanel && System.nanoTime() - tooltipHoverStartNanos >= TOOLTIP_DELAY_NANOS) {
			renderTooltip(graphics, hoverEntry.module, mouseX, mouseY);
		}
	}

	private void renderTooltip(GuiGraphics graphics, Module module, int mouseX, int mouseY) {
		String description = module.getDescription();
		if (description == null || description.isEmpty()) {
			return;
		}
		float pad = Math.max(4f, font.lineHeight / 2f);
		float maxBoxW = Math.max(12f * font.lineHeight, width * 0.40f);
		float maxTextW = Math.max(1f, maxBoxW - 2f * pad);
		List<FormattedCharSequence> lines = font.split(Theme.text(description, false),
				Math.max(1, (int) Math.floor(maxTextW)));
		if (lines.isEmpty()) {
			return;
		}
		float textW = 0f;
		for (FormattedCharSequence line : lines) {
			textW = Math.max(textW, font.width(line));
		}
		float lineHeight = font.lineHeight + 2f;
		float boxW = textW + 2f * pad;
		float boxH = lines.size() * lineHeight + 2f * pad;
		float x = mouseX + 10f;
		float y = mouseY + 12f;
		if (x + boxW > width) {
			x = mouseX - 10f - boxW;
		}
		if (y + boxH > height) {
			y = mouseY - 12f - boxH;
		}
		x = Draw.clamp(x, 0f, Math.max(0f, width - boxW));
		y = Draw.clamp(y, 0f, Math.max(0f, height - boxH));
		Draw.roundedBorder(graphics, x, y, boxW, boxH, 6f, 1f, Theme.ACCENT_BORDER, 0xF5081C1A);
		for (int i = 0; i < lines.size(); i++) {
			graphics.drawString(font, lines.get(i), Math.round(x + pad),
					Math.round(y + pad + i * lineHeight), Theme.TEXT, false);
		}
	}

	private void resetTooltip() {
		tooltipModule = null;
		tooltipHoverStartNanos = 0L;
	}

	/**
	 * Greys out settings that are currently disabled and stops them from taking input.
	 */
	private void updateDisabledStates() {
		for (SettingEntry entry : settingEntries) {
			boolean disabled = entry.setting.isDisabled();
			Object widget = entry.widget;
			if (widget instanceof Toggle toggle) {
				toggle.setDisabled(disabled);
			} else if (widget instanceof Dropdown dropdown) {
				dropdown.setDisabled(disabled);
			} else if (widget instanceof MultiDropdown multi) {
				multi.setDisabled(disabled);
			} else if (widget instanceof Keybind keybind) {
				keybind.setDisabled(disabled);
			} else if (widget instanceof Slider slider) {
				slider.setDisabled(disabled);
			}
			if (disabled && activeKeybind != null && activeKeybind == entry.widget) {
				activeKeybind.setListening(false);
				activeKeybind = null;
			}
		}
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		if (minecraft != null && minecraft.level == null) {
			try {
				renderPanorama(graphics, partialTick);
			} catch (Throwable throwable) {
				graphics.fillGradient(0, 0, width, height, 0xFF0A1F1C, 0xFF06100F);
			}
		}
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
		renderHeaderHeader(graphics, activeTab.getTitle(), activeTab.getSubtitle(), titleX, titleMax);

		Draw.roundedBorder(graphics, pillX, pillY, pillW, pillH, pillH / 2f, 1f, Theme.FIELD_BORDER, Theme.FIELD);
		listViewButton.setActive(!gridView);
		gridViewButton.setActive(gridView);
		listViewButton.render(graphics, font, mouseX, mouseY);
		gridViewButton.render(graphics, font, mouseX, mouseY);
		if (searchBox != null) {
			searchBox.render(graphics, font, mouseX, mouseY);
		}

		contentDivider.render(graphics);
		renderSectionHeader(graphics, "All modules", mainEntries.size());

		if (mainEntries.isEmpty()) {
			String message = query.isEmpty() ? "No modules in this tab." : "No modules match your search.";
			Draw.centeredTruncated(graphics, font, message, scrollView.getX() + scrollView.getWidth() / 2f,
					Theme.centeredTextY(scrollView.getY(), scrollView.getHeight(), lineHeight),
					Math.max(20f, scrollView.getWidth() - 16f), Theme.TEXT_MUTED, false);
			return;
		}

		float viewTop = scrollView.getY();
		float viewBottom = scrollView.getY() + scrollView.getHeight();
		Draw.enableScissor(graphics, scrollView.getX(), viewTop, scrollView.getWidth(), scrollView.getHeight());
		try {
			for (MainEntry entry : mainEntries) {
				float cardY = entry.card.getY();
				if (cardY + entry.card.getHeight() < viewTop - 2f || cardY > viewBottom + 2f) {
					continue;
				}
				renderMainEntry(graphics, entry, mouseX, mouseY);
			}
		} finally {
			graphics.disableScissor();
		}
		scrollView.renderScrollbar(graphics);
	}

	private void renderHeaderHeader(GuiGraphics graphics, String fullTitle, String subtitle, float titleX,
			float titleMax) {
		float titleScale = fitTitleScale(fullTitle, titleMax);
		float scaledTitleH = lineHeight * titleScale;
		float blockH = scaledTitleH + 2f + lineHeight;
		float blockY = contentTop + (headerTile - blockH) / 2f;
		String shownTitle = Draw.truncate(font, fullTitle, titleMax / titleScale, true);
		new Label(shownTitle, Theme.TEXT, true).renderScaled(graphics, font, titleX, blockY, titleScale);
		Draw.textTruncated(graphics, font, subtitle, titleX, blockY + scaledTitleH + 2f, titleMax, Theme.TEXT_MUTED,
				false);
	}

	private void renderSectionHeader(GuiGraphics graphics, String title, int count) {
		float centerY = sectionY + sectionH / 2f;
		float dotRadius = Math.max(2.5f, lineHeight * 0.20f);
		float textX = contentX + dotRadius * 2f + Theme.PAD * 2f;
		Draw.fillCircle(graphics, contentX + dotRadius + Theme.PAD, centerY, dotRadius, Theme.ACCENT);
		float textY = Theme.centeredTextY(sectionY, sectionH, lineHeight);
		Draw.text(graphics, font, title, textX, textY, Theme.TEXT, true);
		float titleW = Draw.textWidth(font, title, true);
		drawBadge(graphics, textX + titleW + 8f, sectionY, String.valueOf(count));
	}

	private void renderMainEntry(GuiGraphics graphics, MainEntry entry, int mouseX, int mouseY) {
		entry.card.renderBackground(graphics, mouseX, mouseY);
		Draw.enableScissor(graphics, entry.card.getX(), entry.card.getY(), entry.card.getWidth(),
				entry.card.getHeight());
		try {
			entry.iconTile.render(graphics);
			Draw.textTruncated(graphics, font, entry.module.getName(), entry.textX, entry.nameY, entry.textMaxW,
					Theme.TEXT, true);
			Draw.textTruncated(graphics, font, entry.module.getDescription(), entry.textX, entry.descY,
					entry.textMaxW, Theme.TEXT_MUTED, false);
			entry.toggle.render(graphics);
			renderSettingsButton(graphics, entry.settingsX, entry.settingsY, entry.settingsW, entry.settingsH,
					mouseX, mouseY);
		} finally {
			graphics.disableScissor();
		}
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
		float h = Theme.textBoxHeight(lineHeight);
		float w = Draw.textWidth(font, text, true) + 14f;
		Draw.roundedRect(graphics, x, y, w, h, Math.min(h * 0.36f, 5f), Theme.ACCENT_BADGE);
		Draw.centered(graphics, font, text, x + w / 2f, Theme.centeredTextY(y, h, lineHeight), Theme.ACCENT, true);
	}

	private void renderSettings(GuiGraphics graphics, int mouseX, int mouseY) {
		if (settingsModule == null) {
			return;
		}
		backButton.render(graphics, font, mouseX, mouseY);
		float titleX = backX + backSize + Draw.clamp(headerTile * 0.20f, 5f, 9f);
		float maxTitleArea = Math.max(24f, headerToggleX - Draw.clamp(headerTile * 0.18f, 5f, 8f) - titleX);
		renderHeaderHeader(graphics, settingsModule.getName(), settingsModule.getDescription(), titleX, maxTitleArea);

		Toggle headerToggle = toggleFor(settingsModule);
		headerToggle.setBounds(headerToggleX, headerToggleY, headerToggleW, headerToggleH);
		headerToggle.render(graphics);

		contentDivider.render(graphics);
		renderSectionHeader(graphics, "Settings", settingEntries.size());

		if (settingEntries.isEmpty()) {
			Draw.centeredTruncated(graphics, font, "No settings available.",
					scrollView.getX() + scrollView.getWidth() / 2f,
					Theme.centeredTextY(scrollView.getY(), scrollView.getHeight(), lineHeight),
					Math.max(20f, scrollView.getWidth() - 16f), Theme.TEXT_MUTED, false);
			return;
		}

		float viewTop = scrollView.getY();
		float viewBottom = scrollView.getY() + scrollView.getHeight();
		Draw.enableScissor(graphics, scrollView.getX(), viewTop, scrollView.getWidth(), scrollView.getHeight());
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
		Draw.enableScissor(graphics, entry.card.getX(), entry.card.getY(), entry.card.getWidth(),
				entry.card.getHeight());
		try {
			float cardH = entry.card.getHeight();
			float padX = Draw.clamp(cardH * 0.28f, 10f, 16f);
			float nameX = entry.card.getX() + padX;
			float maxNameW = Math.max(20f, entry.widgetLeft - Theme.PAD * 2f - nameX);
			int nameColor = entry.setting.isDisabled() ? Draw.dim(Theme.TEXT) : Theme.TEXT;
			Draw.textTruncated(graphics, font, entry.setting.getName(), nameX,
					Theme.centeredTextY(entry.card.getY(), cardH, lineHeight), maxNameW, nameColor, true);
			Object widget = entry.widget;
			if (widget instanceof Toggle toggle) {
				if (entry.setting instanceof BooleanSetting booleanSetting) {
					toggle.setValue(booleanSetting.isEnabled());
				}
				toggle.render(graphics);
			} else if (widget instanceof Dropdown dropdown) {
				dropdown.renderButton(graphics, font, mouseX, mouseY);
			} else if (widget instanceof MultiDropdown multi) {
				if (entry.setting instanceof MultiSelectSetting multiSetting) {
					multi.setSelected(multiSetting.getSelected());
				}
				multi.renderButton(graphics, font, mouseX, mouseY);
			} else if (widget instanceof Keybind keybind) {
				keybind.render(graphics, font, mouseX, mouseY);
			} else if (widget instanceof Slider slider) {
				if (entry.setting instanceof NumberSetting numberSetting) {
					slider.setValue(numberSetting.getValue());
				}
				slider.render(graphics, font, mouseX, mouseY);
			}
		} finally {
			graphics.disableScissor();
		}
	}

	private float fitTitleScale(String text, float maxWidth) {
		float natural = Draw.textWidth(font, text, true);
		if (natural <= 0f) {
			return TITLE_MAX_SCALE;
		}
		return Math.max(1.0f, Math.min(TITLE_MAX_SCALE, maxWidth / natural));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();

		if (openDropdown != null) {
			Popup popup = openDropdown;
			popup.mouseClicked(font, mx, my, button, width, height);
			if (!popup.isOpen()) {
				openDropdown = null;
			}
			return true;
		}
		if (activeKeybind != null) {
			cancelKeybindListening();
			return true;
		}
		if (button == 0 && isDragHandle(mx, my)) {
			startPanelDrag(mx, my);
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
			pressOnSettingWidget = row != null && row.widget != null && !row.setting.isDisabled()
					&& widgetContains(row.widget, mx, my);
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
		if (entry.setting.isDisabled()) {
			return;
		}
		Object widget = entry.widget;
		if (widget instanceof Toggle toggle && entry.setting instanceof BooleanSetting booleanSetting) {
			if (toggle.contains(mx, my)) {
				booleanSetting.setEnabled(!booleanSetting.isEnabled());
				toggle.setValue(booleanSetting.isEnabled());
			}
		} else if (widget instanceof Dropdown dropdown) {
			if (dropdown.contains(mx, my)) {
				if (dropdown.mouseClicked(font, mx, my, button, width, height)) {
					if (dropdown.isOpen()) {
						cancelKeybindListening();
						openDropdown = dropdown;
						resetTooltip();
					} else if (openDropdown == dropdown) {
						openDropdown = null;
					}
				}
			}
		} else if (widget instanceof MultiDropdown multi) {
			if (multi.contains(mx, my)) {
				if (multi.mouseClicked(font, mx, my, button, width, height)) {
					if (multi.isOpen()) {
						cancelKeybindListening();
						openDropdown = multi;
						resetTooltip();
					} else if (openDropdown == multi) {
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

		if (draggingPanel) {
			draggingPanel = false;
			if (manager.getPanelOffsetX() != panelOffsetX || manager.getPanelOffsetY() != panelOffsetY) {
				manager.setPanelOffset(panelOffsetX, panelOffsetY);
				manager.save();
			}
			clearPointer();
			return true;
		}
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
				MainEntry entry = pressedMain;
				boolean onSettingsBtn = pointInRect(mx, my, entry.settingsX, entry.settingsY, entry.settingsW,
						entry.settingsH);
				if (pressOnSettingsButton) {
					if (onSettingsBtn) {
						openSettings(entry.module);
					}
				} else if (entry.card.contains(mx, my) && !onSettingsBtn) {
					Module module = entry.module;
					module.toggle();
					toggleFor(module).setValue(module.isEnabled());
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
		if (draggingPanel) {
			updatePanelDrag(mx, my);
			return true;
		}
		if (scrollbarDragging) {
			updateScrollbarDrag(my);
			resetTooltip();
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
				resetTooltip();
			}
			if (draggingList) {
				float next = Draw.clamp(pressScroll - (float) deltaY, 0f, scrollView.getMaxScroll());
				scrollView.setScroll(next);
				resetTooltip();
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
		resetTooltip();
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

		int guiKey = manager.getGuiKeyCode();
		if (openDropdown != null) {
			if (key == InputConstants.KEY_ESCAPE) {
				openDropdown.setOpen(false);
				openDropdown = null;
				return true;
			}
			if (key == guiKey && fallbackCanCloseWithOpenKey()) {
				manager.markGuiKeyDown();
				onClose();
				return true;
			}
			return true;
		}

		if (key == guiKey && fallbackCanCloseWithOpenKey()) {
			manager.markGuiKeyDown();
			onClose();
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE) {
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
	public void removed() {
		Theme.removeFontChangeListener(fontListener);
		manager.setGuiModuleOpenState(false);
		super.removed();
	}

	private void onActiveFontChanged() {
		if (minecraft != null && minecraft.screen == this) {
			rebuildWidgets();
		}
	}

	@Override
	public void onClose() {
		closeGui();
	}

	/**
	 * Every way of leaving the GUI goes through here, so it always returns to the screen
	 * the GUI was opened from.
	 */
	public void closeGui() {
		cancelKeybindListening();
		openDropdown = null;
		if (minecraft != null) {
			minecraft.setScreen(parent);
		}
	}

	/**
	 * True when the open key may close this screen right now. It never closes while a
	 * keybind row is listening, the key is bound instead.
	 */
	public boolean canCloseWithOpenKey() {
		return activeKeybind == null;
	}

	/**
	 * Fallback for builds without the raw keyboard hook: the open key only closes the
	 * screen on a fresh press, never on a repeat of a key that is still held down.
	 */
	private boolean fallbackCanCloseWithOpenKey() {
		if (XorKeyHook.isHookSeen()) {
			return false;
		}
		return openKeyReleased;
	}

	@Override
	public void tick() {
		super.tick();
		Minecraft client = minecraft;
		if (client == null || client.getWindow() == null) {
			return;
		}
		if (!InputConstants.isKeyDown(client.getWindow(), manager.getGuiKeyCode())) {
			openKeyReleased = true;
		}
	}
}

package dev.xorclient.gui;

import java.util.ArrayList;
import java.util.EnumMap;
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
import dev.xorclient.module.setting.BookListSetting;
import dev.xorclient.module.setting.ButtonSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import dev.xorclient.module.setting.MultiSelectSetting;
import dev.xorclient.module.setting.NumberSetting;
import dev.xorclient.module.setting.Setting;
import dev.xorclient.util.EnchantmentNames;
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
	private static final long RESET_CONFIRM_MILLIS = 3000L;

	/**
	 * The content pages of the GUI. Every page has its own scroll position and its
	 * own back button that returns to the page below it.
	 */
	private enum Page {
		MODULE_LIST,
		SETTINGS,
		BOOK_EDITOR,
		BOOK_PICKER
	}

	private final ModuleManager manager;
	private final Screen parent;
	private ModuleTab activeTab;
	private Page page = Page.MODULE_LIST;
	private Module settingsModule;
	private BookListSetting bookSetting;
	private boolean gridView;
	private String query = "";
	private String bookQuery = "";
	private String pickerQuery = "";
	private final Map<Page, Float> scrolls = new EnumMap<>(Page.class);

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
	private float headerRightStart;
	private float bookAddX;
	private float bookAddY;
	private float bookAddW;
	private float bookAddH;
	private float bookResetX;
	private float bookResetY;
	private float bookResetW;
	private float bookResetH;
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
	private final Button bookAddButton = new Button();
	private final Button bookResetButton = new Button();
	private final Divider contentDivider = new Divider();
	private final IconTile headerIconTile = new IconTile(Icon.PERSON, Theme.ACCENT_SOFT, Theme.ACCENT_BORDER,
			Theme.ACCENT);
	private final ScrollView scrollView = new ScrollView();
	private final Map<Module, Toggle> moduleToggles = new HashMap<>();
	private SearchBox searchBox;

	// Content models
	private final List<MainEntry> mainEntries = new ArrayList<>();
	private final List<SettingEntry> settingEntries = new ArrayList<>();
	private final List<BookEntry> bookEntries = new ArrayList<>();
	private final List<PickerEntry> pickerEntries = new ArrayList<>();
	private Popup openDropdown;
	private Keybind activeKeybind;
	private Slider draggingSlider;
	private Module tooltipModule;
	private long tooltipHoverStartNanos;
	private List<EnchantmentNames.Info> cachedEnchantments;
	private Object cachedEnchantmentLevel;
	private long resetConfirmUntil;

	// Pointer state
	private boolean pointerDownInList;
	private boolean draggingList;
	private double pressY;
	private float pressScroll;
	private MainEntry pressedMain;
	private SettingEntry pressedSetting;
	private BookEntry pressedBook;
	private PickerEntry pressedPicker;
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

	/** One wanted book in the book editor. */
	private static final class BookEntry {
		final BookListSetting.Book book;
		final Card card = new Card();
		final IconTile iconTile;
		final Button minusButton = new Button();
		final Button plusButton = new Button();
		final Button removeButton = new Button();
		float iconX;
		float iconY;
		float iconSize;
		float textX;
		float textMaxW;
		float nameY;
		float descY;
		float buttonY;
		float buttonSize;
		float minusX;
		float plusX;
		float removeX;

		BookEntry(BookListSetting.Book book) {
			this.book = book;
			this.iconTile = new IconTile(Icon.BOOK, Theme.ICON_TILE_BG, Theme.ICON_TILE_BORDER, Theme.ICON_LIGHT);
			this.iconTile.setIconScale(0.5f);
		}
	}

	/** One enchantment in the book picker. */
	private static final class PickerEntry {
		final EnchantmentNames.Info info;
		final Card card = new Card();
		final IconTile iconTile;
		float iconX;
		float iconY;
		float iconSize;
		float textX;
		float textMaxW;
		float nameY;
		float chipStartX;
		float chipY;
		float chipSize;
		float chipGap;

		PickerEntry(EnchantmentNames.Info info) {
			this.info = info;
			this.iconTile = new IconTile(Icon.BOOK, Theme.ICON_TILE_BG, Theme.ICON_TILE_BORDER, Theme.ICON_LIGHT);
			this.iconTile.setIconScale(0.5f);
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
		if (page == Page.SETTINGS) {
			if (settingsModule == null || !manager.getModules().contains(settingsModule)) {
				settingsModule = null;
				settingEntries.clear();
				page = Page.MODULE_LIST;
			} else if (settingEntries.isEmpty()) {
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
		} else if ((page == Page.BOOK_EDITOR || page == Page.BOOK_PICKER) && bookSetting == null) {
			page = Page.SETTINGS;
		}

		computeLayout();
		rebuildTabs();
		if (searchBox == null) {
			searchBox = new SearchBox(currentQuery());
		} else {
			searchBox.setQuery(currentQuery());
		}
		if (searchBox != null) {
			searchBox.setBounds(searchX, searchY, searchW, searchH);
		}
		layoutCurrentPage();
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

		pillH = searchH;
		float innerBtn = Math.max(16f, pillH - 4f);
		float pillPad = 2f;
		float btnGap = 2f;
		pillW = pillPad * 2f + innerBtn * 2f + btnGap;
		float listSearchX = contentRight - searchW;
		pillX = listSearchX - Draw.clamp(contentW * 0.012f, 4f, 10f) - pillW;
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

		bookAddH = Math.max(16f, searchH * 0.92f);
		bookAddW = Draw.clamp(contentW * 0.13f, 52f, 90f);
		bookAddX = contentRight - bookAddW;
		bookAddY = contentTop + (headerTile - bookAddH) / 2f;
		bookResetH = bookAddH;
		bookResetW = Draw.clamp(contentW * 0.11f, 48f, 78f);
		bookResetX = bookAddX - 6f - bookResetW;
		bookResetY = bookAddY;

		bookAddButton.setBounds(bookAddX, bookAddY, bookAddW, bookAddH);
		bookAddButton.setRadius(bookAddH / 2f);
		bookAddButton.setColors(Theme.ACCENT_SOFT, Theme.ACCENT_BORDER, Theme.ACCENT_BORDER, Theme.ACCENT);
		bookAddButton.setLabel("Add", Theme.ACCENT, true);
		bookResetButton.setBounds(bookResetX, bookResetY, bookResetW, bookResetH);
		bookResetButton.setRadius(Math.max(4f, bookResetH * 0.28f));
		bookResetButton.setColors(Theme.FIELD, Theme.FIELD_HOVER, Theme.FIELD_BORDER, Theme.CARD_BORDER_HOVER);
		if (resetConfirmUntil == 0L) {
			bookResetButton.setLabel("Reset", Theme.TEXT_MUTED, false);
		}

		searchY = contentTop + (headerTile - searchH) / 2f;
		switch (page) {
			case BOOK_EDITOR -> {
				searchX = bookResetX - 6f - searchW;
				headerRightStart = searchX;
			}
			case BOOK_PICKER -> {
				searchX = contentRight - searchW;
				headerRightStart = searchX;
			}
			case SETTINGS -> {
				searchX = contentRight - searchW;
				headerRightStart = headerToggleX;
			}
			default -> {
				searchX = listSearchX;
				headerRightStart = pillX;
			}
		}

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
		if (page == Page.MODULE_LIST && mx >= pillX && mx < pillX + pillW) {
			return false;
		}
		if (searchBox != null && mx >= searchX && mx < searchX + searchW) {
			return false;
		}
		if (page != Page.MODULE_LIST && mx >= backX && mx < backX + backSize) {
			return false;
		}
		if (page == Page.SETTINGS && mx >= headerToggleX && mx < headerToggleX + headerToggleW) {
			return false;
		}
		if (page == Page.BOOK_EDITOR) {
			if (mx >= bookAddX && mx < bookAddX + bookAddW) {
				return false;
			}
			if (mx >= bookResetX && mx < bookResetX + bookResetW) {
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

	/**
	 * The search text of the page that is currently shown.
	 */
	private String currentQuery() {
		return switch (page) {
			case BOOK_EDITOR -> bookQuery;
			case BOOK_PICKER -> pickerQuery;
			default -> query;
		};
	}

	private void applyQuery(String value) {
		switch (page) {
			case BOOK_EDITOR -> bookQuery = value;
			case BOOK_PICKER -> pickerQuery = value;
			default -> query = value;
		}
	}

	/**
	 * Switches to another page and keeps the scroll position of every page.
	 */
	private void switchPage(Page next) {
		if (page == next) {
			return;
		}
		scrolls.put(page, scrollView.getScroll());
		page = next;
		openDropdown = null;
		cancelKeybindListening();
		draggingSlider = null;
		scrollbarDragging = false;
		resetTooltip();
		clearPointer();
		if (searchBox != null) {
			searchBox.setQuery(currentQuery());
		}
		computeLayout();
		layoutCurrentPage();
		scrollView.setScroll(scrolls.getOrDefault(next, 0f));
	}

	private void layoutCurrentPage() {
		switch (page) {
			case MODULE_LIST -> layoutMain();
			case SETTINGS -> layoutSettings();
			case BOOK_EDITOR -> layoutBookEditor();
			case BOOK_PICKER -> layoutBookPicker();
		}
	}

	private void layoutMain() {
		mainEntries.clear();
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
		settingsModule = module;
		buildSettingEntries();
		switchPage(Page.SETTINGS);
	}

	private void closeSettings() {
		settingsModule = null;
		settingEntries.clear();
		switchPage(Page.MODULE_LIST);
	}

	/**
	 * Goes back to the page below the current one.
	 */
	private void goBack() {
		switch (page) {
			case MODULE_LIST -> {
			}
			case SETTINGS -> closeSettings();
			case BOOK_EDITOR -> switchPage(Page.SETTINGS);
			case BOOK_PICKER -> switchPage(Page.BOOK_EDITOR);
		}
	}

	private void openBookEditor(BookListSetting setting) {
		bookSetting = setting;
		bookQuery = "";
		switchPage(Page.BOOK_EDITOR);
	}

	private void openBookPicker() {
		switchPage(Page.BOOK_PICKER);
	}

	private void switchTab(ModuleTab tab) {
		activeTab = tab;
		manager.setLastTabId(tab.getId());
		manager.save();
		closeSettings();
		resetTooltip();
		scrolls.put(Page.MODULE_LIST, 0f);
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
		pressedBook = null;
		pressedPicker = null;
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
				for (NumberSetting.ValueLabel label : numberSetting.getValueLabels()) {
					slider.setValueLabel(label.value(), label.label());
				}
				slider.setOnValue(numberSetting::setValue);
				entry.widget = slider;
			} else if (setting instanceof MultiSelectSetting multiSetting) {
				MultiDropdown multi = new MultiDropdown(multiSetting.getOptions(), multiSetting.getSelected());
				multi.setOnToggle(multiSetting::toggle);
				entry.widget = multi;
			} else if (setting instanceof ButtonSetting buttonSetting) {
				Button button = new Button();
				button.setLabel(buttonSetting.getLabel(), Theme.TEXT, true);
				button.setColors(Theme.FIELD, Theme.FIELD_HOVER, Theme.FIELD_BORDER, Theme.CARD_BORDER_HOVER);
				entry.widget = button;
			}
			settingEntries.add(entry);
		}
	}

	private float settingCardHeight() {
		return Theme.cardHeight(panelH, lineHeight);
	}

	private void layoutSettings() {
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
		} else if (widget instanceof Button button && entry.setting instanceof ButtonSetting buttonSetting) {
			float bw = Draw.textWidth(font, buttonSetting.getLabel(), true) + 26f;
			bw = Math.min(bw, Math.max(40f, cardW - padX * 2f));
			float bx = right - bw;
			button.setBounds(bx, widgetY, bw, widgetH);
			button.setRadius(widgetH / 2f);
			entry.widgetLeft = bx;
		}
	}

	// ------------------------------------------------------------------
	// Book editor and book picker
	// ------------------------------------------------------------------

	private List<BookListSetting.Book> filteredBooks() {
		List<BookListSetting.Book> result = new ArrayList<>();
		if (bookSetting == null) {
			return result;
		}
		String needle = bookQuery.trim().toLowerCase(Locale.ROOT);
		for (BookListSetting.Book book : bookSetting.getBooks()) {
			if (needle.isEmpty() || displayName(book.getId()).toLowerCase(Locale.ROOT).contains(needle)) {
				result.add(book);
			}
		}
		return result;
	}

	private List<EnchantmentNames.Info> filteredEnchantments() {
		List<EnchantmentNames.Info> result = new ArrayList<>();
		String needle = pickerQuery.trim().toLowerCase(Locale.ROOT);
		for (EnchantmentNames.Info info : enchantments()) {
			if (needle.isEmpty() || info.name().toLowerCase(Locale.ROOT).contains(needle)) {
				result.add(info);
			}
		}
		return result;
	}

	private String displayName(String id) {
		return EnchantmentNames.displayName(id);
	}

	/**
	 * All known enchantments, cached until the world changes.
	 */
	private List<EnchantmentNames.Info> enchantments() {
		Minecraft client = Minecraft.getInstance();
		Object level = client == null ? null : client.level;
		if (cachedEnchantments == null || cachedEnchantmentLevel != level) {
			cachedEnchantments = EnchantmentNames.all();
			cachedEnchantmentLevel = level;
		}
		return cachedEnchantments;
	}

	private void layoutBookEditor() {
		bookEntries.clear();
		List<BookListSetting.Book> visible = filteredBooks();
		int count = visible.size();
		float cardH = settingCardHeight();
		float gap = rowGap();
		float contentHeight = count <= 0 ? 0f : count * cardH + (count - 1) * gap;
		scrollView.setContentHeight(contentHeight);

		float gutter = scrollView.overflows() ? 8f : 0f;
		float cardW = Math.max(20f, scrollView.getWidth() - gutter);
		float startY = scrollView.getY() - scrollView.getScroll();
		for (int i = 0; i < count; i++) {
			BookEntry entry = new BookEntry(visible.get(i));
			float cardY = startY + i * (cardH + gap);
			entry.card.setBounds(scrollView.getX(), cardY, cardW, cardH);
			entry.card.setRadius(8f);
			layoutBookEntry(entry, cardH);
			bookEntries.add(entry);
		}
	}

	private void layoutBookEntry(BookEntry entry, float cardH) {
		float x = entry.card.getX();
		float y = entry.card.getY();
		float w = entry.card.getWidth();
		float pad = Theme.PAD;
		float gap = Theme.PAD;
		float control = Math.max(8f, cardH - 2f * pad);
		float buttonSize = control;
		float buttonGap = 4f;
		float textStart = x + pad + control + gap;
		float available = (x + w - pad) - textStart;
		if (3f * buttonSize + 2f * buttonGap > available) {
			buttonSize = Math.max(8f, (available - 2f * buttonGap) / 3f);
		}

		entry.removeX = x + w - pad - buttonSize;
		entry.plusX = entry.removeX - buttonGap - buttonSize;
		entry.minusX = entry.plusX - buttonGap - buttonSize;
		entry.buttonSize = buttonSize;
		entry.buttonY = y + (cardH - buttonSize) / 2f;

		entry.minusButton.setBounds(entry.minusX, entry.buttonY, buttonSize, buttonSize);
		entry.minusButton.setRadius(Math.max(4f, buttonSize * 0.26f));
		entry.minusButton.setColors(Theme.FIELD, Theme.FIELD_HOVER, Theme.FIELD_BORDER, Theme.CARD_BORDER_HOVER);
		entry.minusButton.setLabel("-", Theme.TEXT_SOFT, true);

		entry.plusButton.setBounds(entry.plusX, entry.buttonY, buttonSize, buttonSize);
		entry.plusButton.setRadius(Math.max(4f, buttonSize * 0.26f));
		entry.plusButton.setColors(Theme.FIELD, Theme.FIELD_HOVER, Theme.FIELD_BORDER, Theme.CARD_BORDER_HOVER);
		entry.plusButton.setLabel("+", Theme.TEXT_SOFT, true);

		entry.removeButton.setBounds(entry.removeX, entry.buttonY, buttonSize, buttonSize);
		entry.removeButton.setRadius(Math.max(4f, buttonSize * 0.26f));
		entry.removeButton.setColors(Theme.DANGER_SOFT, Theme.DANGER_BORDER, Theme.DANGER_BORDER, Theme.DANGER);
		entry.removeButton.setLabel("X", Theme.DANGER, true);

		entry.iconSize = control;
		entry.iconX = x + pad;
		entry.iconY = y + (cardH - control) / 2f;
		entry.iconTile.setBounds(entry.iconX, entry.iconY, control, control);

		entry.textX = entry.iconX + control + gap;
		entry.textMaxW = Math.max(0f, entry.minusX - gap - entry.textX);
		float lineGap = 2f;
		float blockH = lineHeight * 2f + lineGap;
		float blockY = y + (cardH - blockH) / 2f;
		entry.nameY = blockY;
		entry.descY = blockY + lineHeight + lineGap;
	}

	private void layoutBookPicker() {
		pickerEntries.clear();
		List<EnchantmentNames.Info> visible = filteredEnchantments();
		int count = visible.size();
		float cardH = settingCardHeight();
		float gap = rowGap();
		float contentHeight = count <= 0 ? 0f : count * cardH + (count - 1) * gap;
		scrollView.setContentHeight(contentHeight);

		float gutter = scrollView.overflows() ? 8f : 0f;
		float cardW = Math.max(20f, scrollView.getWidth() - gutter);
		float startY = scrollView.getY() - scrollView.getScroll();
		for (int i = 0; i < count; i++) {
			PickerEntry entry = new PickerEntry(visible.get(i));
			float cardY = startY + i * (cardH + gap);
			entry.card.setBounds(scrollView.getX(), cardY, cardW, cardH);
			entry.card.setRadius(8f);
			layoutPickerEntry(entry, cardH);
			pickerEntries.add(entry);
		}
	}

	private void layoutPickerEntry(PickerEntry entry, float cardH) {
		float x = entry.card.getX();
		float y = entry.card.getY();
		float w = entry.card.getWidth();
		float pad = Theme.PAD;
		float gap = Theme.PAD;
		float control = Math.max(8f, cardH - 2f * pad);
		int levels = Math.max(1, entry.info.maxLevel());
		float chipSize = Math.max(12f, Math.min(control, 22f));
		float chipGap = 3f;
		float textStart = x + pad + control + gap;
		float available = (x + w - pad) - textStart;
		if (levels * chipSize + (levels - 1) * chipGap > available) {
			chipSize = Math.max(8f, (available - (levels - 1) * chipGap) / levels);
		}
		float chipsWidth = levels * chipSize + (levels - 1) * chipGap;

		entry.chipSize = chipSize;
		entry.chipGap = chipGap;
		entry.chipY = y + (cardH - chipSize) / 2f;
		entry.chipStartX = x + w - pad - chipsWidth;

		entry.iconSize = control;
		entry.iconX = x + pad;
		entry.iconY = y + (cardH - control) / 2f;
		entry.iconTile.setBounds(entry.iconX, entry.iconY, control, control);

		entry.textX = entry.iconX + control + gap;
		entry.textMaxW = Math.max(0f, entry.chipStartX - gap - entry.textX);
		entry.nameY = y + (cardH - lineHeight) / 2f;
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

	private BookEntry findBookEntry(double mx, double my) {
		for (BookEntry entry : bookEntries) {
			if (entry.card.contains(mx, my)) {
				return entry;
			}
		}
		return null;
	}

	private PickerEntry findPickerEntry(double mx, double my) {
		for (PickerEntry entry : pickerEntries) {
			if (entry.card.contains(mx, my)) {
				return entry;
			}
		}
		return null;
	}

	/**
	 * The index of the book button under the cursor: 0 = minus, 1 = plus, 2 = remove.
	 */
	private int bookButtonAt(BookEntry entry, double mx, double my) {
		if (pointInRect(mx, my, entry.minusX, entry.buttonY, entry.buttonSize, entry.buttonSize)) {
			return 0;
		}
		if (pointInRect(mx, my, entry.plusX, entry.buttonY, entry.buttonSize, entry.buttonSize)) {
			return 1;
		}
		if (pointInRect(mx, my, entry.removeX, entry.buttonY, entry.buttonSize, entry.buttonSize)) {
			return 2;
		}
		return -1;
	}

	/**
	 * The level of the chip under the cursor, 0 when the cursor is not on a chip.
	 */
	private int chipAt(PickerEntry entry, double mx, double my) {
		int levels = Math.max(1, entry.info.maxLevel());
		for (int level = 1; level <= levels; level++) {
			float chipX = entry.chipStartX + (level - 1) * (entry.chipSize + entry.chipGap);
			if (pointInRect(mx, my, chipX, entry.chipY, entry.chipSize, entry.chipSize)) {
				return level;
			}
		}
		return 0;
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
		if (widget instanceof Button button) {
			return button.contains(mx, my);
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
		layoutCurrentPage();
		renderPanel(graphics);
		renderSidebar(graphics, mouseX, mouseY);
		switch (page) {
			case MODULE_LIST -> renderMain(graphics, mouseX, mouseY);
			case SETTINGS -> renderSettings(graphics, mouseX, mouseY);
			case BOOK_EDITOR -> renderBookEditor(graphics, mouseX, mouseY);
			case BOOK_PICKER -> renderBookPicker(graphics, mouseX, mouseY);
		}
		if (openDropdown != null) {
			openDropdown.renderPopup(graphics, font, mouseX, mouseY, width, height);
		}
		MainEntry hoverEntry = null;
		if (page == Page.MODULE_LIST && openDropdown == null && !draggingList && !scrollbarDragging
				&& draggingSlider == null && scrollView.contains(mouseX, mouseY)) {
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
			} else if (widget instanceof Button button) {
				button.setDisabled(disabled);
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
		float titleMax = Math.max(24f, headerRightStart - Draw.clamp(headerTile * 0.18f, 5f, 8f) - titleX);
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
		float maxTitleArea = Math.max(24f, headerRightStart - Draw.clamp(headerTile * 0.18f, 5f, 8f) - titleX);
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
			} else if (widget instanceof Button button) {
				button.render(graphics, font, mouseX, mouseY);
			}
		} finally {
			graphics.disableScissor();
		}
	}

	// ------------------------------------------------------------------
	// Book editor rendering
	// ------------------------------------------------------------------

	private void renderBookEditor(GuiGraphics graphics, int mouseX, int mouseY) {
		backButton.render(graphics, font, mouseX, mouseY);
		float titleX = backX + backSize + Draw.clamp(headerTile * 0.20f, 5f, 9f);
		float maxTitleArea = Math.max(24f, headerRightStart - Draw.clamp(headerTile * 0.18f, 5f, 8f) - titleX);
		renderHeaderHeader(graphics, "Wanted books", "Books you want villagers to sell. Set a max price for each.",
				titleX, maxTitleArea);

		bookAddButton.render(graphics, font, mouseX, mouseY);
		updateResetButtonLabel();
		bookResetButton.render(graphics, font, mouseX, mouseY);
		if (searchBox != null) {
			searchBox.render(graphics, font, mouseX, mouseY);
		}

		contentDivider.render(graphics);
		renderSectionHeader(graphics, "Books", bookEntries.size());

		if (bookEntries.isEmpty()) {
			String message = bookQuery.isEmpty() ? "No books selected. Tap Add." : "No books match your search.";
			Draw.centeredTruncated(graphics, font, message, scrollView.getX() + scrollView.getWidth() / 2f,
					Theme.centeredTextY(scrollView.getY(), scrollView.getHeight(), lineHeight),
					Math.max(20f, scrollView.getWidth() - 16f), Theme.TEXT_MUTED, false);
			return;
		}

		float viewTop = scrollView.getY();
		float viewBottom = scrollView.getY() + scrollView.getHeight();
		Draw.enableScissor(graphics, scrollView.getX(), viewTop, scrollView.getWidth(), scrollView.getHeight());
		try {
			for (BookEntry entry : bookEntries) {
				float cardY = entry.card.getY();
				if (cardY + entry.card.getHeight() < viewTop - 2f || cardY > viewBottom + 2f) {
					continue;
				}
				renderBookEntry(graphics, entry, mouseX, mouseY);
			}
		} finally {
			graphics.disableScissor();
		}
		scrollView.renderScrollbar(graphics);
	}

	private void renderBookEntry(GuiGraphics graphics, BookEntry entry, int mouseX, int mouseY) {
		entry.card.renderBackground(graphics, mouseX, mouseY);
		Draw.enableScissor(graphics, entry.card.getX(), entry.card.getY(), entry.card.getWidth(),
				entry.card.getHeight());
		try {
			entry.iconTile.render(graphics);
			String title = displayName(entry.book.getId()) + " " + EnchantmentNames.romanLevel(entry.book.getLevel());
			Draw.textTruncated(graphics, font, title, entry.textX, entry.nameY, entry.textMaxW, Theme.TEXT, true);
			int price = entry.book.getMaxPrice();
			String priceText = "Max price: " + price + (price == 1 ? " emerald" : " emeralds");
			Draw.textTruncated(graphics, font, priceText, entry.textX, entry.descY, entry.textMaxW, Theme.TEXT_MUTED,
					false);
			entry.minusButton.render(graphics, font, mouseX, mouseY);
			entry.plusButton.render(graphics, font, mouseX, mouseY);
			entry.removeButton.render(graphics, font, mouseX, mouseY);
		} finally {
			graphics.disableScissor();
		}
	}

	/**
	 * The reset button asks for a second click before it clears the list.
	 */
	private void updateResetButtonLabel() {
		if (resetConfirmUntil == 0L) {
			return;
		}
		if (System.currentTimeMillis() < resetConfirmUntil) {
			return;
		}
		resetConfirmUntil = 0L;
		bookResetButton.setLabel("Reset", Theme.TEXT_MUTED, false);
	}

	private void handleResetClick() {
		long now = System.currentTimeMillis();
		if (now < resetConfirmUntil) {
			resetConfirmUntil = 0L;
			bookResetButton.setLabel("Reset", Theme.TEXT_MUTED, false);
			if (bookSetting != null) {
				bookSetting.resetToDefaults();
			}
			return;
		}
		resetConfirmUntil = now + RESET_CONFIRM_MILLIS;
		bookResetButton.setLabel("Sure?", Theme.ACCENT, true);
	}

	// ------------------------------------------------------------------
	// Book picker rendering
	// ------------------------------------------------------------------

	private void renderBookPicker(GuiGraphics graphics, int mouseX, int mouseY) {
		backButton.render(graphics, font, mouseX, mouseY);
		float titleX = backX + backSize + Draw.clamp(headerTile * 0.20f, 5f, 9f);
		float maxTitleArea = Math.max(24f, headerRightStart - Draw.clamp(headerTile * 0.18f, 5f, 8f) - titleX);
		renderHeaderHeader(graphics, "Add book", "Tap a level to add or remove it.", titleX, maxTitleArea);

		if (searchBox != null) {
			searchBox.render(graphics, font, mouseX, mouseY);
		}

		contentDivider.render(graphics);
		renderSectionHeader(graphics, "Enchantments", pickerEntries.size());

		if (pickerEntries.isEmpty()) {
			String message = pickerQuery.isEmpty() ? "No enchantments found." : "No enchantments match your search.";
			Draw.centeredTruncated(graphics, font, message, scrollView.getX() + scrollView.getWidth() / 2f,
					Theme.centeredTextY(scrollView.getY(), scrollView.getHeight(), lineHeight),
					Math.max(20f, scrollView.getWidth() - 16f), Theme.TEXT_MUTED, false);
			return;
		}

		float viewTop = scrollView.getY();
		float viewBottom = scrollView.getY() + scrollView.getHeight();
		Draw.enableScissor(graphics, scrollView.getX(), viewTop, scrollView.getWidth(), scrollView.getHeight());
		try {
			for (PickerEntry entry : pickerEntries) {
				float cardY = entry.card.getY();
				if (cardY + entry.card.getHeight() < viewTop - 2f || cardY > viewBottom + 2f) {
					continue;
				}
				renderPickerEntry(graphics, entry, mouseX, mouseY);
			}
		} finally {
			graphics.disableScissor();
		}
		scrollView.renderScrollbar(graphics);
	}

	private void renderPickerEntry(GuiGraphics graphics, PickerEntry entry, int mouseX, int mouseY) {
		entry.card.renderBackground(graphics, mouseX, mouseY);
		Draw.enableScissor(graphics, entry.card.getX(), entry.card.getY(), entry.card.getWidth(),
				entry.card.getHeight());
		try {
			entry.iconTile.render(graphics);
			Draw.textTruncated(graphics, font, entry.info.name(), entry.textX, entry.nameY, entry.textMaxW, Theme.TEXT,
					true);
			int levels = Math.max(1, entry.info.maxLevel());
			for (int level = 1; level <= levels; level++) {
				float chipX = entry.chipStartX + (level - 1) * (entry.chipSize + entry.chipGap);
				boolean wanted = bookSetting != null && bookSetting.contains(entry.info.id(), level);
				boolean hovered = pointInRect(mouseX, mouseY, chipX, entry.chipY, entry.chipSize, entry.chipSize);
				int fill = wanted ? Theme.ACCENT : (hovered ? Theme.FIELD_HOVER : Theme.FIELD);
				int border = wanted ? Theme.ACCENT : (hovered ? Theme.CARD_BORDER_HOVER : Theme.FIELD_BORDER);
				int textColor = wanted ? Theme.PANEL : Theme.TEXT_MUTED;
				Draw.roundedBorder(graphics, chipX, entry.chipY, entry.chipSize, entry.chipSize,
						Math.max(3f, entry.chipSize * 0.28f), 1f, border, fill);
				String numeral = EnchantmentNames.romanLevel(level);
				Draw.centeredTruncated(graphics, font, numeral, chipX + entry.chipSize / 2f,
						Theme.centeredTextY(entry.chipY, entry.chipSize, lineHeight),
						Math.max(4f, entry.chipSize - 4f), textColor, true);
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
		return switch (page) {
			case MODULE_LIST -> mouseClickedMain(mx, my, button);
			case SETTINGS -> mouseClickedSettings(mx, my, button);
			case BOOK_EDITOR -> mouseClickedBookEditor(mx, my, button);
			case BOOK_PICKER -> mouseClickedBookPicker(mx, my, button);
		};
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
				goBack();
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

	private boolean mouseClickedBookEditor(double mx, double my, int button) {
		if (button == 0) {
			if (backButton.contains(mx, my)) {
				goBack();
				return true;
			}
			if (bookAddButton.contains(mx, my)) {
				openBookPicker();
				return true;
			}
			if (bookResetButton.contains(mx, my)) {
				handleResetClick();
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
			if (button == 1) {
				return true;
			}
			BookEntry row = findBookEntry(mx, my);
			pointerDownInList = true;
			draggingList = false;
			pressY = my;
			pressScroll = scrollView.getScroll();
			pressedBook = row;
			pressOnSettingWidget = row != null && bookButtonAt(row, mx, my) >= 0;
			return true;
		}
		return true;
	}

	private boolean mouseClickedBookPicker(double mx, double my, int button) {
		if (button == 0) {
			if (backButton.contains(mx, my)) {
				goBack();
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
			if (button == 1) {
				return true;
			}
			PickerEntry row = findPickerEntry(mx, my);
			pointerDownInList = true;
			draggingList = false;
			pressY = my;
			pressScroll = scrollView.getScroll();
			pressedPicker = row;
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
		} else if (widget instanceof Button pillButton) {
			if (pillButton.contains(mx, my)) {
				if (entry.setting instanceof BookListSetting bookSetting) {
					openBookEditor(bookSetting);
				} else if (entry.setting instanceof ButtonSetting buttonSetting) {
					buttonSetting.click();
				}
			}
		}
	}

	private void activateBookEntry(BookEntry entry, double mx, double my) {
		if (bookSetting == null) {
			return;
		}
		int index = bookButtonAt(entry, mx, my);
		if (index < 0) {
			return;
		}
		String id = entry.book.getId();
		int level = entry.book.getLevel();
		if (index == 0) {
			int price = Math.max(1, entry.book.getMaxPrice() - 1);
			bookSetting.setMaxPrice(id, level, price);
		} else if (index == 1) {
			int price = Math.min(BookListSetting.MAX_PRICE, entry.book.getMaxPrice() + 1);
			bookSetting.setMaxPrice(id, level, price);
		} else {
			bookSetting.removeBook(id, level);
		}
	}

	private void activatePickerEntry(PickerEntry entry, double mx, double my) {
		if (bookSetting == null) {
			return;
		}
		int level = chipAt(entry, mx, my);
		if (level < 1) {
			return;
		}
		String id = entry.info.id();
		if (bookSetting.contains(id, level)) {
			bookSetting.removeBook(id, level);
		} else {
			bookSetting.addBook(id, level, BookListSetting.MAX_PRICE);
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
			switch (page) {
				case MODULE_LIST -> {
					if (pressedMain != null) {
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
				case SETTINGS -> {
					if (pressedSetting != null && pressOnSettingWidget) {
						activateSettingWidget(pressedSetting, mx, my, button);
					}
				}
				case BOOK_EDITOR -> {
					if (pressedBook != null && pressOnSettingWidget) {
						activateBookEntry(pressedBook, mx, my);
					}
				}
				case BOOK_PICKER -> {
					if (pressedPicker != null) {
						activatePickerEntry(pressedPicker, mx, my);
					}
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

		if (page != Page.SETTINGS && key == InputConstants.KEY_BACKSPACE) {
			if (searchBox != null && !searchBox.getQuery().isEmpty()) {
				searchBox.deleteLastChar();
				applyQuery(searchBox.getQuery());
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
		if (activeKeybind != null || openDropdown != null || page == Page.SETTINGS) {
			return false;
		}
		if (searchBox != null && event.isAllowedChatCharacter()) {
			searchBox.append(event.codepointAsString());
			applyQuery(searchBox.getQuery());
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

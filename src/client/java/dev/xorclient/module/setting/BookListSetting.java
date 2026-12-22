package dev.xorclient.module.setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * The list of enchanted books a module is looking for.
 * <p>
 * Every entry is stored as {@code id;level;maxPrice}, for example
 * {@code minecraft:mending;1;64}. The list is kept sorted by id and then by
 * level, and two entries are the same book when their id and level match.
 */
public class BookListSetting extends ButtonSetting {
	/** One wanted book: the enchantment id, the enchantment level and the highest price to pay. */
	public static final class Book {
		private final String id;
		private final int level;
		private int maxPrice;

		public Book(String id, int level, int maxPrice) {
			this.id = id;
			this.level = level;
			this.maxPrice = maxPrice;
		}

		public String getId() {
			return id;
		}

		public int getLevel() {
			return level;
		}

		public int getMaxPrice() {
			return maxPrice;
		}

		public void setMaxPrice(int maxPrice) {
			this.maxPrice = maxPrice;
		}

		@Override
		public boolean equals(Object other) {
			if (this == other) {
				return true;
			}
			if (!(other instanceof Book book)) {
				return false;
			}
			return level == book.level && id.equals(book.id);
		}

		@Override
		public int hashCode() {
			return 31 * id.hashCode() + level;
		}

		@Override
		public String toString() {
			return id + ";" + level + ";" + maxPrice;
		}
	}

	/** The books that are wanted by default. */
	private static final String[][] DEFAULTS = {
			{"minecraft:depth_strider", "3"},
			{"minecraft:efficiency", "5"},
			{"minecraft:feather_falling", "4"},
			{"minecraft:fortune", "3"},
			{"minecraft:looting", "3"},
			{"minecraft:mending", "1"},
			{"minecraft:protection", "4"},
			{"minecraft:respiration", "3"},
			{"minecraft:sharpness", "5"},
			{"minecraft:silk_touch", "1"},
			{"minecraft:unbreaking", "3"}
	};

	/** The highest price that is accepted for a single book. */
	public static final int MAX_PRICE = 64;

	private final List<Book> books = new ArrayList<>();

	public BookListSetting(String name) {
		super(name, "Edit");
		resetToDefaults();
	}

	public List<Book> getBooks() {
		return Collections.unmodifiableList(books);
	}

	public Book find(String id, int level) {
		for (Book book : books) {
			if (book.getLevel() == level && book.getId().equals(id)) {
				return book;
			}
		}
		return null;
	}

	public boolean contains(String id, int level) {
		return find(id, level) != null;
	}

	public void addBook(String id, int level, int maxPrice) {
		Book existing = find(id, level);
		if (existing != null) {
			existing.setMaxPrice(maxPrice);
		} else {
			books.add(new Book(id, level, maxPrice));
			sort();
		}
		onChange();
	}

	public boolean removeBook(String id, int level) {
		Book book = find(id, level);
		if (book == null) {
			return false;
		}
		books.remove(book);
		onChange();
		return true;
	}

	public void setMaxPrice(String id, int level, int maxPrice) {
		Book book = find(id, level);
		if (book == null) {
			return;
		}
		book.setMaxPrice(maxPrice);
		onChange();
	}

	/**
	 * Restores the default list of wanted books.
	 */
	public void resetToDefaults() {
		books.clear();
		for (String[] entry : DEFAULTS) {
			books.add(new Book(entry[0], Integer.parseInt(entry[1]), MAX_PRICE));
		}
		sort();
		onChange();
	}

	/**
	 * Serializes the list into the {@code id;level;price} strings used by the config file.
	 */
	public List<String> serialize() {
		List<String> values = new ArrayList<>();
		for (Book book : books) {
			values.add(book.toString());
		}
		return values;
	}

	/**
	 * Replaces the list with the given values. Invalid entries are dropped.
	 */
	public void load(List<String> values) {
		books.clear();
		for (String value : values) {
			Book book = parse(value);
			if (book != null && find(book.getId(), book.getLevel()) == null) {
				books.add(book);
			}
		}
		sort();
	}

	/**
	 * Parses one {@code id;level;price} value, returning null when it is invalid.
	 */
	public static Book parse(String value) {
		if (value == null) {
			return null;
		}
		String[] parts = value.split(";");
		if (parts.length != 3) {
			return null;
		}
		String id = parts[0].trim();
		if (!isValidId(id)) {
			return null;
		}
		int level;
		int price;
		try {
			level = Integer.parseInt(parts[1].trim());
			price = Integer.parseInt(parts[2].trim());
		} catch (NumberFormatException exception) {
			return null;
		}
		if (level < 1 || price < 1 || price > MAX_PRICE) {
			return null;
		}
		return new Book(id, level, price);
	}

	/**
	 * A valid id looks like {@code namespace:path} and only uses characters that
	 * are allowed in a resource location.
	 */
	public static boolean isValidId(String id) {
		if (id == null || id.isEmpty() || id.length() > 128) {
			return false;
		}
		int colon = id.indexOf(':');
		if (colon < 0) {
			return false;
		}
		String namespace = id.substring(0, colon);
		String path = id.substring(colon + 1);
		if (namespace.isEmpty() || path.isEmpty() || id.indexOf(':', colon + 1) >= 0) {
			return false;
		}
		for (char character : namespace.toCharArray()) {
			if (!isValidIdChar(character)) {
				return false;
			}
		}
		for (char character : path.toCharArray()) {
			if (!isValidIdChar(character) && character != '/' && character != '.') {
				return false;
			}
		}
		return true;
	}

	private static boolean isValidIdChar(char character) {
		return (character >= 'a' && character <= 'z')
				|| (character >= '0' && character <= '9')
				|| character == '_' || character == '-' || character == '.';
	}

	private void sort() {
		books.sort(Comparator.comparing(Book::getId).thenComparingInt(Book::getLevel));
	}
}

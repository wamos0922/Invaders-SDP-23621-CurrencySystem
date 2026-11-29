package endless;

/** Immutable definition of one temporary Endless Mode level-up card. */
public final class EndlessCard {
    public enum Category { OFFENSIVE, DEFENSIVE }

    private final String id;
    private final String name;
    private final Category category;
    private final String description;
    private final int[] levelValues;

    EndlessCard(String id, String name, Category category, String description,
            int level1Value, int level2Value, int level3Value) {
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("id");
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("name");
        if (category == null) throw new IllegalArgumentException("category");
        if (description == null) throw new IllegalArgumentException("description");
        if (level1Value < 0 || level2Value < 0 || level3Value < 0)
            throw new IllegalArgumentException("level values must not be negative");
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.levelValues = new int[] { level1Value, level2Value, level3Value };
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public String getDescription() { return description; }
    public int getMaxLevel() { return levelValues.length; }

    /** Returns the card's numeric effect value at levels 1-3. */
    public int getLevelValue(int level) {
        if (level < 1 || level > levelValues.length)
            throw new IllegalArgumentException("level must be between 1 and " + levelValues.length);
        return levelValues[level - 1];
    }

    @Override
    public String toString() { return name + " (" + id + ")"; }
}

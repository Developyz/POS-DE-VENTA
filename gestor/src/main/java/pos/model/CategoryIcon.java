package pos.model;

import java.util.List;

public enum CategoryIcon {
    TAG("fas-tag", "fas-tag", "Etiqueta"),
    DESSERT("fas-cake-candles", "fas-birthday-cake", "Postres"),
    FOOD("fas-burger", "fas-hamburger", "Alimentos"),
    TOY("fas-puzzle-piece", "fas-puzzle-piece", "Juguetes"),
    DRINK("fas-mug-hot", "fas-mug-hot", "Bebidas"),
    BREAD("fas-bread-slice", "fas-bread-slice", "Panadería"),
    GROCERY("fas-basket-shopping", "fas-shopping-basket", "Tienda");

    private final String key;
    private final String displayLiteral;
    private final String label;

    CategoryIcon(String key, String displayLiteral, String label) {
        this.key = key;
        this.displayLiteral = displayLiteral;
        this.label = label;
    }

    public String key() {
        return key;
    }

    public String label() {
        return label;
    }

    public String displayLiteral() {
        return displayLiteral;
    }

    public static CategoryIcon fromKey(String key) {
        return options().stream()
                .filter(icon -> icon.key.equals(key))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No category icon is configured for key: " + key));
    }

    public static List<CategoryIcon> options() {
        return List.of(values());
    }

    public static boolean isAllowed(String key) {
        return options().stream().anyMatch(icon -> icon.key.equals(key));
    }
}

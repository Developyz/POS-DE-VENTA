package pos.model;

public record Category(
        long id,
        String name,
        boolean active,
        String iconKey,
        String colorHex) {
}

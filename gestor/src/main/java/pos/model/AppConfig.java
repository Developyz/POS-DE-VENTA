package pos.model;

public record AppConfig(
        long id,
        String storeName,
        String storeAddress,
        String storePhone,
        String ticketFooter,
        String printerName,
        int paperWidthMm,
        String theme,
        String updatedAt) {
}

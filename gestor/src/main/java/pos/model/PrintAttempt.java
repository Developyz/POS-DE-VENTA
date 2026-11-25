package pos.model;

public record PrintAttempt(
        long id,
        long saleId,
        String attemptedAt,
        String printerName,
        int paperWidthMm,
        String status,
        String errorMessage) {
}

package pos.service;

import java.util.List;
import pos.model.*;

public class ReceiptReviewException extends ValidationException {
    private final ReceiptCatalogSnapshot snapshot;
    private final List<ReceiptRowReview> reviews;
    public ReceiptReviewException(ReceiptCatalogSnapshot snapshot, List<ReceiptRowReview> reviews, String message) {
        super(message); this.snapshot = snapshot; this.reviews = List.copyOf(reviews);
    }
    public ReceiptCatalogSnapshot snapshot() { return snapshot; }
    public List<ReceiptRowReview> reviews() { return reviews; }
}

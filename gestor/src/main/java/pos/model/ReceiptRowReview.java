package pos.model;

import java.util.List;

public record ReceiptRowReview(int rowNumber, List<String> errors, String catalogMatch) {
    public ReceiptRowReview { errors = List.copyOf(errors); }
    public boolean valid() { return errors.isEmpty(); }
}

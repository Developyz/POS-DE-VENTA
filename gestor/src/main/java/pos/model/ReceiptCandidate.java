package pos.model;

public record ReceiptCandidate(String sourceLine, String suggestedName, String catalogMatch, ReceiptAmounts amounts) {
    public ReceiptCandidate(String sourceLine, String suggestedName, String catalogMatch) {
        this(sourceLine,suggestedName,catalogMatch,ReceiptAmounts.missing());
    }
}

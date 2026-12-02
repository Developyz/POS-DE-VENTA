package pos.model;

import java.util.List;
public record ReceiptScan(String text, List<ReceiptCandidate> candidates, byte[] previewPng) {
    public ReceiptScan { candidates = List.copyOf(candidates); previewPng = previewPng.clone(); }
    @Override public byte[] previewPng() { return previewPng.clone(); }
}

package pos.model;

/** Receipt identity returned by the same transaction that saves the sale. */
public record SavedSale(long id, String ticketNumber) { }

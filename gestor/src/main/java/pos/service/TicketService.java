package pos.service;

import pos.model.TicketData;

public class TicketService {
    private final AppConfigService appConfigService;
    private final SaleHistoryService saleHistoryService;

    public TicketService(
            AppConfigService appConfigService,
            SaleHistoryService saleHistoryService) {
        this.appConfigService = appConfigService;
        this.saleHistoryService = saleHistoryService;
    }

    public TicketData loadTicket(long saleId) {
        if (saleId <= 0) {
            throw new ValidationException("Venta inválida");
        }
        return new TicketData(
                appConfigService.getConfig(),
                saleHistoryService.findSaleHistory(saleId));
    }
}

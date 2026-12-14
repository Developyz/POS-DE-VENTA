package pos.service;

import pos.repository.AppConfigRepository;
import pos.repository.CategoryRepository;
import pos.repository.PrintAttemptRepository;
import pos.repository.ProductRepository;
import pos.repository.RefundRepository;
import pos.repository.SaleHistoryRepository;
import pos.repository.SaleRepository;
import pos.repository.StockRepository;

/**
 * Single place that wires services to their repositories, so controllers depend
 * only on the service layer.
 */
public final class Services {
    private static final ManagerPinService MANAGER_PIN = new ManagerPinService(new AppConfigRepository());

    private Services() {
    }

    public static CategoryService categories() {return new CategoryService(new CategoryRepository());}
    public static ProductService products() {return new ProductService(new ProductRepository(), new CategoryRepository());}
    public static SaleService sales() {return new SaleService(new SaleRepository());}
    public static SaleHistoryService saleHistory() {return new SaleHistoryService(new SaleHistoryRepository());}
    public static RefundService refunds() {return new RefundService(new RefundRepository());}
    public static StockService stock() {return new StockService(new StockRepository());}
    public static AppConfigService appConfig() {return new AppConfigService(new AppConfigRepository());}
    public static PrintService printing() {return new PrintService(new PrintAttemptRepository());}
    public static TicketService tickets() {return new TicketService(appConfig(), saleHistory());}
    /** Shared so that failed-attempt lockout applies across screens. */
    public static ManagerPinService managerPin() {return MANAGER_PIN;}
}

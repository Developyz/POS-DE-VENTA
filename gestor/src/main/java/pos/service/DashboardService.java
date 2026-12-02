package pos.service;
import java.time.LocalDate;
import pos.model.DashboardSummary;
import pos.repository.DashboardRepository;
public class DashboardService {
    private final DashboardRepository repository;
    public DashboardService(DashboardRepository repository) { this.repository = repository; }
    public DashboardSummary loadToday() { return repository.load(LocalDate.now()); }
}

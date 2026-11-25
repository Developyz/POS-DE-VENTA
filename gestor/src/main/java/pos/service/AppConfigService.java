package pos.service;

import pos.model.AppConfig;
import pos.repository.AppConfigRepository;

public class AppConfigService {
    private final AppConfigRepository repository;

    public AppConfigService(AppConfigRepository repository) {
        this.repository = repository;
    }

    public AppConfig getConfig() {
        return repository.get();
    }

    public void updateConfig(AppConfig config) {
        if (config.storeName() == null || config.storeName().trim().isEmpty()) {
            throw new ValidationException("El nombre de la tienda es obligatorio");
        }
        if (config.paperWidthMm() <= 0) {
            throw new ValidationException("El ancho de papel debe ser mayor que cero");
        }
        if (!"LIGHT".equals(config.theme()) && !"DARK".equals(config.theme())) {
            throw new ValidationException("Tema de aplicación no válido");
        }
        repository.update(config);
    }
}

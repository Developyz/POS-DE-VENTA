package pos.service;

import pos.model.AppConfig;
import pos.repository.PrintAttemptRepository;

public class PrintService {
    private final PrintAttemptRepository repository;

    public PrintService(PrintAttemptRepository repository) {
        this.repository = repository;
    }

    public void recordAttempt(
            long saleId,
            AppConfig config,
            boolean success,
            String errorMessage) {
        recordAttempt(
                saleId,
                config,
                config == null ? null : config.printerName(),
                success,
                errorMessage);
    }

    public void recordAttempt(
            long saleId,
            AppConfig config,
            String printerName,
            boolean success,
            String errorMessage) {
        if (saleId <= 0) {
            throw new ValidationException("Venta inválida");
        }
        if (config == null) {
            throw new ValidationException("Debe cargar la configuración de impresión");
        }
        if (!success
                && (errorMessage == null || errorMessage.trim().isEmpty())) {
            throw new ValidationException(
                    "Debe indicar el motivo del fallo de impresión");
        }
        if (config.paperWidthMm() <= 0) {
            throw new ValidationException("El ancho de papel configurado no es válido");
        }

        repository.create(
                saleId,
                printerName,
                config.paperWidthMm(),
                success,
                errorMessage);
    }
}

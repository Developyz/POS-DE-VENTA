package pos.service;

import java.math.BigDecimal;
import java.util.List;

import pos.model.Product;
import pos.model.SaleUnit;
import pos.repository.CategoryRepository;
import pos.repository.ProductRepository;

public class ProductService {
    private final ProductRepository repository;
    private final CategoryRepository categoryRepository;

    public ProductService(
            ProductRepository repository,
            CategoryRepository categoryRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
    }

    public List<Product> searchActiveProducts(String search) {
        return findProducts(search, false);
    }

    public Product createProduct(Product product) {
        validate(product, 0);
        return repository.create(normalize(product));
    }

    public void updateProduct(Product product) {
        if (product == null) {
            throw new ValidationException("Los datos del producto son obligatorios");
        }
        if (product.id() <= 0 || repository.findById(product.id()) == null) {
            throw new ValidationException("El producto ya no existe");
        }
        validate(product, product.id());
        repository.update(normalize(product));
    }

    public void setProductActive(long id, boolean active) {
        Product current = repository.findById(id);
        if (current == null) {
            throw new ValidationException("El producto ya no existe");
        }
        if (active && !categoryRepository.isActive(current.categoryId())) {
            throw new ValidationException(
                    "Activa la categoría del producto antes de reactivarlo");
        }
        repository.setActive(id, active);
    }

    public List<Product> findProducts(String search, boolean includeInactive) {
        return repository.findByName(search == null ? "" : search, !includeInactive);
    }

    private void validate(Product product, long existingProductId) {
        if (product == null) {
            throw new ValidationException("Los datos del producto son obligatorios");
        }
        if (product.name() == null || product.name().trim().isEmpty()) {
            throw new ValidationException("El nombre del producto es obligatorio");
        }
        if (product.name().trim().length() > 100) {
            throw new ValidationException("El nombre no puede superar 100 caracteres");
        }
        if (product.categoryId() <= 0) {
            throw new ValidationException("Debe seleccionar una categoría");
        }
        if (product.saleUnit() == null) {
            throw new ValidationException("Debe seleccionar la modalidad de venta");
        }

        Product current = existingProductId > 0
                ? repository.findById(existingProductId)
                : null;
        boolean categoryActive = categoryRepository.isActive(product.categoryId());
        boolean keepingInactiveCategory = current != null
                && current.categoryId() == product.categoryId();
        if (!categoryActive && !keepingInactiveCategory) {
            throw new ValidationException("Debe seleccionar una categoría activa");
        }

        if (product.saleUnit() == SaleUnit.UNIT) {
            validatePrice(product.unitPrice(), "El precio unitario");
            if (product.pricePerKg() != null) {
                throw new ValidationException(
                        "Un producto por unidad no puede tener precio por kilogramo");
            }
        } else {
            validatePrice(product.pricePerKg(), "El precio por kilogramo");
            if (product.unitPrice() != null) {
                throw new ValidationException(
                        "Un producto por peso no puede tener precio unitario");
            }
        }
    }

    private void validatePrice(BigDecimal price, String label) {
        if (price == null || price.signum() <= 0) {
            throw new ValidationException(label + " debe ser mayor que cero");
        }
        try {
            price.longValueExact();
        } catch (ArithmeticException exception) {
            throw new ValidationException(label + " debe expresarse en guaraníes enteros");
        }
    }

    private Product normalize(Product product) {
        return new Product(
                product.id(),
                product.categoryId(),
                product.name().trim(),
                product.saleUnit(),
                product.saleUnit() == SaleUnit.UNIT ? product.unitPrice() : null,
                product.saleUnit() == SaleUnit.WEIGHT ? product.pricePerKg() : null,
                product.active());
    }
}

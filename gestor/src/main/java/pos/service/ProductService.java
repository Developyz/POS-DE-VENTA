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
        if (product.stockAmount() != null && product.stockAmount() < 0) throw new ValidationException("El stock inicial no puede ser negativo");
        validateDuplicate(product, 0);
        return repository.create(normalize(product));
    }

    public void validateNewProduct(Product product) {
        validate(product, 0);
    }

    public int importProducts(List<Product> products) {
        if (products == null || products.isEmpty() || products.size() > 5000) {
            throw new ValidationException("El lote debe tener entre 1 y 5000 productos");
        }
        for (Product product : products) {
            validate(product, 0);
            if (product.id() != 0 || !product.active() || product.stockAmount() != null) {
                throw new ValidationException("La importacion solo crea productos activos nuevos");
            }
        }
        return repository.createAllAtomic(products.stream().map(this::normalize).toList());
    }

    public void updateProduct(Product product) {
        if (product == null) {
            throw new ValidationException("Los datos del producto son obligatorios");
        }
        if (product.id() <= 0 || repository.findById(product.id()) == null) {
            throw new ValidationException("El producto ya no existe");
        }
        Product current = repository.findById(product.id());
        if (current.stockAmount() != null && current.saleUnit() != product.saleUnit()) {
            throw new ValidationException("Un producto con stock registrado debe conservar su modalidad. Crea otro producto para venderlo de otra forma.");
        }
        validate(product, product.id());
        validateDuplicate(product, product.id());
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
        ProductRules.validateFields(product);

        Product current = existingProductId > 0
                ? repository.findById(existingProductId)
                : null;
        boolean categoryActive = categoryRepository.isActive(product.categoryId());
        boolean keepingInactiveCategory = current != null
                && current.categoryId() == product.categoryId();
        if (!categoryActive && !keepingInactiveCategory) {
            throw new ValidationException("Debe seleccionar una categoría activa");
        }

    }

    private void validateDuplicate(Product product, long existingProductId) {
        boolean duplicate = repository.findByName("", false).stream().anyMatch(existing ->
                existing.id() != existingProductId && pos.model.ProductIdentity.key(existing).equals(pos.model.ProductIdentity.key(product)));
        if (duplicate) { throw new ValidationException("Ya existe este producto en la misma categoría y modalidad. Revisa el catálogo, incluyendo los inactivos."); }

    }

    private Product normalize(Product product) {
        return new Product(
                product.id(),
                product.categoryId(),
                product.name().trim(),
                product.saleUnit(),
                product.saleUnit() == SaleUnit.UNIT ? product.unitPrice() : null,
                product.saleUnit() == SaleUnit.WEIGHT ? product.pricePerKg() : null,
                product.active(), product.stockAmount());
    }
}

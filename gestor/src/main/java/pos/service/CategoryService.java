package pos.service;

import java.util.List;
import java.util.regex.Pattern;

import pos.model.Category;
import pos.model.CategoryIcon;
import pos.repository.CategoryRepository;

public class CategoryService {
    private static final Pattern HEX_COLOR =
            Pattern.compile("^#[0-9A-Fa-f]{6}$");
    private static final int MAX_NAME_LENGTH = 60;

    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public List<Category> findActiveCategories() {
        return repository.findAllActive();
    }

    public List<Category> findAllCategories() {
        return repository.findAll();
    }

    public Category createCategory(String name, String iconKey, String colorHex) {
        String normalizedName = validateName(name, 0);
        validateAppearance(iconKey, colorHex);
        return repository.create(new Category(
                0,
                normalizedName,
                true,
                iconKey,
                colorHex.toUpperCase()));
    }

    public void updateCategory(
            long id,
            String name,
            String iconKey,
            String colorHex) {
        if (id <= 0) {
            throw new ValidationException("Categoría inválida");
        }
        String normalizedName = validateName(name, id);
        validateAppearance(iconKey, colorHex);
        repository.update(new Category(
                id,
                normalizedName,
                true,
                iconKey,
                colorHex.toUpperCase()));
    }

    public void setCategoryActive(long id, boolean active) {
        if (id <= 0) {
            throw new ValidationException("Categoría inválida");
        }
        repository.setActive(id, active);
    }

    public void deleteCategory(long id) {
        if (id <= 0) {
            throw new ValidationException("Categoría inválida");
        }
        repository.delete(id);
    }

    private String validateName(String name, long excludingId) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new ValidationException("El nombre de la categoría es obligatorio");
        }
        if (normalizedName.length() > MAX_NAME_LENGTH) {
            throw new ValidationException(
                    "El nombre no puede superar " + MAX_NAME_LENGTH + " caracteres");
        }
        if (repository.nameExists(normalizedName, excludingId)) {
            throw new ValidationException("Ya existe una categoría con ese nombre");
        }
        return normalizedName;
    }

    private void validateAppearance(String iconKey, String colorHex) {
        if (!CategoryIcon.isAllowed(iconKey)) {
            throw new ValidationException("Selecciona un icono válido");
        }
        if (colorHex == null || !HEX_COLOR.matcher(colorHex).matches()) {
            throw new ValidationException("Selecciona un color hexadecimal válido");
        }
    }
}

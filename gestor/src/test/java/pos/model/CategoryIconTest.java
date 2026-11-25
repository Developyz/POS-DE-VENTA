package pos.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kordamp.ikonli.fontawesome6.FontAwesomeSolid;

class CategoryIconTest {
    @Test
    void categoryDisplayLiteralsAreSupportedAndPersistedKeysStillResolve() {
        for (CategoryIcon icon : CategoryIcon.options()) {
            assertDoesNotThrow(
                    () -> FontAwesomeSolid.findByDescription(icon.displayLiteral()),
                    icon.name());
            assertEquals(icon, CategoryIcon.fromKey(icon.key()));
        }

        assertEquals(
                "fas-birthday-cake",
                CategoryIcon.fromKey("fas-cake-candles").displayLiteral());
        assertEquals(
                "fas-shopping-basket",
                CategoryIcon.fromKey("fas-basket-shopping").displayLiteral());
    }
}

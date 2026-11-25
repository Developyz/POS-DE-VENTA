package pos;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.kordamp.ikonli.fontawesome6.FontAwesomeSolid;

class IconLiteralTest {
    private static final List<String> FXML_RESOURCES = List.of(
            "pos/primary.fxml",
            "pos/new-sale.fxml",
            "pos/products.fxml",
            "pos/categories.fxml",
            "pos/history.fxml");
    private static final Pattern ICON_LITERAL = Pattern.compile("iconLiteral=\"(fas-[^\"]+)\"");

    @Test
    void fxmlIconLiteralsExistInTheInstalledIkonliPack() throws IOException {
        for (String resource : FXML_RESOURCES) {
            try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
                assertNotNull(input, "Missing FXML resource: " + resource);
                String fxml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                Matcher literals = ICON_LITERAL.matcher(fxml);
                assertTrue(literals.find(), "No icon literals found in " + resource);
                do {
                    String literal = literals.group(1);
                    assertDoesNotThrow(
                            () -> FontAwesomeSolid.findByDescription(literal),
                            resource + ": " + literal);
                } while (literals.find());
            }
        }
    }
}

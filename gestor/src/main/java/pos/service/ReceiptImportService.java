package pos.service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;
import pos.model.*;
import pos.repository.*;

public class ReceiptImportService {
    private final ProductRepository repository = new ProductRepository();
    private final ProductService products = new ProductService(repository, new CategoryRepository());
    private static String normalized(String value) {
        return Normalizer.normalize(value.strip(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
    static boolean isProductHeader(String line) {
        String text=normalized(line);
        boolean quantity=text.matches(".*\\b(?:cantidad|cant)\\b.*"),total=text.contains("total");
        return text.contains("scripcion") && (quantity || total || text.contains("iva")) || quantity && total;
    }
    public List<ReceiptCandidate> candidates(String text) {
        if (text == null || text.length() > 100000) { throw new ValidationException("El texto admite hasta 100000 caracteres"); }
        var existing = repository.findByName("", false);
        var rows = new ArrayList<ReceiptCandidate>();
        String[] lines = text.split("\\R");
        int header = -1;
        for (int i=0;i<lines.length;i++) {
            String normalizedLine=normalized(lines[i]);
            if (isProductHeader(normalizedLine)) { header=i;break; }
        }
        boolean inTable=header>=0;
        for (int i=inTable ? header+1 : 0;i<lines.length;i++) {
            String line=lines[i].strip();
            if(line.isBlank() || !line.matches(".*\\p{L}.*")) {continue;}
            String norm=normalized(line).replaceFirst("^[^\\p{L}\\p{N}]+", "");
            if(norm.matches("^(?:tota[l!1]\\b|sub\\s*tota|guaranies\\b).*")) { if(inTable) {break;} else {continue;} }
            if(norm.matches("^(iva|r[.]?u[.]?c|fecha|hora|ticket|factura|efectivo|vuelto|cambio|descuento|telefono|tel|cajero|gracias|cantidad|cant[.]|descripcion|direccion|p[.]?u[.:]?|timbrado|validez|condicion|vendedor|razon social|nombre de fantasia|original|duplicado|triplicado)\\b.*")) {continue;}
            int next=i+1;
            while(next<lines.length && lines[next].isBlank()) {next++;}
            boolean nextIsPrice=next<lines.length && normalized(lines[next]).matches("^p[.]?u[.:]?.*");
            long numericFields=java.util.regex.Pattern.compile("(?<![\\p{L}0-9])[0-9]+(?:[.,][0-9]+)*").matcher(line).results().count();
            long nextNumbers=next<lines.length ? java.util.regex.Pattern.compile("[0-9]+(?:[.,][0-9]+)*").matcher(lines[next]).results().count() : 0;
            boolean presentation=norm.matches(".*[0-9]+\\s*(?:gr?\\.?|kg|ml|lt?|cc|un|und)\\b.*");
            if(!nextIsPrice && numericFields<2 && !presentation && nextNumbers<3) {continue;}
            String name=line.replaceFirst("(?i)^(?:[0-9]{5,}|[a-z][a-z0-9-]{4,}[0-9][a-z0-9-]*|nul[l1])\\s+", "");
            name=name.replaceFirst("\\s{2,}[0-9][0-9.,]*(?:\\s+[0-9][0-9.,%]*)+\\s*$", "").strip();
            if(!inTable && name.equals(line)) {name=name.replaceFirst("\\s+[0-9][0-9.,]*\\s*$", "").strip();}
            name=name.replaceFirst("^[^\\p{L}\\p{N}]+", "").strip();
            if(!name.matches(".*\\p{L}{3}.*")) {continue;}
            ReceiptAmounts amounts = new ReceiptAmountParser().inline(line);
            String sourceLine=line;
            if(next<lines.length && (nextIsPrice || nextNumbers>=3)) {
                ReceiptAmounts following=new ReceiptAmountParser().unitPriceLine(lines[next]);
                if(following.unitCost()!=null && (nextIsPrice || !amounts.consistent())) { amounts=following; sourceLine=line+"\n"+lines[next].strip(); }
            }
            String key = normalized(name);
            String match = existing.stream().filter(product -> normalized(product.name()).equals(key))
                    .map(product -> product.name() + (product.active() ? " (ya existe)" : " (inactivo)"))
                    .findFirst().orElse("Revisar posible producto nuevo");
            rows.add(new ReceiptCandidate(sourceLine, name, match, amounts));
            if (rows.size() > 500) { throw new ValidationException("El ticket admite hasta 500 filas para revisar"); }
        }
        return List.copyOf(rows);
    }
    public ReceiptCatalogSnapshot catalogSnapshot() {
        return new ReceiptCatalogSnapshot(repository.findByName("", false), new CategoryRepository().findAll());
    }

    /** Pure preview against one snapshot; no query is performed on every keystroke. */
    public List<ReceiptRowReview> review(List<ReceiptProductDraft> drafts, ReceiptCatalogSnapshot catalog) {
        if (drafts == null || drafts.size() > 500) { throw new ValidationException("Revisa hasta 500 productos por ticket"); }
        var activeCategories = catalog.categories().stream().filter(Category::active).map(Category::id).collect(java.util.stream.Collectors.toSet());
        var existing = new HashMap<String, Product>();
        for (var product : catalog.products()) { existing.put(ProductIdentity.key(product), product); }
        var selectedKeys = new HashMap<String, List<Integer>>();
        for (int index=0;index<drafts.size();index++) {
            var draft=drafts.get(index);
            if (draft.selected() && draft.name()!=null && !draft.name().isBlank() && draft.categoryId()>0 && draft.saleUnit()!=null) {
                selectedKeys.computeIfAbsent(ProductIdentity.key(draft.name(),draft.categoryId(),draft.saleUnit()), key -> new ArrayList<>()).add(index+1);
            }
        }
        var reviews = new ArrayList<ReceiptRowReview>();
        for (int index=0;index<drafts.size();index++) {
            var draft = drafts.get(index); var errors = new ArrayList<String>();
            try { ProductRules.validateName(draft.name()); } catch (ValidationException exception) { errors.add(exception.getMessage()); }
            if (!activeCategories.contains(draft.categoryId())) { errors.add("Selecciona una categoría activa"); }
            if (draft.saleUnit()==null) { errors.add("Selecciona la modalidad de venta"); }
            try { ProductRules.receiptPrice(draft.salePrice()); } catch (ValidationException exception) { errors.add(exception.getMessage()); }
            String match = "Sin coincidencia exacta en el catálogo; revisa nombre y presentación";
            if (draft.name()!=null && !draft.name().isBlank() && draft.categoryId()>0 && draft.saleUnit()!=null) {
                String key=ProductIdentity.key(draft.name(),draft.categoryId(),draft.saleUnit());
                var product=existing.get(key);
                if(product!=null) {
                    match="Ya existe: «"+product.name()+"» ("+(product.active()?"activo":"inactivo")+"). Revisa el catálogo; esta carga no actualiza productos existentes.";
                    errors.add(match);
                }
                var repeated=selectedKeys.getOrDefault(key,List.of());
                if(draft.selected() && repeated.size()>1) { errors.add("Repetido entre las filas seleccionadas "+repeated+". Deja marcada solo una."); }
            } else { match="Completa nombre, categoría y modalidad para comprobar coincidencias"; }
            reviews.add(new ReceiptRowReview(index+1,errors,match));
        }
        return List.copyOf(reviews);
    }

    public int saveReviewed(List<ReceiptProductDraft> drafts) {
        var catalog=catalogSnapshot();
        var reviews=review(drafts,catalog);
        for(int index=0;index<drafts.size();index++) {
            if(drafts.get(index).selected() && !reviews.get(index).valid()) {
                throw new ReceiptReviewException(catalog,reviews,"Fila "+(index+1)+": "+String.join("; ",reviews.get(index).errors()));
            }
        }
        var selected = new ArrayList<Product>();
        for(var draft:drafts) {
            if(!draft.selected()) {continue;}
            var price=ProductRules.receiptPrice(draft.salePrice());
            selected.add(new Product(0,draft.categoryId(),draft.name(),draft.saleUnit(),
                    draft.saleUnit()==SaleUnit.UNIT ? price : null,draft.saleUnit()==SaleUnit.WEIGHT ? price : null,true));
        }
        if(selected.isEmpty()) {throw new ValidationException("Selecciona al menos un producto revisado");}
        try { return products.importProducts(selected); }
        catch (RepositoryException exception) {
            // The repository still guards races between preview and commit atomically.
            var latest=catalogSnapshot();var latestReviews=review(drafts,latest);
            for(int index=0;index<drafts.size();index++) {
                if(drafts.get(index).selected() && !latestReviews.get(index).valid()) {
                    throw new ReceiptReviewException(latest,latestReviews,"El catálogo cambió. Fila "+(index+1)+": "+String.join("; ",latestReviews.get(index).errors()));
                }
            }
            throw exception;
        }
    }
}

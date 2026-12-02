package pos.service;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import pos.model.ReceiptAmounts;

/** Extracts reference amounts only. Never supplies the catalog's sale price. */
public class ReceiptAmountParser {
    private static final Pattern NUMBER=Pattern.compile("(-?[0-9]+(?:[.,][0-9]+)*[.,]?)(\\s*%)?");
    public ReceiptAmounts unitPriceLine(String line) {
        if(line==null || line.isBlank() || line.replaceAll("[^\\p{L}]","").length()>6) {return ReceiptAmounts.missing();}
        var values=new ArrayList<String>();var matcher=NUMBER.matcher(line);
        while(matcher.find()) {if(matcher.group(2)==null) {values.add(matcher.group(1).replaceFirst("[.,]$",""));}}
        if(values.size()!=3 && values.size()!=4) {return ReceiptAmounts.missing();}
        try {
            long cost=amount(values.get(0)), total=amount(values.get(values.size()-1));
            BigDecimal quantity=quantity(values.get(1));
            var result=new ReceiptAmounts(quantity,cost,total,"");
            boolean explicit=line.strip().matches("(?i)^p[.\\s]*u[\\s:.,].*");
            String note=!result.consistent() ? "No coincide: cantidad x precio unitario no da el total"
                    : explicit ? "Importes coherentes; revisar nombre y presentacion"
                    : "Importes coherentes, pero revisar el orden de columnas detectado";
            if(values.size()==4) {note += ". Cifra intermedia no interpretada";}
            if(values.get(1).contains(",") || values.get(1).contains(".")) {note += ". Cantidad con separador: confirmar";}
            return new ReceiptAmounts(quantity,cost,total,note);
        } catch(IllegalArgumentException | ArithmeticException exception) {return ReceiptAmounts.missing();}
    }
    public static long amount(String value) {
        if(value==null) {throw new IllegalArgumentException();}
        String text=value.strip();
        // Guaranies are whole amounts; accept printed zero cents, never round fractions.
        if(text.matches("[0-9]+[.,]00|[0-9]{1,3}(?:\\.[0-9]{3})+,00|[0-9]{1,3}(?:,[0-9]{3})+\\.00")) text=text.substring(0,text.length()-3);
        if(!text.matches("[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,3}(?:\\.[0-9]{3})+")) {throw new IllegalArgumentException();}
        return new BigDecimal(text.replace(",","").replace(".","")).longValueExact();
    }
    private BigDecimal quantity(String value) {
        if(!value.matches("[0-9]+(?:[.,][0-9]{1,3})?")) {throw new IllegalArgumentException();}
        BigDecimal quantity=new BigDecimal(value.replace(',','.'));
        if(quantity.signum()<=0) {throw new IllegalArgumentException();}
        return quantity;
    }
    public ReceiptAmounts inline(String nameLine) {
        var match=Pattern.compile("^(?<name>.*?\\p{L}.*?)\\s+([0-9]+(?:[.,][0-9]{1,3})?)\\s+([0-9][0-9.,]*)(?:\\s+[0-9]+(?:[.,][0-9]+)?\\s*%)?\\s+([0-9][0-9.,]*)\\s*$").matcher(nameLine);
        if(!match.matches()) {return ReceiptAmounts.missing();}
        // A trailing number in the description can be an extra tax/code/amount column.
        // Multiplication alone cannot choose between quantity and cost (it is commutative).
        if(match.group("name").strip().matches(".*(?:^|\\s)-?[0-9][0-9.,]*$")) {
            return new ReceiptAmounts(null,null,null,"Orden de columnas ambiguo; revisa cantidad, costo e IVA en la foto");
        }
        try {
            var quantity=quantity(match.group(2));long cost=amount(match.group(3)),total=amount(match.group(4));
            var value=new ReceiptAmounts(quantity,cost,total,"");
            if(!value.consistent()) {return ReceiptAmounts.missing();}
            return new ReceiptAmounts(quantity,cost,total,"Importes coherentes; confirmar orden cantidad / precio / total");
        } catch(IllegalArgumentException | ArithmeticException exception) {return ReceiptAmounts.missing();}
    }
}

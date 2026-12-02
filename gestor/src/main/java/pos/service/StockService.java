package pos.service;

import java.util.*;
import pos.model.*;
import pos.repository.StockRepository;

public class StockService {
    private final StockRepository repository;
    public StockService(StockRepository repository) {this.repository=repository;}
    public static Long initialAmount(String text) {
        if(text==null || text.isBlank()) return null;
        return parseAmount(text,true);
    }
    public static long parseAmount(String text,boolean allowZero) {
        try {
            if(text==null || !text.strip().matches("[0-9]+")) throw new NumberFormatException();
            long amount=Long.parseLong(text.strip());
            if(amount<0 || (!allowZero && amount==0)) throw new NumberFormatException();
            return amount;
        } catch(NumberFormatException exception) {throw new ValidationException(allowZero?"Ingresa una cantidad entera de cero o más.":"Ingresa una cantidad entera mayor que cero.");}
    }
    public void adjust(long productId,SaleUnit unit,StockOperation operation,long amount,String reason) {
        if(productId<=0 || unit==null || operation==null) throw new ValidationException("Selecciona un producto y una operación.");
        if(amount<0 || (amount==0 && operation!=StockOperation.INITIAL && operation!=StockOperation.COUNT)) throw new ValidationException("Revisa la cantidad del movimiento.");
        if(reason==null || reason.isBlank() || reason.strip().length()>200) throw new ValidationException("Indica un motivo de entre 1 y 200 caracteres.");
        repository.adjust(productId,unit,operation,amount,reason.strip(),null,false);
    }
    public void adjust(Product snapshot,StockOperation operation,long amount,String reason) {
        if(snapshot==null || snapshot.id()<=0 || operation==null || amount<0
                || (amount==0 && operation!=StockOperation.INITIAL && operation!=StockOperation.COUNT)) throw new ValidationException("Revisa la cantidad y la operación.");
        if(reason==null || reason.isBlank() || reason.strip().length()>200) throw new ValidationException("Indica un motivo de entre 1 y 200 caracteres.");
        repository.adjust(snapshot.id(),snapshot.saleUnit(),operation,amount,reason.strip(),snapshot.stockAmount(),true);
    }
    public List<StockMovement> history(long productId) {return repository.history(productId);}
    public static List<String> shortages(List<SaleDetail> details,List<Product> products) {
        var requested=new LinkedHashMap<Long,Long>();
        for(var detail:details) requested.merge(detail.productId(),detail.quantity()!=null?detail.quantity().longValue():detail.grams().longValue(),Math::addExact);
        var warnings=new ArrayList<String>();
        for(var product:products) {
            Long quantity=requested.get(product.id());
            if(quantity!=null && product.stockAmount()!=null && quantity>product.stockAmount())
                warnings.add(product.name()+": disponible "+StockAmounts.format(product.stockAmount(),product.saleUnit())
                        +", solicitado "+StockAmounts.format(quantity,product.saleUnit())+".");
        }
        return warnings;
    }
}

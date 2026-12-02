package pos.ui;

import java.util.Collection;
import javafx.scene.control.*;
import javafx.scene.text.*;

/** Preserve full names and monetary digits, using horizontal scroll only when needed. */
public final class TableReadability {
    private TableReadability() { }

    public static <S> void wrap(TableColumn<S,String> column) {
        column.setCellFactory(ignored -> new TableCell<>() {
            private final Label content=new Label();
            {
                content.setWrapText(true);
                content.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
                content.prefWidthProperty().bind(column.widthProperty().subtract(18));
                content.getStyleClass().add("readable-table-text");
                prefHeightProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                        () -> content.prefHeight(Math.max(1,column.getWidth()-18))+getInsets().getTop()+getInsets().getBottom(),
                        content.textProperty(),content.fontProperty(),column.widthProperty(),insetsProperty()));
                setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
            }
            @Override protected void updateItem(String value,boolean empty) {
                super.updateItem(value,empty);setText(null);
                content.setText(empty?"":value);setGraphic(empty?null:content);
                setTooltip(empty||value==null?null:new Tooltip(value));
            }
        });
    }

    public static <S> void money(TableColumn<S,String> column,Collection<S> rows,double floor) {
        double width=floor;
        for(S row:rows) {
            String value=column.getCellData(row);
            if(value==null) continue;
            var text=new Text(value);text.setFont(Font.font("Segoe UI",FontWeight.BOLD,12));
            width=Math.max(width,Math.ceil(text.getLayoutBounds().getWidth())+24);
        }
        column.setMinWidth(width);column.setPrefWidth(width);
        if(!column.getStyleClass().contains("money-column")) column.getStyleClass().add("money-column");
    }

    public static <S> void flexible(TableView<S> table,TableColumn<S,?> main,double minimum) {
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        main.setMinWidth(minimum);
        table.widthProperty().addListener((o,old,width) -> size(table,main,minimum));
        size(table,main,minimum);
    }

    public static <S> void size(TableView<S> table,TableColumn<S,?> main,double minimum) {
        double fixed=table.getVisibleLeafColumns().stream().filter(c -> c!=main).mapToDouble(TableColumn::getPrefWidth).sum();
        main.setPrefWidth(Math.max(minimum,table.getWidth()-fixed-22));
    }
}

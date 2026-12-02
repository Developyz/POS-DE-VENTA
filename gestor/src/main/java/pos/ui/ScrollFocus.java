package pos.ui;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;

/** Focus navigation must also reveal the active input inside a scrolled form. */
public final class ScrollFocus {
    private ScrollFocus() { }

    public static void focus(ScrollPane pane,Control control) {
        control.requestFocus();
        if(control instanceof TextInputControl text) text.selectAll();
        reveal(pane,control);
        Platform.runLater(() -> {
            if(control.isFocused() && control.getScene()==pane.getScene()) reveal(pane,control);
        });
    }

    private static void reveal(ScrollPane pane,Control control) {
        Node content=pane.getContent();
        if(content==null || pane.getScene()==null || control.getScene()!=pane.getScene() || !pane.isVisible()) return;
        var root=pane.getScene().getRoot();root.applyCss();root.layout();
        double height=pane.getViewportBounds().getHeight();
        double overflow=content.getLayoutBounds().getHeight()-height;
        double span=pane.getVmax()-pane.getVmin();
        if(overflow<=0 || height<=0 || span<=0) return;
        var target=content.sceneToLocal(control.localToScene(control.getBoundsInLocal()));
        double offset=(pane.getVvalue()-pane.getVmin())/span*overflow;
        double next=offset;
        if(target.getMinY()<offset+8) next=target.getMinY()-8;
        else if(target.getMaxY()>offset+height-8) next=target.getMaxY()-height+8;
        pane.setVvalue(pane.getVmin()+Math.max(0,Math.min(1,next/overflow))*span);
        pane.layout();
    }
}

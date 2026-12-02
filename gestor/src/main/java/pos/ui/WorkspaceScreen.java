package pos.ui;

/** Session state is kept while changing screens, but is not a disk backup. */
public interface WorkspaceScreen {
    default void onShown() { }
    default boolean hasPendingWork() { return false; }
    default boolean canLeave() { return true; }
    default boolean isBusy() { return false; }
}

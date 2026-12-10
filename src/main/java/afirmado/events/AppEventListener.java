package afirmado.events;

/**
 * Defines the observer contract for receiving application events in the Observer
 * pattern.
 */
@FunctionalInterface
public interface AppEventListener {
    /**
     * Called whenever a registered application event is published
     * to this listener.
     *
     * @param event the application event received
     */
    void onEvent(AppEvent event);
}

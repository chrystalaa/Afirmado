package afirmado.events;

/**
 * AppEventListener: Defines the contract for classes that listen to app events.
 * 
 * Serves as the Observer interface in Observer design pattern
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

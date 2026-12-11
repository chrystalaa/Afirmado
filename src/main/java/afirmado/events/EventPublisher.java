package afirmado.events;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Registers and notifies application event listeners as the subject in the Observer
 * pattern.
 *
 * Isolates listener runtime failures from the publishing operation.
 */
public class EventPublisher {
    
    private static final Logger LOGGER = Logger.getLogger(EventPublisher.class.getName());
    private final List<AppEventListener> listeners;

    public EventPublisher(){
        this.listeners = new ArrayList<>();
    }
    
    /**
     * Registers a listener to receive application events.
     *
     * @param listener the listener to register
     */
    public void addListener(AppEventListener listener) {
        Objects.requireNonNull(listener);

        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    /**
     * Removes a registered listener.
     *
     * @param listener the listener to remove
     */
    public void removeListener(AppEventListener listener) {
        listeners.remove(listener);
    }

    /**
     * Notifies all registered listeners of an application event.
     *
     * @param event the application event to publish
     */
    public void publish(AppEvent event) {
        Objects.requireNonNull(event);

        for (AppEventListener listener : List.copyOf(listeners)) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException e) {
                // An observer failure must not change the result of a completed operation.
                // Warn without logging event data or potentially sensitive exception messages.
                LOGGER.warning("Observer failed for " + event.getType()
                        + " (" + e.getClass().getSimpleName() + ").");
            }
        }
    }
}

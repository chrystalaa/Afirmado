package afirmado.events;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * EventPublisher: Manages application event listeners
 * and distributes events to registered listeners.
 * 
 * Serves as the subject in the Observer design pattern.
 */
public class EventPublisher {
    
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
            listener.onEvent(event);
        }
    }
}

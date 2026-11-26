package afirmado.events;

import java.time.Instant;
import java.util.Objects;

/**
 * AppEvent: Represnts an event that occured within the application.
 * It will contain its type, description, and timestamp.
 * 
 * Used to communicate application activities to listeners 
 */

public class AppEvent {
    private final AppEventType type;
    private final String description;
    private final Instant timestamp;

    public AppEvent(AppEventType type, String description){
        this.type = Objects.requireNonNull(type);
        this.description = Objects.requireNonNull(description);
        this.timestamp = Instant.now();
    }

    public AppEventType getType(){
        return type;
    }
    
    public String getDescription(){
        return description;
    }
    
    public Instant getTimestamp(){
        return timestamp;
    }
}

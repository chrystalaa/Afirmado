package afirmado.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the event publishing and listener notification
 * mechanisms of the Observer design pattern.
 * 
 * <p>Test cases:</p>
 * <ul>
 *     <li>TC01 - Verify that a registered listener receives events.</li>
 *     <li>TC02 - Verify that multiple listeners receive events.</li>
 *     <li>TC03 - Verify that removed listeners no longer receive events.</li>
 *     <li>TC04 - Verify that publishing without listeners is safe.</li>
 *     <li>TC05 - Verify that listeners receive the original event object.</li>
 * </ul>
 */
public class EventPublisherTest {

    private EventPublisher eventPublisher;
    private AppEvent event;

    // Initialize independently before each test
    @BeforeEach
    void setUp() {
        eventPublisher = new EventPublisher();

        event = new AppEvent(
                AppEventType.VERIFICATION_COMPLETED,
                "Document verification completed.");
    }

    @Test // TC01
    void testNotifyRegisteredListener() {

        List<AppEvent> receivedEvents = new ArrayList<>();

        eventPublisher.addListener(
                receivedEvent -> receivedEvents.add(receivedEvent));

        eventPublisher.publish(event);

        assertEquals(1, receivedEvents.size());
    }

    @Test // TC02
    void testNotifyMultipleListeners() {

        List<AppEvent> firstEvents = new ArrayList<>();
        List<AppEvent> secondEvents = new ArrayList<>();

        eventPublisher.addListener(
                receivedEvent -> firstEvents.add(receivedEvent));

        eventPublisher.addListener(
                receivedEvent -> secondEvents.add(receivedEvent));

        eventPublisher.publish(event);

        assertEquals(1, firstEvents.size());
        assertEquals(1, secondEvents.size());
    }

    @Test // TC03
    void testDoNotNotifyRemovedListener() {

        List<AppEvent> receivedEvents = new ArrayList<>();

        AppEventListener listener =
                receivedEvent -> receivedEvents.add(receivedEvent);

        eventPublisher.addListener(listener);
        eventPublisher.removeListener(listener);

        eventPublisher.publish(event);

        assertEquals(0, receivedEvents.size());
    }

    @Test // TC04
    void testPublishWithoutListeners() {

        assertDoesNotThrow(() ->
                eventPublisher.publish(event));
    }

    @Test
    void testObserverFailureDoesNotPreventOtherNotifications() {
        List<AppEvent> receivedEvents = new ArrayList<>();
        eventPublisher.addListener(ignored -> { throw new IllegalStateException("Test failure"); });
        eventPublisher.addListener(receivedEvents::add);

        assertDoesNotThrow(() -> eventPublisher.publish(event));
        assertEquals(1, receivedEvents.size());
        assertSame(event, receivedEvents.get(0));
    }

    @Test // TC05
    void testPassOriginalEventToListener() {

        List<AppEvent> receivedEvents = new ArrayList<>();

        eventPublisher.addListener(
                receivedEvent -> receivedEvents.add(receivedEvent));

        eventPublisher.publish(event);

        assertEquals(1, receivedEvents.size());
        assertSame(event, receivedEvents.get(0));
    }

    // TC06 - Verify that duplicate listeners are not registered.
    @Test
    void testDoNotRegisterDuplicateListener() {

        List<AppEvent> receivedEvents = new ArrayList<>();

        AppEventListener listener =
                receivedEvent -> receivedEvents.add(receivedEvent);

        eventPublisher.addListener(listener);
        eventPublisher.addListener(listener);

        eventPublisher.publish(event);

        assertEquals(1, receivedEvents.size());
    }

    // TC07 - Verify that null listeners are rejected.
    @Test
    void testRejectNullListener() {

        assertThrows(
                NullPointerException.class,
                () -> eventPublisher.addListener(null));
    }

    // TC08 - Verify that null events are rejected.
    @Test
    void testRejectNullEvent() {

        assertThrows(
                NullPointerException.class,
                () -> eventPublisher.publish(null));
    }
}
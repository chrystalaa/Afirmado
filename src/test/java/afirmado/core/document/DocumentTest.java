
package afirmado.core.document;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import afirmado.exceptions.document.EmptyDocumentException;

/**
 * Tests document construction, signature status, input validation and
 * defensive copying of byte arrays.
 */
class DocumentTest {

    private final byte[] content = "Test document".getBytes();

    private final byte[] signature = "Test signature".getBytes();

    private final LocalDateTime timestamp =
        LocalDateTime.of(2026, 12, 10, 10, 30);

    @Test
    void shouldCreateUnsignedDocument() {

        Document document = new Document(content);

        assertArrayEquals(content, document.getContent());
        assertFalse(document.isSigned());
        assertEquals(
            DocumentStatus.READY_FOR_SIGNING,
            document.getStatus()
        );
        assertTrue(document.getSignature().isEmpty());
        assertNotNull(document.getCreatedAt());
    }

    @Test
    void shouldCreateDocumentWithSignature() {

        Document document = new Document(
            content,
            signature,
            timestamp
        );

        assertArrayEquals(content, document.getContent());
        assertTrue(document.isSigned());

        assertEquals(
            DocumentStatus.READY_FOR_VERIFICATION,
            document.getStatus()
        );

        assertArrayEquals(
            signature,
            document.getSignature().orElseThrow()
        );

        assertEquals(timestamp, document.getCreatedAt());
    }

    @Test
    void shouldRejectNullContent() {

        assertThrows(
            EmptyDocumentException.class,
            () -> new Document(null)
        );
    }

    @Test
    void shouldRejectEmptyContent() {

        assertThrows(
            EmptyDocumentException.class,
            () -> new Document(new byte[0])
        );
    }

    @Test
    void shouldRejectEmptySignature() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new Document(
                content,
                new byte[0],
                timestamp
            )
        );
    }

    @Test
    void shouldRejectNullCreationTime() {

        assertThrows(
            NullPointerException.class,
            () -> new Document(content, signature, null)
        );
    }

    @Test
    void shouldReturnUnsignedStatus() {

        Document document = new Document(
            content,
            null,
            timestamp
        );

        assertEquals(
            DocumentStatus.READY_FOR_SIGNING,
            document.getStatus()
        );
    }

    @Test
    void shouldReturnSignedStatus() {

        Document document = new Document(
            content,
            signature,
            timestamp
        );

        assertEquals(
            DocumentStatus.READY_FOR_VERIFICATION,
            document.getStatus()
        );
    }

    @Test
    void shouldCreateNewDocumentWithSignature() {

        Document original = new Document(
            content,
            null,
            timestamp
        );

        Document signed = original.withSignature(signature);

        assertFalse(original.isSigned());
        assertTrue(signed.isSigned());

        assertEquals(
            DocumentStatus.READY_FOR_SIGNING,
            original.getStatus()
        );

        assertEquals(
            DocumentStatus.READY_FOR_VERIFICATION,
            signed.getStatus()
        );

        assertEquals(timestamp, signed.getCreatedAt());

        assertArrayEquals(content, signed.getContent());

        assertArrayEquals(
            signature,
            signed.getSignature().orElseThrow()
        );
    }

    @Test
    void shouldRejectNullSignatureWhenUsingWithSignature() {

        Document document = new Document(content);

        assertThrows(
            IllegalArgumentException.class,
            () -> document.withSignature(null)
        );
    }

    @Test
    void shouldDefensivelyCopyContent() {

        byte[] originalContent = content.clone();

        Document document = new Document(originalContent);

        originalContent[0] = 0;

        assertArrayEquals(content, document.getContent());

        byte[] retrievedContent = document.getContent();

        retrievedContent[0] = 0;

        assertArrayEquals(content, document.getContent());
    }

    @Test
    void shouldDefensivelyCopySignature() {

        byte[] originalSignature = signature.clone();

        Document document = new Document(
            content,
            originalSignature,
            timestamp
        );

        originalSignature[0] = 0;

        assertArrayEquals(
            signature,
            document.getSignature().orElseThrow()
        );

        byte[] retrievedSignature =
            document.getSignature().orElseThrow();

        retrievedSignature[0] = 0;

        assertArrayEquals(
            signature,
            document.getSignature().orElseThrow()
        );
    }

    @Test
    void shouldPreserveCreationTimestamp() {

        Document document = new Document(
            content,
            null,
            timestamp
        );

        assertEquals(timestamp, document.getCreatedAt());
    }
}

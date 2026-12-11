
package afirmado.core.signature;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/**
 * Tests signature record validation, signing metadata and defensive copying
 * of signature bytes.
 */
class SignatureRecordTest {

    private final LocalDateTime signedAt =
        LocalDateTime.of(2026, 12, 10, 10, 30);

    @Test
    void shouldCreateValidSignatureRecord() {

        byte[] signature = {1, 2, 3};

        SignatureRecord record = new SignatureRecord(
            1,
            signature,
            "TestKey",
            "sha256withrsa",
            signedAt
        );

        assertEquals(1, record.documentId());
        assertArrayEquals(signature, record.signature());
        assertEquals("TestKey", record.keyAlias());
        assertEquals("SHA256WITHRSA", record.algorithm());
        assertEquals(signedAt, record.signedAt());
    }

    @Test
    void shouldRejectNonPositiveDocumentId() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new SignatureRecord(
                0, new byte[]{1}, "TestKey",
                "SHA256WITHRSA", signedAt
            )
        );
    }

    @Test
    void shouldRejectNullSignature() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new SignatureRecord(
                1, null, "TestKey",
                "SHA256WITHRSA", signedAt
            )
        );
    }

    @Test
    void shouldRejectEmptySignature() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new SignatureRecord(
                1, new byte[0], "TestKey",
                "SHA256WITHRSA", signedAt
            )
        );
    }

    @Test
    void shouldRejectBlankKeyAlias() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new SignatureRecord(
                1, new byte[]{1}, " ",
                "SHA256WITHRSA", signedAt
            )
        );
    }

    @Test
    void shouldRejectBlankAlgorithm() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new SignatureRecord(
                1, new byte[]{1}, "TestKey",
                " ", signedAt
            )
        );
    }

    @Test
    void shouldRejectNullSigningTime() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new SignatureRecord(
                1, new byte[]{1}, "TestKey",
                "SHA256WITHRSA", null
            )
        );
    }

    @Test
    void shouldReturnDefensiveCopyOfSignature() {

        SignatureRecord record = new SignatureRecord(
            1,
            new byte[]{1, 2, 3},
            "TestKey",
            "SHA256WITHRSA",
            signedAt
        );

        byte[] returnedSignature = record.signature();
        returnedSignature[0] = 99;

        assertArrayEquals(
            new byte[]{1, 2, 3},
            record.signature()
        );
    }

    @Test
    void shouldPreserveOriginalSignatureArray() {

        byte[] signature = {1, 2, 3};

        SignatureRecord record = new SignatureRecord(
            1,
            signature,
            "TestKey",
            "SHA256WITHRSA",
            signedAt
        );

        signature[0] = 99;

        assertArrayEquals(
            new byte[]{1, 2, 3},
            record.signature()
        );
    }
}

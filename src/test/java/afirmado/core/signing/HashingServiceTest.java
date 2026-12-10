package afirmado.core.signing;

import java.nio.charset.StandardCharsets;       // provide a standard character encoding, such as UTF-8
import java.security.MessageDigest;         // provides hashing related functionality
import java.security.NoSuchAlgorithmException;          // represents an error when requested hashing algorithm is not available

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import org.junit.jupiter.api.Test;

/**
 * Tests SHA-256 hash length, repeatability for identical documents and
 * differences between distinct documents.
 */
public class HashingServiceTest {

    // tests whether SHA-256 generates a hash
    @Test
    public void testHashGeneration() throws NoSuchAlgorithmException {

        HashingService service = new HashingService();      // creates an object or HashingService class

        // prepare sample document data
        byte[] documentData =
            "Afirmado test document".getBytes(StandardCharsets.UTF_8);

        byte[] hash = service.hash(documentData);       // generates the hash

        // checks if the generated hash contains 32 bytes
        assertEquals(32, hash.length);
    }

    // tests whether the same document produces the same hash
    @Test
    public void testHashConsistency() throws NoSuchAlgorithmException {

        HashingService service = new HashingService();      // creates the service

        // prepare the documentData using the same sample document
        byte[] documentData =
            "Afirmado test document".getBytes(StandardCharsets.UTF_8);

        // hash the document twice
        byte[] firstHash = service.hash(documentData);
        byte[] secondHash = service.hash(documentData);

        // compare the hashes, both hashes should be identical
        assertArrayEquals(firstHash, secondHash);
    }

    // tests whether different documents produce different hashes
    @Test
    public void testDifferentDocumentsProduceDifferentHashes()
            throws NoSuchAlgorithmException {

        HashingService service = new HashingService();      // creates the service

        // prepare two different documents
        byte[] firstDocument =
            "Original document".getBytes(StandardCharsets.UTF_8);
        byte[] secondDocument =
            "Modified document".getBytes(StandardCharsets.UTF_8);

        // generate both hashes
        byte[] firstHash = service.hash(firstDocument);
        byte[] secondHash = service.hash(secondDocument);

        // check if the hashes are different
        assertFalse(MessageDigest.isEqual(firstHash, secondHash));
    }
}

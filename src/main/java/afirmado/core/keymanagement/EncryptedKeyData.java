package afirmado.core.keymanagement;

/**
 * Used for storing the salt, iteration count, initialization vector, and 
 */
public record EncryptedKeyData(byte[] salt, int iterations, byte[] iv, byte[] encrypted) {}


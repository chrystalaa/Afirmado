package afirmado.core.keymanagement;

public record EncryptedKeyData(byte[] salt, int iterations, byte[] iv, byte[] encrypted) {}


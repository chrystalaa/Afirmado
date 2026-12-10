package afirmado.ui.components.keymanagement;

/**
 * Carries the alias, algorithm and password supplied by a key-management login.
 */
public record LoginResult(String username, String algo, char[] password) {}


package afirmado.ui.components.keymanagement;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import afirmado.core.keymanagement.PublicKeyStorageService;

/**
 * Scans local public and private key files by alias and prepares metadata for the key
 * table.
 *
 * Reads public-key bytes and private-key file timestamps without decrypting private
 * keys.
 */
public class KeyStoreScanner {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final PublicKeyStorageService publicKeyStorage = new PublicKeyStorageService();

    public record KeyMetadata(String keyId, String algorithm, String fingerprint,
                              String created, String privateModified) {
        public Object[] toRow() {
            return new Object[]{keyId, algorithm, fingerprint, created, privateModified, ""};
        }
    }

    private final Path publicDir;
    private final Path privateDir;

    public KeyStoreScanner(Path publicDir, Path privateDir) {
        this.publicDir = publicDir;
        this.privateDir = privateDir;
    }

    /**
     * Pairs public and private keys by alias and returns metadata for each valid pair.
     *
     * @return metadata for matched public and private key files
     * @throws IOException if the keystore directories cannot be read
     */
    public List<KeyMetadata> scan() throws IOException {
        Map<String, Path> pubs = index(publicDir, ".pub");
        Map<String, Path> privs = index(privateDir, ".key");
        List<KeyMetadata> result = new ArrayList<>();

        for (Map.Entry<String, Path> entry : pubs.entrySet()) {
            String alias = entry.getKey();
            try {
                Path priv = privs.remove(alias);
                result.add(readMetadata(alias, entry.getValue(), priv));
            } catch (Exception ex) {
                continue;
            }
        }

        return result;

    }

    private KeyMetadata readMetadata(String alias, Path pub, Path priv) throws Exception {
        byte[] der = Files.readAllBytes(pub);

        String fingerprint = HexFormat.ofDelimiter(":").withUpperCase()
                .formatHex(MessageDigest.getInstance("SHA-256").digest(der));

        BasicFileAttributes pubAttrs = Files.readAttributes(pub, BasicFileAttributes.class);
        String created = DATE_FMT.format(pubAttrs.creationTime().toInstant());

        // Private key file is only stat'd, never opened
        String privateModified = DATE_FMT.format(Files.getLastModifiedTime(priv).toInstant());

        return new KeyMetadata(alias, detectAlgorithm(der), fingerprint, created, privateModified);
    }

    private String detectAlgorithm(byte[] der) {
        try {
            return publicKeyStorage.loadKey(der).getAlgorithm();
        } catch (GeneralSecurityException e) {
            return "Unknown";
        }
    }

    /**
     * Maps alias to corresponding file extension
     */
    private Map<String, Path> index(Path dir, String extension) throws IOException {
        Map<String, Path> map = new TreeMap<>();

        if (!Files.isDirectory(dir)) {
            System.err.println("[KeyStoreScanner] Directory not found: " + dir.toAbsolutePath());
            return map;
        }

        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*" + extension)) {
            for (Path file : files) {
                if (!Files.isRegularFile(file)) continue;
                String name = file.getFileName().toString();
                map.put(name.substring(0, name.length() - extension.length()), file);
            }
        }
        return map;
    }
}
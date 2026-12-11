package afirmado.core.keymanagement;

import java.io.IOException;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;

import javax.crypto.spec.PBEParameterSpec;
import javax.crypto.EncryptedPrivateKeyInfo;
import javax.crypto.spec.IvParameterSpec;


/**
 * Encodes and decodes PBES2 encrypted private-key containers using the JCA/JCE
 * EncryptedPrivateKeyInfo format.
 */
public class PBES2KeyCodec {
    private static final String PBES2_ALGO = "PBEWithHmacSHA256AndAES_256";

    /**
     * Encodes encryption parameters and ciphertext as an EncryptedPrivateKeyInfo
     * container.
     *
     * @param d the encryption parameters and ciphertext
     * @return the encoded encrypted private-key container
     * @throws GeneralSecurityException if the encryption parameters or container cannot be encoded
     */
    public byte[] encode(EncryptedKeyData d) throws GeneralSecurityException {
        try {
            AlgorithmParameters pbe = AlgorithmParameters.getInstance(PBES2_ALGO);
            pbe.init(new PBEParameterSpec(d.salt(), d.iterations(), new IvParameterSpec(d.iv())));
            AlgorithmParameters pbes2 = AlgorithmParameters.getInstance("PBES2");
            pbes2.init(pbe.getEncoded());
            return new EncryptedPrivateKeyInfo(pbes2, d.encrypted()).getEncoded();
        } catch (IOException e) {
            throw new GeneralSecurityException("Failed to encode EncryptedPrivateKeyInfo", e);
        }
    }

    /**
     * Extracts the encryption parameters and ciphertext from a stored container.
     *
     * @param blob the encoded key container
     * @return the decoded salt, iteration count, IV and ciphertext
     * @throws GeneralSecurityException if the container or encryption parameters cannot be decoded
     */
    public EncryptedKeyData decode(byte[] blob) throws GeneralSecurityException {
        try {
            EncryptedPrivateKeyInfo epki = new EncryptedPrivateKeyInfo(blob);
            AlgorithmParameters pbe = AlgorithmParameters.getInstance(PBES2_ALGO);
            pbe.init(epki.getAlgParameters().getEncoded());
            PBEParameterSpec spec = pbe.getParameterSpec(PBEParameterSpec.class);
            byte[] iv = ((IvParameterSpec) spec.getParameterSpec()).getIV();
            return new EncryptedKeyData(spec.getSalt(), spec.getIterationCount(), iv, epki.getEncryptedData());
        } catch (IOException e) {
            throw new GeneralSecurityException("Malformed key file.", e);
        }
    }
}
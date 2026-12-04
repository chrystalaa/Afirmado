package afirmado.core.keymanagement;

import java.io.IOException;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;

import javax.crypto.spec.PBEParameterSpec;
import javax.crypto.EncryptedPrivateKeyInfo;
import javax.crypto.spec.IvParameterSpec;


public class PBES2KeyCodec {
    private static final String PBES2_ALGO = "PBEWithHmacSHA256AndAES_256";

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
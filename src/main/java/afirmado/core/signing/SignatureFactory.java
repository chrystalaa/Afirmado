package afirmado.core.signing;

// parent class for concrete factories
// defines a common method for creating SignatureService
public abstract class SignatureFactory {
    // whichever concrete factory runs, it will return an object that obeys the SignatureService 
    public abstract SignatureService createSignatureService();
}

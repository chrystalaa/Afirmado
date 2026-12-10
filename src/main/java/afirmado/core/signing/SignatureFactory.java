package afirmado.core.signing;

/**
 * parent class for concrete factories
 * defines a common method for creating SignatureService
 *
 * Defines the Factory Method for creating a SignatureService independently of its
 * concrete implementation.
 */
public abstract class SignatureFactory {
    /**
     * whichever concrete factory runs, it will return an object that obeys the SignatureService
     *
     * @return the concrete signature service
     */
    public abstract SignatureService createSignatureService();
}

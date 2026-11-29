package afirmado.core.signing;

public record SigningResult(
    long documentId, 
    String algorithm,
    byte[] documentHash,
    byte[] signature
) {
    //prevents the original arrays from being modified after creation
    public SigningResult{
        documentHash = documentHash.clone();
        signature = signature.clone();
    }
    
    // returns copies instead of exposing the original arrays
    @Override
    public byte[] documentHash(){
        return documentHash.clone();
    }

    @Override 
    public byte[] signature(){
        return signature.clone();
    }
}

// coordinator of the entire document signing process

package afirmado.core.signing;

import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.util.Objects;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;

public class SigningWorkflowService {

    private final DocumentManagement documentManagement;        // retrieves and saves documents
    private final HashingService hashingService;        // calculates the document hash
    private final SignatureServiceSelector serviceSelector;     // chooses RSA or ECDSA

    // constructor: initializes the required services
    public SigningWorkflowService(
            DocumentManagement documentManagement,
            HashingService hashingService,
            SignatureServiceSelector serviceSelector) {

        this.documentManagement = Objects.requireNonNull(
            documentManagement, "Document management is required."
        );

        this.hashingService = Objects.requireNonNull(
            hashingService, "Hashing service is required."
        );

        this.serviceSelector = Objects.requireNonNull(
            serviceSelector, "Signature service selector is required."
        );
    }

    // signs a stored document using the selected algorithm and private key.
    public SigningResult signDocument(
            long documentId,        // identifies whichstored document to sign
            String algorithm,       // chosen algorithm
            PrivateKey privateKey       // private key used to create the signature
    ) throws GeneralSecurityException {

        // input validation
        if (algorithm == null || algorithm.isBlank()) {
            throw new IllegalArgumentException("Algorithm is required.");
        }

        // validate the private key
        Objects.requireNonNull(privateKey, "Private key is required.");

        // retrieve the document using its ID
        StoredDocument stored = documentManagement.getDocument(documentId)
            .orElseThrow(() ->
                new IllegalArgumentException("Document not found.")
            );

        Document document = stored.document();      // retrieve the actual Document from the StoredDocument record

        // prevent signing a document that already has a signature
        // checking if the document is already signed
        if (document.isSigned()) {
            throw new IllegalStateException("Document is already signed.");
        }

        // get the original document content
        byte[] documentData = document.getContent();

        // calculate the document's SHA-256 hash
        byte[] documentHash = hashingService.hash(documentData);

        // select the appropriate signing service
        SignatureService signatureService =
            serviceSelector.createService(algorithm);

        // generate the digital signature
        // actual cryprographic signing happens
        byte[] signature = signatureService.sign(documentData, privateKey);

        // create a new signed Document object
        // Document class is immutable so withSignature() creates a new Document containing original content and generated signature
        Document signedDocument = document.withSignature(signature);

        // save the signed document
        boolean saved = documentManagement.storeSigned(
            documentId, signedDocument
        );

        if (!saved) {
            throw new IllegalStateException(
                "Could not save the signed document."
            );
        }

        // return the result of the signing operation
        return new SigningResult(
            documentId,
            algorithm.toUpperCase(),
            documentHash,
            signature
        );
    }
}

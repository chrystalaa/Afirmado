
# Afirmado

A Digital Signature and Document Verification System built with Java, Swing, Maven, and SQLite.

## Project Structure

```text
Afirmado/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── afirmado/
│   │   │       ├── Main.java
│   │   │       │
│   │   │       ├── core/
│   │   │       │   ├── keymanagement/
│   │   │       │   │   ├── KeyManagementService.java
│   │   │       │   │   ├── PrivateKeyStorageService.java
│   │   │       │   │   └── PublicKeyStorageService.java
│   │   │       │   │
│   │   │       │   ├── signing/
│   │   │       │   │   ├── ECDSASignatureFactory.java
│   │   │       │   │   ├── ECDSASignatureService.java
│   │   │       │   │   ├── HashingService.java
│   │   │       │   │   ├── RSASignatureFactory.java
│   │   │       │   │   ├── RSASignatureService.java
│   │   │       │   │   ├── SignatureFactory.java
│   │   │       │   │   ├── SignatureService.java
│   │   │       │   │   └── SignatureServiceSelector.java
│   │   │       │   │
│   │   │       │   ├── verification/
│   │   │       │   │   ├── VerificationReport.java
│   │   │       │   │   ├── VerificationResult.java
│   │   │       │   │   └── VerificationService.java
│   │   │       │   │
│   │   │       │   └── document/
│   │   │       │       ├── Document.java
│   │   │       │       ├── DocumentManagement.java
│   │   │       │       ├── DocumentStatus.java
│   │   │       │       └── StoredDocument.java
│   │   │       │
│   │   │       ├── persistence/
│   │   │       │   ├── keystore/
│   │   │       │   │
│   │   │       │   └── repository/
│   │   │       │       ├── DocumentRepository.java
│   │   │       │       └── SqlDocumentRepository.java
│   │   │       │
│   │   │       ├── audit/
│   │   │       │
│   │   │       ├── events/
│   │   │       │   ├── AppEvent.java
│   │   │       │   ├── AppEventListener.java
│   │   │       │   ├── AppEventType.java
│   │   │       │   └── EventPublisher.java
│   │   │       │
│   │   │       ├── exceptions/
│   │   │       │   ├── KeyDecryptionException.java
│   │   │       │   ├── KeyTypeMismatchException.java
│   │   │       │   │
│   │   │       │   └── document/
│   │   │       │       ├── DocumentStorageException.java
│   │   │       │       ├── EmptyDocumentException.java
│   │   │       │       └── UnsignedDocumentException.java
│   │   │       │
│   │   │       ├── util/
│   │   │       │
│   │   │       └── ui/
│   │   │           ├── MainFrame.java
│   │   │           ├── UITheme.java
│   │   │           │
│   │   │           ├── panels/
│   │   │           │   ├── NavigationPanel.java
│   │   │           │   ├── ReportPanel.java
│   │   │           │   ├── SigningPanel.java
│   │   │           │   └── VerificationPanel.java
│   │   │           │
│   │   │           └── components/
│   │   │
│   │   └── resources/
│   │
│   └── test/
│       └── java/
│           └── afirmado/
│               └── core/
│                   └── signing/
│                       ├── HashingServiceTest.java
│                       └── SignatureServiceTest.java
│
├── .gitignore
├── pom.xml
└── README.md
```

## Cryptographic Services

Afirmado supports digital document signing using RSA and ECDSA cryptographic algorithms. The signing implementation is organized around reusable services, factory classes, and a signing workflow.

### 1. SignatureService

`SignatureService` is an interface that defines the common operations for digital signatures:

- `sign()` – Generates a digital signature using the document data and a private key.
- `verify()` – Checks a digital signature using the document data, signature bytes, and a public key.

This interface allows different signature algorithms to follow the same service contract.

### 2. Supported Signature Algorithms

Afirmado currently supports two signature algorithms:

| Algorithm | Signature Scheme |
|---|---|
| RSA | SHA256withRSA |
| ECDSA | SHA256withECDSA |

Both implementations use Java's `java.security.Signature` API.

- **RSASignatureService** handles signing and verification using RSA.
- **ECDSASignatureService** handles signing and verification using ECDSA.

Both use a private key for signing and a public key for verification.

### 3. Factory Method Design Pattern

The project uses the Factory Method design pattern to create signature services.

- `SignatureFactory` declares the `createSignatureService()` method.
- `RSASignatureFactory` creates an `RSASignatureService`.
- `ECDSASignatureFactory` creates an `ECDSASignatureService`.

This separates service creation from the code that uses the services.

### 4. SignatureServiceSelector

`SignatureServiceSelector` selects the appropriate signature service based on the requested algorithm.

It accepts:

- `RSA` or `SHA256withRSA`
- `ECDSA` or `SHA256withECDSA`

Algorithm selection is case-insensitive. Unsupported or null algorithm values result in an `IllegalArgumentException`.

### 5. HashingService

`HashingService` uses Java's `MessageDigest` with the `SHA-256` algorithm to generate a document hash.

- Produces a 256-bit (32-byte) hash.
- Provides a consistent digest for document content.
- The hash is included in the `SigningResult`.

The signing algorithms also perform SHA-256 hashing internally as part of their respective signature schemes.

### 6. SigningWorkflowService

`SigningWorkflowService` coordinates the document-signing process:

1. Validates the selected algorithm, key alias, and private key.
2. Retrieves the selected document.
3. Checks whether the key alias has already signed identical document content.
4. Retrieves the document's original content.
5. Generates its SHA-256 hash using `HashingService`.
6. Selects the appropriate signature service.
7. Signs the document content using the private key.
8. Creates a `SignatureRecord` containing the document ID, signature, key alias, algorithm, and timestamp.
9. Saves the signature record through `DocumentManagement`.
10. Returns a `SigningResult` containing the document ID, algorithm, hash, and generated signature.

The original document content is not modified during signing.

### 7. Error Handling

The signing workflow handles invalid or missing inputs, including:

- Missing document.
- Missing private key.
- Invalid or unsupported algorithm.
- Duplicate signing attempts using the same key alias and identical document content.

Cryptographic errors are handled through Java's `GeneralSecurityException`.

### 8. Related Source Files

The cryptographic signing implementation is located in:

`src/main/java/afirmado/core/signing/`

- `SignatureService.java`
- `RSASignatureService.java`
- `ECDSASignatureService.java`
- `SignatureFactory.java`
- `RSASignatureFactory.java`
- `ECDSASignatureFactory.java`
- `SignatureServiceSelector.java`
- `HashingService.java`
- `SigningResult.java`
- `SigningWorkflowService.java`

The `SignatureRecord` class is located in:

`src/main/java/afirmado/core/signature/SignatureRecord.java`

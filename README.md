# Afirmado

**A Digital Signature and Document Verification System**

Afirmado is a local desktop application developed for CMSC 22 using Java, Swing, Maven, and SQLite. It supports digital document signing, signature and document-integrity verification, local key management, verification reports, and document, signature, and activity records.

## Features

- Generate RSA and EC key pairs and store both halves in the local keystore.
- Encrypt private keys using password-based encryption; unlock them internally for signing and protected key-management operations.
- Import documents, sign their original bytes, and export detached `.sig` files.
- Verify a selected document and detached signature against a locally stored public key; verification does not require private key decryption.
- Store multiple signatures for a document under different aliases, subject to duplicate-signing checks.
- Generate, persist, view, and export verification reports as text files.
- View document and signature records and audit activities for implemented event publishers.

## Requirements and execution

- JDK 25
- Apache Maven
- A desktop environment supporting Java Swing
- SQLite JDBC 3.45.1.0 (managed by Maven)
- JUnit Jupiter 5.14.1 (test dependency)

From the project root:

```bash
mvn clean test
mvn clean compile exec:java -Dexec.mainClass=afirmado.Main
```

The database is created locally as `afirmado.db`. The application stores key files under `src/main/java/afirmado/persistence/keystore/`, with separate `private/` and `public/` subdirectories. Run from the project root because these paths are relative. Runtime data and key files are excluded from version control.

## Cryptographic design

| Signature algorithm | Java signature scheme | Key generation |
|---|---|---|
| RSA | SHA256withRSA | RSA, 2048 bits |
| ECDSA | SHA256withECDSA | EC, secp256r1 (P-256) |

`HashingService` computes SHA-256 document hashes. The signature strategies sign original document bytes, using their own internal hashing as specified by their respective Java signature algorithms. Public keys are encoded in X.509 SubjectPublicKeyInfo format. Private keys are encoded as PKCS#8 and encrypted using PBKDF2-HMAC-SHA256 (600,000 iterations, 256-bit derived key, random salt) and AES-CBC with PKCS5 padding and a random IV, with PBES2 encoding.

The application uses a local-only key management model. It does not provide key import/export controls or support cross-device verification through its intended workflow. Both key files are stored locally; private key access requires a password. Documents, signatures, and verification reports may be exported or selected without transferring keys. A local-only workflow is not hardware-enforced device binding: copying the underlying key files is technically possible for a person with filesystem access.

## Architecture

```text
src/main/java/afirmado/
├── Main.java                  Application initialization and dependency wiring
├── core/
│   ├── document/              Document model and management
│   ├── keymanagement/         Key generation, storage, encryption, and management
│   ├── signature/             Signature records
│   ├── signing/               Signature strategies, factories, registry, and workflow
│   └── verification/          Verification workflow, reports, and report export
├── persistence/
│   ├── database/              Database connectivity
│   ├── repository/            Repository contracts and SQLite implementations
│   └── keystore/              Local runtime key files (not committed)
├── events/                    Application event publisher and listener contract
├── audit/                     Activity management and audit listener
├── exceptions/                Domain-specific exceptions
└── ui/                        Swing frame, panels, and reusable components
src/test/java/afirmado/         Automated tests
```

### Object-oriented design

- **Encapsulation:** `Document` and `SignatureRecord` defensively copy mutable byte arrays; `VerificationReport` has final fields and a private constructor.
- **Abstraction:** `SignatureService`, `SignatureFactory`, `AppEventListener`, and repository interfaces define contracts independently of concrete implementations.
- **Inheritance:** RSA and ECDSA factories extend `SignatureFactory`; custom Swing panels extend Swing components.
- **Polymorphism:** signing and verification invoke the common `SignatureService` contract; repositories and event listeners can be substituted through their interfaces.

### Design patterns

| Pattern | Implementation |
|---|---|
| Strategy | `SignatureService` and its RSA/ECDSA implementations; registered key generator initializers also act as strategies. |
| Factory Method | `SignatureFactory`, `RSASignatureFactory`, and `ECDSASignatureFactory` create signature strategies. |
| Observer | `EventPublisher` dispatches application events to `AppEventListener` implementations such as `AuditLogger`. |
| Builder | `VerificationReport.Builder` constructs and validates reports. |

### Algorithm extensibility

`SignatureServiceSelector` registers signature factories, key mappings, aliases, and display metadata. `KeyPairFactory` registers key generation initializers; the public and private key storage services reuse its registered algorithm list. `Main` shares a selector between the signing and verification workflows. The signing panel creates its algorithm cards dynamically from algorithms supported by both registries.

An additional signature algorithm requires a compatible key generator, signature strategy, factory, and registration metadata. The integration suite demonstrates this with a test-only Ed25519 extension; Ed25519 is not a production-supported option. The current registry assumes one default signature scheme per key type and registration before GUI construction.

## Testing

Run `mvn clean test` to execute the automated suite. The recorded regression run on December 10, 2026 passed 132 tests with zero failures, errors, or skips. These results include signing, verification, key management, report persistence/export, Observer events, GUI component tests, and RSA/ECDSA/Ed25519 cryptographic integration. The document management test class is currently empty; document behavior is exercised indirectly by workflow and component tests. Full manual GUI integration testing was deferred.

## Scope and limitations

- RSA and ECDSA are the supported production signature algorithms. Ed25519 is a test-only extension.
- The application is local-only by design, not a device-bound or distributed PKI system. It does not establish signer identity through certificates or a trust chain.
- AES-CBC private-key encryption does not independently authenticate ciphertext. Authenticated encryption and a compatible storage migration are possible future improvements.
- Key aliases are used as stored signature identifiers. Renaming or deleting a key may affect verification of historical signatures; a stable key identifier and retention policy would improve this behavior.
- Audit coverage is limited to events actually published by the implemented workflows; the event enum includes reserved events that are not yet emitted.
- File-based key storage relies on host filesystem security and is not hardware-backed.
- Algorithm support depends on both registries and provider-compatible key identifiers. Runtime algorithm registration does not automatically rebuild existing GUI components.
- Automated tests do not establish production-grade security or complete end-to-end GUI correctness.

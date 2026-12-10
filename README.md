# Afirmado

A Digital Signature and Document Verification System

Afirmado is a Java desktop application for digitally signing documents, verifying signatures and document integrity, and managing cryptographic keys. It also provides verification reports, document records, and activity logs.

Developed as a final project for CMSC 22 at the University of the Philippines Visayas.

## Features

- Digital signing using RSA and ECDSA
- Digital signature and document integrity verification
- Generation and management of cryptographic key pairs
- Password-protected private key storage
- Document and signature management
- Import and export of detached digital signatures (`.sig`)
- Generation, storage, and export of verification reports
- Activity history and audit logging
- Local processing and storage

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Application development |
| Java Swing | Graphical user interface |
| Maven | Build and dependency management |
| SQLite | Database |
| SQLite JDBC | Database connectivity |
| JCA and JCE | Cryptographic operations |
| JUnit 5 | Automated testing |

## Getting Started

### Prerequisites

- Java Development Kit (JDK) 25
- Apache Maven
- Git

Check your Java and Maven installations:

```bash
java -version
mvn -version
```

### Installation

Clone or download the repository and navigate to the project directory.

```bash
cd Afirmado
```

Build the project:

```bash
mvn clean package
```

### Running the Application

From the project root, run:

```bash
mvn compile exec:java -Dexec.mainClass=afirmado.Main
```

The application creates its local database and keystore directories as needed.

## Usage

### Signing a Document

1. Select a document to sign.
2. Enter a key alias and password.
3. Select RSA or ECDSA if generating a new key pair.
4. Sign the document.
5. Export the generated digital signature.

An existing key pair may be reused to sign other documents, provided the correct password is supplied.

### Verifying a Signature

1. Select the document and its corresponding signature file.
2. Select the appropriate public key from the local keystore.
3. Verify the signature.
4. View the verification result and generated report.

Verification does not require access to the private key or its password.

### Managing Keys

The key management interface allows users to manage locally stored key pairs, change passwords, rename aliases, and delete keys.

## Cryptographic Design

### Supported Algorithms

| Algorithm | Signature Scheme | Key Parameters |
|---|---|---|
| RSA | SHA256withRSA | 2048-bit |
| ECDSA | SHA256withECDSA | secp256r1 (P-256) |

### Cryptographic Mechanisms

| Mechanism | Implementation |
|---|---|
| Document hashing | SHA-256 |
| Password-based key derivation | PBKDF2-HMAC-SHA256 |
| Key derivation iterations | 600,000 |
| Private key encryption | AES-256-CBC |
| Private key format | PKCS#8 with PBES2 encryption |
| Public key format | X.509 SubjectPublicKeyInfo |
| Random number generation | SecureRandom |

Documents are signed using their byte content. Verification determines whether the signature matches the document and the selected public key.

Private keys are encrypted before being stored and can only be retrieved through the application using the corresponding password.

## Project Structure

```text
Afirmado/
├── src/
│   ├── main/
│   │   ├── java/afirmado/
│   │   │   ├── audit/
│   │   │   ├── core/
│   │   │   │   ├── document/
│   │   │   │   ├── keymanagement/
│   │   │   │   ├── signature/
│   │   │   │   ├── signing/
│   │   │   │   └── verification/
│   │   │   ├── events/
│   │   │   ├── exceptions/
│   │   │   ├── persistence/
│   │   │   │   ├── database/
│   │   │   │   ├── repository/
│   │   │   │   └── keystore/
│   │   │   ├── ui/
│   │   │   └── Main.java
│   │   └── resources/
│   └── test/
│       ├── java/
│       └── resources/
├── .gitignore
├── pom.xml
└── README.md
```

| Package | Responsibility |
|---|---|
| `audit` | Activity recording and audit logging |
| `core` | Document management, key management, signing, and verification |
| `events` | Application event publishing and handling |
| `exceptions` | Custom application exceptions |
| `persistence` | Database operations, repositories, and key storage |
| `ui` | Application interface and reusable Swing components |

## Architecture

The application separates its user interface, application logic, cryptographic operations, and data storage.

### Design Patterns

| Pattern | Application |
|---|---|
| Strategy | RSA and ECDSA signature implementations |
| Factory Method | Creation of signature services |
| Observer | Application events and audit logging |
| Builder | Construction of verification reports |

### Algorithm Extensibility

Key generation and signature services use a registry-based approach. Additional algorithms can be supported by providing and registering their respective implementations.

The signing interface generates its algorithm selection components based on the registered and supported algorithms.

### Audit Logging

Document management, signing, key management, and verification services publish application events through a shared event publisher.

The audit logger receives these events and stores the corresponding activity records in the database. Logging failures are handled separately from the main application operations.

## Data Storage

All application data and cryptographic keys are stored locally.

| Data | Storage |
|---|---|
| Documents and signatures | SQLite |
| Verification reports | SQLite |
| Activity records | SQLite |
| Private keys | Encrypted `.key` files |
| Public keys | `.pub` files |

Cryptographic keys are stored in the following directory:

```text
src/main/java/afirmado/persistence/keystore/
├── private/
└── public/
```

Both the public and private keys of a generated key pair are stored in the local keystore.

The application does not provide key import or export. However, digital signatures and verification reports may be exported.

Runtime databases and keystore files are excluded from version control.

## Testing

The project uses JUnit 5 for unit and integration testing.

Run the test suite using:

```bash
mvn clean test
```

### Latest Test Results

| Result | Count |
|---|---:|
| Tests | 262 |
| Passed | 262 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

The test suite covers key management, document management,
digital signing, signature verification, report generation,
database operations, event handling, and UI components.

Ed25519 is also used in integration testing to demonstrate
support for additional algorithms. It is not available as
a production signing algorithm.

## Scope and Limitations

- The application currently supports RSA and ECDSA.
- Signing and verification are intended to be performed within the same local keystore environment.
- Key storage is not tied to the device hardware.
- Private key encryption uses AES-CBC without ciphertext authentication.
- Renaming or deleting a key may affect the verification of previously signed documents.
- Alias validation is not yet consistent across all key management operations.
- Not all application operations have dedicated audit events.
- Some activity records may be missing if audit logging fails, but the application can continue to operate.
- Certificate-based identity verification is not supported.

Afirmado was developed for academic purposes and is not
intended for production use.
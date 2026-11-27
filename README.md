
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

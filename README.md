# Afirmado

## Project Structure
```
Afirmado/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── afirmado/
│   │   │       ├── Main.java
│   │   │       │
│   │   │       ├── core/
│   │   │       │   ├── keymanagement/
│   │   │       │   │   ├── KeyManagement.java
│   │   │       │   │   ├── PrivateKeyStorage.java
│   │   │       │   │   └── PublicKeyStorage.java
│   │   │       │   │
│   │   │       │   ├── signing/
│   │   │       │   │   ├── ECDSASignatureFactory.java
│   │   │       │   │   ├── ECDSASignatureService.java
│   │   │       │   │   ├── RSASignatureFactory.java
│   │   │       │   │   ├── RSASignatureService.java
│   │   │       │   │   ├── HashingService.java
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
|   |   |       |       └── StoredDocument.java
│   │   │       │
│   │   │       ├── persistence/
│   │   │       │   ├── keystore/
│   │   │       │   │   ├── KeyStoreManager.java
│   │   │       │   │   └── PublicKeyRegistry.java
│   │   │       │   │
│   │   │       │   └── repository/
│   │   │       │       ├── DocumentRepository.java
│   │   │       │       ├── SignatureRecord.java
│   │   │       │       └── SignatureRepository.java
│   │   │       │
│   │   │       ├── audit/
│   │   │       │   ├── AuditLogger.java
│   │   │       │   └── AuditEntry.java
│   │   │       │
│   │   │       ├── events/
│   │   │       │   ├── AppEvent.java
│   │   │       │   ├── AppEventListener.java
│   │   │       │   ├── AppEventType.java
│   │   │       │   └── EventPublisher.java
│   │   │       │
│   │   │       ├── exceptions/
│   │   │       │   ├── KeyManagementException.java
│   │   │       │   ├── SigningException.java
│   │   │       │   ├── VerificationException.java
│   │   │       │   └── DocumentException.java
│   │   │       │
│   │   │       ├── util/
│   │   │       │   └── HashService.java
│   │   │       │
│   │   │       └── ui/
│   │   │           ├── MainFrame.java
│   │   │           ├── UITheme.java
│   │   │           │
│   │   │           ├── panels/
│   │   │           │   ├── NavigationPanel.java
│   │   │           │   ├── KeyManagementPanel.java
│   │   │           │   ├── SigningPanel.java
│   │   │           │   ├── VerificationPanel.java
│   │   │           │   ├── HistoryPanel.java
│   │   │           │   └── AuditLogPanel.java
│   │   │           │
│   │   │           └── components/
│   │   │
│   │   └── resources/
│   │       ├── icons/
│   │       ├── images/
│   │       └── fonts/
│   │
│   └── test/
│       ├── java/
│       │   └── afirmado/
│       │       ├── core/
│       │       │   ├── keymanagement/
│       │       │   ├── signing/
│       │       │   ├── verification/
│       │       │   └── document/
│       │       ├── persistence/
│       │       │   ├── keystore/
│       │       │   └── repository/
│       │       ├── audit/
│       │       ├── events/
│       │       └── util/
│       │
│       └── resources/
│           ├── documents/
│           └── signatures/
│
├── docs/
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties
├── .gitignore
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```
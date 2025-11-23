# SMS Signer Service

A Spring Boot application that signs SMS messages and sends them to the Verifier Service via gRPC for verification.

## Overview

This service is responsible for:
1. Receiving SMS payloads via REST API
2. Signing the payloads using RSA private key (RS256 algorithm)
3. Sending the signed requests to the Verifier Service via gRPC
4. Returning the verification result to the client

## Architecture

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              Client                                          │
│                                │                                             │
│                    POST /api/v1/sms/sign                                     │
│                         (JSON payload)                                       │
│                                ▼                                             │
│  ┌──────────────────────────────────────────────────────────────────────┐   │
│  │                    SMS Signer Service (Port 8080)                     │   │
│  │                                                                       │   │
│  │   1. Receive SMS payload                                              │   │
│  │   2. Sign with RSA private key                                        │   │
│  │   3. Send to Verifier via gRPC ─────────────────┐                     │   │
│  │   4. Return result                               │                     │   │
│  └──────────────────────────────────────────────────┼─────────────────────┘  │
│                                                     │                         │
│                                              gRPC (Port 9091)                │
│                                                     │                         │
│                                                     ▼                         │
│  ┌──────────────────────────────────────────────────────────────────────┐   │
│  │                  SMS Verifier Service (Port 8081/9091)                │   │
│  │                                                                       │   │
│  │   - Receives signed request via gRPC                                  │   │
│  │   - Verifies signature with RSA public key                            │   │
│  │   - Returns verification result                                       │   │
│  └──────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────┘
```

## Technology Stack

- **Java 21**
- **Spring Boot 3.4.4**
- **Spring gRPC 0.9.0** (Official Spring gRPC)
- **gRPC 1.68.0**
- **Protocol Buffers 4.28.2**
- **Maven** for dependency management
- **Lombok** for reducing boilerplate code

## Project Structure

```
grpc-sign-example/
├── src/main/
│   ├── java/com/sms/signer/
│   │   ├── config/
│   │   │   └── GrpcClientConfig.java          # gRPC client configuration
│   │   ├── controller/
│   │   │   └── SmsSignerController.java       # REST API endpoint
│   │   ├── grpc/
│   │   │   └── VerificationGrpcClient.java    # gRPC client for Verifier Service
│   │   ├── service/
│   │   │   └── SignatureVerificationService.java  # Signing logic
│   │   ├── util/
│   │   │   └── SignUtil.java                  # RSA signing utilities
│   │   └── SmsSignerApplication.java          # Main application
│   ├── proto/
│   │   └── sms_service.proto                  # gRPC service definitions
│   └── resources/
│       ├── application.yml                    # Application configuration
│       └── keys/
│           └── private_key.pkcs8              # RSA private key (signing only)
└── pom.xml                                    # Maven configuration
```

## Key Components

### REST Endpoint

- **POST /api/v1/sms/sign**: Signs an SMS payload and verifies it via gRPC

### gRPC Client

- **GrpcClientConfig**: Creates `ManagedChannel` and blocking stub beans
- **VerificationGrpcClient**: Sends signed requests to the Verifier Service

### Service Layer

- **SignatureVerificationService**: Creates signed requests from payloads

### Utility Layer

- **SignUtil**: Handles RSA signing operations using the private key

## Dependencies

This project uses the official **Spring gRPC** library:

```xml
<dependency>
    <groupId>org.springframework.grpc</groupId>
    <artifactId>spring-grpc-spring-boot-starter</artifactId>
</dependency>
```

With dependency management:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.grpc</groupId>
            <artifactId>spring-grpc-dependencies</artifactId>
            <version>0.9.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

## Building the Project

### Generate Protobuf Classes

```bash
mvn clean compile
```

### Build the Application

```bash
mvn clean package
```

## Running the Application

**Important**: Start the Verifier Service first, as this service depends on it.

```bash
# Terminal 1: Start Verifier Service
cd ../grpc-verify-example
mvn spring-boot:run

# Terminal 2: Start Signer Service
cd ../grpc-sign-example
mvn spring-boot:run
```

The application will start:
- REST API: `http://localhost:8080`
- Connects to Verifier Service at: `localhost:9091` (gRPC)

## API Endpoint

### Sign and Verify SMS

**Endpoint**: `POST /api/v1/sms/sign`

**Request Body** (JSON):
```json
{
  "messageId": "msg-12345",
  "sender": "+1234567890",
  "recipient": "+0987654321",
  "content": "Hello, this is a test SMS message",
  "timestamp": 1699564800000,
  "priority": "NORMAL",
  "metadata": {
    "campaignId": "camp-001",
    "userId": "user-123"
  }
}
```

**Response** (Success):
```json
{
  "messageId": "msg-12345",
  "status": "SIGNED_AND_VERIFIED",
  "signature": "base64-encoded-signature...",
  "signedRequest": "{...}",
  "timestamp": 1699564800000,
  "verification": {
    "verified": true,
    "status": "VALID",
    "statusMessage": "Signature is valid",
    "verifiedAt": 1699564800000
  }
}
```

**Response** (Verification Failed):
```json
{
  "messageId": "msg-12345",
  "status": "SIGNED_AND_VERIFIED",
  "signature": "base64-encoded-signature...",
  "verification": {
    "verified": false,
    "status": "INVALID_SIGNATURE",
    "statusMessage": "Signature is invalid"
  }
}
```

### Health Check

**Endpoint**: `GET /api/v1/sms/health`

**Response**:
```json
{
  "status": "UP",
  "service": "SMS Signer Service"
}
```

## Testing with cURL

### Sign and verify a message:

```bash
curl -X POST http://localhost:8080/api/v1/sms/sign \
  -H "Content-Type: application/json" \
  -d '{
    "messageId": "msg-12345",
    "sender": "+1234567890",
    "recipient": "+0987654321",
    "content": "Hello, this is a test SMS",
    "timestamp": 1699564800000,
    "priority": "NORMAL"
  }'
```

## Digital Signature Process

### Signing Algorithm: RS256 (SHA256withRSA)

1. **Serialization**: Convert `SmsPayload` to binary format using protobuf
2. **Hashing**: Compute SHA-256 digest of the serialized payload
3. **Signing**: Sign the digest using RSA private key (2048-bit)
4. **Encoding**: Encode signature as Base64 string
5. **gRPC Call**: Send signed request to Verifier Service for verification

## Configuration

Edit `src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: sms-signer-service
  grpc:
    client:
      verifier:
        host: localhost      # Verifier Service host
        port: 9091           # Verifier Service gRPC port

server:
  port: 8080  # REST API port

logging:
  level:
    com.sms.signer: DEBUG  # Change to INFO in production
```

## Security Considerations

- **Private Key Only**: This service only stores the private key for signing
- **Verification Delegated**: Signature verification is handled by the Verifier Service
- RSA private key is loaded from `src/main/resources/keys/` at startup
- Private key should **NEVER** be logged or exposed
- In production, use secure key management (HSM, KMS, etc.)
- Keys included in this project are for **development/testing only**

## Related Projects

- [grpc-verify-example](https://github.com/Arangeh/grpc-verify-example) - The companion Verifier Service that verifies signatures from this Signer Service

## License

This is a sample project for educational purposes.

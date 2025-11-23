# Quick Start Guide

## Prerequisites

- Java 21 or higher
- Maven 3.6+
- curl (for testing)
- jq (optional, for pretty JSON output)

## Step 1: Build the Project

```bash
mvn clean compile
```

This will generate the gRPC/Protobuf Java classes from `sms_service.proto`.

## Step 2: Run the Application

```bash
mvn spring-boot:run
```

Wait for the application to start. You should see:

```
SMS Signer Service Started Successfully
REST API available at: http://localhost:8080/api/v1/sms
gRPC Server listening on port: 9090
```

## Step 3: Test the API

### Option A: Use the Test Script

```bash
./test-api.sh
```

This will run a series of automated tests.

### Option B: Manual Testing

#### 1. Sign a Message

```bash
curl -X POST http://localhost:8080/api/v1/sms/sign \
  -H "Content-Type: application/json" \
  -d @sample-payload.json
```

Save the `signature` from the response.

#### 2. Verify the Signature

Replace `YOUR_SIGNATURE_HERE` with the signature from step 1:

```bash
curl -X POST http://localhost:8080/api/v1/sms/verify \
  -H "Content-Type: application/json" \
  -d '{
    "payload": {
      "messageId": "msg-12345",
      "sender": "+1234567890",
      "recipient": "+0987654321",
      "content": "Hello! This is a test SMS message from the Signer Service.",
      "timestamp": 1699564800000,
      "priority": "NORMAL",
      "metadata": {
        "campaignId": "campaign-001",
        "userId": "user-123",
        "batchId": "batch-456"
      }
    },
    "messageSignature": "YOUR_SIGNATURE_HERE"
  }'
```

Expected response:
```json
{
  "messageId": "msg-12345",
  "verified": true,
  "status": "SIGNATURE_VALID",
  "timestamp": 1699564800000
}
```

## Understanding the Flow

1. **Client sends SMS payload** → POST `/api/v1/sms/sign`
2. **Controller receives request** → Parses JSON to Protobuf
3. **Service layer signs payload** → Uses `SignatureVerificationService`
4. **SignUtil generates signature** → RS256 (SHA256withRSA)
5. **Returns signed request** → Includes payload + signature

For verification:
1. **Client sends signed request** → POST `/api/v1/sms/verify`
2. **Controller receives request** → Parses JSON to Protobuf
3. **Service layer verifies** → Calls `verifyRequest()`
4. **SignUtil checks signature** → Compares with public key
5. **Returns verification result** → true/false

## Architecture Layers

```
┌─────────────────────────────────────┐
│   Controller (HTTP/REST)            │
│   - SmsSignerController             │
│   - JSON ↔ Protobuf conversion      │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│   Service (Business Logic)          │
│   - SignatureVerificationService    │
│   - Validation & orchestration      │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│   Util (Cryptography)               │
│   - SignUtil                        │
│   - RSA key management              │
│   - SHA256withRSA signing           │
└─────────────────────────────────────┘
```

## Next Steps

- Explore the gRPC service definition in `src/main/proto/sms_service.proto`
- Review the protobuf models: `SmsRequest`, `SmsPayload`, `SmsSigningResponse`, `SmsVerificationResponse`
- Check application logs for detailed signature verification process
- Modify `application.yml` to customize ports and logging

## Troubleshooting

**Problem**: Application fails to start with key loading error

**Solution**: Ensure RSA keys exist in `src/main/resources/keys/`
- `private_key.pkcs8`
- `public_key.pem`

**Problem**: Signature verification fails

**Solution**: Ensure the payload is **exactly identical** to what was signed. Any change in:
- Content
- Timestamp
- Metadata
- Field order (in protobuf binary format)

will cause verification to fail.

## Production Considerations

Before deploying to production:

1. **Replace development keys** with production keys from a secure key management system
2. **Enable HTTPS** for REST endpoints
3. **Set logging level** to INFO or WARN (not DEBUG)
4. **Implement rate limiting** on endpoints
5. **Add authentication/authorization** (OAuth2, JWT, etc.)
6. **Monitor signature verification rates** for security anomalies

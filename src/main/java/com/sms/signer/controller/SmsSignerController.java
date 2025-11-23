package com.sms.signer.controller;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.util.JsonFormat;
import com.sms.grpc.SmsPayload;
import com.sms.grpc.SmsRequest;
import com.sms.grpc.SmsVerificationResponse;
import com.sms.signer.grpc.VerificationGrpcClient;
import com.sms.signer.service.SignatureVerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST Controller for SMS signing operations.
 * This controller signs SMS payloads and sends them to the Verifier Service via gRPC.
 */
@RestController
@RequestMapping("/api/v1/sms")
@Slf4j
@RequiredArgsConstructor
public class SmsSignerController {

    private final SignatureVerificationService signatureVerificationService;
    private final VerificationGrpcClient verificationGrpcClient;

    /**
     * Signs an SMS payload and sends it to the Verifier Service via gRPC for verification.
     *
     * Flow:
     * 1. Receive SMS payload via REST
     * 2. Sign the payload with private key
     * 3. Send signed request to Verifier Service via gRPC
     * 4. Return verification result to client
     *
     * @param payloadJson JSON representation of SmsPayload
     * @return Signed SMS request with verification result from Verifier Service
     */
    @PostMapping("/sign")
    public ResponseEntity<Map<String, Object>> signAndVerifySmsPayload(@RequestBody String payloadJson) {
        log.info("Received SMS signing request");

        try {
            // Step 1: Parse JSON to protobuf SmsPayload
            SmsPayload.Builder builder = SmsPayload.newBuilder();
            JsonFormat.parser().ignoringUnknownFields().merge(payloadJson, builder);
            SmsPayload payload = builder.build();

            log.info("Signing payload for message ID: {}", payload.getMessageId());

            // Step 2: Sign the payload through service layer
            SmsRequest signedRequest = signatureVerificationService.createSignedRequest(payload);

            log.info("Payload signed successfully, sending to Verifier Service via gRPC");

            // Step 3: Send signed request to Verifier Service via gRPC
            SmsVerificationResponse verificationResponse = verificationGrpcClient.verifySignedRequest(signedRequest);

            // Step 4: Build response with signing and verification results
            String signedRequestJson = JsonFormat.printer()
                    .alwaysPrintFieldsWithNoPresence()
                    .print(signedRequest);

            Map<String, Object> response = new HashMap<>();
            response.put("messageId", payload.getMessageId());
            response.put("status", "SIGNED_AND_VERIFIED");
            response.put("signedRequest", signedRequestJson);
            response.put("signature", signedRequest.getMessageSignature());
            response.put("timestamp", System.currentTimeMillis());

            // Include verification result from Verifier Service
            Map<String, Object> verification = new HashMap<>();
            verification.put("verified", verificationResponse.getVerified());
            verification.put("status", verificationResponse.getStatus().name());
            verification.put("statusMessage", verificationResponse.getStatusMessage());
            verification.put("verifiedAt", verificationResponse.getVerifiedAt());
            response.put("verification", verification);

            log.info("Successfully signed and verified message: {} (verified={})",
                    payload.getMessageId(), verificationResponse.getVerified());

            HttpStatus httpStatus = verificationResponse.getVerified() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
            return ResponseEntity.status(httpStatus).body(response);

        } catch (InvalidProtocolBufferException e) {
            log.error("Invalid payload format: {}", e.getMessage());
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "INVALID_PAYLOAD_FORMAT");
            errorResponse.put("message", "Failed to parse SMS payload");
            return ResponseEntity.badRequest().body(errorResponse);

        } catch (Exception e) {
            log.error("Error processing signing request: {}", e.getMessage(), e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "SIGNING_ERROR");
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "SMS Signer Service");
        return ResponseEntity.ok(response);
    }
}

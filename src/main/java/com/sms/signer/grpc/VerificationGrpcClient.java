package com.sms.signer.grpc;

import com.sms.grpc.SmsRequest;
import com.sms.grpc.SmsVerificationResponse;
import com.sms.grpc.SmsVerificationServiceGrpc;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * gRPC Client for calling the SMS Verification Service.
 * This client sends signed SMS requests to the Verifier Service for verification.
 *
 * The blocking stub is auto-wired by Spring gRPC based on the configuration
 * in application.yml (spring.grpc.client.default-channel.address).
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class VerificationGrpcClient {

    private final SmsVerificationServiceGrpc.SmsVerificationServiceBlockingStub verificationStub;

    /**
     * Sends a signed SMS request to the Verifier Service for verification via gRPC
     *
     * @param signedRequest The signed SMS request containing payload and signature
     * @return SmsVerificationResponse from the Verifier Service
     * @throws RuntimeException if gRPC call fails
     */
    public SmsVerificationResponse verifySignedRequest(SmsRequest signedRequest) {
        log.info("Sending signed request to Verifier Service via gRPC for message ID: {}",
                signedRequest.getPayload().getMessageId());

        try {
            SmsVerificationResponse response = verificationStub.verifySms(signedRequest);

            log.info("Received verification response for message {}: verified={}, status={}",
                    response.getMessageId(),
                    response.getVerified(),
                    response.getStatus());

            return response;

        } catch (StatusRuntimeException e) {
            log.error("gRPC call to Verifier Service failed: {} - {}",
                    e.getStatus().getCode(), e.getStatus().getDescription());
            throw new RuntimeException("Failed to verify request via gRPC: " + e.getStatus().getDescription(), e);
        }
    }
}

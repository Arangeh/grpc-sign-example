package com.sms.signer.service;

import com.sms.grpc.SmsPayload;
import com.sms.grpc.SmsRequest;
import com.sms.signer.util.SignUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Service responsible for signing SMS payloads.
 * Note: Verification is handled by the Verifier Service via gRPC.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class SignatureVerificationService {

    private final SignUtil signUtil;

    /**
     * Signs an SMS payload
     *
     * @param payload The SMS payload to sign
     * @return Base64 encoded signature
     */
    public String signPayload(SmsPayload payload) {
        try {
            if (payload == null) {
                throw new IllegalArgumentException("Payload cannot be null");
            }

            log.debug("Signing payload for message ID: {}", payload.getMessageId());
            String signature = signUtil.signMessage(payload);
            log.info("Successfully signed payload for message ID: {}", payload.getMessageId());

            return signature;

        } catch (Exception e) {
            log.error("Error signing payload: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to sign payload", e);
        }
    }

    /**
     * Creates a signed SMS request from a payload
     *
     * @param payload The SMS payload
     * @return A complete SMS request with signature
     */
    public SmsRequest createSignedRequest(SmsPayload payload) {
        String signature = signPayload(payload);

        return SmsRequest.newBuilder()
                .setPayload(payload)
                .setMessageSignature(signature)
                .build();
    }
}

package com.sms.signer.config;

import com.sms.grpc.SmsVerificationServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Configuration class for gRPC client beans.
 * Creates the ManagedChannel and blocking stub for the Verification Service.
 */
@Configuration
public class GrpcClientConfig {

    @Value("${spring.grpc.client.verifier.host:localhost}")
    private String verifierHost;

    @Value("${spring.grpc.client.verifier.port:9091}")
    private int verifierPort;

    private ManagedChannel channel;

    @Bean
    public ManagedChannel verifierChannel() {
        channel = ManagedChannelBuilder
                .forAddress(verifierHost, verifierPort)
                .usePlaintext()
                .build();
        return channel;
    }

    @Bean
    public SmsVerificationServiceGrpc.SmsVerificationServiceBlockingStub verificationStub(ManagedChannel verifierChannel) {
        return SmsVerificationServiceGrpc.newBlockingStub(verifierChannel);
    }

    @PreDestroy
    public void shutdown() {
        if (channel != null) {
            try {
                channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}

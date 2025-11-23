package com.sms.signer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Main Spring Boot Application for SMS Signer Service
 *
 * This service provides digital signature capabilities for SMS/Notification platforms.
 * It signs messages and sends them to the Verifier Service via gRPC for verification.
 */
@SpringBootApplication
@Slf4j
public class SmsSignerApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(SmsSignerApplication.class, args);

        log.info("==============================================");
        log.info("SMS Signer Service Started Successfully");
        log.info("==============================================");
        log.info("REST API available at: http://localhost:8080/api/v1/sms");
        log.info("gRPC Client connecting to Verifier Service");
        log.info("Health check: http://localhost:8080/api/v1/sms/health");
        log.info("==============================================");
    }
}

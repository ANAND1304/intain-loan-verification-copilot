package com.intain.loanverify;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class LoanVerificationCopilotApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoanVerificationCopilotApplication.class, args);
    }
}

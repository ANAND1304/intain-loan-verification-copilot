package com.intain.loanverify.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class HashingService {

    public String sha256(String input) {
        return sha256(input.getBytes(StandardCharsets.UTF_8));
    }

    public String sha256(byte[] input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is a JDK-guaranteed algorithm; this can't actually happen at runtime.
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}

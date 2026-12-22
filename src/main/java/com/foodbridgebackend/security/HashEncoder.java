package com.foodbridgebackend.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;


//This file generates the hash for our password and all does the matching work

@Component
public class HashEncoder {

    private final PasswordEncoder passwordEncoder;

    public HashEncoder() {
        this.passwordEncoder = new BCryptPasswordEncoder(12);
    }

    public String encode(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    public boolean matches(String rawPassword, String hashedPassword) {
        return passwordEncoder.matches(rawPassword, hashedPassword);
    }
}
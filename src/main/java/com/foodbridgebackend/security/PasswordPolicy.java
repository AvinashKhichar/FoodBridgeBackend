package com.foodbridgebackend.security;

//I wrote this to do the password verification like it should match minimum requirement before we proceed further

import java.util.regex.Pattern;

public final class PasswordPolicy {

    private static final Pattern STRONG_PASSWORD =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,128}$");

    private PasswordPolicy() {}

    public static void validate(String password) {
        if (password == null || !STRONG_PASSWORD.matcher(password).matches()) {
            throw new IllegalArgumentException(
                    "Password must be 8-128 characters and include uppercase, lowercase, a digit, and a special character"
            );
        }
    }
}
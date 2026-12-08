package com.example.crm.security;

import com.example.crm.exception.BusinessRuleViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class AccountPasswords {
    private static final int MIN_LENGTH = 12;
    private static final int MAX_BYTES = 72;

    private final PasswordEncoder encoder;

    public AccountPasswords(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    public String hash(String password) {
        if (password == null || password.isBlank()
                || password.codePointCount(0, password.length()) < MIN_LENGTH || !fitsBcrypt(password)) {
            throw new BusinessRuleViolationException("Укажите пароль длиной от 12 символов и до 72 байт UTF-8.",
                    "Задайте новый пароль, соблюдая ограничения длины.");
        }
        return encoder.encode(password);
    }

    static boolean fitsBcrypt(CharSequence password) {
        return password != null && password.length() <= MAX_BYTES
                && password.toString().getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}

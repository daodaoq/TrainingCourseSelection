package cn.xuetu.auth.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PasswordCodecTest {
    @Test
    void verifiesDemoCredentialAndUsesDifferentSaltForNewAccounts() {
        String hash = "95c0bdd82f515b1ee111ba28dd1b8dc56552352ccabe318262ec795e286290a7";
        assertTrue(PasswordCodec.matches("Xuetu123!", "xuetu-demo-1", hash));
        assertFalse(PasswordCodec.matches("wrong", "xuetu-demo-1", hash));
        String first = PasswordCodec.newSalt(), second = PasswordCodec.newSalt();
        assertNotEquals(
                PasswordCodec.encode("Practice123!", first),
                PasswordCodec.encode("Practice123!", second));
    }
}

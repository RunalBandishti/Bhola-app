package com.ola.companion.ui.home;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public final class ModePreviewPasswordTest {
    @Test
    public void eachPasswordVerifierUsesItsOwnSaltAndRejectsAnIncorrectPassword() {
        String password = "scooter preview";
        String verifier = ModePreviewPassword.create(password);

        assertTrue(ModePreviewPassword.matches(password, verifier));
        assertFalse(ModePreviewPassword.matches("scooter previews", verifier));
        assertNotEquals(verifier, ModePreviewPassword.create(password));
    }

    @Test
    public void rejectsInvalidNewPasswordsAndMalformedVerifiers() {
        assertFalse(ModePreviewPassword.isValid("       "));
        assertFalse(ModePreviewPassword.isValid("1234567"));
        assertFalse(ModePreviewPassword.isValid("a".repeat(65)));
        assertFalse(ModePreviewPassword.matches("scooter preview", "invalid"));
    }
}

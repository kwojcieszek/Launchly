package pl.launchly.security;

import org.junit.Test;
import java.security.MessageDigest;
import static org.junit.Assert.*;

public class PinHashTest {
    @Test public void acceptsFourDigitsIncludingLeadingZeros() {
        assertTrue(PinHash.valid("0123"));
        assertTrue(PinHash.valid("12345"));
    }

    @Test public void rejectsShortLongAndNonNumeric() {
        assertTrue(PinHash.valid("012345"));
        assertTrue(PinHash.valid("123456789012"));
        assertFalse(PinHash.valid("123"));
        assertFalse(PinHash.valid("12a3"));
        assertFalse(PinHash.valid(""));
        assertFalse(PinHash.valid(null));
        assertFalse(PinHash.valid("1234567890123"));
        assertFalse(PinHash.valid("12345a"));
    }

    @Test public void saltAndSecretAffectDerivedKey() throws Exception {
        byte[] salt = new byte[32];
        byte[] key = PinHash.derive("123456".toCharArray(), salt);
        assertEquals(32, key.length);
        assertArrayEquals(key, PinHash.derive("123456".toCharArray(), salt));
        assertFalse(MessageDigest.isEqual(key, PinHash.derive("123457".toCharArray(), salt)));
        salt[0] = 1;
        assertFalse(MessageDigest.isEqual(key, PinHash.derive("123456".toCharArray(), salt)));
    }

    @Test public void lockoutIncreasesAndCapsAtOneHour() {
        assertEquals(0, PinHash.penalty(4));
        assertEquals(30000, PinHash.penalty(5));
        assertEquals(60000, PinHash.penalty(6));
        assertEquals(3600000, PinHash.penalty(100));
    }
}

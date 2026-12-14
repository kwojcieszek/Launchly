package pl.launchly.security;

import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PinHash {
    private PinHash() {}

    public static boolean valid(String pin) {
        return pin != null && pin.matches("[0-9]{4,12}");
    }

    public static byte[] derive(char[] pin, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(pin, salt, 600000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    public static long penalty(int failures) {
        if (failures < 5) return 0;
        return Math.min(3600000L, 30000L << Math.min(7, failures - 5));
    }
}

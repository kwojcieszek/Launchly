package pl.launchly.security;

import android.content.Context;
import android.content.SharedPreferences;
import java.security.*;
import java.util.Base64;
import java.util.Arrays;

public final class SecurityManager {
    private final SharedPreferences store;

    public SecurityManager(Context context) {
        store = context.getSharedPreferences("admin", Context.MODE_PRIVATE);
    }

    public boolean initialized() {
        return store.contains("hash") || store.contains("salt");
    }

    public boolean withoutPin() {
        // Existing credentials always take precedence, including after an upgrade.
        return !initialized() && store.getBoolean("withoutPin", false);
    }

    public void disablePin() {
        store.edit().remove("salt").remove("hash").remove("failures").remove("until")
                .putBoolean("withoutPin", true).apply();
    }

    public long remaining() {
        return Math.max(0, store.getLong("until", 0) - System.currentTimeMillis());
    }

    public boolean set(char[] pin) throws GeneralSecurityException {
        byte[] salt = new byte[32];
        new SecureRandom().nextBytes(salt);
        try {
            return store.edit().putString("salt", Base64.getEncoder().encodeToString(salt))
                    .putString("hash", Base64.getEncoder().encodeToString(PinHash.derive(pin, salt)))
                    .remove("withoutPin").remove("failures").remove("until").commit();
        } finally {
            Arrays.fill(pin, '\0');
        }
    }

    public boolean verify(char[] pin) throws GeneralSecurityException {
        try {
            if (!initialized() || remaining() > 0) return false;
            byte[] salt = Base64.getDecoder().decode(store.getString("salt", ""));
            byte[] hash = Base64.getDecoder().decode(store.getString("hash", ""));
            boolean valid = MessageDigest.isEqual(hash, PinHash.derive(pin, salt));
            int failures = valid ? 0 : store.getInt("failures", 0) + 1;
            return store.edit().putInt("failures", failures)
                    .putLong("until", System.currentTimeMillis() + PinHash.penalty(failures))
                    .commit() && valid;
        } finally {
            Arrays.fill(pin, '\0');
        }
    }
}

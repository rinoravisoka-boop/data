package provimet.db;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Ruajtja e fjalëkalimeve me PBKDF2 dhe "salt" të rastësishëm. Formati: përsëritjet:salt:hash. */
public final class PasswordHasher {
    private static final int ITERATIONS = 120_000;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();
    /** Verifikohet kur përdoruesi nuk ekziston, që koha e përgjigjes të mos e zbulojë këtë. */
    private static final String DUMMY = hash("nuk-ekziston");

    private PasswordHasher() {
    }

    public static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return ITERATIONS + ":" + encoder.encodeToString(salt) + ":"
                + encoder.encodeToString(derive(password, salt, ITERATIONS));
    }

    /** Me {@code stored == null} kthen gjithmonë false, por harxhon të njëjtën kohë. */
    public static boolean verify(String password, String stored) {
        String[] parts = (stored == null ? DUMMY : stored).split(":");
        Base64.Decoder decoder = Base64.getDecoder();
        byte[] actual = derive(password, decoder.decode(parts[1]), Integer.parseInt(parts[0]));
        boolean equal = MessageDigest.isEqual(actual, decoder.decode(parts[2]));
        return stored != null && equal;
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}

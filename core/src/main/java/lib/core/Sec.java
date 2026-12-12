package lib.core;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Băm mật khẩu SHA-256 (hex thường) - khớp với CONVERT(VARCHAR(64), HASHBYTES('SHA2_256', ...), 2) trong SQL. */
public final class Sec {
    public static String sha256(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}

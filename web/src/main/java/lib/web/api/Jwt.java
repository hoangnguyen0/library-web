package lib.web.api;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * JWT HS256 tối giản (không cần thư viện ngoài): header.payload.signature (Base64URL).
 * Khóa bí mật lấy từ biến môi trường LIB_JWT_SECRET (BẮT BUỘC đổi khi triển khai thật).
 */
public final class Jwt {
    private static final byte[] SECRET = (System.getenv("LIB_JWT_SECRET") != null ? System.getenv("LIB_JWT_SECRET")
            : System.getProperty("lib.jwt.secret", "dev-only-secret-change-me-in-production")).getBytes(StandardCharsets.UTF_8);
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

    private static String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET, "HmacSHA256"));
            return B64.encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    /** Tạo token cho độc giả, hết hạn sau ttlSeconds giây. */
    public static String sign(int readerId, long ttlSeconds) {
        String header = B64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        long now = System.currentTimeMillis() / 1000;
        String payload = B64.encodeToString(("{\"sub\":\"" + readerId + "\",\"iat\":" + now + ",\"exp\":" + (now + ttlSeconds) + "}").getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + "." + hmac(header + "." + payload);
    }

    /** Trả về mã độc giả nếu token hợp lệ và chưa hết hạn, ngược lại null. */
    public static Integer verify(String token) {
        try {
            String[] p = token.split("\\.");
            if (p.length != 3) return null;
            // so sánh chữ ký theo thời gian không đổi để tránh tấn công timing
            if (!MessageDigest.isEqual(hmac(p[0] + "." + p[1]).getBytes(StandardCharsets.UTF_8), p[2].getBytes(StandardCharsets.UTF_8))) return null;
            JsonObject o = JsonParser.parseString(new String(Base64.getUrlDecoder().decode(p[1]), StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.get("exp").getAsLong() < System.currentTimeMillis() / 1000) return null;
            return Integer.parseInt(o.get("sub").getAsString());
        } catch (Exception e) { return null; }
    }
}

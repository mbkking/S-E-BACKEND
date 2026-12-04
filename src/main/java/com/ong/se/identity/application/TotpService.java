// Service utilitaire TOTP minimal (A2.7 MVP).
package com.ong.se.identity.application;
import java.nio.ByteBuffer; import java.security.GeneralSecurityException; import java.security.SecureRandom; import java.time.Instant;
import javax.crypto.Mac; import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
@Component
public class TotpService {
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private final SecureRandom random = new SecureRandom();
    public String generateSecret() {
        byte[] bytes = new byte[20]; random.nextBytes(bytes); return base32Encode(bytes);
    }
    public boolean verify(String secret, String code) {
        if (secret == null || code == null || !code.matches("\\d{6}")) return false;
        long step = Instant.now().getEpochSecond() / 30L;
        for (long i = -1; i <= 1; i++) {
            if (code.equals(generateCode(secret, step + i))) return true;
        }
        return false;
    }
    public String otpauthUri(String secret, String issuer, String account) {
        return "otpauth://totp/" + url(issuer) + ":" + url(account) + "?secret=" + secret + "&issuer=" + url(issuer) + "&algorithm=SHA1&digits=6&period=30";
    }
    private String generateCode(String secret, long step) {
        try {
            byte[] key = base32Decode(secret);
            byte[] data = ByteBuffer.allocate(8).putLong(step).array();
            Mac mac = Mac.getInstance("HmacSHA1"); mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24) | ((hash[offset + 1] & 0xff) << 16) | ((hash[offset + 2] & 0xff) << 8) | (hash[offset + 3] & 0xff);
            int otp = binary % 1_000_000;
            return String.format("%06d", otp);
        } catch (GeneralSecurityException e) { return ""; }
    }
    private static String base32Encode(byte[] data) {
        StringBuilder out = new StringBuilder((data.length * 8 + 4) / 5);
        int buffer = 0, bitsLeft = 0;
        for (byte b : data) { buffer = (buffer << 8) | (b & 0xff); bitsLeft += 8; while (bitsLeft >= 5) { out.append(ALPHABET.charAt((buffer >> (bitsLeft - 5)) & 31)); bitsLeft -= 5; } }
        if (bitsLeft > 0) out.append(ALPHABET.charAt((buffer << (5 - bitsLeft)) & 31));
        return out.toString();
    }
    private static byte[] base32Decode(String s) {
        String in = s.replace("=", "").toUpperCase();
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        int buffer = 0, bitsLeft = 0;
        for (int i = 0; i < in.length(); i++) { int val = ALPHABET.indexOf(in.charAt(i)); if (val < 0) continue; buffer = (buffer << 5) | val; bitsLeft += 5; if (bitsLeft >= 8) { out.write((buffer >> (bitsLeft - 8)) & 0xff); bitsLeft -= 8; } }
        return out.toByteArray();
    }
    private static String url(String s) { return s == null ? "" : s.replace(" ", "%20"); }
}

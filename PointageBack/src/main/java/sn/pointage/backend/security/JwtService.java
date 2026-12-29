package sn.pointage.backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import sn.pointage.backend.user.model.Role;
import sn.pointage.backend.user.model.User;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service JWT minimaliste conforme RFC 7519 (HS256) sans dependance externe.
 * Evite tout conflit Jackson 2/3 avec Spring Boot 4 tout en garantissant
 * une signature HMAC-SHA256 et une comparaison en temps constant.
 */
@Service
public class JwtService {

    private static final String HMAC_ALGO = "HmacSHA256";
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

    private static final Pattern STRING_CLAIM = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
    private static final Pattern NUMBER_CLAIM = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(-?\\d+)");

    private final byte[] secretBytes;
    private final long expirationSeconds;

    public JwtService(
        @Value("${app.jwt.secret}") String secret,
        @Value("${app.jwt.expiration-hours:24}") long expirationHours
    ) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("La variable d'environnement JWT_SECRET est obligatoire.");
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET doit comporter au moins 32 octets pour HS256.");
        }
        this.secretBytes = bytes;
        this.expirationSeconds = Math.max(1, expirationHours) * 3600L;
    }

    public String generateToken(User user) {
        long now = Instant.now().getEpochSecond();
        long exp = now + expirationSeconds;

        String payloadJson = "{"
            + "\"sub\":\"" + escapeJson(user.getEmail()) + "\","
            + "\"uid\":" + user.getId() + ","
            + "\"role\":\"" + user.getRole().name() + "\","
            + "\"iat\":" + now + ","
            + "\"exp\":" + exp
            + "}";

        String headerPart = B64_ENC.encodeToString(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String payloadPart = B64_ENC.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = headerPart + "." + payloadPart;
        String signaturePart = B64_ENC.encodeToString(hmacSha256(signingInput));
        return signingInput + "." + signaturePart;
    }

    public Optional<AuthenticatedUser> parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }

        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = hmacSha256(signingInput);
            byte[] actualSig = B64_DEC.decode(parts[2]);

            // Comparaison en temps constant contre les attaques temporelles
            if (!MessageDigest.isEqual(expectedSig, actualSig)) {
                return Optional.empty();
            }

            String headerJson = new String(B64_DEC.decode(parts[0]), StandardCharsets.UTF_8);
            if (!"HS256".equals(extractString(headerJson, "alg"))) {
                return Optional.empty();
            }

            String payloadJson = new String(B64_DEC.decode(parts[1]), StandardCharsets.UTF_8);
            Long exp = extractLong(payloadJson, "exp");
            Long uid = extractLong(payloadJson, "uid");
            String email = extractString(payloadJson, "sub");
            String roleStr = extractString(payloadJson, "role");

            if (exp == null || uid == null || email == null || roleStr == null) {
                return Optional.empty();
            }
            if (Instant.now().getEpochSecond() >= exp) {
                return Optional.empty();
            }

            Role role = Role.valueOf(roleStr);
            return Optional.of(new AuthenticatedUser(uid, email, role));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }

    private byte[] hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGO));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("Impossible de calculer la signature HMAC-SHA256", ex);
        }
    }

    private String escapeJson(String value) {
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"");
    }

    private String extractString(String json, String key) {
        Matcher m = STRING_CLAIM.matcher(json);
        while (m.find()) {
            if (key.equals(m.group(1))) {
                return m.group(2).replace("\\\"", "\"").replace("\\\\", "\\");
            }
        }
        return null;
    }

    private Long extractLong(String json, String key) {
        Matcher m = NUMBER_CLAIM.matcher(json);
        while (m.find()) {
            if (key.equals(m.group(1))) {
                return Long.parseLong(m.group(2));
            }
        }
        return null;
    }
}

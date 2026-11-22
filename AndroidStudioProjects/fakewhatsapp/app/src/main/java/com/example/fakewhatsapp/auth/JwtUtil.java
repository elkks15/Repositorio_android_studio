package com.example.fakewhatsapp.auth;

import android.util.Base64;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** JWT HS256 local (modo offline). Con Supabase se usa el access_token del proyecto. */
public final class JwtUtil {
    private static final String SECRET = "fakewhatsapp-local-hs256";
    private static final long VIGENCIA_MS = 7L * 24 * 60 * 60 * 1000;

    private JwtUtil() {
    }

    public static final class Claims {
        public final String perfilId;
        public final String deviceId;
        public final long exp;

        public Claims(String perfilId, String deviceId, long exp) {
            this.perfilId = perfilId;
            this.deviceId = deviceId;
            this.exp = exp;
        }
    }

    public static String sign(String perfilId, String deviceId) {
        try {
            long ahora = System.currentTimeMillis();
            String headerJson = new JSONObject()
                    .put("alg", "HS256")
                    .put("typ", "JWT")
                    .toString();
            String payloadJson = new JSONObject()
                    .put("sub", perfilId)
                    .put("did", deviceId)
                    .put("iat", ahora)
                    .put("exp", ahora + VIGENCIA_MS)
                    .toString();
            String data = b64(headerJson.getBytes(StandardCharsets.UTF_8))
                    + "."
                    + b64(payloadJson.getBytes(StandardCharsets.UTF_8));
            return data + "." + b64(hmac(data));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static Claims verify(String token) {
        Claims claims = read(token);
        if (claims == null || claims.exp < System.currentTimeMillis()) {
            return null;
        }
        return claims;
    }

    public static Claims read(String token) {
        if (token == null) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        try {
            byte[] expected = hmac(parts[0] + "." + parts[1]);
            byte[] actual = decode(parts[2]);
            if (actual == null || !MessageDigest.isEqual(expected, actual)) {
                return null;
            }
            byte[] payload = decode(parts[1]);
            if (payload == null) {
                return null;
            }
            JSONObject json = new JSONObject(new String(payload, StandardCharsets.UTF_8));
            return new Claims(json.getString("sub"), json.getString("did"), json.getLong("exp"));
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] hmac(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private static String b64(byte[] data) {
        return Base64.encodeToString(data, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
    }

    private static byte[] decode(String value) {
        String padded = value;
        int rest = padded.length() % 4;
        if (rest == 2) {
            padded += "==";
        } else if (rest == 3) {
            padded += "=";
        } else if (rest == 1) {
            return null;
        }
        try {
            return Base64.decode(padded, Base64.URL_SAFE | Base64.NO_WRAP);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

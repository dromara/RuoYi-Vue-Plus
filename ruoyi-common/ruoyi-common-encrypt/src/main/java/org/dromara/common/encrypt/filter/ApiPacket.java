package org.dromara.common.encrypt.filter;

import cn.hutool.crypto.asymmetric.SM2;
import org.bouncycastle.crypto.params.ECPrivateKeyParameters;
import org.dromara.common.encrypt.utils.EncryptUtils;

import java.security.SecureRandom;
import java.util.HexFormat;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.Base64;
import java.time.Duration;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * 单次 API 请求的加解密上下文。
 * <p>
 * 请求和响应分别使用独立的 SM4 密钥，通过 GCM 认证报文及其附加数据。
 */
final class ApiPacket {
    private static final HexFormat HEX = HexFormat.of();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Cache<String, Boolean> SEEN = Caffeine.newBuilder()
        .maximumSize(100_000)
        .expireAfterWrite(Duration.ofSeconds(121))
        .build();
    private final String context;
    private final byte[] password;
    private final byte[] body;

    /**
     * 读取正文前校验信封。每次解密使用独立的 SM2 实例，仅共享私钥参数。
     */
    static String[] openEnvelope(String header, ECPrivateKeyParameters privateKey) {
        // SM2 密文由未压缩的 C1、摘要 C3 和 170 字节的 C2 组成。
        if (header.length() != 356) {
            throw new IllegalArgumentException();
        }
        String envelope = new String(new SM2(privateKey, null).decrypt(Base64.getDecoder().decode(header)), UTF_8);
        if (!envelope.matches("[0-9]{13}([.][a-f0-9]{32}){3}[.][a-f0-9]{24}[.][a-f0-9]{32}")) {
            throw new IllegalArgumentException();
        }
        String[] parts = envelope.split("[.]");
        checkTimestamp(parts[0]);
        return parts;
    }

    private static void checkTimestamp(String timestamp) {
        if (Math.abs(System.currentTimeMillis() - Long.parseLong(timestamp)) > 60000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请求已过期");
        }
    }

    /**
     * 认证请求体，成功后登记随机数。
     */
    ApiPacket(String[] parts, String method, String target, byte[] input, boolean encrypted) {
        context = parts[0] + "\n" + parts[1] + "\n" + method + "\n" + target;
        password = HEX.parseHex(parts[3]);
        byte[] ciphertext = encrypted ? Base64.getDecoder().decode(input) : new byte[0];
        byte[] authenticated = java.util.Arrays.copyOf(ciphertext, ciphertext.length + 16);
        System.arraycopy(HEX.parseHex(parts[5]), 0, authenticated, ciphertext.length, 16);
        byte[] additional = encrypted ? aad("request") :
            ("plain\n" + context + "\n" + Base64.getEncoder().encodeToString(input)).getBytes(UTF_8);
        byte[] clear = EncryptUtils.decryptBySm4Gcm(authenticated, HEX.parseHex(parts[2]),
            HEX.parseHex(parts[4]), additional);
        body = encrypted ? clear : input;
        // 读取和认证正文期间请求可能已过期。
        checkTimestamp(parts[0]);
        claim(parts[1]);
    }

    /**
     * 在当前 JVM 内登记随机数，拒绝时间窗口内的重复请求。
     */
    private static void claim(String nonce) {
        if (SEEN.asMap().putIfAbsent(nonce, Boolean.TRUE) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "请勿重复请求");
        }
    }

    /**
     * 将报文方向与请求上下文编码为 GCM 附加认证数据。
     */
    private byte[] aad(String direction) {
        return (direction + "\n" + context).getBytes(UTF_8);
    }

    /**
     * 返回认证并解密后的请求体。
     */
    byte[] body() {
        return body;
    }

    /**
     * 使用独立的响应密钥和随机初始向量加密响应。
     */
    String seal(String data) {
        byte[] iv = new byte[12];
        RANDOM.nextBytes(iv);
        byte[] cipher = EncryptUtils.encryptBySm4Gcm(data.getBytes(UTF_8), password, iv, aad("response"));
        return "gm2." + Base64.getEncoder().encodeToString(iv) + "." + Base64.getEncoder().encodeToString(cipher);
    }
}

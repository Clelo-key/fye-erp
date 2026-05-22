package cn.fye.module.system.util.token;


import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.UUID;

/**
 * @Author: Fly
 * @CreateTime: 2026-02-01
 * @Version: 1.0
 */
public class MapTokenUtils {
    public  String generateDynamicToken(
            String secretId,
            String secretKey,
            long expireSeconds
    ) {
        String clientId = UUID.randomUUID().toString();
        long expireTime = System.currentTimeMillis() / 1000L + expireSeconds;

        // 拼接待签字符串
        String strToSign = secretId + "\n" + clientId + "\n" + expireTime;

        // 计算 HMAC-SHA256
        String sign = hmacSha256(strToSign, secretKey);

        // 构造查询字符串（URL 编码由 Spring 处理）
        return String.format(
                "?secretId=%s&clientId=%s&expireTime=%d&sign=%s",
                secretId, clientId, expireTime, sign
        );
    }

    private String hmacSha256(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes(), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] rawHmac = mac.doFinal(data.getBytes());
            return bytesToHex(rawHmac);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate HMAC", e);
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
}

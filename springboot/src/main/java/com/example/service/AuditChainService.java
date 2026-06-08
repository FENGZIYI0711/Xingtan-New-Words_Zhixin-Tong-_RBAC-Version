package com.example.service;

import com.example.dao.FileAccessLogDao;
import com.example.entity.FileAccessLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * 审计哈希链服务，实现 file_access_log 防篡改。
 * 每条日志的 hash = SHA-256(prevHash | userId | ... | time)，
 * 并用 HMAC-SHA256 签名防止攻击者自算哈希。
 * 篡改任一条日志会导致所有后续日志的哈希断裂。
 */
@Service
public class AuditChainService {

    @Value("${audit.chain.secret}")
    private String auditSecret;

    @Resource
    private FileAccessLogDao fileAccessLogDao;

    /**
     * 计算当前日志的哈希值。
     * @param previousLog 上一条日志，null 时使用"GENESIS"作为链头
     */
    public String computeHash(FileAccessLog previousLog, FileAccessLog currentLog) {
        String prevHash = previousLog == null ? "GENESIS" : previousLog.getHash();
        String payload = prevHash + "|"
                + currentLog.getUserId() + "|"
                + currentLog.getUsername() + "|"
                + currentLog.getResourceId() + "|"
                + currentLog.getResourceName() + "|"
                + currentLog.getAction() + "|"
                + currentLog.getAllowed() + "|"
                + currentLog.getReason() + "|"
                + currentLog.getIp() + "|"
                + currentLog.getTime();
        return sha256(payload);
    }

    /**
     * 用审计密钥对哈希做 HMAC-SHA256 签名。
     * 攻击者即使知道哈希算法也无法伪造签名（因为没有密钥）。
     */
    public String computeSignature(String hash) {
        return hmacSha256(hash, auditSecret);
    }

    /** 审计链验证结果 */
    public static class VerifyResult {
        public boolean valid;           // 全链完整
        public int total;               // 日志总数
        public int brokenLinks;         // 断裂链路数
        public List<Integer> brokenIds; // 断裂的日志ID列表
    }

    /**
     * 验证整个审计哈希链是否完整。
     * 从最新→最旧逆序遍历，每条日志的哈希必须等于上一条+本条内容的SHA-256。
     */
    public VerifyResult verifyChain() {
        List<FileAccessLog> logs = fileAccessLogDao.findAllOrdered();
        VerifyResult result = new VerifyResult();
        result.total = logs.size();
        result.brokenLinks = 0;
        result.brokenIds = new ArrayList<>();
        result.valid = true;

        if (logs.isEmpty()) {
            return result;
        }

        for (int i = logs.size() - 1; i >= 0; i--) {
            FileAccessLog current = logs.get(i);
            if (current.getHash() == null) {
                result.brokenLinks++;
                result.brokenIds.add(current.getId());
                result.valid = false;
                continue;
            }
            FileAccessLog previous = (i < logs.size() - 1) ? logs.get(i + 1) : null;
            String expectedHash = computeHash(previous, current);
            if (!expectedHash.equals(current.getHash())) {
                result.brokenLinks++;
                result.brokenIds.add(current.getId());
                result.valid = false;
            }
            // 签名校验：即使哈希对上了，签名不对也不行
            if (current.getSignature() != null) {
                String expectedSig = computeSignature(current.getHash());
                if (!expectedSig.equals(current.getSignature())) {
                    result.valid = false;
                }
            }
        }
        return result;
    }

    public FileAccessLog findLastLog() {
        return fileAccessLogDao.findLast();
    }

    public FileAccessLog findPreviousLog(Integer currentId) {
        return fileAccessLogDao.findPrevious(currentId);
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 failed", e);
        }
    }

    private String hmacSha256(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] result = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(result);
        } catch (Exception e) {
            throw new RuntimeException("HMAC-SHA256 failed", e);
        }
    }
}

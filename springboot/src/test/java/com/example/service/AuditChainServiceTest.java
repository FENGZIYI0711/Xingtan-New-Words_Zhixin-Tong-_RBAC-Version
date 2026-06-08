package com.example.service;

import com.example.dao.FileAccessLogDao;
import com.example.entity.FileAccessLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditChainServiceTest {

    @Mock private FileAccessLogDao fileAccessLogDao;
    @InjectMocks private AuditChainService auditChainService;

    private static final String TEST_SECRET = "TestAuditSecret2026!";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(auditChainService, "auditSecret", TEST_SECRET);
    }

    private FileAccessLog createLog(Integer id, String hash, String prevHash, String sig,
                                     Integer userId, String username, Integer resourceId,
                                     String resourceName, String action, Boolean allowed,
                                     String reason, String ip, String time) {
        FileAccessLog log = new FileAccessLog();
        log.setId(id);
        log.setHash(hash);
        log.setPreviousHash(prevHash);
        log.setSignature(sig);
        log.setUserId(userId);
        log.setUsername(username);
        log.setResourceId(resourceId);
        log.setResourceName(resourceName);
        log.setAction(action);
        log.setAllowed(allowed);
        log.setReason(reason);
        log.setIp(ip);
        log.setTime(time);
        return log;
    }

    @Test
    @DisplayName("computeHash for genesis log (no previous)")
    void computeHash_genesis() {
        FileAccessLog log = createLog(
                1, null, null, null,
                1, "admin", 2, "test.txt", "FILE_READ",
                true, "success", "127.0.0.1", "2024-01-01T12:00:00");

        String hash = auditChainService.computeHash(null, log);
        assertNotNull(hash);
        assertFalse(hash.isEmpty());
    }

    @Test
    @DisplayName("computeHash is deterministic")
    void computeHash_isDeterministic() {
        FileAccessLog log = createLog(
                1, null, null, null,
                1, "admin", 2, "test.txt", "FILE_READ",
                true, "success", "127.0.0.1", "2024-01-01T12:00:00");

        String hash1 = auditChainService.computeHash(null, log);
        String hash2 = auditChainService.computeHash(null, log);
        assertEquals(hash1, hash2, "Hash should be deterministic for same input");
    }

    @Test
    @DisplayName("computeHash produces different hash for different log data")
    void computeHash_differentData_producesDifferentHash() {
        FileAccessLog log1 = createLog(
                1, null, null, null,
                1, "admin", 2, "test.txt", "FILE_READ",
                true, "success", "127.0.0.1", "2024-01-01T12:00:00");

        FileAccessLog log2 = createLog(
                2, null, null, null,
                2, "student", 3, "other.txt", "FILE_DELETE",
                false, "denied", "192.168.1.1", "2024-01-01T13:00:00");

        String hash1 = auditChainService.computeHash(null, log1);
        String hash2 = auditChainService.computeHash(null, log2);
        assertNotEquals(hash1, hash2, "Different data should produce different hashes");
    }

    @Test
    @DisplayName("computeHash chains from previous log's hash")
    void computeHash_withPrevious() {
        FileAccessLog prev = createLog(
                1, "PREV_HASH", null, null,
                1, "admin", 2, "test.txt", "FILE_READ",
                true, "success", "127.0.0.1", "2024-01-01T12:00:00");
        prev.setHash("PREV_HASH");

        FileAccessLog current = createLog(
                2, null, null, null,
                1, "admin", 3, "test2.txt", "FILE_UPLOAD",
                true, "success", "127.0.0.1", "2024-01-01T12:01:00");

        String hashWithPrev = auditChainService.computeHash(prev, current);
        String hashWithoutPrev = auditChainService.computeHash(null, current);
        assertNotEquals(hashWithPrev, hashWithoutPrev, "Hash should differ when previous hash is included");
    }

    @Test
    @DisplayName("computeSignature is deterministic")
    void computeSignature_isDeterministic() {
        String sig1 = auditChainService.computeSignature("test-hash-value");
        String sig2 = auditChainService.computeSignature("test-hash-value");
        assertEquals(sig1, sig2);
    }

    @Test
    @DisplayName("computeSignature produces non-empty result")
    void computeSignature_producesNonNullResult() {
        String sig = auditChainService.computeSignature("test-hash-value");
        assertNotNull(sig);
        assertFalse(sig.isEmpty());
    }

    @Test
    @DisplayName("verifyChain with empty log list returns valid")
    void verifyChain_empty_valid() {
        when(fileAccessLogDao.findAllOrdered()).thenReturn(Collections.emptyList());

        AuditChainService.VerifyResult result = auditChainService.verifyChain();

        assertTrue(result.valid);
        assertEquals(0, result.total);
    }

    @Test
    @DisplayName("verifyChain with single valid log returns valid")
    void verifyChain_singleValid() {
        FileAccessLog log = createLog(
                1, null, null, null,
                1, "admin", 2, "test.txt", "FILE_READ",
                true, "success", "127.0.0.1", "2024-01-01T12:00:00");

        String hash = auditChainService.computeHash(null, log);
        String sig = auditChainService.computeSignature(hash);
        log.setHash(hash);
        log.setSignature(sig);
        log.setPreviousHash(null);

        when(fileAccessLogDao.findAllOrdered()).thenReturn(List.of(log));

        AuditChainService.VerifyResult result = auditChainService.verifyChain();
        assertTrue(result.valid);
        assertEquals(1, result.total);
    }

    @Test
    @DisplayName("verifyChain detects broken hash")
    void verifyChain_brokenHash_detected() {
        FileAccessLog log1 = createLog(
                1, null, null, null,
                1, "admin", 2, "test.txt", "FILE_READ",
                true, "success", "127.0.0.1", "2024-01-01T12:00:00");

        String hash1 = auditChainService.computeHash(null, log1);
        log1.setHash(hash1);
        log1.setSignature(auditChainService.computeSignature(hash1));

        FileAccessLog log2 = createLog(
                2, null, null, null,
                1, "admin", 2, "test.txt", "FILE_DOWNLOAD",
                true, "success", "127.0.0.1", "2024-01-01T12:01:00");
        log2.setHash("TAMPERED_HASH_VALUE");
        log2.setPreviousHash(hash1);
        log2.setSignature("TAMPERED_SIGNATURE");

        when(fileAccessLogDao.findAllOrdered()).thenReturn(List.of(log1, log2));

        AuditChainService.VerifyResult result = auditChainService.verifyChain();
        assertFalse(result.valid, "Chain with tampered hash should be invalid");
    }

    @Test
    @DisplayName("findLastLog delegates to DAO")
    void findLastLog() {
        FileAccessLog log = createLog(1, "h", null, "s", 1, "u", 2, "f", "READ", true, "ok", "127.0.0.1", "now");
        when(fileAccessLogDao.findLast()).thenReturn(log);
        assertEquals(log, auditChainService.findLastLog());
    }

    @Test
    @DisplayName("findPreviousLog delegates to DAO")
    void findPreviousLog() {
        FileAccessLog log = createLog(1, "h", null, "s", 1, "u", 2, "f", "READ", true, "ok", "127.0.0.1", "now");
        when(fileAccessLogDao.findPrevious(2)).thenReturn(log);
        assertEquals(log, auditChainService.findPreviousLog(2));
    }
}

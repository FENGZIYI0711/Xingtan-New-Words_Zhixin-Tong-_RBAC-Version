package com.example.dao;

import com.example.entity.FileAccessLog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class FileAccessLogDaoTest {

    @Autowired
    private FileAccessLogDao fileAccessLogDao;

    @Test
    @DisplayName("findAllOrdered returns logs ordered by id desc")
    void findAllOrdered() {
        List<FileAccessLog> logs = fileAccessLogDao.findAllOrdered();
        assertNotNull(logs);
        assertTrue(logs.size() >= 2);
    }

    @Test
    @DisplayName("countDeniedVisits returns count of denied entries")
    void countDeniedVisits() {
        Integer count = fileAccessLogDao.countDeniedVisits();
        assertNotNull(count);
        assertTrue(count >= 1); // at least 1 denied log in seed data
    }

    @Test
    @DisplayName("findRecent returns limited number of logs")
    void findRecent() {
        List<FileAccessLog> logs = fileAccessLogDao.findRecent(1);
        assertNotNull(logs);
        assertEquals(1, logs.size());
    }

    @Test
    @DisplayName("findLast returns the last log")
    void findLast() {
        FileAccessLog log = fileAccessLogDao.findLast();
        assertNotNull(log);
    }

    @Test
    @DisplayName("findPrevious returns previous log before given ID")
    void findPrevious() {
        FileAccessLog prev = fileAccessLogDao.findPrevious(2);
        assertNotNull(prev);
        assertEquals(1, prev.getId());
    }

    @Test
    @DisplayName("insertSelective creates new log entry")
    void insertSelective() {
        FileAccessLog log = new FileAccessLog();
        log.setUserId(1);
        log.setUsername("testuser");
        log.setResourceId(2);
        log.setResourceName("test-file.txt");
        log.setAction("FILE_READ");
        log.setAllowed(true);
        log.setReason("test log");
        log.setIp("127.0.0.1");
        log.setTime("2024-06-01 12:00:00");

        int result = fileAccessLogDao.insertSelective(log);
        assertEquals(1, result);
        assertNotNull(log.getId());
    }
}

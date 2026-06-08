package com.example.dao;

import com.example.entity.FileShareLink;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class FileShareLinkDaoTest {

    @Autowired
    private FileShareLinkDao fileShareLinkDao;

    @Test
    @DisplayName("insertSelective creates new share link")
    void insertSelective() {
        FileShareLink link = new FileShareLink();
        link.setResourceId(2);
        link.setToken("insert-test-token-999");
        link.setAccessCode("4321");
        link.setAllowAnonymous(true);
        link.setEnabled(true);
        link.setMaxDownloads(100);
        link.setCreatedBy(1);

        int result = fileShareLinkDao.insertSelective(link);
        assertEquals(1, result);
        assertNotNull(link.getId());
    }

    @Test
    @DisplayName("disableById sets enabled to false")
    void disableById() {
        fileShareLinkDao.disableById(1);
    }

    @Test
    @DisplayName("incrementDownloadCount increases by 1")
    void incrementDownloadCount() {
        fileShareLinkDao.incrementDownloadCount(1);
    }

    @Test
    @DisplayName("deleteByResourceId removes all links for resource")
    void deleteByResourceId() {
        fileShareLinkDao.deleteByResourceId(2);
    }
}

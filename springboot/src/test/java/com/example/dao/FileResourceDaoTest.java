package com.example.dao;

import com.example.entity.FileResource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class FileResourceDaoTest {

    @Autowired
    private FileResourceDao fileResourceDao;

    @Test
    @DisplayName("findChildren with null parentId returns root-level children")
    void findChildren_root() {
        List<FileResource> children = fileResourceDao.findChildren(null);
        assertNotNull(children);
        assertFalse(children.isEmpty());
    }

    @Test
    @DisplayName("findChildren with parentId returns children of that folder")
    void findChildren_withParent() {
        List<FileResource> children = fileResourceDao.findChildren(1);
        assertNotNull(children);
        assertTrue(children.stream().anyMatch(f -> "test-file.txt".equals(f.getName())));
    }

    @Test
    @DisplayName("findActiveById returns non-deleted resource")
    void findActiveById() {
        FileResource resource = fileResourceDao.findActiveById(2);
        assertNotNull(resource);
        assertEquals("test-file.txt", resource.getOriginalName());
        assertFalse(resource.getDeleted());
    }

    @Test
    @DisplayName("findActiveById returns null for deleted resource")
    void findActiveById_deleted() {
        FileResource resource = fileResourceDao.findActiveById(3);
        assertNull(resource);
    }

    @Test
    @DisplayName("findAnyById returns resource regardless of deleted flag")
    void findAnyById() {
        FileResource resource = fileResourceDao.findAnyById(3);
        assertNotNull(resource);
        assertTrue(resource.getDeleted());
    }

    @Test
    @DisplayName("findTrash returns deleted resources")
    void findTrash() {
        List<FileResource> trash = fileResourceDao.findTrash();
        assertNotNull(trash);
        assertTrue(trash.stream().anyMatch(f -> f.getDeleted()));
    }

    @Test
    @DisplayName("countActiveFiles returns count of non-deleted files")
    void countActiveFiles() {
        Integer count = fileResourceDao.countActiveFiles();
        assertNotNull(count);
        assertTrue(count >= 2); // test-file.txt and student-file.txt are active
    }

    @Test
    @DisplayName("insertSelective creates new file resource")
    void insertSelective() {
        FileResource newFile = new FileResource();
        newFile.setName("new-test-file.txt");
        newFile.setOriginalName("new-test-file.txt");
        newFile.setType("FILE");
        newFile.setParentId(1);
        newFile.setSize(512L);
        newFile.setOwnerId(1);
        newFile.setVisibility("PRIVATE");
        newFile.setDeleted(false);

        int result = fileResourceDao.insertSelective(newFile);
        assertEquals(1, result);
        assertNotNull(newFile.getId());
    }
}

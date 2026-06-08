package com.example.dao;

import com.example.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class UserDaoTest {

    @Autowired
    private UserDao userDao;

    @Test
    @DisplayName("selectAll returns seed users")
    void selectAll() {
        List<User> users = userDao.selectAll();
        assertNotNull(users);
        assertTrue(users.size() >= 3, "Expected at least 3 seed users");
    }

    @Test
    @DisplayName("selectByPrimaryKey finds test user")
    void selectByPrimaryKey() {
        User user = userDao.selectByPrimaryKey(1);
        assertNotNull(user);
        assertEquals("TestAdmin", user.getName());
        assertEquals("test001", user.getStudentId());
    }

    @Test
    @DisplayName("findByName returns correct user")
    void findByName() {
        User user = userDao.findByName("TestAdmin");
        assertNotNull(user);
        assertEquals("test001", user.getStudentId());
    }

    @Test
    @DisplayName("findByName returns null for unknown name")
    void findByName_unknown() {
        User user = userDao.findByName("NonExistentUser");
        assertNull(user);
    }

    @Test
    @DisplayName("findByStudentId returns correct user")
    void findByStudentId() {
        User user = userDao.findByStudentId("test001");
        assertNotNull(user);
        assertEquals("TestAdmin", user.getName());
    }

    @Test
    @DisplayName("findByStudentId returns null for unknown studentId")
    void findByStudentId_unknown() {
        User user = userDao.findByStudentId("unknown999");
        assertNull(user);
    }

    @Test
    @DisplayName("insertSelective creates new user with auto-generated ID")
    void insertSelective() {
        User newUser = new User();
        newUser.setName("InsertTest");
        newUser.setStudentId("insert001");
        newUser.setPassword("hashedpw");
        newUser.setRole("STUDENT");

        int result = userDao.insertSelective(newUser);
        assertEquals(1, result);
        assertNotNull(newUser.getId());

        User found = userDao.selectByPrimaryKey(newUser.getId());
        assertEquals("InsertTest", found.getName());
    }

    @Test
    @DisplayName("updateByPrimaryKeySelective updates fields")
    void updateByPrimaryKeySelective() {
        User user = userDao.selectByPrimaryKey(1);
        user.setPhone("99999999999");
        userDao.updateByPrimaryKeySelective(user);

        User updated = userDao.selectByPrimaryKey(1);
        assertEquals("99999999999", updated.getPhone());
    }

    @Test
    @DisplayName("deleteByPrimaryKey removes user")
    void deleteByPrimaryKey() {
        User newUser = new User();
        newUser.setName("ToDelete");
        newUser.setStudentId("del001");
        newUser.setPassword("pw");
        userDao.insertSelective(newUser);

        userDao.deleteByPrimaryKey(newUser.getId());
        assertNull(userDao.selectByPrimaryKey(newUser.getId()));
    }

    @Test
    @DisplayName("countAllUsers returns correct count")
    void countAllUsers() {
        Integer count = userDao.countAllUsers();
        assertTrue(count >= 3);
    }

    @Test
    @DisplayName("findByCertCn works with cert_cn column")
    void findByCertCn() {
        User user = userDao.selectByPrimaryKey(1);
        user.setCertCn("CN=TestCert");
        userDao.updateByPrimaryKeySelective(user);

        User found = userDao.findByCertCn("CN=TestCert");
        assertNotNull(found);
        assertEquals("TestAdmin", found.getName());
    }
}

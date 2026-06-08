package com.example.service;

import com.example.dao.UserDao;
import com.example.entity.User;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.security.cert.X509Certificate;

/**
 * mTLS客户端证书服务，实现证书CN→用户账号绑定。
 * 当Spring Boot启用 client-auth=want/need 时，
 * 容器会将客户端证书注入到 request 属性中。
 */
@Service
public class CertificateService {

    @Resource
    private UserDao userDao;

    /**
     * 从HTTP请求中提取客户端X.509证书的CN（Common Name）。
     * 仅在mTLS双向认证开启后可用。
     */
    public String extractCn(HttpServletRequest request) {
        X509Certificate[] certs = (X509Certificate[]) request.getAttribute(
                "jakarta.servlet.request.X509Certificate");
        if (certs == null || certs.length == 0) {
            return null;
        }
        return extractCn(certs[0]);
    }

    /**
     * 从X.509证书的SubjectDN中解析CN字段。
     * 例如 "CN=student001, OU=Student, O=..." → "student001"
     */
    public String extractCn(X509Certificate cert) {
        if (cert == null) return null;
        String dn = cert.getSubjectX500Principal().getName();
        for (String part : dn.split(",")) {
            String trimmed = part.trim();
            if (trimmed.startsWith("CN=") || trimmed.startsWith("cn=")) {
                return trimmed.substring(3);
            }
        }
        return null;
    }

    /**
     * 将证书CN绑定到指定用户。
     * 一个CN只能绑定一个用户（防止证书冒用），绑定前会检查唯一性。
     */
    public User bindCertCn(Integer userId, String cn) {
        User existing = userDao.findByCertCn(cn);
        if (existing != null && !existing.getId().equals(userId)) {
            throw new RuntimeException("证书 CN " + cn + " 已被用户 " + existing.getName() + " 绑定");
        }
        User user = userDao.selectByPrimaryKey(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        user.setCertCn(cn);
        userDao.updateByPrimaryKeySelective(user);
        return user;
    }

    /** 解除用户的证书CN绑定 */
    public User unbindCertCn(Integer userId) {
        User user = userDao.selectByPrimaryKey(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        user.setCertCn(null);
        userDao.updateByPrimaryKeySelective(user);
        return user;
    }

    /** 通过CN查找已绑定的用户（可用于mTLS自动登录） */
    public User findByCertCn(String cn) {
        return userDao.findByCertCn(cn);
    }
}

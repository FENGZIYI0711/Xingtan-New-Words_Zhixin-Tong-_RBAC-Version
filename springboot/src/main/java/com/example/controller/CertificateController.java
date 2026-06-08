package com.example.controller;

import com.example.common.Result;
import com.example.entity.User;
import com.example.service.CertificateService;
import com.example.common.JwtTokenUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 客户端证书管理接口。
 * 用户登录后可将自己的X.509证书CN绑定到账号，实现mTLS证书→账号映射。
 */
@RestController
@RequestMapping("/cert")
public class CertificateController {

    @Resource
    private CertificateService certificateService;

    /** 查看当前连接的客户端证书信息及绑定的用户 */
    @GetMapping("/me")
    public Result myCert(HttpServletRequest request) {
        String cn = certificateService.extractCn(request);
        if (cn == null) {
            return Result.success("客户端未提供证书");
        }
        User bound = certificateService.findByCertCn(cn);
        return Result.success(new CertInfo(cn,
                bound != null ? bound.getId() : null,
                bound != null ? bound.getName() : null));
    }

    /** 将指定CN绑定到当前登录用户 */
    @PostMapping("/bind")
    public Result bind(@RequestParam String cn, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("401", "请先登录");
        certificateService.bindCertCn(user.getId(), cn);
        return Result.success("证书 CN 绑定成功");
    }

    /** 解除当前用户的证书CN绑定 */
    @PostMapping("/unbind")
    public Result unbind(HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("401", "请先登录");
        certificateService.unbindCertCn(user.getId());
        return Result.success("证书 CN 已解绑");
    }

    /** 快速检查当前连接是否提供了证书，以及是否已绑定用户 */
    @GetMapping("/cnCheck")
    public Result cnCheck(HttpServletRequest request) {
        String cn = certificateService.extractCn(request);
        if (cn == null) return Result.success(new CnStatus(false, null));
        User u = certificateService.findByCertCn(cn);
        return Result.success(new CnStatus(true, u != null ? u.getName() : null));
    }

    public static class CertInfo {
        public String cn;
        public Integer userId;
        public String userName;
        public CertInfo(String cn, Integer userId, String userName) {
            this.cn = cn; this.userId = userId; this.userName = userName;
        }
    }

    public static class CnStatus {
        public boolean certPresent;
        public String boundUser;
        public CnStatus(boolean certPresent, String boundUser) {
            this.certPresent = certPresent; this.boundUser = boundUser;
        }
    }
}

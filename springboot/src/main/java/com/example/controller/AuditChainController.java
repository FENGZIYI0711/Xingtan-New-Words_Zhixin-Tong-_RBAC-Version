package com.example.controller;

import com.example.common.Result;
import com.example.entity.User;
import com.example.service.AuditChainService;
import com.example.common.JwtTokenUtils;
import com.example.service.RbacService;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 审计哈希链验证接口。
 * 仅管理员可调用，用于检测 file_access_log 是否被篡改。
 */
@RestController
@RequestMapping("/auditChain")
public class AuditChainController {

    @Resource
    private AuditChainService auditChainService;
    @Resource
    private RbacService rbacService;

    /** 验证审计哈希链完整性，返回断裂链路数和具体ID列表 */
    @GetMapping("/verify")
    public Result verify(HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null || !rbacService.isSuperAdmin(user)) {
            return Result.error("403", "仅管理员可验证审计链");
        }
        AuditChainService.VerifyResult result = auditChainService.verifyChain();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("valid", result.valid);
        map.put("total", result.total);
        map.put("brokenLinks", result.brokenLinks);
        map.put("brokenIds", result.brokenIds);
        return Result.success(map);
    }
}

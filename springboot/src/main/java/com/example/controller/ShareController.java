package com.example.controller;

import com.example.common.Result;
import com.example.entity.FileResource;
import com.example.service.FileResourceService;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.OutputStream;
import java.net.URLEncoder;

@CrossOrigin
@RestController
@RequestMapping("/share")
public class ShareController {

    @Resource
    private FileResourceService fileResourceService;

    @GetMapping("/{token}/info")
    public Result info(@PathVariable String token) {
        return Result.success(fileResourceService.shareInfo(token));
    }

    @GetMapping("/{token}/download")
    public void download(@PathVariable String token,
                         @RequestParam(required = false) String code,
                         HttpServletRequest request,
                         HttpServletResponse response) {
        FileResourceService.ShareDownload download = fileResourceService.resolveShareDownload(token, code, request);
        writeFile(response, download.getResource(), download.getFile());
    }

    private void writeFile(HttpServletResponse response, FileResource resource, File file) {
        try {
            String contentType = fileResourceService.detectContentType(file, resource);
            response.setContentType(contentType);
            response.addHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(resource.getName(), "UTF-8"));
            try (OutputStream os = response.getOutputStream()) {
                os.write(java.nio.file.Files.readAllBytes(file.toPath()));
                os.flush();
            }
        } catch (Exception e) {
            throw new com.example.exception.CustomException("文件读取失败：" + e.getMessage());
        }
    }
}

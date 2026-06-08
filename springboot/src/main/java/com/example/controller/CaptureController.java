package com.example.controller;

import com.google.code.kaptcha.Producer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;

@CrossOrigin
@RestController
@RequestMapping
public class CaptureController {

    @Autowired
    private Producer kaptchaProducer;

    @GetMapping("/captcha")
    public void captcha(@RequestParam String key, HttpServletResponse response) throws IOException {
        response.setContentType("image/png");
        String text = kaptchaProducer.createText();
        // 存储验证码到 map 中
        com.example.common.CaptureConfig.put(key, text.toLowerCase());
        BufferedImage image = kaptchaProducer.createImage(text);
        // 可按需保存 text 到 session 或 redis
        ImageIO.write(image, "png", response.getOutputStream());
    }
}

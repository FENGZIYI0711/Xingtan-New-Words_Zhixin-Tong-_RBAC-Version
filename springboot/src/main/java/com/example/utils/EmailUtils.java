package com.example.utils;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import com.example.exception.CustomException;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import jakarta.mail.internet.MimeMessage;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class EmailUtils implements InitializingBean {

    @Resource
    private JavaMailSender javaMailSender;

    @Value("${spring.mail.username}")
    private String from;

    private static JavaMailSender staticJavaMailSender;
    private static String staticFrom;

    private static final Map<String, Date> CODE_MAP = new ConcurrentHashMap<>();

    public EmailUtils(JavaMailSender javaMailSender) {
        this.javaMailSender = javaMailSender;
    }

    /**
     * 发送验证码邮件
     */
    public static void sendEmailCode(String email, String subject) {
        String code = RandomUtil.randomNumbers(6);  // 生成随机数
        CODE_MAP.put(email + "_" + code, new Date());
        String html = "<p style=\"color: #666\">尊敬的用户，您好！</p>" +
                "<p style=\"margin: 20px 0;\">本次验证码为 <b>" + code + "</b>，验证码5分钟内有效，请勿泄露或转发，如非本人操作，请忽略。</p>"
                + "<p style=\"color: #666\">感谢您的使用，祝您生活愉快！</p>";
        sendHTMLEmail(email, subject, html);
    }

    /**
     * 发送自定义内容邮件
     * content: 自定义网页HTML内容
     */
    public static void sendHTMLEmail(String email, String subject, String content) {
        try {
            MimeMessage message = staticJavaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom(staticFrom);
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(content, true);
            staticJavaMailSender.send(message);
            System.out.println("邮件发送成功");
        } catch (Exception e) {
            e.printStackTrace(); // 打印详细错误日志
            throw new CustomException("发送邮件失败: " + e.getMessage());
        }
    }

    /**
     * 验证码校验
     */
    public static void validateCode(String email, String code) {
        String key = email + "_" + code;
        Date date = CODE_MAP.get(key);
        if (date == null) {
            throw new CustomException("验证码错误");
        }
        long betweenSeconds = DateUtil.between(date, new Date(), DateUnit.SECOND);
        if (betweenSeconds > 300) { // 5分钟有效期
            throw new CustomException("验证码已失效");
        }
        // 验证完成后删除验证码缓存
        CODE_MAP.remove(key);
    }


    @Override
    public void afterPropertiesSet() {
        staticJavaMailSender = javaMailSender;
        staticFrom = from;
    }

}
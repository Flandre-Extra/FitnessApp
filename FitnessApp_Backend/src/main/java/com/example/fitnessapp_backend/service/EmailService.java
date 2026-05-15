package com.example.fitnessapp_backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    private final Map<String, String> codeCache = new HashMap<>();
    private final long CODE_EXPIRE_TIME = 5 * 60 * 1000;
    private final int CODE_LENGTH = 6;

    public boolean sendEmailCode(String toEmail) {
        StringBuilder code = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(random.nextInt(10));
        }
        String emailCode = code.toString();

        long expireTime = System.currentTimeMillis() + CODE_EXPIRE_TIME;
        codeCache.put(toEmail, emailCode + "#" + expireTime);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("【健身APP】注册验证码");
            message.setText("您的健身APP注册验证码为：" + emailCode + "，该验证码5分钟内有效，请勿泄露给他人。");

            mailSender.send(message);
            System.out.println("【邮件发送成功】邮箱：" + toEmail + "，验证码：" + emailCode);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("【邮件发送失败】错误信息：" + e.getMessage());
            return false;
        }
    }

    public boolean verifyEmailCode(String email, String inputCode) {
        if (!codeCache.containsKey(email)) {
            return false;
        }

        String[] codeInfo = codeCache.get(email).split("#");
        String saveCode = codeInfo[0];
        long expireTime = Long.parseLong(codeInfo[1]);

        if (System.currentTimeMillis() > expireTime) {
            codeCache.remove(email);
            return false;
        }

        return saveCode.equals(inputCode.trim());
    }

    public void removeCode(String email) {
        codeCache.remove(email);
    }
}
package com.example.fitnessapp_backend.service;

import com.example.fitnessapp_backend.entity.User;
import com.example.fitnessapp_backend.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.util.regex.Pattern;

@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private EmailService emailService;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\\.[a-zA-Z0-9_-]+)+$");

    private String md5Encrypt(String password) {
        return DigestUtils.md5DigestAsHex(password.getBytes());
    }

    public int registerByEmail(String email, String password, String emailCode) {
        if (email == null || email.trim().isEmpty()
                || password == null || password.trim().isEmpty()
                || emailCode == null || emailCode.trim().isEmpty()) {
            return -3;
        }

        String safeEmail = email.trim();
        String safePassword = password.trim();
        String safeEmailCode = emailCode.trim();

        if (!EMAIL_PATTERN.matcher(safeEmail).matches()) {
            return -1;
        }

        User existUser = userMapper.selectUserByEmail(safeEmail);
        if (existUser != null) {
            return 0;
        }

        boolean codeValid = emailService.verifyEmailCode(safeEmail, safeEmailCode);
        if (!codeValid) {
            return -2;
        }

        User newUser = new User();
        newUser.setEmail(safeEmail);
        newUser.setUsername(safeEmail);
        newUser.setPassword(md5Encrypt(safePassword));
        int result = userMapper.insertUser(newUser);
        if (result == 1) {
            emailService.removeCode(safeEmail);
        }
        return result;
    }

    public int loginByEmail(String email, String password) {
        if (email == null || email.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            return -1;
        }

        User existUser = userMapper.selectUserByEmail(email.trim());
        if (existUser == null) {
            return -1;
        }

        String encryptPassword = md5Encrypt(password.trim());
        if (!encryptPassword.equals(existUser.getPassword())) {
            return 0;
        }
        return 1;
    }

    public User getUserByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        return userMapper.selectUserByEmail(email.trim());
    }

    public User getUserById(Integer userId) {
        if (userId == null) {
            return null;
        }
        return userMapper.selectUserById(userId);
    }

    public int updateUsername(Integer userId, String newUsername) {
        if (userId == null || newUsername == null || newUsername.trim().isEmpty()) {
            return 0;
        }
        return userMapper.updateUsername(userId, newUsername.trim());
    }

    public int updateEmail(Integer userId, String newEmail, String emailCode) {
        if (userId == null
                || newEmail == null || newEmail.trim().isEmpty()
                || emailCode == null || emailCode.trim().isEmpty()) {
            return -3;
        }

        String safeEmail = newEmail.trim();
        if (!EMAIL_PATTERN.matcher(safeEmail).matches()) {
            return -1;
        }

        boolean codeValid = emailService.verifyEmailCode(safeEmail, emailCode.trim());
        if (!codeValid) {
            return -2;
        }

        User existUser = userMapper.selectUserByEmail(safeEmail);
        if (existUser != null && !existUser.getUserId().equals(userId)) {
            return 0;
        }

        int result = userMapper.updateEmail(userId, safeEmail);
        if (result > 0) {
            emailService.removeCode(safeEmail);
            return 1;
        }
        return -4;
    }

    public int changePassword(Integer userId, String oldPassword, String newPassword) {
        if (userId == null
                || oldPassword == null || oldPassword.trim().isEmpty()
                || newPassword == null || newPassword.trim().isEmpty()) {
            return -3;
        }

        String safeOldPassword = oldPassword.trim();
        String safeNewPassword = newPassword.trim();

        if (safeNewPassword.length() < 6) {
            return -4;
        }

        if (safeOldPassword.equals(safeNewPassword)) {
            return -5;
        }

        User user = userMapper.selectUserById(userId);
        if (user == null) {
            return -1;
        }

        if (!md5Encrypt(safeOldPassword).equals(user.getPassword())) {
            return 0;
        }

        return userMapper.updatePassword(userId, md5Encrypt(safeNewPassword));
    }
}

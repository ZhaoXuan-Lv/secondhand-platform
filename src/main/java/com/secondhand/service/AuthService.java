package com.secondhand.service;

import com.secondhand.common.BusinessException;
import com.secondhand.dto.LoginRequest;
import com.secondhand.dto.RegisterRequest;
import com.secondhand.entity.User;
import com.secondhand.mapper.UserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public User register(RegisterRequest request) {
        String username = request.username().trim();
        if (userMapper.countByUsername(username) > 0) {
            throw new BusinessException(409, "用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(isBlank(request.nickname()) ? username : request.nickname().trim());
        user.setEmail(isBlank(request.email()) ? null : request.email().trim());
        user.setPhone(isBlank(request.phone()) ? null : request.phone().trim());
        user.setRole(0);
        user.setStatus(0);
        userMapper.insert(user);
        return user;
    }

    public User login(LoginRequest request) {
        User user = userMapper.findByUsername(request.username().trim());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new BusinessException(403, "账号已被禁用");
        }
        return user;
    }

    public User getById(Integer id) {
        User user = userMapper.findById(id);
        if (user == null) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return user;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

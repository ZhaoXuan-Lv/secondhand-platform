package com.secondhand.service;

import com.secondhand.common.BusinessException;
import com.secondhand.dto.LoginRequest;
import com.secondhand.dto.RegisterRequest;
import com.secondhand.entity.User;
import com.secondhand.mapper.UserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("注册时密码用 BCrypt 加密，不存明文")
    void registerHashesPassword() {
        when(userMapper.countByUsername("newuser")).thenReturn(0);

        authService.register(new RegisterRequest("newuser", "secret123", "小明", null, null));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        User saved = captor.getValue();
        assertNotEquals("secret123", saved.getPassword());
        assertTrue(new BCryptPasswordEncoder().matches("secret123", saved.getPassword()));
    }

    @Test
    @DisplayName("重复用户名注册返回 409")
    void duplicateUsername() {
        when(userMapper.countByUsername("taken")).thenReturn(1);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.register(new RegisterRequest("taken", "secret123", null, null, null)));

        org.junit.jupiter.api.Assertions.assertEquals(409, ex.getCode());
    }

    @Test
    @DisplayName("密码错误登录失败")
    void loginWithWrongPassword() {
        User user = new User();
        user.setUsername("demo");
        user.setPassword(new BCryptPasswordEncoder().encode("rightpass"));
        when(userMapper.findByUsername("demo")).thenReturn(user);

        assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("demo", "wrongpass")));
    }
}

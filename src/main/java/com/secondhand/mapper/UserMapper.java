package com.secondhand.mapper;

import com.secondhand.entity.User;
import org.apache.ibatis.annotations.Param;

public interface UserMapper {
    User findByUsername(@Param("username") String username);

    User findById(@Param("id") Integer id);

    int countByUsername(@Param("username") String username);

    int insert(User user);
}

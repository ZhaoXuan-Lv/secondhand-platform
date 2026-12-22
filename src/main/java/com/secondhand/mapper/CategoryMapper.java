package com.secondhand.mapper;

import com.secondhand.entity.Category;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CategoryMapper {
    List<Category> findAll();

    Category findById(@Param("id") Integer id);
}

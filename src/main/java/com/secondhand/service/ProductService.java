package com.secondhand.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.secondhand.common.BusinessException;
import com.secondhand.common.PageResult;
import com.secondhand.dto.ProductRequest;
import com.secondhand.entity.Product;
import com.secondhand.mapper.CategoryMapper;
import com.secondhand.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class ProductService {
    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ProductService(ProductMapper productMapper, CategoryMapper categoryMapper) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
    }

    public PageResult<Product> search(String keyword, Integer categoryId, String sort, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = (size < 1 || size > 50) ? 12 : size;
        String kw = keyword == null ? null : keyword.trim();
        if (kw != null && kw.isEmpty()) {
            kw = null;
        }
        int offset = (safePage - 1) * safeSize;
        List<Product> list = productMapper.search(kw, categoryId, sort, offset, safeSize);
        long total = productMapper.countSearch(kw, categoryId);
        return new PageResult<>(list, total, safePage, safeSize);
    }

    public Product detail(Integer id) {
        Product product = productMapper.findById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        productMapper.increaseViewCount(id);
        product.setViewCount((product.getViewCount() == null ? 0 : product.getViewCount()) + 1);
        return product;
    }

    public List<Product> mine(Integer userId) {
        return productMapper.findByUserId(userId);
    }

    public Product create(Integer userId, ProductRequest request) {
        validateCategory(request.categoryId());
        Product product = new Product();
        product.setUserId(userId);
        applyRequest(product, request);
        product.setStatus(0);
        product.setViewCount(0);
        productMapper.insert(product);
        return productMapper.findById(product.getId());
    }

    public Product update(Integer userId, Integer id, ProductRequest request) {
        Product product = productMapper.findById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (!Objects.equals(product.getUserId(), userId)) {
            throw new BusinessException(403, "只能修改自己发布的商品");
        }
        if (Objects.equals(product.getStatus(), 1)) {
            throw new BusinessException(400, "已售出的商品不能修改");
        }
        validateCategory(request.categoryId());
        applyRequest(product, request);
        productMapper.update(product);
        return productMapper.findById(id);
    }

    public void changeStatus(Integer userId, Integer id, int status) {
        if (status != 0 && status != 2) {
            throw new BusinessException(400, "状态只能改为 0（在售）或 2（下架）");
        }
        Product product = productMapper.findById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (!Objects.equals(product.getUserId(), userId)) {
            throw new BusinessException(403, "只能操作自己发布的商品");
        }
        if (Objects.equals(product.getStatus(), 3)) {
            throw new BusinessException(400, "已删除的商品不能操作");
        }
        if (status == 0 && (product.getStock() == null || product.getStock() <= 0)) {
            throw new BusinessException(400, "库存为 0，不能重新上架");
        }
        productMapper.updateStatus(id, userId, status);
    }

    public void delete(Integer userId, Integer id) {
        Product product = productMapper.findById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (!Objects.equals(product.getUserId(), userId)) {
            throw new BusinessException(403, "只能操作自己发布的商品");
        }
        if (Objects.equals(product.getStatus(), 3)) {
            return;
        }
        productMapper.softDelete(id, userId);
    }

    private void validateCategory(Integer categoryId) {
        if (categoryId != null && categoryMapper.findById(categoryId) == null) {
            throw new BusinessException(400, "商品分类不存在");
        }
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setTitle(request.title().trim());
        product.setDescription(request.description());
        product.setCategoryId(request.categoryId());
        product.setPrice(request.price());
        product.setOriginalPrice(request.originalPrice());
        product.setStock(request.stock());
        product.setImages(writeImages(request.images()));
    }

    private String writeImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        List<String> cleaned = images.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(cleaned);
        } catch (JsonProcessingException e) {
            throw new BusinessException(400, "图片数据格式不正确");
        }
    }
}

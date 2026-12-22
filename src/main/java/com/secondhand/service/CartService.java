package com.secondhand.service;

import com.secondhand.common.BusinessException;
import com.secondhand.dto.CartAddRequest;
import com.secondhand.entity.Cart;
import com.secondhand.entity.CartItem;
import com.secondhand.entity.Product;
import com.secondhand.mapper.CartMapper;
import com.secondhand.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class CartService {
    private final CartMapper cartMapper;
    private final ProductMapper productMapper;

    public CartService(CartMapper cartMapper, ProductMapper productMapper) {
        this.cartMapper = cartMapper;
        this.productMapper = productMapper;
    }

    public List<CartItem> list(Integer userId) {
        return cartMapper.findByUserId(userId);
    }

    public void add(Integer userId, CartAddRequest request) {
        int quantity = request.quantity() == null ? 1 : request.quantity();
        Product product = productMapper.findById(request.productId());
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (!Objects.equals(product.getStatus(), 0)) {
            throw new BusinessException(400, "该商品当前不在售");
        }
        Cart existing = cartMapper.findByUserAndProduct(userId, request.productId());
        int newQuantity = quantity + (existing == null ? 0 : existing.getQuantity());
        if (newQuantity > product.getStock()) {
            throw new BusinessException(400, "库存不足（当前库存 " + product.getStock() + "）");
        }
        if (existing == null) {
            Cart cart = new Cart();
            cart.setUserId(userId);
            cart.setProductId(request.productId());
            cart.setQuantity(quantity);
            cartMapper.insert(cart);
        } else {
            cartMapper.updateQuantity(existing.getId(), userId, newQuantity);
        }
    }

    public void updateQuantity(Integer userId, Integer cartId, int quantity) {
        Cart cart = cartMapper.findById(cartId);
        if (cart == null || !Objects.equals(cart.getUserId(), userId)) {
            throw new BusinessException(404, "购物车项不存在");
        }
        Product product = productMapper.findById(cart.getProductId());
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (!Objects.equals(product.getStatus(), 0)) {
            throw new BusinessException(400, "该商品当前不在售");
        }
        if (quantity > product.getStock()) {
            throw new BusinessException(400, "库存不足（当前库存 " + product.getStock() + "）");
        }
        cartMapper.updateQuantity(cartId, userId, quantity);
    }

    public void remove(Integer userId, Integer cartId) {
        cartMapper.delete(cartId, userId);
    }
}

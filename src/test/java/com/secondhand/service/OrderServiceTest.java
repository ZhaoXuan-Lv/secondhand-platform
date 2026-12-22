package com.secondhand.service;

import com.secondhand.common.BusinessException;
import com.secondhand.dto.OrderCreateRequest;
import com.secondhand.entity.Order;
import com.secondhand.entity.Product;
import com.secondhand.mapper.CartMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.mapper.ProductMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock
    private OrderMapper orderMapper;
    @Mock
    private ProductMapper productMapper;
    @Mock
    private CartMapper cartMapper;

    @InjectMocks
    private OrderService orderService;

    private Product product(int sellerId, int stock) {
        Product product = new Product();
        product.setId(10);
        product.setUserId(sellerId);
        product.setStatus(0);
        product.setStock(stock);
        product.setPrice(new BigDecimal("10.00"));
        product.setTitle("测试商品");
        return product;
    }

    @Test
    @DisplayName("创建订单：扣库存并写入订单")
    void createOrderDeductsStockAndInserts() {
        when(productMapper.findById(10)).thenReturn(product(2, 3));
        when(productMapper.decreaseStock(10, 2)).thenReturn(1);
        when(orderMapper.insert(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(99);
            return 1;
        });
        when(orderMapper.findById(99)).thenReturn(new Order());

        Order result = orderService.create(1, new OrderCreateRequest(10, 2));

        assertNotNull(result);
        verify(productMapper).decreaseStock(10, 2);
        verify(orderMapper).insert(any(Order.class));
        verify(productMapper).markSoldOutIfZero(10);
    }

    @Test
    @DisplayName("不能购买自己发布的商品")
    void cannotBuyOwnProduct() {
        when(productMapper.findById(10)).thenReturn(product(1, 3));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.create(1, new OrderCreateRequest(10, 1)));

        assertEquals(400, ex.getCode());
        verify(productMapper, never()).decreaseStock(anyInt(), anyInt());
    }

    @Test
    @DisplayName("库存不足时返回 409，且不会写订单")
    void insufficientStock() {
        when(productMapper.findById(10)).thenReturn(product(2, 3));
        when(productMapper.decreaseStock(10, 5)).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.create(1, new OrderCreateRequest(10, 5)));

        assertEquals(409, ex.getCode());
        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    @DisplayName("只有买家可以支付")
    void onlyBuyerCanPay() {
        Order order = new Order();
        order.setId(5);
        order.setBuyerId(1);
        order.setSellerId(2);
        order.setStatus(0);
        when(orderMapper.findById(5)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class, () -> orderService.pay(2, 5));

        assertEquals(403, ex.getCode());
        verify(orderMapper, never()).updateStatus(anyInt(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("取消待付款订单：状态改为 4 并恢复库存")
    void cancelRestoresStock() {
        Order order = new Order();
        order.setId(5);
        order.setBuyerId(1);
        order.setSellerId(2);
        order.setProductId(10);
        order.setQuantity(2);
        order.setStatus(0);
        when(orderMapper.findById(5)).thenReturn(order);
        when(orderMapper.updateStatus(5, 0, 4)).thenReturn(1);

        orderService.cancel(1, 5);

        verify(orderMapper).updateStatus(5, 0, 4);
        verify(productMapper).increaseStock(10, 2);
        verify(productMapper).resetOnSaleIfSold(10);
    }
}

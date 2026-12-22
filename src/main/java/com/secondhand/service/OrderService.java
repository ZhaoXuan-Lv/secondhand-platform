package com.secondhand.service;

import com.secondhand.common.BusinessException;
import com.secondhand.common.PageResult;
import com.secondhand.dto.OrderCreateRequest;
import com.secondhand.entity.Cart;
import com.secondhand.entity.Order;
import com.secondhand.entity.Product;
import com.secondhand.mapper.CartMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final CartMapper cartMapper;

    public OrderService(OrderMapper orderMapper, ProductMapper productMapper, CartMapper cartMapper) {
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.cartMapper = cartMapper;
    }

    /**
     * 创建订单：带条件的原子扣库存 + 写订单 在同一个事务里。
     */
    @Transactional
    public Order create(Integer buyerId, OrderCreateRequest request) {
        int quantity = request.quantity() == null ? 1 : request.quantity();
        Product product = productMapper.findById(request.productId());
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (Objects.equals(product.getUserId(), buyerId)) {
            throw new BusinessException(400, "不能购买自己发布的商品");
        }
        if (!Objects.equals(product.getStatus(), 0)) {
            throw new BusinessException(400, "该商品当前不在售");
        }
        if (quantity < 1) {
            throw new BusinessException(400, "购买数量至少为 1");
        }
        int rows = productMapper.decreaseStock(product.getId(), quantity);
        if (rows == 0) {
            throw new BusinessException(409, "库存不足");
        }
        Order order = new Order();
        order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        order.setBuyerId(buyerId);
        order.setSellerId(product.getUserId());
        order.setProductId(product.getId());
        order.setQuantity(quantity);
        order.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
        order.setStatus(0);
        orderMapper.insert(order);
        productMapper.markSoldOutIfZero(product.getId());

        Cart cart = cartMapper.findByUserAndProduct(buyerId, product.getId());
        if (cart != null) {
            cartMapper.delete(cart.getId(), buyerId);
        }
        return orderMapper.findById(order.getId());
    }

    public PageResult<Order> list(Integer userId, String role, Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = (size < 1 || size > 50) ? 10 : size;
        String safeRole = ("buyer".equals(role) || "seller".equals(role)) ? role : null;
        int offset = (safePage - 1) * safeSize;
        List<Order> list = orderMapper.search(userId, safeRole, status, offset, safeSize);
        long total = orderMapper.countSearch(userId, safeRole, status);
        return new PageResult<>(list, total, safePage, safeSize);
    }

    public Order detail(Integer userId, Integer orderId) {
        Order order = requireOrder(orderId);
        if (!Objects.equals(order.getBuyerId(), userId) && !Objects.equals(order.getSellerId(), userId)) {
            throw new BusinessException(403, "无权查看该订单");
        }
        return order;
    }

    @Transactional
    public Order pay(Integer userId, Integer orderId) {
        Order order = requireOrder(orderId);
        if (!Objects.equals(order.getBuyerId(), userId)) {
            throw new BusinessException(403, "只有买家可以支付订单");
        }
        requireStatus(order, 0, "只有待付款的订单可以支付");
        if (orderMapper.updateStatus(orderId, 0, 1) == 0) {
            throw new BusinessException(409, "订单状态已变化，请刷新后重试");
        }
        return orderMapper.findById(orderId);
    }

    @Transactional
    public Order ship(Integer userId, Integer orderId) {
        Order order = requireOrder(orderId);
        if (!Objects.equals(order.getSellerId(), userId)) {
            throw new BusinessException(403, "只有卖家可以发货");
        }
        requireStatus(order, 1, "只有已付款的订单可以发货");
        if (orderMapper.updateStatus(orderId, 1, 2) == 0) {
            throw new BusinessException(409, "订单状态已变化，请刷新后重试");
        }
        return orderMapper.findById(orderId);
    }

    @Transactional
    public Order confirm(Integer userId, Integer orderId) {
        Order order = requireOrder(orderId);
        if (!Objects.equals(order.getBuyerId(), userId)) {
            throw new BusinessException(403, "只有买家可以确认收货");
        }
        requireStatus(order, 2, "只有已发货的订单可以确认收货");
        if (orderMapper.updateStatus(orderId, 2, 3) == 0) {
            throw new BusinessException(409, "订单状态已变化，请刷新后重试");
        }
        return orderMapper.findById(orderId);
    }

    @Transactional
    public Order cancel(Integer userId, Integer orderId) {
        Order order = requireOrder(orderId);
        if (!Objects.equals(order.getBuyerId(), userId) && !Objects.equals(order.getSellerId(), userId)) {
            throw new BusinessException(403, "无权操作该订单");
        }
        requireStatus(order, 0, "只有待付款的订单可以取消");
        if (orderMapper.updateStatus(orderId, 0, 4) == 0) {
            throw new BusinessException(409, "订单状态已变化，请刷新后重试");
        }
        productMapper.increaseStock(order.getProductId(), order.getQuantity());
        productMapper.resetOnSaleIfSold(order.getProductId());
        return orderMapper.findById(orderId);
    }

    private Order requireOrder(Integer orderId) {
        Order order = orderMapper.findById(orderId);
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        return order;
    }

    /**
     * 删除订单记录：买家或卖家都可以删除，但只有已完成(3)或已取消(4)的订单能删。
     */
    public void delete(Integer userId, Integer orderId) {
        Order order = requireOrder(orderId);
        if (!Objects.equals(order.getBuyerId(), userId) && !Objects.equals(order.getSellerId(), userId)) {
            throw new BusinessException(403, "无权操作该订单");
        }
        int status = order.getStatus() == null ? -1 : order.getStatus();
        if (status != 3 && status != 4) {
            throw new BusinessException(400, "只有已完成或已取消的订单可以删除");
        }
        orderMapper.deleteById(orderId);
    }

    private void requireStatus(Order order, int expected, String message) {
        if (!Objects.equals(order.getStatus(), expected)) {
            throw new BusinessException(400, message);
        }
    }
}

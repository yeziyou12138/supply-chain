package com.example.supplychain.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.supplychain.common.Result;
import com.example.supplychain.entity.Order;
import com.example.supplychain.entity.Product;
import com.example.supplychain.entity.Stock;
import com.example.supplychain.entity.StockLog;
import com.example.supplychain.mapper.OrderMapper;
import com.example.supplychain.mapper.ProductMapper;
import com.example.supplychain.mapper.StockLogMapper;
import com.example.supplychain.mapper.StockMapper;
import com.example.supplychain.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/order")
public class OrderController {
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private StockMapper stockMapper;
    @Autowired
    private StockLogMapper stockLogMapper;

    @Transactional
    @PostMapping
    public Result<Order> creatOrder(@RequestBody Order order, HttpServletRequest request) {
        String orderNo = "SO" + System.currentTimeMillis();   // ① 先造订单号：流水和订单共用
        String token = request.getHeader("Authorization");
        Long userId = JwtUtil.parseUserId(token);
        Long productId = order.getProductId();                // ② JSON 里的商品ID
        Product p = productMapper.selectById(productId);
        if (p == null) {
            return Result.error("商品不存在");
        }
        BigDecimal price = p.getPrice();
        Stock s = stockMapper.selectOne(new LambdaQueryWrapper<Stock>().eq(Stock::getProductId, productId).last("FOR UPDATE"));
        if (s == null) {
            return Result.error("库存不存在");
        }
        if (s.getQuantity() < order.getQuantity()) {          // ③ 库存不够
            return Result.error("库存不足");
        }
        s.setQuantity(s.getQuantity() - order.getQuantity()); // ④ 扣库存
        stockMapper.updateById(s);
        stockLogMapper.insert(new StockLog(null, productId, -order.getQuantity(), 2, orderNo, LocalDateTime.now(), null));  // ⑤ 流水：type=2 + 订单号
        Order newOrder = new Order(null, orderNo, userId, productId, order.getQuantity(), price.multiply(BigDecimal.valueOf(order.getQuantity())), 1, LocalDateTime.now(), LocalDateTime.now(), null);  // ⑥ 订单：10个参数全对齐
        orderMapper.insert(newOrder);
        return Result.success(newOrder);
    }
}

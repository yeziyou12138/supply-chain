package com.example.supplychain.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.supplychain.common.Result;
import com.example.supplychain.entity.*;
import com.example.supplychain.mapper.*;
import com.example.supplychain.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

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
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private LogisticsMapper logisticsMapper;

    private static final Map<Integer, List<Integer>> TRANSITIONS=Map.of(
            1, List.of(2,5),
            2, List.of(3),
            3, List.of(4),
            4, List.of(),
            5, List.of()
    );
//    第 0 步：注入 StringRedisTemplate（项目已有 Redis 依赖）
//    第 1 步：下单请求里接收幂等Token（加到 Order 实体？还是单独 @RequestParam？——你定）
//    第 2 步：下单前先 SETNX：
//    key = "idempotent:" + token
//    setIfAbsent(key, "1", 比如10分钟过期)
//    第 3 步：返回 true → 第一次，继续原来的下单逻辑
//    返回 false → error("重复提交")
//    第 4 步：★ 关键细节 ★ 下单抛异常/失败时 → 删掉这个 key
//        （否则用户失败后想重试，被当成重复提交挡死）
    private boolean tryIdempotentToken(String token) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent("idempotent:" + token, "1", 10, TimeUnit.MINUTES));
    }
    @Transactional
    @PostMapping
    public Result<Order> creatOrder(@RequestBody Order order, HttpServletRequest request, @RequestParam String token) {
        if (!tryIdempotentToken(token)) {
            return Result.error("重复提交");
        }
        try {
            String orderNo = "SO" + System.currentTimeMillis();   // ① 先造订单号：流水和订单共用
            String authToken = request.getHeader("Authorization");
            Long userId = JwtUtil.parseUserId(authToken);
            Long productId = order.getProductId();                // ② JSON 里的商品ID
            Product p = productMapper.selectById(productId);
            if (p == null) {
                redisTemplate.delete("idempotent:" + token);
                return Result.error("商品不存在");
            }
            BigDecimal price = p.getPrice();
            Stock s = stockMapper.selectOne(new LambdaQueryWrapper<Stock>().eq(Stock::getProductId, productId).last("FOR UPDATE"));
            if (s == null) {
                redisTemplate.delete("idempotent:" + token);
                return Result.error("库存不存在");
            }
            if (s.getQuantity() < order.getQuantity()) {          // ③ 库存不够
                redisTemplate.delete("idempotent:" + token);
                return Result.error("库存不足");
            }
            s.setQuantity(s.getQuantity() - order.getQuantity()); // ④ 扣库存
            stockMapper.updateById(s);
            stockLogMapper.insert(new StockLog(null, productId, -order.getQuantity(), 2, orderNo, LocalDateTime.now(), null));  // ⑤ 流水：type=2 + 订单号
            Order newOrder = new Order(null, orderNo, userId, productId, order.getQuantity(), price.multiply(BigDecimal.valueOf(order.getQuantity())), 1, LocalDateTime.now(), LocalDateTime.now(), null);  // ⑥ 订单：10个参数全对齐
            orderMapper.insert(newOrder);
            return Result.success(newOrder);
        } catch (Exception e) {
            redisTemplate.delete("idempotent:" + token);
            throw e;
        }
    }
@Transactional
    @PutMapping("/{orderNo}")
    public Result<Order>updateOrder(@PathVariable String orderNo, @RequestBody Map<String, Integer>body){
        Integer targetStatus = body.get("status");
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null) {
            return Result.error("订单不存在");
            }
        List<Integer> allowed = TRANSITIONS.get(order.getStatus());
        if (allowed == null || !allowed.contains(targetStatus)) {
            return Result.error("非法状态流转");
        }
        if(targetStatus == 3){
            Logistics logistics = logisticsMapper.selectOne(new LambdaQueryWrapper<Logistics>().eq(Logistics::getOrderNo, orderNo));
            if (logistics == null) {
                logisticsMapper.insert(new Logistics(null, orderNo, "LG"+System.currentTimeMillis(), 1, LocalDateTime.now().plusDays(3), 0, LocalDateTime.now(), LocalDateTime.now(), null));
            }
        }
        if(targetStatus == 5){
            Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>().eq(Stock::getProductId, order.getProductId()).last("FOR UPDATE"));
            stock.setQuantity(stock.getQuantity() + order.getQuantity());
            stockMapper.updateById(stock);
            stockLogMapper.insert(new StockLog(null, order.getProductId(), order.getQuantity(), 3, orderNo, LocalDateTime.now(), null));

        }
        order.setStatus(targetStatus);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return Result.success(order);
    }

    // 按订单号查询订单详情（数据权限：只能查自己下的单）
    @GetMapping("/{orderNo}")
    public Result<Order> getOrder(@PathVariable String orderNo, HttpServletRequest request) {
        Long userId = JwtUtil.parseUserId(request.getHeader("Authorization"));
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (!userId.equals(order.getUserId())) {
            return Result.error("无权查看该订单");
        }
        return Result.success(order);
    }

    // 订单列表：只返回当前登录用户自己的订单（数据权限隔离），可按状态、订单号过滤，按创建时间倒序
    @GetMapping("/list")
    public Result<List<Order>> listOrders(@RequestParam(required = false) Integer status,
                                          @RequestParam(required = false) String orderNo,
                                          HttpServletRequest request) {
        Long userId = JwtUtil.parseUserId(request.getHeader("Authorization"));
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        if (orderNo != null && !orderNo.isEmpty()) {
            wrapper.eq(Order::getOrderNo, orderNo);
        }
        wrapper.orderByDesc(Order::getCreateTime);
        return Result.success(orderMapper.selectList(wrapper));
    }

}

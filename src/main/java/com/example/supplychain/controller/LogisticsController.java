package com.example.supplychain.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.supplychain.common.Result;
import com.example.supplychain.entity.Logistics;
import com.example.supplychain.mapper.LogisticsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/logistics")
public class LogisticsController {
    @Autowired
    private LogisticsMapper logisticsMapper;

    @PostMapping
    public Result<Logistics> createLogistics(@RequestBody Map<String, String> body) {
        Logistics l = logisticsMapper.selectOne(new LambdaQueryWrapper<Logistics>().eq(Logistics::getOrderNo, body.get("orderNo")));
        if (l != null) {
            return Result.error("物流单已存在");
        }
        Logistics logistics = new Logistics(null, body.get("orderNo"), "LG"+System.currentTimeMillis(), 1, LocalDateTime.now().plusDays(3), 0, LocalDateTime.now(), LocalDateTime.now(), null);
        logisticsMapper.insert(logistics);
        return Result.success(logistics);
    }

    @GetMapping("/{orderNo}")
    public Result<Logistics> getLogistics(@PathVariable String orderNo) {
        Logistics logistics = logisticsMapper.selectOne(new LambdaQueryWrapper<Logistics>().eq(Logistics::getOrderNo, orderNo));
        if(logistics == null){
            return Result.error("物流单不存在");
        }
        return Result.success(logistics);
    }

    @PutMapping("/{id}")
    public Result<Logistics> updateLogistics(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Logistics logistics = logisticsMapper.selectById(id);
        if (logistics == null) {
            return Result.error("物流单不存在");
        }if(!"1".equals(body.get("status"))&&!"2".equals(body.get("status"))&&!"3".equals(body.get("status"))&&!"4".equals(body.get("status"))) {
            return Result.error("状态码错误");
        }logistics.setException("4".equals(body.get("status")) ? 1 : 0);
        logistics.setStatus(Integer.parseInt(body.get("status")));
        logistics.setUpdateTime(LocalDateTime.now());
        logisticsMapper.updateById(logistics);
        return Result.success(logistics);
    }
}

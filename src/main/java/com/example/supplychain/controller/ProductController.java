package com.example.supplychain.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.supplychain.common.Result;
import com.example.supplychain.entity.Product;
import com.example.supplychain.mapper.ProductMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/product")
public class ProductController {
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private ObjectMapper objectMapper;

    @PostMapping
    public Result<String> addProduct(@RequestBody Product product) {
        product.setCreateTime(LocalDateTime.now());
        product.setUpdateTime(LocalDateTime.now());
        productMapper.insert(product);
        return Result.success("Product added successfully");
    }
    @DeleteMapping("/{id}")
    public Result<String> deleteProduct(@PathVariable("id") Long id) {
        productMapper.deleteById(id);
        return Result.success("Product deleted successfully");
    }
    @PutMapping
    public Result<String> updateProduct(@RequestBody Product product) {
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
        return Result.success("Product updated successfully");
    }
    @GetMapping("/{id}")
    public Result<Product> getProduct(@PathVariable("id") Long id) {
        Product product = productMapper.selectById(id);
        return Result.success(product);
    }

    @GetMapping("/list")
    public Result<List<Product>> getProducts(@RequestParam(required = false) String name, @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if(name != null && !name.isEmpty())
            wrapper.like(Product::getName, name);
        if(status != null) {
             wrapper.eq(Product::getStatus, status);
        }
        return Result.success(productMapper.selectList(wrapper));
    }
    @GetMapping("/page")
    public Result<Page<Product>>    getProductsByPage(@RequestParam(defaultValue = "1") Integer page, @RequestParam(defaultValue = "10") Integer size) {
        Page<Product> p = new Page<>(page, size);
        productMapper.selectPage(p, null);
        return Result.success(p);
    }
    @GetMapping("/hot")
    public Result<List<Product>> getHotProducts() throws Exception {
    String key="hot:products";
    String json = stringRedisTemplate.opsForValue().get(key);
    if(json != null) {
        List<Product>list=objectMapper.readValue(json, new TypeReference<List<Product>>() {});
        return Result.success(list);
    }
    List<Product> list = productMapper.selectList(new LambdaQueryWrapper<Product>().eq(Product::getStatus, 1));
    stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(list),30, TimeUnit.MINUTES);
    return Result.success(list);
    }
}

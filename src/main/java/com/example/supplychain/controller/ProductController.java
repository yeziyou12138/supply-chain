package com.example.supplychain.controller;

import com.example.supplychain.common.Result;
import com.example.supplychain.entity.Product;
import com.example.supplychain.mapper.ProductMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/product")
public class ProductController {
    @Autowired
    private ProductMapper productMapper;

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
    public Result<List<Product>> getProducts() {
        return Result.success(productMapper.selectList(null));
    }
}

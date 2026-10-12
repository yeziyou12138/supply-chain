package com.example.supplychain.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.supplychain.common.Result;
import com.example.supplychain.entity.User;
import com.example.supplychain.mapper.UserMapper;
import com.example.supplychain.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/user")
public class UserController {
    @Autowired
    private UserMapper userMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    @PostMapping("/register")
    public Result<String> register(@RequestBody User user){
        User dbUser =userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, user.getUsername())
        );
        if (dbUser != null) {
            return Result.error("用户已存在");
        }
        user.setPassword(encoder.encode(user.getPassword()));
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        return Result.success("注册成功");
    }
    @PostMapping("/login")
    public Result<String> login(@RequestBody User user){
        User dbUser = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, user.getUsername())
        );
        if (dbUser == null) {
            return Result.error("用户不存在");
        }
        if (!encoder.matches(user.getPassword(), dbUser.getPassword())) {
            return Result.error("密码错误");
        }
        String token = JwtUtil.generateToken(dbUser.getId());
        return Result.success(token);
    }
    @GetMapping("/test")
    public Result<String> test() {
        return Result.success("ok");
    }


}

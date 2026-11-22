# 供应链平台接口文档（18 个接口）

> 基础路径：`http://localhost:8080`
> 统一返回：`{"code": 1, "data": ..., "msg": "Success"}`（code=1 成功，code=0 失败）
> 鉴权：除注册/登录外，所有接口请求头携带 `Authorization: <token>`（登录接口返回的 token）

---

## 一、用户模块（/user）

### 1. 注册
- **POST** `/user/register`
- Body：`{"username": "lisi", "password": "123456"}`
- 返回：`{"code":1,"data":"注册成功"}`

### 2. 登录
- **POST** `/user/login`
- Body：`{"username": "lisi", "password": "123456"}`
- 返回：`{"code":1,"data":"<JWT token>"}`
- 说明：密码 BCrypt 加密存储；token 有效期 2 小时；后续请求放 `Authorization` 头

### 3. 健康测试
- **GET** `/user/test`
- 返回：`{"code":1,"data":"ok"}`

---

## 二、商品模块（/product）

### 4. 新增商品
- **POST** `/product`
- Body：`{"name":"小米电视","price":2999.00,"status":1}`
- 返回：`{"code":1,"data":"Product added successfully"}`

### 5. 删除商品
- **DELETE** `/product/{id}`

### 6. 更新商品
- **PUT** `/product`
- Body：`{"id":1,"name":"小米电视Pro","price":3299.00}`

### 7. 查询单个商品
- **GET** `/product/{id}`

### 8. 条件查询商品列表
- **GET** `/product/list?name=小米&status=1`
- 参数：`name`（可选，模糊 LIKE）、`status`（可选，精确匹配）

### 9. 分页查询商品
- **GET** `/product/page?page=1&size=10`
- 返回：MyBatis-Plus Page 结构（records/total/current/size）

### 10. 热销商品（Redis 缓存）
- **GET** `/product/hot`
- 说明：返回 status=1 商品；首次查库写 Redis `hot:products`（30 分钟），后续直接读缓存

---

## 三、库存模块（/stock）

### 11. 查询库存
- **GET** `/stock/{productId}`
- 返回：Stock（productId / quantity / warnThreshold）

### 12. 入库
- **POST** `/stock/in`
- Body：`{"productId":1,"quantity":50}`
- 说明：库存增加，记 stock_log（type=1）

### 13. 出库
- **POST** `/stock/out`
- Body：`{"productId":1,"quantity":10}`
- 说明：`SELECT ... FOR UPDATE` 行锁防超卖；库存不足返回 error；记 stock_log（type=2）

---

## 四、订单模块（/order）

### 14. 创建订单（幂等 + 防超卖）
- **POST** `/order?token=<幂等token>`
- Headers：`Authorization: <token>`
- Body：`{"productId":1,"quantity":2}`
- 说明：
  - **幂等**：同一 token 10 分钟内重复提交 → `{"code":0,"data":"重复提交"}`；下单失败自动删除 token 允许重试
  - **防超卖**：事务内 `FOR UPDATE` 锁库存行，扣减后写库存流水（type=2，带订单号）
  - 返回：完整订单（orderNo 格式 `SO+时间戳`）

### 15. 更新订单状态（状态机）
- **PUT** `/order/{orderNo}`
- Body：`{"status": 2}`
- 状态机：`1待付款 → 2已付款 → 3已发货 → 4已完成`；`5已取消`
- 非法流转（如 1→4）返回：`{"code":0,"data":"非法状态流转"}`
- 联动：
  - **状态 → 3（发货）**：自动生成物流单（trackingNo `LG+时间戳`）
  - **状态 → 5（取消）**：自动回补库存 + 写库存流水（type=3）

### 15a. 查询订单详情
- **GET** `/order/{orderNo}`
- 返回：完整订单；订单不存在 → `{"code":0,"data":"订单不存在"}`

### 15b. 订单列表（可按状态/订单号过滤）
- **GET** `/order/list?status=&orderNo=`
- 可选参数：`status`（1待付款 / 2已付款 / 3已发货 / 4已完成 / 5已取消）、`orderNo`（精确匹配）
- 返回：订单列表，按创建时间倒序

---

## 五、物流模块（/logistics）

### 16. 生成物流单
- **POST** `/logistics`
- Body：`{"orderNo":"SO1792478344269"}`
- 说明：同一订单重复生成返回 `{"code":0,"data":"物流单已存在"}`
- 返回：物流单（trackingNo `LG+时间戳`，预计送达 = 当前时间 + 3 天，status=1）

### 17. 查询物流
- **GET** `/logistics/{orderNo}`

### 18. 更新物流状态（含异常联动）
- **PUT** `/logistics/{id}`
- Body：`{"status": 4}`
- 状态码：1 运输中 / 2 已签收 / 3 派送中 / 4 异常
- 联动：status=4（异常）自动置 `exception=1`；非法状态码返回 `{"code":0,"data":"状态码错误"}`

---

## 附：库存流水表 stock_log（type 含义）

| type | 含义 |
|---|---|
| 1 | 入库 |
| 2 | 出库（可带订单号） |
| 3 | 取消订单回补 |

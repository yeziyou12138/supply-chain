# 供应链管理系统接口测试报告

## 1. 测试环境

- 技术栈：Spring Boot 3 + MyBatis-Plus + MySQL 8 + Redis + JWT
- 服务端口：8080
- 测试工具：Apifox、Python 并发脚本

## 2. 接口测试结果（17 个接口）

| # | 接口 | 方法 | 路径 | 结果 |
|---|------|------|------|------|
| 1 | 注册 | POST | /user/register | ✅ 通过 |
| 2 | 登录 | POST | /user/login | ✅ 通过 |
| 3 | 新增商品 | POST | /product | ✅ 通过 |
| 4 | 条件查询 | GET | /product/list?name=&status= | ✅ 通过 |
| 5 | 分页查询 | GET | /product/page?page=&size= | ✅ 通过 |
| 6 | 商品详情 | GET | /product/{id} | ✅ 通过 |
| 7 | 修改商品 | PUT | /product | ✅ 通过 |
| 8 | 删除商品 | DELETE | /product/{id} | ✅ 通过 |
| 9 | 热点缓存 | GET | /product/hot | ✅ 通过 |
| 10 | 库存查询 | GET | /stock/{productId} | ✅ 通过 |
| 11 | 库存入库 | POST | /stock/in | ✅ 通过 |
| 12 | 库存出库 | POST | /stock/out | ✅ 通过 |
| 13 | 创建订单 | POST | /order?token=xxx | ✅ 通过 |
| 14 | 订单流转 | PUT | /order/{orderNo} | ✅ 通过 |
| 15 | 创建物流单 | POST | /logistics | ✅ 通过 |
| 16 | 查询物流单 | GET | /logistics/{orderNo} | ✅ 通过 |
| 17 | 物流状态更新 | PUT | /logistics/{id} | ✅ 通过 |

## 3. 失败用例验证（关键防护逻辑）

| 场景 | 预期 | 实际结果 |
|------|------|----------|
| 出库数量超过库存 | 提示"库存不足" | ✅ 拦截成功 |
| 已付款订单取消（2→5） | 提示"非法状态流转" | ✅ 拦截成功 |
| 同一幂等 token 重复下单 | 提示"重复提交" | ✅ 拦截成功 |
| 重复创建物流单 | 提示"物流单已存在" | ✅ 拦截成功 |
| 非法物流状态码（如 9） | 提示"状态码错误" | ✅ 拦截成功 |
| 无效 token 访问 | 提示"token无效" | ✅ 拦截成功 |

## 4. 并发测试（防超卖验证）

- 库存数量：10
- 并发线程：20（同时购买 1 件）
- 结果：成功 **10**，失败 **10**，最终库存 **0**，超卖 **0**

## 5. 测试结论

17 个接口全部测试通过。针对库存扣减设计 20 线程并发测试，行锁机制（SELECT ... FOR UPDATE）有效防止超卖。

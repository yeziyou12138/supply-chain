# 精简版智能供应链业务管理平台

> 项目1：Spring Boot + MyBatis-Plus + MySQL + Redis + JWT 的一体化供应链业务系统
> 覆盖：用户认证、商品管理、库存管理（防超卖）、订单管理（状态机 + 幂等）、物流管理（异常联动）

## 技术栈

| 层 | 技术 | 说明 |
|---|---|---|
| 后端 | Java 17 + Spring Boot 4.1.1 | Web 框架 |
| ORM | MyBatis-Plus 3.5.17 | CRUD + 分页 + LambdaQueryWrapper |
| 数据库 | MySQL 8.0 | user / product / stock / stock_log / order / logistics 六张表 |
| 缓存 | Redis 7 | 热销商品缓存（30min）+ 订单幂等 token |
| 认证 | JWT (jjwt 0.13) + BCrypt | 无状态认证，密码加密存储 |
| 部署 | Docker + docker-compose | MySQL / Redis / 应用三容器一键启动 |

## 系统架构

```mermaid
flowchart LR
    subgraph Client
        A[Apifox / 前端] 
    end

    subgraph Backend[Spring Boot 应用 :8080]
        B[JWT 拦截器<br/>认证校验]
        C[UserController]
        D[ProductController]
        E[StockController]
        F[OrderController]
        G[LogisticsController]
    end

    subgraph Data
        H[(MySQL 8.0<br/>六张表)]
        I[(Redis 7<br/>缓存/幂等)]
    end

    A --> B
    B --> C & D & E & F & G
    D --> I
    F --> I
    C --> H
    D --> H
    E --> H
    F --> H
    G --> H
```

**核心设计说明**

- **防超卖**：订单/出库扣库存用 `SELECT ... FOR UPDATE` 行锁 + 事务，并发扣减串行化，杜绝超卖（并发测试 20 线程：成功 10 / 失败 10 / 库存 0 / 超卖 0）。
- **订单幂等**：下单携带幂等 token，Redis `SETNX` 10 分钟有效，重复 token 直接返回"重复提交"；失败时删除 token 允许重试。
- **订单状态机**：`待付款(1) → 已付款(2) → 已发货(3) → 已完成(4)`，取消(5)；非法流转拒绝。发货自动生成物流单，取消自动回补库存。
- **物流异常联动**：物流状态 4（异常）自动置 `exception=1` 标记。
- **热销缓存**：`GET /product/hot` 首次查库后写 Redis（30min），后续直接命中缓存。

## 快速启动

### 方式一：Docker 一键启动（推荐）

前置：安装 Docker Desktop。

```bash
cd SupplyChain
docker compose up -d --build    # 构建 + 启动三容器（mysql:3307 / redis:6380 / app:8080）
docker compose ps               # 确认三个容器 Up，mysql 显示 (healthy)
```

容器内数据库首次启动自动执行 `db/schema.sql` 建表。

### 方式二：本机 IDEA 启动

前置：本机装 MySQL 8（3306）、Redis（6379），并执行 `db/schema.sql` 建库建表。

1. 用 IDEA 打开项目，等待 Maven 依赖下载完成
2. 确认 `src/main/resources/application.properties` 数据库连接信息正确
3. 运行 `SupplyChainApplication`，访问 `http://localhost:8080`

## 接口文档

全部 18 个接口见 [API.md](API.md)（用户 3 / 商品 6 / 库存 3 / 订单 2 / 物流 3）。

## 测试结果（真实记录）

| 测试 | 结果 |
|---|---|
| 接口全量测试 | 17 个接口跑通，6 条失败用例已修复 |
| 并发防超卖测试 | 初始库存 10 / 并发 20 / 成功 10 / 失败 10 / 最终库存 0 / **超卖 0** |
| 幂等测试 | 同一 token 重复提交 → 只成功 1 次 |

详见 [TEST.md](TEST.md)。

## 目录结构

```
SupplyChain/
├── Dockerfile                 # 多阶段构建（Maven 编译 → JRE 运行）
├── docker-compose.yml         # MySQL + Redis + 应用 三容器编排
├── db/schema.sql              # 建库建表 SQL（六张表）
├── src/main/java/com/example/supplychain/
│   ├── controller/            # 5 个 Controller：User/Product/Stock/Order/Logistics
│   ├── entity/                # 实体：User/Product/Stock/StockLog/Order/Logistics
│   ├── mapper/                # MyBatis-Plus Mapper
│   ├── interceptor/           # JWT 认证拦截器
│   ├── util/JwtUtil.java      # JWT 生成/解析
│   ├── task/StockWarningTask.java  # 库存预警定时任务（@Scheduled）
│   └── common/                # 统一返回 Result + 全局异常处理
├── TEST.md                    # 接口测试报告
├── concurrent_test.py         # 并发测试脚本（20 线程）
└── API.md                     # 接口文档
```

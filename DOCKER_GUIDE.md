# Docker 部署完整教程（保姆级）

> 目标：**Dockerfile + docker-compose（MySQL + Redis + 应用）一键跑通**
> 你的项目：Spring Boot 4.1.1 + MyBatis-Plus + MySQL + Redis + JWT

---

## 0. 一句话理解 Docker

**Docker 容器 = 一台装好系统的小电脑**，Dockerfile = 应用的"菜谱"（怎么从代码变成镜像），docker-compose = "开机配置单"（开哪几台小电脑、各自装什么、哪个口对外）。

镜像（image）= 做好的"安装包"；容器（container）= 跑起来的"电脑实例"。

---

## 1. 三个文件

### 1.1 Dockerfile —— 应用怎么从代码变成镜像

```dockerfile
# ===== 阶段一：构建（Build）=====
# 用带 Maven + JDK17 的"编译电脑"来编译代码
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app                    # 容器内工作目录
COPY pom.xml .                  # 先复制 pom（依赖层缓存，改代码不用重新下依赖）
COPY src ./src                  # 再复制源码

RUN mvn clean package -DskipTests   # 编译打包成 jar（跳过测试）

# ===== 阶段二：运行（Run）=====
# 换一台"精简电脑"：只要 JRE 能跑 java -jar 就行（镜像更小）
FROM eclipse-temurin:17-jre

COPY --from=build /app/target/*.jar /app/app.jar  # 把阶段一的 jar 拿过来
EXPOSE 8080                     # 声明对外端口（仅声明，真正映射在 compose 里）
ENTRYPOINT ["java", "-jar", "/app/app.jar"]  # 容器启动命令 = IDEA 里点 Run
```

**为什么多阶段？** 阶段一装 Maven 和 JDK，很大（~1GB）；运行只需要 JRE。阶段二换小镜像，只拷 jar 过去，最终镜像 ~200MB。

### 1.2 docker-compose.yml —— 三台小电脑的开机配置单

```yaml
services:
  # 第 1 台：MySQL
  mysql:
    image: mysql:8.0               # 预装 MySQL 8.0
    container_name: supply-mysql
    environment:
      MYSQL_ROOT_PASSWORD: "123456"
      MYSQL_DATABASE: supply_chain
    ports:
      - "3307:3306"                # 外面 3307 → 容器内 3306（本机 3306 被占才用 3307）
    volumes:
      - ./db/schema.sql:/docker-entrypoint-initdb.d/schema.sql  # 首次启动自动建表
    healthcheck:                   # 健康检查：能 ping 通才算"健康"
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost", "-p123456"]
      interval: 5s
      timeout: 3s
      retries: 10

  # 第 2 台：Redis
  redis:
    image: redis:7-alpine
    container_name: supply-redis
    ports:
      - "6380:6379"                # 外面 6380 → 容器内 6379（本机 6379 被占）

  # 第 3 台：你的应用
  app:
    build: .                       # 用当前目录 Dockerfile 现做镜像
    container_name: supply-app
    depends_on:                    # 启动顺序控制
      mysql:
        condition: service_healthy # MySQL 健康了才启动应用
      redis:
        condition: service_started
    environment:                   # 容器内连数据库：host 写"容器名"，不是 localhost！
      SPRING_DATASOURCE_URL: "jdbc:mysql://mysql:3306/supply_chain?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8"
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: "123456"
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PORT: "6379"
    ports:
      - "8080:8080"                # Apifox 访问 localhost:8080 就是进这个容器
```

**为什么 host 写 mysql / redis？** 三台容器在同一个 Docker 内网里，互称**容器名**。Spring Boot 读环境变量 `SPRING_DATASOURCE_URL`（大写+下划线自动映射到 properties 的 `spring.datasource.url`），覆盖掉本地的 localhost 配置。

### 1.3 .dockerignore —— 别把垃圾拷进镜像

```
target/
.git/
.idea/
*.log
```

---

## 2. 一键跑通（顺序照抄）

```powershell
cd C:\Users\1\IdeaProjects\SupplyChain

docker compose up -d --build   # 第 1 次：构建镜像 + 启动（-d = 后台）
docker compose ps              # 看状态：三个 Up，mysql 显示 (healthy)
docker logs supply-app         # 看应用日志：Started ... in 3.9 seconds
```

**验证接口**（容器里是全新库，重新注册登录）：
```powershell
# 注册
curl.exe -X POST http://localhost:8080/user/register -H "Content-Type: application/json" -d '{"username":"docker01","password":"123456"}'
# 登录（拿 token）
curl.exe -X POST http://localhost:8080/user/login -H "Content-Type: application/json" -d '{"username":"docker01","password":"123456"}'
```

**日常命令**：

| 命令 | 干嘛 |
|---|---|
| `docker compose up -d` | 启动（镜像已有，秒起） |
| `docker compose down` | 停止并删除容器 |
| `docker compose ps` | 看容器状态 |
| `docker logs supply-app` | 看应用日志 |
| `docker images` | 看本地有哪些镜像 |
| `docker exec -it supply-mysql bash` | 进 MySQL 容器里敲命令 |

**进容器查数据**：
```powershell
docker exec supply-mysql mysql -uroot -p123456 supply_chain -e "SELECT id,username FROM user"
```

---

## 3. 面试 5 连问（背下来）

**Q1：为什么用多阶段构建？**
> 编译阶段需要 Maven+JDK（1GB），运行只需要 JRE。两个阶段分开，最终镜像只带 jar 和 JRE，约 200MB，更小更安全（不带编译工具）。

**Q2：容器间为什么用服务名而不是 localhost？**
> 每个容器是独立网络环境，localhost 是自己的小电脑。compose 里三个服务在同一内网，用服务名（mysql/redis）当 hostname 互相通信。

**Q3：healthcheck 有什么用？**
> MySQL 容器"Started"不等于"能连了"（初始化要几秒）。healthcheck 周期性 ping，`depends_on: condition: service_healthy` 保证应用启动时数据库已就绪，避免"连接被拒"。

**Q4：端口映射 "3307:3306" 方向怎么记？**
> 左边是外面（宿主机），右边是容器内。外面访问 3307 → 转发到容器内 3306。本机端口被占就换左边的。

**Q5：Spring Boot 容器里怎么读配置？**
> 环境变量 `SPRING_DATASOURCE_URL` 自动映射到 `spring.datasource.url`（大写+下划线→点）。compose 里通过 environment 注入，不用改 application.properties。

---

## 4. 今天踩的坑（面试故事素材）

| 坑 | 现象 | 原因 | 解法 |
|---|---|---|---|
| 本机端口被占 | MySQL/Redis 起不来 | 本机已装 3306/6379 | 容器映射 3307/6380 |
| 拉镜像失败 | `dial tcp 127.0.0.1:7890 refused` | Docker 配了代理但梯子没开 | 开梯子（7890 监听） |
| BuildKit 拉基础镜像超时 | `auth.docker.io` 直连 IPv6 超时 | **BuildKit 构建不走 Docker 代理**（已知限制） | 先 `docker pull` 基础镜像到本地，FROM 命中本地缓存 |
| 代理配置不生效 | UI 是 Manual 但 daemon 直连 | 改完没 **Apply & Restart** | 代理设置必须重启 Docker 才生效 |

> 面试说坑要讲"现象→排查→结论"，比如 BuildKit 那个：
> "docker pull 能通但 compose build 超时，定位发现是 BuildKit 的 registry 交互不走 daemon 代理，预拉基础镜像到本地后构建直接命中缓存解决了。"

# ===== 阶段一：构建（Build）=====
# 用带 Maven + JDK17 的镜像来编译我们的代码
FROM maven:3.9-eclipse-temurin-17 AS build

# 容器里的工作目录
WORKDIR /app

# 先把 pom.xml 复制进去（这样依赖可以缓存，改代码不用重新下依赖）
COPY pom.xml .
COPY src ./src

# 编译并打包成 jar，跳过测试
RUN mvn clean package -DskipTests

# ===== 阶段二：运行（Run）=====
# 运行时只需要 JRE（镜像更小，只要能用 java -jar 跑就行）
FROM eclipse-temurin:17-jre

# 把阶段一打好的 jar 复制到运行镜像
COPY --from=build /app/target/*.jar /app/app.jar

# 容器对外暴露 8080
EXPOSE 8080

# 容器启动时执行的命令
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

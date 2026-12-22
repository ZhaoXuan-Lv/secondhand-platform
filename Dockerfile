# 第一阶段：用 Maven 镜像编译并打包
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# 第二阶段：只保留 JRE 和 jar，运行时镜像更小
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/secondhand-platform-2.0.0.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

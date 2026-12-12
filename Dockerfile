# ---- Giai đoạn 1: build cổng độc giả React (Vite) ----
FROM node:22-alpine AS portal
WORKDIR /app/portal
COPY portal/package*.json ./
RUN npm ci
COPY portal/ ./
# vite.config.js xuất ra ../web/src/main/webapp/portal
RUN npm run build

# ---- Giai đoạn 2: build WAR bằng Maven (core + web) ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY core core
COPY web web
COPY desktop/pom.xml desktop/pom.xml
COPY --from=portal /app/web/src/main/webapp/portal web/src/main/webapp/portal
RUN mvn -B -q -pl web -am package -DskipTests

# ---- Giai đoạn 3: chạy trên Tomcat 11 (Jakarta EE) ----
FROM tomcat:11.0-jdk17-temurin
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/web/target/library.war /usr/local/tomcat/webapps/library.war
ENV LIB_STORAGE=/data/storage
EXPOSE 8080

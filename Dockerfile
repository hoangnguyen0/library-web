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
COPY --from=build /app/web/target/library.war /usr/local/tomcat/webapps/ROOT.war
ENV LIB_STORAGE=/data/storage

# Tạo script khởi động đổi cổng HTTP sang $PORT của Render và vô hiệu hóa cổng shutdown 8005
RUN printf '#!/bin/sh\nPORT_NUM=${PORT:-8080}\nsed -i "s/8080/${PORT_NUM}/g" /usr/local/tomcat/conf/server.xml\nsed -i "s/8005/-1/g" /usr/local/tomcat/conf/server.xml\nexec catalina.sh run\n' > /start.sh && chmod +x /start.sh

CMD ["/start.sh"]
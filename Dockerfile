# 企业员工考勤与请假系统 — Dockerfile
FROM openjdk:21-jdk-slim
WORKDIR /app
COPY target/attendance-system-1.0.0-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]

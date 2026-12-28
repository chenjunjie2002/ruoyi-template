ARG JAVA_BASE_IMAGE=eclipse-temurin:25-jre
FROM ${JAVA_BASE_IMAGE}
WORKDIR /app
COPY --chmod=0444 ruoyi-admin.jar runtime.yml /app/
ENTRYPOINT ["java", "-jar", "/app/ruoyi-admin.jar"]

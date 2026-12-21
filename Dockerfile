# Stage 1: Build & extract Spring Boot layers (multi-arch: amd64 & arm64)
FROM maven:3.9-eclipse-temurin-25 AS builder
WORKDIR /build

# Cache Maven dependencies in a separate layer
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source and build fat JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# Extract layered JAR for optimal Docker layer caching (Spring Boot 3.4+)
RUN java -Djarmode=tools -jar target/IdiomaGo-0.0.1-SNAPSHOT.jar extract --layers --launcher --destination extracted

# Stage 2: Build minimal custom JRE (multi-arch: amd64 & arm64)
FROM amazoncorretto:25-alpine AS jre-builder
RUN jlink \
    --add-modules java.base,java.compiler,java.logging,java.xml,java.sql,java.naming,java.desktop,java.management,java.security.jgss,java.security.sasl,java.instrument,java.net.http,jdk.crypto.ec,jdk.charsets,jdk.unsupported \
    --strip-java-debug-attributes \
    --no-man-pages \
    --no-header-files \
    --compress=zip-6 \
    --output /jre

# Stage 3: Minimal Alpine runtime (non-root, multi-arch: amd64 & arm64)
FROM alpine:3.21 AS runtime
WORKDIR /app

ENV JAVA_HOME=/opt/jre
ENV PATH="${JAVA_HOME}/bin:${PATH}"

RUN addgroup -S spring && adduser -S spring -G spring

COPY --from=jre-builder /jre ${JAVA_HOME}
COPY --from=builder --chown=spring:spring /build/extracted/dependencies/ ./
COPY --from=builder --chown=spring:spring /build/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=spring:spring /build/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=spring:spring /build/extracted/application/ ./

USER spring:spring

EXPOSE 1731

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/./urandom", "org.springframework.boot.loader.launch.JarLauncher"]

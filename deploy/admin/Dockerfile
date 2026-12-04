# Serveur Spring Boot Admin (supervision technique du backend).
# Construit depuis la racine du dépôt :  docker build -f deploy/admin/Dockerfile -t sygefe-admin:<version> .

FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY gbufet-admin-server/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY gbufet-admin-server/src ./src
RUN mvn -q -B package -DskipTests && cp target/gbufet-admin-server-*.jar /build/admin.jar

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S sygefe && adduser -S -G sygefe sygefe
WORKDIR /app
COPY --from=build --chown=sygefe:sygefe /build/admin.jar admin.jar
USER sygefe
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=Africa/Lome"
EXPOSE 8090
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/admin.jar"]

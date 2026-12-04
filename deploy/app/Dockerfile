# Image applicative SYGEFE : écran Angular + API Spring Boot dans un seul jar.
# Construite depuis la racine du dépôt :  docker build -f deploy/app/Dockerfile -t sygefe-app:<version> .

# ── 1. Écran Angular (servi sous /sygefe/) ───────────────────────────────────
FROM node:22.23-alpine AS frontend
WORKDIR /build
COPY gbufet-app/package.json gbufet-app/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY gbufet-app/ ./
RUN npx ng build --configuration production

# ── 2. Backend, avec l'écran copié dans ses ressources statiques ─────────────
FROM maven:3.9.11-eclipse-temurin-21 AS backend
WORKDIR /build
COPY gbufet-backend/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY gbufet-backend/src ./src
COPY --from=frontend /build/dist/gbufet-app/browser/ ./src/main/resources/static/
RUN mvn -q -B package -DskipTests && cp target/gbufet-backend-*.jar /build/app.jar

# ── 3. Exécution : Java seul, utilisateur sans privilèges ────────────────────
FROM eclipse-temurin:21-jre-alpine
# UID/GID fixes (10001) : le dossier ./logs monté depuis le serveur doit appartenir à cet utilisateur
RUN addgroup -S -g 10001 sygefe && adduser -S -u 10001 -G sygefe sygefe \
    && mkdir -p /app/logs /app/pieces && chown -R sygefe:sygefe /app
WORKDIR /app
COPY --from=backend --chown=sygefe:sygefe /build/app.jar app.jar
USER sygefe
ENV SPRING_PROFILES_ACTIVE=prod \
    LOG_FILE_PATH=/app/logs/gbufet-backend.log \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=Africa/Lome"
EXPOSE 8082
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]

# Étape 1 : compilation Maven de tous les modules (partagée entre les images)
FROM maven:3.9-eclipse-temurin-17 AS compilation
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package

# Étape 2 : image d'exécution d'un seul service
FROM eclipse-temurin:17-jre
ARG SERVICE
ARG CLASSE
WORKDIR /app
COPY --from=compilation /src/${SERVICE}/target/${SERVICE}-1.0.jar app.jar
COPY --from=compilation /src/${SERVICE}/target/lib lib
ENV CLASSE=${CLASSE}
CMD ["sh", "-c", "exec java -cp 'app.jar:lib/*' $CLASSE"]

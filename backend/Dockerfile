# syntax=docker/dockerfile:1

# Etape 1 : compilation du backend avec Maven et le JDK 21.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# pom.xml d'abord, puis les sources : le cache Docker est reutilise tant que
# les sources ne changent pas.
COPY pom.xml ./
COPY src ./src
RUN mvn -B -q -DskipTests package

# Etape 2 : image d'execution, JRE 21 uniquement (plus petite, sans Maven).
FROM eclipse-temurin:21-jre
WORKDIR /app

# Le jar Spring Boot est un "fat jar" : il contient toutes les dependances.
COPY --from=build /build/target/gestion-stages-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

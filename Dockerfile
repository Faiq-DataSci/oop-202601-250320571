# Tahap 1: Build modul api (dan core) dengan Maven dan JDK 21
FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY core/pom.xml core/pom.xml
COPY api/pom.xml api/pom.xml
COPY core/src core/src
COPY api/src api/src
RUN mvn -B -ntp -pl api -am package -DskipTests

# Tahap 2: Jalankan JAR hanya dengan JRE 21
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/api/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

# ===== build stage =====
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -DskipTests clean package

# ===== runtime stage =====
FROM eclipse-temurin:17-jre
WORKDIR /app

# Copie le jar généré (le nom exact varie)
COPY --from=build /src/target/*.jar app.jar

# dossier uploads
RUN mkdir -p /app/uploads

EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
# Etapa 1: compila el proyecto con Maven y genera el fat-jar
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q clean package -DskipTests

# Etapa 2: solo el JRE y el jar (imagen mucho mas pequeña)
FROM eclipse-temurin:21-jre
COPY --from=build /app/target/*.jar /usr/share/app.jar
ENV SPRING_PROFILES_ACTIVE=docker
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/usr/share/app.jar"]

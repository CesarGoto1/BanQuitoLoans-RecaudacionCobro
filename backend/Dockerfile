FROM maven:3.9-eclipse-temurin-25 AS construccion
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=construccion /app/target/recaudacion-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8104 9104
ENTRYPOINT ["java", "-jar", "app.jar"]

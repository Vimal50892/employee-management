ARG JAR_SOURCE=build

# CI uses the Maven target directory as its build context.
FROM scratch AS verified
COPY *.jar /app/target/

# Local builds and Compose compile from source by default.

FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q clean package -DskipTests

FROM ${JAR_SOURCE} AS packaged

# --- Run stage ---

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd -r spring
USER spring
COPY --from=packaged /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]

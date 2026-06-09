FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /workspace

COPY yugo-commons yugo-commons
RUN mvn -q -f yugo-commons/pom.xml -DskipTests install
COPY yugo-auth yugo-auth
RUN mvn -q -f yugo-auth/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /workspace/yugo-auth/target/*.jar /app/app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

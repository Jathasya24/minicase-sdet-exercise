FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY app/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY app/src ./src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /srv/minicase
COPY catalog.json ./
COPY web ./web
COPY --from=build /build/target/minicase.jar app/minicase.jar
ENV MINICASE_ROOT=/srv/minicase \
    MINICASE_DB=/srv/minicase/data/minicase.db
EXPOSE 8000
CMD ["java", "-jar", "app/minicase.jar"]

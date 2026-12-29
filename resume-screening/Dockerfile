FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
RUN echo '<settings><mirrors><mirror><id>google</id><mirrorOf>central</mirrorOf><url>https://maven-central.storage-download.googleapis.com/maven2/</url></mirror></mirrors></settings>' > settings.xml
COPY pom.xml .
COPY src ./src
RUN mvn -B -s settings.xml clean package -Dmaven.test.skip=true > build.log 2>&1 || (grep -E "FATAL|ERROR" build.log | head -8; exit 1)

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java","-XX:MaxRAMPercentage=70","-jar","app.jar"]

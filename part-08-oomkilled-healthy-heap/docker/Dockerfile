# Part 8's demo image: the experiments on a plain JRE, no shell tricks needed.
FROM eclipse-temurin:21-jre
COPY target/classes /app
ENTRYPOINT ["java", "-cp", "/app"]

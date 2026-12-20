FROM eclipse-temurin:17-jre
COPY web/ /web/
COPY app.jar /app.jar
USER 1000:1000
ENTRYPOINT ["java","-jar","/app.jar"]

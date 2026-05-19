# Build des .java
FROM eclipse-temurin:11-jdk AS build

WORKDIR /build
COPY AniTracker/ ./AniTracker/

# on récupère servlet-api.jar depuis l'image Tomcat officielle
COPY --from=tomcat:9-jdk11 /usr/local/tomcat/lib/servlet-api.jar /tmp/servlet-api.jar

RUN find AniTracker/WEB-INF/classes -name '*.java' > /tmp/sources.txt && \
    javac -source 11 -target 11 \
          -cp "AniTracker/WEB-INF/lib/*:/tmp/servlet-api.jar" \
          -d AniTracker/WEB-INF/classes \
          @/tmp/sources.txt

# Image finale : Tomcat 9 avec notre webapp
FROM tomcat:9-jdk11

RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /build/AniTracker /usr/local/tomcat/webapps/AniTracker

EXPOSE 8080
CMD ["catalina.sh", "run"]

# Etapa 1: Compilación del proyecto usando Maven y Java 21
FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app

# Copiamos los archivos de configuración de Maven y el código fuente
mvnw pom.xml ./
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src

# Damos permisos de ejecución al wrapper de Maven y compilamos el JAR de producción
RUN chmod +x mvnw
RUN ./mvnw clean package -DskipTests

# Etapa 2: Imagen ligera para ejecución en producción
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Copiamos el JAR generado desde la etapa de compilación
COPY --from=build /app/target/libreria-0.0.1-SNAPSHOT.jar app.jar

# Render asigna dinámicamente un puerto mediante la variable de entorno PORT
ENV PORT=8080
EXPOSE 8080

# Comando para ejecutar la aplicación de Spring Boot
ENTRYPOINT ["java", "-jar", "app.jar"]
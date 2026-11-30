# Multi-stage build para optimizar el tamaño de la imagen

# Etapa 1: Build
FROM eclipse-temurin:21-jdk-alpine AS build

RUN apk add --no-cache wget unzip

WORKDIR /app

# Copiar archivos de configuración de Maven
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .

# Copiar código fuente
COPY src ./src

# Compilar la aplicación
RUN ./mvnw -B -ntp package -DskipTests

# Etapa 2: Runtime
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Crear usuario no-root para seguridad
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Copiar el JAR compilado desde la etapa de build
COPY --from=build /app/target/*.jar app.jar

# Exponer el puerto de la aplicación
EXPOSE 8080

# Variables de entorno por defecto
ENV JAVA_OPTS="-Xmx512m -Xms256m"

# Comando de inicio
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]

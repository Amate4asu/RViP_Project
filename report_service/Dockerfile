# Этап сборки приложения
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Копируем pom.xml и загружаем зависимости
COPY pom.xml .
RUN mvn dependency:go-offline

# Копируем исходный код
COPY src ./src

# Собираем приложение
RUN mvn clean package -DskipTests

# Этап запуска приложения
FROM eclipse-temurin:21-jre

WORKDIR /app

# Копируем собранный jar-файл
COPY --from=build /app/target/*.jar app.jar

# Порт приложения
EXPOSE 8082

# Запускаем приложение
ENTRYPOINT ["java", "-jar", "app.jar"]
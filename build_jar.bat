@echo off
mvn clean package -DskipTests > build_out.txt 2>&1
echo Done building.

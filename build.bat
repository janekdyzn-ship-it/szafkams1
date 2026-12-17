@echo off
call mvn -B clean package
echo Gotowe: target\szafkams.jar
pause

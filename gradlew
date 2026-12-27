#!/bin/sh
APP_HOME=$(cd "$(dirname "$0")" >/dev/null 2>&1 && pwd -P) || exit 1
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ -n "$JAVA_HOME" ]; then
  if [ -x "$JAVA_HOME/bin/java" ]; then JAVACMD="$JAVA_HOME/bin/java"; else echo "ERROR: bad JAVA_HOME: $JAVA_HOME" >&2; exit 1; fi
else
  JAVACMD="java"
fi
if ! command -v "$JAVACMD" >/dev/null 2>&1; then echo "ERROR: Java not found. Install JDK 17+." >&2; exit 1; fi
if [ ! -f "$CLASSPATH" ]; then echo "ERROR: gradle-wrapper.jar missing. Run: gradle wrapper --gradle-version 8.11.1" >&2; exit 1; fi
exec "$JAVACMD" $DEFAULT_JVM_OPTS $JAVA_OPTS $GRADLE_OPTS "-Dorg.gradle.appname=gradlew" -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"

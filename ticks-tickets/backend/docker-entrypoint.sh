#!/bin/sh
set -e

RAW_DB_URL="${DATABASE_URL:-$POSTGRES_URL}"

if [ -z "$SPRING_DATASOURCE_URL" ] && [ -n "$RAW_DB_URL" ]; then
  # Convert postgresql://user:pass@host[:port]/db?params -> SPRING_DATASOURCE_*
  CLEAN_URL="${RAW_DB_URL#postgres://}"
  CLEAN_URL="${CLEAN_URL#postgresql://}"

  USER_PASS="${CLEAN_URL%%@*}"
  HOST_AND_PATH="${CLEAN_URL#*@}"

  if [ "$USER_PASS" != "$CLEAN_URL" ]; then
    export SPRING_DATASOURCE_USERNAME="${USER_PASS%%:*}"
    export SPRING_DATASOURCE_PASSWORD="${USER_PASS#*:}"
  fi

  export SPRING_DATASOURCE_URL="jdbc:postgresql://${HOST_AND_PATH}"
  export HIBERNATE_DIALECT="org.hibernate.dialect.PostgreSQLDialect"
fi

exec java -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom -jar /app/app.jar

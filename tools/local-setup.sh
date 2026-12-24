#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
root="$PWD"

# The local profile owns migration and provisioning. Reject any cloud profile.
if [[ -n "${SPRING_PROFILES_ACTIVE:-}" && "${SPRING_PROFILES_ACTIVE}" != "local" ]]; then
  echo "Unset SPRING_PROFILES_ACTIVE or set it to local." >&2
  exit 1
fi
export SPRING_PROFILES_ACTIVE=local
export LOCAL_DB_URL="${LOCAL_DB_URL:-jdbc:postgresql://127.0.0.1:5432/advocate_local}"
export LOCAL_DB_USERNAME="${LOCAL_DB_USERNAME:-advocate_local}"

if [[ ! "$LOCAL_DB_URL" =~ ^jdbc:postgresql://127\.0\.0\.1:[0-9]{1,5}/advocate_local$ ]]; then
  echo "Specify a loopback advocate_local JDBC URL without options." >&2
  exit 1
fi
if [[ -z "${LOCAL_DB_PASSWORD:-}" ]]; then
  if [[ "${LOCAL_DB_TRUST:-}" == 1 ]]; then
    # The local PostgreSQL instance must already be configured for loopback trust.
    export LOCAL_DB_PASSWORD="local-trust-unused"
  else
    read -rsp "Local PostgreSQL password: " LOCAL_DB_PASSWORD
    echo
    export LOCAL_DB_PASSWORD
  fi
fi

umask 077
credential_dir="$root/backend/data"
credential_file="$credential_dir/local-demo-password"
mkdir -p "$credential_dir"
if [[ -z "${LOCAL_DEMO_PASSWORD:-}" ]]; then
  if [[ ! -f "$credential_file" ]]; then
    (set -o noclobber; openssl rand -hex 24 > "$credential_file")
  fi
  chmod 600 "$credential_file"
  LOCAL_DEMO_PASSWORD="$(<"$credential_file")"
fi
export LOCAL_DEMO_PASSWORD
export APP_LOCAL_BOOTSTRAP_ENABLED=true
export APP_AI_WORKER_ENABLED=false
export APP_AI_DEVELOPMENT_PROVIDER=disabled
export APP_IAP_ENABLED=false
if [[ -z "${JAVA_HOME:-}" && "$(uname -s)" == Darwin ]]; then
  if [[ -x /opt/homebrew/opt/openjdk@17/bin/java ]]; then
    export JAVA_HOME=/opt/homebrew/opt/openjdk@17
  else
    export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
  fi
fi

echo "Local fixture login: admin@vakeeldesk.test"
echo "Password is read from LOCAL_DEMO_PASSWORD or $credential_file (private file)."
echo "Starting backend on 127.0.0.1:${SERVER_PORT:-8080}; Flyway validates and applies pending migrations."
cd backend
maven_args=()
if [[ -n "${LOCAL_MAVEN_REPO:-}" ]]; then
  maven_args+=("-Dmaven.repo.local=$LOCAL_MAVEN_REPO")
fi
exec "$root/tools/maven/bin/mvn" "${maven_args[@]}" spring-boot:run

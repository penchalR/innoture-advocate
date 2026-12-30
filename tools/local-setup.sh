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
if [[ -z "${LOCAL_JWT_SECRET:-}" ]]; then
  jwt_file="$credential_dir/local-jwt-secret"
  if [[ ! -f "$jwt_file" ]]; then
    (set -o noclobber; openssl rand -hex 32 > "$jwt_file")
  fi
  chmod 600 "$jwt_file"
  LOCAL_JWT_SECRET="$(<"$jwt_file")"
fi
export LOCAL_JWT_SECRET
export APP_LOCAL_BOOTSTRAP_ENABLED=true
export APP_LOCAL_BOOTSTRAP_RESTORE_PLATFORM_ADMIN=false
if [[ "${LOCAL_RESTORE_PLATFORM_ADMIN:-}" == 1 ]]; then
  export APP_LOCAL_BOOTSTRAP_RESTORE_PLATFORM_ADMIN=true
fi
if [[ -n "${LOCAL_AI_MODEL:-}" ]]; then
  if [[ "${LOCAL_AI_LOCAL_ONLY_CONFIRMED:-}" != 1 ]]; then
    echo "Start loopback Ollama with OLLAMA_NO_CLOUD=1 and confirm its log says cloud disabled, then set LOCAL_AI_LOCAL_ONLY_CONFIRMED=1." >&2
    exit 1
  fi
  local_ai_port="${LOCAL_AI_OLLAMA_PORT:-11434}"
  if [[ ! "$LOCAL_AI_MODEL" =~ ^[a-zA-Z0-9][a-zA-Z0-9._:/-]*$ ]] || [[ "$(echo "$LOCAL_AI_MODEL" | tr '[:upper:]' '[:lower:]')" == *cloud* ]]; then
    echo "Choose an installed local Ollama model without a cloud alias." >&2
    exit 1
  fi
  if [[ ! "$local_ai_port" =~ ^[1-9][0-9]{0,4}$ ]] || (( local_ai_port > 65535 )); then
    echo "LOCAL_AI_OLLAMA_PORT must be a valid loopback port." >&2
    exit 1
  fi
  local_ai_daily="${LOCAL_AI_DAILY_TOKEN_LIMIT:-100000}"
  local_ai_output="${LOCAL_AI_OUTPUT_TOKEN_LIMIT:-3072}"
  if [[ ! "$local_ai_daily" =~ ^[1-9][0-9]{0,8}$ ]] || [[ ! "$local_ai_output" =~ ^[1-9][0-9]{0,3}$ ]] || (( local_ai_output > 4096 )); then
    echo "Set a positive local daily token allowance and an output limit between 1 and 4096." >&2
    exit 1
  fi
  if ! curl -fsS --max-time 5 -H 'Content-Type: application/json' --data "{\"model\":\"$LOCAL_AI_MODEL\"}" "http://127.0.0.1:$local_ai_port/api/show" >/dev/null; then
    echo "Ollama is unavailable or the selected local model is not installed." >&2
    exit 1
  fi
  export APP_AI_WORKER_ENABLED=true
  export APP_AI_DEVELOPMENT_PROVIDER=ollama
  export APP_AI_DEVELOPMENT_MODEL="$LOCAL_AI_MODEL"
  export APP_AI_DEVELOPMENT_OLLAMA_PORT="$local_ai_port"
  export APP_AI_DEVELOPMENT_LOCAL_ONLY_CONFIRMED=true
  export APP_AI_DEVELOPMENT_DAILY_TOKEN_LIMIT="$local_ai_daily"
  export APP_AI_DEVELOPMENT_OUTPUT_TOKEN_LIMIT="$local_ai_output"
  echo "Local AI worker enabled using Ollama model $LOCAL_AI_MODEL."
else
  export APP_AI_WORKER_ENABLED=false
  export APP_AI_DEVELOPMENT_PROVIDER=disabled
fi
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

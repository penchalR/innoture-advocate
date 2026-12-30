#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mode=${1:---check}
case "$mode" in
  --check) ;;
  --deploy)
    case "${PROJECT_ID:-}" in
      ""|your-gcp-project-id|your-project-id)
        echo "Choose the Advocate project from the list below." >&2
        gcloud projects list --format='table(projectId,name)'
        read -rp "Enter the exact GCP project ID: " PROJECT_ID ;;
    esac
    if [[ -z $PROJECT_ID || $PROJECT_ID == your-gcp-project-id || $PROJECT_ID == your-project-id ]]; then
      echo "A real project ID is required. Deployment stopped." >&2
      exit 2
    fi
    state=$(gcloud projects describe "$PROJECT_ID" --format='value(lifecycleState)')
    if [[ $state != ACTIVE ]]; then
      echo "Project $PROJECT_ID is not active. Deployment stopped." >&2
      exit 2
    fi
    ;;
  *) echo "Usage: $0 [--check|--deploy]" >&2; exit 2 ;;
esac

stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
stage=$(cd "$stage" && pwd -P)
(cd landing && if [[ ! -d node_modules ]]; then npm ci; fi)
(cd backend && ../tools/maven/bin/mvn clean package)
cp backend/target/advocate-office-backend-*.jar "$stage/app.jar"
cp deploy/Dockerfile "$stage/"
(
  cd app
  if [[ ! -d node_modules ]]; then npm ci; fi
  npx expo lint
  npx tsc --noEmit
  npm run build:overview
  EXPO_PUBLIC_API_URL=/api/v1 npx expo export --platform web --output-dir "$stage/web"
)
test -s "$stage/web/index.html"
test -s "$stage/web/overview/index.html"
if [[ $mode == --check ]]; then
  echo "Local package checks passed. No cloud changes."
  exit 0
fi

region=${REGION:-asia-south1}
service=advocate
account="advocate-run@$PROJECT_ID.iam.gserviceaccount.com"
bucket="gs://$PROJECT_ID-advocate-documents"
cloud() { gcloud --quiet --project="$PROJECT_ID" "$@"; }
cloud services enable run.googleapis.com cloudbuild.googleapis.com artifactregistry.googleapis.com \
  secretmanager.googleapis.com storage.googleapis.com iam.googleapis.com
if ! cloud iam service-accounts describe "$account" >/dev/null 2>&1; then
  cloud iam service-accounts create advocate-run
fi
if ! cloud storage buckets describe "$bucket" >/dev/null 2>&1; then
  cloud storage buckets create "$bucket" --location="$region" --uniform-bucket-level-access --public-access-prevention
fi
# Newly created accounts can take time to become visible to other services.
bind_runtime_role() {
  local delay output status
  for delay in 2 4 8 16 32 0; do
    if output=$(cloud "$@" 2>&1); then
      return 0
    else
      status=$?
    fi
    if [[ $delay == 0 || $output != *"Service account $account does not exist"* ]]; then
      echo "$output" >&2
      return "$status"
    fi
    echo "Waiting ${delay}s for $account to become visible..." >&2
    sleep "$delay"
  done
}
bind_runtime_role storage buckets add-iam-policy-binding "$bucket" --member="serviceAccount:$account" --role=roles/storage.objectUser

# Only send secret values on stdin. Reuse existing secrets on subsequent runs.
bindings=""
secret() {
  local key=$1 name=$2 value="" version
  if ! cloud secrets describe "$name" >/dev/null 2>&1; then
    case "$key" in
      JWT_SECRET) value=$(openssl rand -hex 64) ;;
      DB_URL)
        read -rp 'Direct Neon hostname (no credentials): ' host
        read -rp 'Database name: ' db
        [[ $host =~ ^[a-zA-Z0-9.-]+\.neon\.tech$ && $host != *-pooler.* && $db =~ ^[a-zA-Z0-9_-]+$ ]] || exit 2
        value="jdbc:postgresql://$host:5432/$db?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory" ;;
      *) read -rsp "$key: " value; echo ;;
    esac
    [[ -n $value ]] || exit 2
    if [[ $key == ADMIN_PASSWORD && ( ${#value} -lt 16 || ${#value} -gt 72 ) ]]; then
      echo "Use 16–72 ASCII characters for the initial admin password." >&2
      exit 2
    fi
    if [[ $key == ADMIN_EMAIL && $value != *@*.* ]]; then exit 2; fi
    printf %s "$value" | cloud secrets create "$name" --replication-policy=automatic --data-file=-
  fi
  bind_runtime_role secrets add-iam-policy-binding "$name" --member="serviceAccount:$account" --role=roles/secretmanager.secretAccessor >/dev/null
  version=$(cloud secrets versions describe latest --secret="$name" --format='value(name.basename())')
  [[ $version =~ ^[0-9]+$ ]]
  bindings="${bindings:+$bindings,}$key=$name:$version"
}
secret DB_URL advocate-db-url
secret DB_USERNAME advocate-db-user
secret DB_PASSWORD advocate-db-password
secret ADMIN_EMAIL advocate-admin-email
secret ADMIN_PASSWORD advocate-admin-password
secret JWT_SECRET advocate-jwt

access=(--allow-unauthenticated)
settings=SPRING_PROFILES_ACTIVE=gcp,TZ=Asia/Kolkata
if [[ $PROJECT_ID == innoture-advocate-dev ]]; then
  [[ $region == asia-south1 ]] || { echo "Development IAP is scoped to asia-south1" >&2; exit 2; }
  access=(--iap --no-allow-unauthenticated)
  settings+=,APP_IAP_ENABLED=true
fi
cloud run deploy "$service" --source="$stage" --region="$region" --service-account="$account" \
  --execution-environment=gen2 --port=8080 --cpu=1 --memory=1Gi --min-instances=0 --max-instances=3 \
  --concurrency=16 "${access[@]}" --update-env-vars="$settings" \
  --update-secrets="$bindings" \
  --add-volume="name=documents,type=cloud-storage,bucket=${bucket#gs://},mount-options=uid=1000;gid=1000" \
  --add-volume-mount=volume=documents,mount-path=/documents
url=$(cloud run services describe "$service" --region="$region" --format='value(status.url)')
if [[ $PROJECT_ID == innoture-advocate-dev ]]; then
  redirect=$(curl -sS -H 'Accept: text/html' -o /dev/null -w '%{redirect_url}' "$url/login")
  [[ $redirect == https://accounts.google.com/* || $redirect == https://iap.googleapis.com/* ]] ||
    { echo "Check the IAP login redirect at $url/login" >&2; exit 1; }
else
  curl -fsS --retry 3 "$url/login" -o /dev/null
  [[ $(curl -sS -o /dev/null -w '%{http_code}' "$url/api/v1/auth/me") == 401 ]]
fi
echo "Web app: $url   API: $url/api/v1"

# Deploy Advocate Office to Cloud Run

The script packages the Expo website and Spring Boot API together. Cloud Run scales to zero in Mumbai by default. Neon hosts PostgreSQL outside Google Cloud. Choose a Neon region that meets your data residency and latency requirements. Review backup retention and recovery before storing client data.

## Prerequisites

- Bash, JDK 17, Node.js compatible with the Expo project, npm, OpenSSL, curl and the Google Cloud CLI. Docker runs in Cloud Build.
- A dedicated billing-enabled GCP project. Sign in using `gcloud auth login`. The deployer needs permission to enable APIs, create and manage the service account, bucket and secrets, deploy from source, act as the runtime account and allow public Cloud Run invocation. For builds, use the Cloud Run Builder role or scope permissions to the resources used. In the development project the build account has Storage Object Viewer on the regional Cloud Run source bucket, Artifact Registry Writer on the cloud-run-source-deploy repository and Logs Writer on the project. See [Google's source deployment guide](https://cloud.google.com/run/docs/deploying-source-code).
- A dedicated empty Neon database and a role that can create tables and run Flyway migrations. Use a direct endpoint with TLS. Existing local data and uploaded files are not transferred.

## Run from the project root

```bash
./deploy/gcp.sh --check
./deploy/gcp.sh --deploy
```

The second command creates billable resources. Choose the exact project ID from the list. If PROJECT_ID is already set, the script uses it without prompting. Enter the Neon hostname without a scheme, database name, username, database password, initial administrator email and a unique 16–72 character ASCII admin password when prompted. Save the password in your password manager. The script generates the JWT signing secret. Only the packaged JAR, exported website and Dockerfile go to Cloud Build.

The deployment uses the advocate Cloud Run service, advocate-run service account, PROJECT_ID-advocate-documents bucket and advocate-prefixed secrets. The service allows public access to the website and login endpoint. Other application API requests require a bearer token. The private bucket is mounted at /documents. Each instance uses up to four database connections. Allow additional connections during revision rollouts.

## Verify and maintain

- Sign in at the printed URL. Create a test case, upload and retrieve a test document, and verify it remains available after a new revision. Verify backup restoration before production use.
- Redeploy with the same command. Existing secrets are reused. To rotate a database credential, add a new version in Secret Manager and redeploy. The bootstrap credentials only initialize the first admin. Updating those secrets does not reset an existing account.
- New GCP IAM permissions may take time to propagate. If access fails, check the failing role and rerun once it has propagated. Failed runs may leave resources in place.
- Roll back application code by routing traffic to the previous healthy Cloud Run revision. Database migrations persist across rollbacks. Check schema compatibility first.
- Cloud Run scales down when idle. Storage, builds, images, secrets, network traffic and Neon may still incur charges. Set budgets in both providers.

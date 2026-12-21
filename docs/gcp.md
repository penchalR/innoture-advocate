# Deploy Advocate Office to Cloud Run

The script packages the Expo website and Spring Boot API together. Cloud Run scales to zero in Mumbai by default. Neon hosts PostgreSQL outside Google Cloud. Choose a Neon region that meets your data residency and latency requirements. Review backup retention and recovery before storing client data.

## Prerequisites

- Bash, JDK 17, PostgreSQL tools (initdb and pg_ctl), Node.js compatible with the Expo project, npm, OpenSSL, curl and the Google Cloud CLI. Docker runs in Cloud Build.
- A dedicated billing-enabled GCP project. Sign in using `gcloud auth login`. The deployer needs permission to enable APIs, create and manage the service account, bucket and secrets, deploy from source, act as the runtime account and manage invocation settings for the service. For builds, use the Cloud Run Builder role or scope permissions to the resources used. In the development project the build account has Storage Object Viewer on the regional Cloud Run source bucket, Artifact Registry Writer on the cloud-run-source-deploy repository and Logs Writer on the project. See [Google's source deployment guide](https://cloud.google.com/run/docs/deploying-source-code).
- A dedicated empty Neon database and a role that can create tables and run Flyway migrations. Use a direct endpoint with TLS. Existing local data and uploaded files are not transferred.

## Run from the project root

```bash
./deploy/gcp.sh --check
./deploy/gcp.sh --deploy
```

The second command creates billable resources. Choose the exact project ID from the list. If PROJECT_ID is already set, the script uses it without prompting. Enter the Neon hostname without a scheme, database name, username, database password, initial administrator email and a unique 16–72 character ASCII admin password when prompted. Save the password in your password manager. The script generates the JWT signing secret. Only the packaged JAR, exported website and Dockerfile go to Cloud Build.

The deployment uses the advocate Cloud Run service, advocate-run service account, PROJECT_ID-advocate-documents bucket and advocate-prefixed secrets. The innoture-advocate-dev deployment requires Google IAP for the website and login endpoint. Other projects retain the public login configuration. Other application API requests require a bearer token. The private bucket is mounted at /documents. Each instance uses up to four database connections. Allow additional connections during revision rollouts.

## Verify and maintain

- Sign in at the printed URL. Create a test case, upload and retrieve a test document, and verify it remains available after a new revision. Verify backup restoration before production use.
- Redeploy with the same command. Existing secrets are reused. To rotate a database credential, add a new version in Secret Manager and redeploy. The bootstrap credentials only initialize the first admin. Updating those secrets does not reset an existing account.
- New GCP IAM permissions may take time to propagate. If access fails, check the failing role and rerun once it has propagated. Failed runs may leave resources in place.
- Roll back application code by routing traffic to the previous healthy Cloud Run revision. Database migrations persist across rollbacks. Check schema compatibility first.
- Cloud Run scales down when idle. Storage, builds, images, secrets, network traffic and Neon may still incur charges. Set budgets in both providers.


## Development web access

The private deployment targets the advocate service in asia-south1, project innoture-advocate-dev. Keep IAP enabled. Run `./deploy/enable-dev-iap.sh` once as an authorized operator on the existing service. It assigns the runtime account a custom role with iap.webServices.getIamPolicy and iap.webServices.setIamPolicy on that service alone. This is a sensitive permission to change its full IAP policy. Retain an authorized administrator for recovery.

In Users, save an active account using the person's exact @innoture.co.in Google email. The application grants the direct IAP-secured Web App User role after saving the account. Deactivation removes that direct grant, including one previously added manually. Group, conditional and inherited permissions are separate. The application also checks the active flag and current role on authenticated requests.

If Google rejects the change, the database account remains saved. Use Retry Google access on that account after checking the address, Google identity and runtime permissions. The status reports direct grants only. Google changes can take time to propagate. Outside addresses require manual setup. No Neon or Secret Manager access is granted.

Local development uses the active gcloud identity, which needs those same two permissions for automatic updates. If a developer lacks them, an admin can retry from the deployed Users page. Set APP_IAP_ENABLED=false locally to disable this integration. Integration tests isolate Google API calls with mock responses.

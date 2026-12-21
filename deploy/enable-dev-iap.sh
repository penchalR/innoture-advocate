#!/usr/bin/env bash
# One-time setup after enabling IAP on the existing private development service.
set -euo pipefail
project=innoture-advocate-dev
role=advocateWebAccess
permissions=iap.webServices.getIamPolicy,iap.webServices.setIamPolicy
if ! gcloud iam roles describe "$role" --project="$project" >/dev/null 2>&1; then
  gcloud iam roles create "$role" --project="$project" --title="Advocate web access" \
    --permissions="$permissions" --stage=GA
fi
gcloud iam roles describe "$role" --project="$project" --format=json |
  python3 -c 'import json,sys
if set(json.load(sys.stdin)["includedPermissions"]) != set(sys.argv[1].split(",")):
    sys.exit("Unexpected permissions on custom role")' "$permissions"
gcloud iap web add-iam-policy-binding --resource-type=cloud-run --service=advocate \
  --region=asia-south1 --project="$project" \
  --member="serviceAccount:advocate-run@$project.iam.gserviceaccount.com" \
  --role="projects/$project/roles/$role"

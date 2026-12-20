"""Validate a Neon connection locally before deploying pinned secret versions."""
import getpass
import os
import re
import subprocess
import sys
from urllib.parse import unquote, urlsplit


def parse_connection(raw):
    try:
        uri = urlsplit(raw.strip())
        host = (uri.hostname or "").replace("-pooler.", ".", 1)
        user = unquote(uri.username or "")
        password = unquote(uri.password or "")
        db = unquote(uri.path[1:])
        if (uri.scheme in ("postgres", "postgresql") and uri.port in (None, 5432)
                and re.fullmatch(r"ep-[a-z0-9-]+(?:\.[a-z0-9-]+)*\.neon\.tech", host)
                and re.fullmatch(r"[a-zA-Z0-9_-]+", db)
                and re.fullmatch(r"[a-zA-Z0-9_-]+", user)
                and password and password.strip("*") and password.isprintable()):
            return host, db, user, password
    except ValueError:
        pass
    sys.exit("Use Copy connection string in Neon. A masked password cannot be used.")


def cloud(*args, data=None):
    return subprocess.check_output(
        ["gcloud", "--project=innoture-advocate-dev", *args],
        input=data, text=True).strip()


def main():
    if not sys.stdin.isatty():
        sys.exit("Run interactively in a terminal.")
    host, db, user, password = parse_connection(
        getpass.getpass("Paste the full Neon connection string (hidden): "))
    print(f"Checking {user} on {host}/{db} before updating GCP...", flush=True)
    env = {k: v for k, v in os.environ.items() if not k.startswith("PG")}
    env.update(PGPASSWORD=password, PGSSLMODE="verify-full", PGSSLROOTCERT="system",
               PGCONNECT_TIMEOUT="15", PGCHANNELBINDING="require")
    subprocess.run(["psql", "-X", "-w", "-h", host, "-U", user, "-d", db,
                    "-Atc", "SELECT 1"], env=env, check=True)
    jdbc = (f"jdbc:postgresql://{host}:5432/{db}?sslmode=verify-full"
            "&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory")
    bindings = []
    for key, name, value in [("DB_URL", "advocate-db-url", jdbc),
                             ("DB_USERNAME", "advocate-db-user", user),
                             ("DB_PASSWORD", "advocate-db-password", password)]:
        version = cloud("secrets", "versions", "add", name, "--data-file=-",
                        "--format=value(name.basename())", data=value)
        if not version.isdigit():
            sys.exit("Could not determine secret version.")
        bindings.append(f"{key}={name}:{version}")
    print(cloud("run", "services", "update", "advocate", "--region=asia-south1",
                "--update-secrets=" + ",".join(bindings), "--format=value(status.url)"))


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as error:
        sys.exit(error.returncode)

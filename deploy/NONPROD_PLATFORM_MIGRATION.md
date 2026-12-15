# Deploying Dokimion on the paranext/k8s-platform nonprod cluster

**Status:** deployed to nonprod; SSO (Part 4) built and live. Current state and next steps:
[Status — 2026-12-15](#status--2026-12-15) at the end. **Model:** `ptreg-dev` (the Paratext Registry dev workload) — it is the closest
existing app: Mongo StatefulSet + ECR image + Secrets Manager + VirtualService + Cognito at the shared ALB.

This replaces the standalone **ALB-Ingress** model in `deploy/eks/` (`40-ingress.yaml`, `apply.sh`,
`deploy.env`, `provision-aws.sh`). On this cluster, routing and auth are owned by the platform: Istio
VirtualServices behind a shared `main-gateway`/ALB, Cognito via `addProtectedApp`, and GitOps via
Argo CD reading manifests from the **k8s-platform** repo. The LB controller here only has
`TargetGroupBinding` permissions (`lib/nonprod/alb.ts:151`) and Argo CD projects block workloads from
creating routing resources — so an Ingress cannot work.

## Fixed values (from k8s-platform)
| | |
|---|---|
| cluster id | `z0804-06` |
| region | `us-east-2` |
| hosted zone | `nonprod.aws.paratext.org` (`HOSTED_ZONE_NAME`, `lib/nonprod/index.ts:49`) |
| app host | **`dokimion.nonprod.aws.paratext.org`** (covered by the existing cert + allowed hosts) |
| namespace | **`dokimion`** |
| node affinity (required on every pod) | `node.kubernetes.io/role In [workload]` |
| storage class | platform `gp3` (no custom StorageClass) |
| network policy | enforced in nonprod (`lib/nonprod/vpc-cni.ts:33`) — keep ours |

## Two repos
- **k8s-platform** (CDK + Argo CD manifests) — the bulk of the work; this is where the deploy actually lives.
- **dokimion** — mostly *removing* `deploy/` plumbing; keep the app image build + a GitHub Actions
  job that pushes to the new ECR. The live K8s manifests move to k8s-platform.

---

# Part 1 — k8s-platform: CDK (AWS resources)

New stack dir `lib/nonprod/workloads/dokimion/`, copied from `ptreg-dev/`.

### `lib/nonprod/workloads/dokimion/ecr.ts`
Copy of `ptreg-dev/ecr.ts`, changing:
- `repositoryName: "dokimion"`
- role name `github-actions-dokimion-ecr-push`
- OIDC trust `sub` → the Dokimion repo + branch. The repo is `github.com/sillstest/dokimion` (not moved
  orgs), so the plain form works: `repo:sillstest/dokimion:ref:refs/heads/main`.
  (ptreg used the immutable `owner@id/repo@id` form only because it moved from ubsicap. If you prefer
  immutable here too: `gh api repos/sillstest/dokimion/actions/oidc/customization/sub`.)
- Keep `imageScanOnPush`, the lifecycle rules, `grantProdPull`, `grantPullPush`, `ecr:GetAuthorizationToken`.

### `lib/nonprod/workloads/dokimion/secrets.ts`
Copy of `ptreg-dev/secrets.ts` but **one** secret with **one** key — the only real secret is the admin
password hash:
```ts
const NAMESPACE = "dokimion";
const WORKLOAD = "dokimion";
this.dokimionSecrets = new secretsmanager.Secret(this, `${props.clusterId}-${NAMESPACE}-${WORKLOAD}`, {
  secretName: `/k8s-platform/${props.clusterId}/${NAMESPACE}/${WORKLOAD}`,
  description: "Secrets for Dokimion (dev)",
  secretObjectValue: {
    // AES ciphertext of the admin password (see deploy/eks/aes-encrypt.java). NOT plaintext.
    AUTH_ADMIN_PASSWORD: cdk.SecretValue.unsafePlainText("PLACEHOLDER"),
  },
});
this.dokimionSecrets.grantRead(props.dokimionRole);
```
(Heed ptreg's warning: never edit `secretObjectValue` after deploy — the real value is set by hand in
Secrets Manager; a redeploy would overwrite it with PLACEHOLDER within ~2 min.)

### `lib/nonprod/workloads/dokimion/index.ts`
Copy `ptreg-dev/index.ts`, drop S3, keep ECR + Secrets:
```ts
export class DokimionDevStack extends cdk.NestedStack {
  public readonly ecr: DokimionEcr;
  public readonly secrets: DokimionSecrets;
  constructor(scope, id, props: DokimionDevStackProps) {
    super(scope, id, props);
    const dokimionRole = props.irsaRoles["dokimion/dokimion"];
    if (!dokimionRole) throw new Error("Missing IRSA role for dokimion. Add it to catalog.yaml.");
    this.ecr = new DokimionEcr(this, "Ecr", { githubOidcProvider: props.githubOidcProvider });
    this.secrets = new DokimionSecrets(this, "Secrets", { clusterId: props.clusterId, dokimionRole });
  }
}
```

### `workloads/nonprod/catalog.yaml` (adds IRSA + plain SA)
```yaml
dokimion:
  dokimion:
    description: Dokimion test-management app (dev environment)
  mongodb:
    description: MongoDB for Dokimion (dev environment)
    irsa: false
```
This generates the IRSA role keyed `dokimion/dokimion` (read access to the secret) and a plain
ServiceAccount for mongo (no AWS access needed).

### `lib/nonprod/index.ts` — two additions
1. Instantiate the stack next to `PtregDevStack` (~line 180, inside the `clusterConfigs` loop):
```ts
new DokimionDevStack(this, `Workloads-dokimion-${config.id}`, {
  clusterId: config.id,
  irsaRoles: irsaStack.roles,
  githubOidcProvider: githubOidc.provider,
});
```
2. Cognito on the shared ALB, next to `addArgocdAuth` (~line 385):
```ts
cognitoAuth.addProtectedApp("dokimion", {
  hostHeader: `dokimion.${HOSTED_ZONE_NAME}`,
  httpsListener: albStack.httpsListener,
  targetGroup: albStack.istioTargetGroup,
  hostedZone: dnsStack.hostedZone,
  priority: 14, // pick a free listener-rule priority (argocd=12, kubectl=…); verify no clash
});
```
This creates the Cognito app client, the callback URL, the ALB auth rule, and the DNS CNAME for the host.

---

# Part 2 — k8s-platform: Argo CD manifests (`workloads/nonprod/dokimion/manifests/`)

Four manifests (+ the shared-dir entries), mirroring `ptreg-dev/manifests/`.

### `secret-provider-class.yaml`
```yaml
apiVersion: secrets-store.csi.x-k8s.io/v1
kind: SecretProviderClass
metadata: { name: dokimion-secrets, namespace: dokimion }
spec:
  provider: aws
  parameters:
    region: us-east-2
    objects: |
      - objectName: "/k8s-platform/z0804-06/dokimion/dokimion"
        objectType: "secretsmanager"
        jmesPath:
          - { path: AUTH_ADMIN_PASSWORD, objectAlias: AUTH_ADMIN_PASSWORD }
  secretObjects:
    - secretName: dokimion-secrets
      type: Opaque
      data:
        - { objectName: AUTH_ADMIN_PASSWORD, key: AUTH_ADMIN_PASSWORD }
```

### `config.yaml` (ConfigMap — non-secret env; replaces `20-dokimion-config.yaml`'s ConfigMap)
Keys map 1:1 to what `deploy/container/docker-entrypoint.sh` renders into `quack.properties`:
```yaml
apiVersion: v1
kind: ConfigMap
metadata: { name: dokimion-config, namespace: dokimion }
data:
  MONGO_URI: "mongodb://mongo.dokimion.svc.cluster.local:27017/"   # standalone, no replicaSet
  MONGO_DBNAME: "dokimion"
  AUTH_DOMAIN: "dokimion.nonprod.aws.paratext.org"                 # session-cookie host
  QUACK_UI_URL: "https://dokimion.nonprod.aws.paratext.org"
  AUTH_ADMIN_LOGIN: "admin"
  WHORU_SESSION_PROVIDER: "ru.greatbit.whoru.auth.providers.HazelcastSessionProvider"
  QUACK_MULTI_ORG_MODE: "false"
  QUACK_ORGS_ENABLED: "false"
  JAVA_OPTS: "-Xms512m -Xmx2g -XX:+UseG1GC -XX:MaxMetaspaceSize=512m"
```

### `mongodb.yaml` (stock `mongo:7`, STANDALONE — simpler than ptreg, which needs a replica set for oplog)
```yaml
apiVersion: apps/v1
kind: StatefulSet
metadata: { name: mongo, namespace: dokimion, labels: { app: mongo } }
spec:
  replicas: 1
  serviceName: mongo-headless
  selector: { matchLabels: { app: mongo } }
  persistentVolumeClaimRetentionPolicy: { whenDeleted: Retain, whenScaled: Retain }   # ptreg pattern
  template:
    metadata: { labels: { app: mongo } }
    spec:
      serviceAccountName: mongodb
      affinity:
        nodeAffinity:
          requiredDuringSchedulingIgnoredDuringExecution:
            nodeSelectorTerms:
              - matchExpressions:
                  - { key: node.kubernetes.io/role, operator: In, values: [workload] }
      containers:
        - name: mongo
          image: mongo:7                                  # stock image → no second ECR repo
          args: ["--wiredTigerCacheSizeGB", "1", "--bind_ip_all"]   # standalone (no --replSet)
          ports: [ { containerPort: 27017, name: tcp-mongo, protocol: TCP } ]  # Istio-friendly name
          readinessProbe: { exec: { command: ["mongosh","--quiet","--eval","db.adminCommand('ping').ok"] }, initialDelaySeconds: 10, periodSeconds: 10 }
          resources: { requests: { cpu: 100m, memory: 256Mi }, limits: { cpu: 500m, memory: 1Gi } }
          volumeMounts: [ { name: data, mountPath: /data/db } ]
  volumeClaimTemplates:
    - metadata: { name: data, labels: { app: mongo } }
      spec: { accessModes: [ReadWriteOnce], storageClassName: gp3, resources: { requests: { storage: 20Gi } } }
---
apiVersion: v1
kind: Service
metadata: { name: mongo, namespace: dokimion }
spec:
  selector: { app: mongo }
  ports: [ { name: tcp-mongo, port: 27017, targetPort: 27017 } ]
---
apiVersion: v1
kind: Service
metadata: { name: mongo-headless, namespace: dokimion }
spec:
  clusterIP: None
  selector: { app: mongo }
  ports: [ { name: tcp-mongo, port: 27017, targetPort: 27017 } ]
```

### `deployment.yaml` (app + Service; istio-injected, secret-mounted)
Mirrors `ptreg-dev/deployment.yaml`: `sidecar.istio.io/inject: "true"`, node affinity,
`serviceAccountName: dokimion`, config via `configMapKeyRef`, the one secret via `secretKeyRef`, and the
CSI `secrets-store` volume (required to trigger the sync).
```yaml
apiVersion: apps/v1
kind: Deployment
metadata: { name: dokimion, namespace: dokimion, labels: { app: dokimion } }
spec:
  replicas: 1
  selector: { matchLabels: { app: dokimion } }
  template:
    metadata: { labels: { app: dokimion, mongo-client: "true", sidecar.istio.io/inject: "true" } }
    spec:
      serviceAccountName: dokimion
      affinity:
        nodeAffinity:
          requiredDuringSchedulingIgnoredDuringExecution:
            nodeSelectorTerms:
              - matchExpressions:
                  - { key: node.kubernetes.io/role, operator: In, values: [workload] }
      containers:
        - name: dokimion
          image: <acct>.dkr.ecr.us-east-2.amazonaws.com/dokimion:latest
          imagePullPolicy: Always
          ports: [ { containerPort: 80, name: http, protocol: TCP } ]  # nginx; Istio http detection
          envFrom: [ { configMapRef: { name: dokimion-config } } ]
          env:
            - name: AUTH_ADMIN_PASSWORD
              valueFrom: { secretKeyRef: { name: dokimion-secrets, key: AUTH_ADMIN_PASSWORD } }
          readinessProbe: { httpGet: { path: /healthz, port: 80 }, initialDelaySeconds: 20, periodSeconds: 10 }
          livenessProbe:  { httpGet: { path: /healthz, port: 80 }, initialDelaySeconds: 40, periodSeconds: 20 }
          resources: { requests: { cpu: 250m, memory: 512Mi }, limits: { cpu: "1", memory: 2Gi } }
          volumeMounts: [ { name: secrets-store, mountPath: /mnt/secrets-store, readOnly: true } ]
      volumes:
        - name: secrets-store
          csi: { driver: secrets-store.csi.k8s.io, readOnly: true, volumeAttributes: { secretProviderClass: dokimion-secrets } }
---
apiVersion: v1
kind: Service
metadata: { name: dokimion, namespace: dokimion }
spec:
  selector: { app: dokimion }
  ports: [ { name: http, port: 80, targetPort: 80 } ]
```
> Note: `envFrom` injects the ConfigMap as-is; but the entrypoint’s env-render still needs
> `AUTH_ADMIN_PASSWORD` and `MONGO_URI`. Both are provided (secret + ConfigMap). The entrypoint already
> **refuses to start if a quack.properties is mounted**, so do NOT mount one here — it env-renders.

### Shared-dir entries (one file each, same as ptreg-dev)
- `workloads/nonprod/namespaces/` → `dokimion` namespace (+ `istio-injection` per platform convention).
- `workloads/nonprod/serviceaccounts/` → SAs `dokimion` (IRSA-annotated by CDK) and `mongodb` (plain).
- `workloads/nonprod/networkpolicies/` → **keep our NetworkPolicy** (only `mongo-client=true` pods reach
  `tcp-mongo`); enforcement is on.
- `workloads/nonprod/virtualservices/manifests/dokimion.yaml`:
```yaml
apiVersion: networking.istio.io/v1
kind: VirtualService
metadata: { name: dokimion, namespace: istio-system }
spec:
  hosts: [ dokimion.nonprod.aws.paratext.org ]
  gateways: [ main-gateway ]
  http:
    - route:
        - destination: { host: dokimion.dokimion.svc.cluster.local, port: { number: 80 } }
          weight: 100
```
- `workloads/nonprod/dokimion/argocd.yaml` → an Argo CD `Application` for the workload (copy
  `ptreg-dev`’s), so Argo syncs `workloads/nonprod/dokimion/manifests/`. (Also register in whatever
  app-of-apps / `catalog` Argo uses — follow how `ptreg-dev` is wired.)

---

# Part 3 — dokimion repo changes (`deploy/`)
- **Remove:** `deploy/eks/40-ingress.yaml`, `apply.sh`, `deploy.env`, `provision-aws.sh`,
  `deploy/Dockerfile.mongo` + its dockerignore, and the mongo half of `push-image.sh` (stock `mongo:7`
  now → no second ECR repo). `20-dokimion-config.yaml` / `30-dokimion.yaml` / `10-mongo.yaml` become the
  **source** that was translated into Part 2 (keep as reference or delete — the live manifests are in
  k8s-platform).
- **Keep:** `deploy/Dockerfile`, `deploy/container/*` (entrypoint/nginx/template), `run-local.sh`,
  `test.sh`, `build-e2e-seed.sh`, `aes-encrypt.java`, the CI/E2E workflows.
- **Add:** a GitHub Actions job (or extend `ci.yml`) that, on push to `main`, assumes
  `github-actions-dokimion-ecr-push` via OIDC and pushes `dokimion:latest`/`:${sha}` to the new ECR repo
  (replaces the local `push-image.sh` for this cluster). This is exactly the ptreg `ci.yml` pattern.

### Runtime image on Ubuntu 24.04 (`7f0e2ec3`, 2026-12-09)
> **Move the runtime image to Ubuntu 24.04 (eclipse-temurin:21-jre-noble)**
>
> On jammy, apt-get upgrade left 76 OS advisories (none high) that 22.04
> cannot fix; several are fixed only in 24.04. On noble: 97 source packages
> instead of 119, 47 advisories, none high, none with a pending fix.
>
> nginx 1.18 -> 1.24 and bash 5.1 -> 5.2. Verified locally: nginx -t,
> app up against Mongo (healthz/UI 200, session 401, login 200/401),
> docker stop (143), restart, and nginx-crash supervision.
> The weekly rebuild check reads the base from this file, so it follows.

---

# Part 4 — SSO sign-in (app-side, after go-live)

> **Built** as `com.testquack.api.security.AlbOidcAuthProvider` (live on nonprod since v1.00.3; see
> the status section at the end). The design notes below are the original proposal; the decisions
> they left open were: unknown SSO user → turned away with a message (no auto-create); token trusted
> only if signed by the configured ALB **and** issued for the configured client ID, with the key
> fetched from the region in the configured ARN.

**Recommended:** a new Dokimion login provider that trusts the load balancer, so a user who has
signed in at Cognito is logged straight into Dokimion with no second password prompt. Without this,
Part 1's `addProtectedApp` still gives *two* logins (Cognito at the ALB, then Dokimion's own form) —
Option A. This part turns that into real SSO. It is independent of the deploy and can land after
go-live; the platform needs nothing extra once the Cognito sign-in is in place.

**How it works:** after the SSO sign-in, the ALB adds a signed JWT to every forwarded request,
`x-amzn-oidc-data`, carrying the user's email. The provider verifies that token and starts the
session from it.

**The code (all anchors verified in this repo):**
- Dokimion selects its provider from `whoru.auth.provider` (every live config = `DbAuthProvider`;
  here it is `WHORU_AUTH_PROVIDER` in the ConfigMap). Point it at a small subclass of
  `com.testquack.api.security.DbAuthProvider`.
- Override `DbAuthProvider.authImpl(HttpServletRequest, HttpServletResponse)` (`DbAuthProvider.java:58`):
  if a valid `x-amzn-oidc-data` header is present, resolve the Dokimion user by the `email` field
  (`beans/src/main/xsd/user.xsd`) and start the session via the existing `dbAuthAs(...)` path
  (the same call the password branch uses, `DbAuthProvider.java:~103`); otherwise fall back to
  `super.authImpl(...)` (admin/password).
- **Keeps** Dokimion's existing users, roles and permissions unchanged.

**Must-haves:**
- **Verify the token**: check the JWT signature *and* that it was issued by our ALB (fetch the signer
  public key from the `x-amzn-oidc-data` header's `kid` via the regional ALB key endpoint; validate).
  Never trust the header as presented — it is client-spoofable if unverified.
- **Unknown SSO user** (valid token, no Dokimion account): decide to either turn them away or
  auto-create with a default role. Pick one explicitly.
- **Keep the admin password login** as an emergency fallback (the `super.authImpl` branch does this).
- **UI:** a small change so the login form is not shown when SSO is in effect.
- **Side benefit:** Dokimion stores user passwords as `MD5(password + login)` (`DbAuthProvider.java:101`),
  which is weak; under SSO those stored passwords stop mattering.

**Why not the existing Cognito provider** (`OrgCognitoAuthProvider` → whoru 1.9 `CognitoAuthProvider`):
it runs its *own* Cognito login (needs fixed AWS access keys), fails when Cognito omits first/last-name
claims (SSO-dependent on SAML attribute mapping), and ignores Dokimion's stored users/roles (user lists
come back empty unless multi-org mode is on). Adapting it is more work than the subclass above —
so `QUACK_MULTI_ORG_MODE=false` stays, and the Cognito provider is **not** used.

**Owner / timing:** Bob, app-side; after go-live. Until it lands, Option A (two logins) is the interim.

---

# Testing & E2E gating

**The Selenium suite is a CI gate, not a nonprod deploy step.** Automated E2E and this deploy are two
independent tracks, by design:

- **Where Selenium runs:** `.github/workflows/e2e.yml` builds its own throwaway app + Mongo inside the
  CI runner and runs the headless suite against `localhost` with the sanitized fixture
  (`Dokimion_Tests/fixtures/seed.archive.gz`). It never targets a deployed environment.
- **The gate:** the GitHub Actions job that pushes the image to the new ECR (Part 3) should run **after**
  the unit tests (`test.sh` equivalent) and the E2E suite are green — green suite → build → push → the
  image that Argo pulls is one that passed. So E2E gates **what gets deployed**, upstream of Phase 3.
- **The nonprod deploy itself does NOT run Selenium.** Its post-deploy check is the **smoke test** in
  Phase 5 (pods/Mongo healthy, `/healthz`, manual Cognito→login), not the automated suite.

Why not point Selenium at the live nonprod host:
- **Cognito** gates the shared ALB; the suite only knows Dokimion's own login form,
  so it can't get past the hosted-UI redirect.
- **Seed/credential mismatch:** nonprod Mongo starts empty and its admin is the real hashed password,
  not the E2E fixture users/`AdminPass`.
- It would run **destructive UI tests against the shared cluster**.

If a live smoke-level E2E is ever wanted against nonprod, it would be a *separate* effort needing a
Cognito bypass (or an in-cluster URL that skips the ALB) plus seeding the fixture — out of scope here.

---

# Deploy order
1. k8s-platform: add catalog entry + CDK stack + `addProtectedApp`; `cdk deploy` → creates ECR, IRSA
   role, Secrets Manager secret (PLACEHOLDER), Cognito app client + ALB rule + DNS CNAME.
2. Set the real `AUTH_ADMIN_PASSWORD` by hand in Secrets Manager: the PBKDF2 hash from
   `java com.testquack.api.security.AdminPasswordHash '<password>'` (the old AES ciphertext still works, with a warning).
3. dokimion: push the app image to the new ECR (CI OIDC job).
4. k8s-platform: add the Argo CD manifests + VirtualService + argocd.yaml; Argo syncs `dokimion`.
5. Browse `https://dokimion.nonprod.aws.paratext.org` → Cognito → Dokimion login (admin + the hash’s password).

# Open items to confirm
- **Priority** for `addProtectedApp` (must not collide with existing ALB listener rules).
- Exact **namespace/SA** manifests + the Argo **app-of-apps** registration — copy `ptreg-dev`’s exactly.
- Whether the dokimion GitHub OIDC `sub` should be the plain or immutable form (see `ecr.ts` note).
- Account id for the ECR image reference in `deployment.yaml` (fill after `cdk deploy`).
- Data seeding: the cluster Mongo starts empty; use `deploy/migrate-data.sh` (dump → `kubectl exec`
  restore) once the pod is up, same as before.
- **SSO provider (Part 4), to decide before building it:** (a) policy for a valid-token user with no
  Dokimion account — reject vs. auto-create-with-default-role; (b) the ALB public-key/issuer the token
  verifier trusts (regional ALB signing endpoint for `us-east-2`); (c) whether go-live ships with
  Option A (two logins) and Part 4 follows, or Part 4 blocks go-live.

---

# Status — 2026-12-15

## Releases (ECR tags, from the Release workflow)
| Tag | Commit | What |
|---|---|---|
| v1.00.3 | `64510496` | SSO provider, SSO-denied page, SSO logout, Turnstile removed, admin-only email/role, admin API token off by default |
| v1.00.4 | `2d8e5abc` | Fix: SSO user lookup read the empty `user` collection, so every SSO user got "no Dokimion account". Now reads `users` |
| v1.00.5 | `42a2aff6` (includes `1badf0e9`) | Password hardening, below |

v1.00.3 was verified on nonprod (forged token, admin token and logout checks passed; sign-in failed on
the lookup bug). v1.00.4 and v1.00.5 are tagged; **SSO sign-in on nonprod is not yet confirmed** with
either. Re-run the SSO checks there after deploying v1.00.5.

## What v1.00.5 changes
- **Password login is refused on the public URL.** A request carrying `x-amzn-oidc-data` (i.e. through
  the ALB) gets 401 for any login name or password, before any password is checked, the admin's
  included. Through a port-forward (no header) the admin password login still works.
- **Forgot-password** no longer changes the password: it emails a temporary password that works once
  within 1 hour (then a new password is required) and the current password keeps working. One email
  per login per 15 minutes, the same answer for unknown logins, refused through the ALB. Pending
  temporary passwords are kept in the Mongo collection `password_resets`.
- **No password hashes in sessions or logs.** Sessions (returned by `/user/login`, `/user/session`)
  no longer carry the hash, and the repository no longer prints whole User objects.
- **Fixes along the way:** a login no longer wipes the user's API token; deleted users can no longer
  sign in with a password; a password failing the rules is no longer accepted because it contains `&`.
- On the public URL the login page sends the browser to `/` or to the SSO-denied page instead of
  showing a form that cannot work.

## Environment variables (ConfigMap / Secrets Manager)
| Variable | Required | Notes |
|---|---|---|
| `AUTH_ALB_OIDC_SIGNER_ARN` | yes, for SSO | ALB ARN. Setting it switches the provider to `AlbOidcAuthProvider` |
| `AUTH_ALB_OIDC_CLIENT_ID` | yes, with the ARN | Cognito app client ID of Dokimion's ALB rule; startup fails without it |
| `AUTH_ALB_OIDC_LOGOUT_URL` | recommended | Absolute `https://` URL (Cognito logout → AWS access portal) |
| `AUTH_ALB_OIDC_CONTACT` | optional | Who users should ask; default "a Dokimion administrator" |
| `AUTH_ALB_OIDC_SESSION_COOKIE` | optional | Default `AWSALBAuthSessionCookie` |
| `AUTH_ADMIN_TOKEN` | optional | Admin API token; default is a random value at each start. If set, at least 32 characters |
| `AUTH_ADMIN_PASSWORD` | yes | PBKDF2 hash (`AdminPasswordHash.java`) |
| `SMTP_USERNAME` | no; **unset on nonprod** | Sending Gmail address. With `SMTP_PASSWORD`, turns forgot-password email on |
| `SMTP_PASSWORD` | no; **unset on nonprod** | Its Google app password (secret). Both unset = email off |

## Next steps
1. Deploy v1.00.5 to nonprod and check: an SSO user with an account signs in; one without gets the
   "No Dokimion access" message; password login through the public URL is refused; the admin
   password login through a port-forward works; logout.
2. **Email: off on the new server (decided 2026-12-15).** The Gmail app password that was written
   into `SendEmail.java` has been revoked and replaced, and the code now reads `SMTP_USERNAME` /
   `SMTP_PASSWORD` from the environment. **Nonprod leaves both unset**, so email is off: the only
   email Dokimion sends is forgot-password, and through the ALB that is refused anyway (v1.00.5).
   With email off:
   - Startup logs `Email is off (SMTP_USERNAME and SMTP_PASSWORD are not set)`; only one of the
     two set is also off, with a warning.
   - `POST /api/user/forgot_password` answers 503 for every login (through a port-forward; through
     the ALB it is still 401), issues no temporary password and writes nothing to `password_resets`.
     The forgot-password page says reset by email is not available and to ask an administrator.
   - Nothing to add to Secrets Manager or to k8s-platform's `secret-provider-class.yaml`.
   To turn email on later, set both (from a secret, never the ConfigMap). The code now uses STARTTLS
   on 587; the old settings opened direct SSL on 587 and probably never sent mail.
3. Open questions:
   - Make user deletion admin-only and drop the `locked` flag writes? (Only `userCanDelete` reads it.)
   - `.gitignore` has `*/target/`, which misses nested `whoru/*/target/`; `**/target/` would cover it.
   - Not investigated: an E2E (Selenium) failure on `64510496` (2026-12-15 00:50 UTC) and two
     "Rebuild check" runs left pending/in progress.


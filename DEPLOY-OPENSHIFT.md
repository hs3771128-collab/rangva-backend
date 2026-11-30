# Rangva backend — OpenShift Developer Sandbox runbook

This is the **current production host** (Render requires a credit card now).

| Item | Value |
| --- | --- |
| Cluster API | `https://api.rm2.thpm.p1.openshiftapps.com:6443` |
| User | `ibneali` |
| Project | `ibneali-dev` |
| Public route | `https://rangva-api-ibneali-dev.apps.rm2.thpm.p1.openshiftapps.com` |
| Image | `image-registry.openshift-image-registry.svc:5000/ibneali-dev/rangva-api:latest` |
| Source | `https://github.com/hs3771128-collab/rangva-backend` branch `main` |
| Database | Neon Postgres (Singapore), env `PG_DB_*` |
| Frontend | https://rangva-store.netlify.app |

## 1. Log in (token expires after 24h)

https://console.redhat.com/openshift/sandbox → **Launch** → username → **Copy login command**.

```powershell
$oc = 'E:\bacha project\_deploy\oc.exe'
& $oc login --token=sha256~... --server=https://api.rm2.thpm.p1.openshiftapps.com:6443
& $oc project ibneali-dev
```

## 2. First-time setup (already done on this cluster)

```powershell
& $oc apply -f 'E:\bacha project\_deploy\openshift-build.yaml'
& $oc apply -f 'E:\bacha project\_deploy\openshift-service.yaml'
& $oc apply -f 'E:\bacha project\_deploy\openshift-deployment.yaml'
```

The BuildConfig has only a `ConfigChange` trigger, so start builds manually.

## 3. Deploy a code change

```powershell
& $oc start-build rangva-api --follow
& $oc rollout restart deployment/rangva-api
& $oc rollout status deployment/rangva-api --timeout=360s
```

Cancel a duplicate build with `oc cancel-build <name>`.

## 4. Verify

```powershell
Invoke-WebRequest 'https://rangva-api-ibneali-dev.apps.rm2.thpm.p1.openshiftapps.com/api/public/payments/methods'
Invoke-WebRequest 'https://rangva-api-ibneali-dev.apps.rm2.thpm.p1.openshiftapps.com/api/public/products'
```

`/api/public/products` must return `totalElements: 43`. A 504 here means the
route timed out; the list endpoint was fixed to use bulk variant/rating queries
(`ProductMapper.toDTOs`) plus `hibernate.default_batch_fetch_size=50`.

## 5. Environment variables

Set on the Deployment (see `_deploy/openshift-deployment.yaml`):

- `SPRING_PROFILES_ACTIVE=prod`
- `PG_DB_URL`, `PG_DB_USERNAME`, `PG_DB_PASSWORD` (Neon)
- `SPRING_APP_JWTSECRET` (32+ bytes)
- `IMAGE_BASE_URL=<route>/images`
- `APP_CORS_ALLOWED_ORIGINS=https://rangva-store.netlify.app`
- `AUTH_COOKIE_SAME_SITE=None`, `AUTH_COOKIE_SECURE=true`
- `APP_SEED_ENABLED=false`, `APP_SEED_DEMO_USERS=false`
- `PAYMENTS_TEST_MODE=false`

## 6. Known limits

- Sandbox is a **30-day trial**; renew it when it expires.
- The CLI token expires after **24 hours**.
- Pod storage is ephemeral: newly uploaded product images are lost on restart.
  The 43 seeded images are baked into the image at `images/`.
- `.github/workflows/keepalive.yml` pings the API every 10 minutes so the pod
  is not scaled down while idle.

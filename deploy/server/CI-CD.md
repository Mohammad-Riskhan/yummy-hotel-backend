# CI/CD for the demo website

The demo is https://yummy.riskhan.me, and its API is https://yummybk.riskhan.me. This is not the app on the shop PC; that one is updated with `deploy/install.ps1`.

## How it works

Each repository has one file, `.github/workflows/ci-cd.yml`. GitHub runs it on its own computers after a push:

| Push to | What happens |
|---|---|
| `feat/...` or `fix/...` | Nothing, until a pull request is opened |
| `development` | CI: tests and build. The demo does not change |
| `main` | CI, and then CD: the demo is updated, but only if all tests pass |

CI (continuous integration) checks every change. CD (continuous deployment) puts it online.

## Secrets

Both repositories need these two secrets, in Settings > Secrets and variables > Actions:

| Name | Value |
|---|---|
| `SERVER` | `IP ssh-ed25519 AAAA...`: the address of the server and its public host key, so GitHub cannot be sent to another server |
| `SSH_KEY` | The private key of this repository. The frontend and the backend have different keys |

## The server

- The keys belong to the user `yummydeploy`. In `/home/yummydeploy/.ssh/authorized_keys`, each key has a fixed command, so it can only deploy its own part. It cannot open a terminal or use the other apps.
- The command is `/usr/local/sbin/yummy-deploy`, a copy of `yummy-deploy` in this folder. GitHub does not update this copy. After changing the file, copy it to the server by hand and keep the owner `root`.
- Before each backend update, the database is saved in `/var/backups/yummy-pos` (the last 5).
- If the new backend does not start, the old version is put back and the run on GitHub fails. Changes that the new version made to the database are not undone; restore the backup if they are a problem.

## If a run fails

Open the repository on GitHub, choose **Actions**, the run with the red cross, and then the step with the red cross.

| Message | Cause |
|---|---|
| `Tests run: ... Failures: 1` | A test found a mistake. Nothing was deployed |
| `Permission denied (publickey)` | `SSH_KEY` is wrong or incomplete. Copy the whole file, with the BEGIN and END lines |
| `Host key verification failed` | `SERVER` is wrong, or the server was replaced |
| `Connection timed out` | The AWS firewall does not allow port 22, or the IP address has changed |
| `The old version is running again.` | The new backend did not start. The reason is in the lines above it |

To replace a key, make a new one with `ssh-keygen -t ed25519`, change the public key on the server and the secret on GitHub.

# Releasing

Releases are built, signed and uploaded by GitHub Actions. Nothing is published from a developer machine.

## One-time setup

- The `dev.omatheusmesmo` namespace is verified in the Central Portal.
- The `release` environment accepts only `v*` tags, requires an approval and holds these secrets:
  - `JRELEASER_GPG_PUBLIC_KEY`, `JRELEASER_GPG_SECRET_KEY`, `JRELEASER_GPG_PASSPHRASE`
  - `JRELEASER_MAVENCENTRAL_USERNAME`, `JRELEASER_MAVENCENTRAL_PASSWORD`: a [user token](https://central.sonatype.com/usertoken)
- The public key `F8FAA9B4A369C44C3C1843D2D33EB17CFBB9CB38` is on `keyserver.ubuntu.com` and expires on 2028-12-04.

## Release

1. Make sure CI passed on the commit of `main` to be released.
2. Tag it and push the tag: `git tag v0.1.0 && git push origin v0.1.0`.
3. Approve the `Release` workflow run.
4. When it finishes, review the deployment in the [Central Portal](https://central.sonatype.com/publishing/deployments) and click **Publish**, or **Drop** to discard it.

A published version cannot be changed or deleted. The workflow only uploads: publishing is always the manual click.

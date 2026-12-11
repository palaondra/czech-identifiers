# Releasing

Nothing from this repository is on Maven Central yet. The version stays `0.1.0-SNAPSHOT` until the first release. That release is `0.1.0`, and only after this workflow has been reviewed and the four GitHub Actions secrets below exist.

The workflow uploads a bundle to the [Central Portal](https://central.sonatype.com) and stops when the deployment is **Validated**. It does not publish by itself. A person presses **Publish** in the portal.

## One-time setup

### Central Portal and the namespace

1. Open [https://central.sonatype.com](https://central.sonatype.com) and sign in with GitHub as `palaondra`.
2. From the account menu, open **View Namespaces**. Signing in with that GitHub account usually verifies `io.github.palaondra` immediately. Central treats the account’s `github.io` name as proof of that namespace.
3. If `io.github.palaondra` is missing, add that namespace. If it stays unverified, copy the portal’s verification key, create a temporary **public** repository `palaondra/<verification-key>`, and run **Verify Namespace**. Delete the empty repository once the namespace is **Verified**. Automatic registration only covers the GitHub username used to sign in. If sign-in does not create the namespace, write to [central-support@sonatype.com](mailto:central-support@sonatype.com).

The published coordinates use group id `io.github.palaondra`.

### User token

1. Open [https://central.sonatype.com/usertoken](https://central.sonatype.com/usertoken) and generate a user token. Set a display name and an expiry.
2. Copy the username and password before the dialog closes. The portal does not show them again. They are not the GitHub password.

That username is the `CENTRAL_USERNAME` secret. That password is the `CENTRAL_PASSWORD` secret.

### GPG key

Every file in the bundle must have a PGP signature. GitHub Actions signs with the Bouncy Castle signer (`-Dgpg.signer=bc`), so the runner does not need a `gpg` binary. Create the key on your own machine, and publish the public half to a keyserver Central queries.

1. Install GnuPG and create a key whose **primary** key can sign. Default `gpg --gen-key` (RSA, primary usage `SC`, plus an encryption subkey) is enough. Do not add a separate signing subkey: Central checks the primary key, and the Bouncy Castle signer uses the first secret key in the exported block.
2. Give the key a passphrase. You will store that passphrase as `MAVEN_GPG_PASSPHRASE`.
3. Send the public key to a keyserver. Central accepts `keyserver.ubuntu.com`, `keys.openpgp.org`, and `pgp.mit.edu`:

```bash
gpg --list-keys --keyid-format long
gpg --keyserver keyserver.ubuntu.com --send-keys FINGERPRINT
```

`keys.openpgp.org` only returns a key after the address on it has been verified there. `keyserver.ubuntu.com` does not require that.

4. Export the secret key in armored transferable-secret-key form. Include the `BEGIN PGP PRIVATE KEY BLOCK` and `END PGP PRIVATE KEY BLOCK` lines. This text is `MAVEN_GPG_KEY`. Do not commit it.

```bash
gpg --export-secret-keys --armor FINGERPRINT
```

### GitHub Actions secrets

In `palaondra/czech-identifiers`, under **Settings → Secrets and variables → Actions**, create these repository secrets:

| Secret | Value |
| --- | --- |
| `CENTRAL_USERNAME` | User token username |
| `CENTRAL_PASSWORD` | User token password |
| `MAVEN_GPG_KEY` | Full armored secret key |
| `MAVEN_GPG_PASSPHRASE` | Passphrase for that key |

`actions/setup-java` writes a Maven server with id `central` whose username and password are the `CENTRAL_USERNAME` and `CENTRAL_PASSWORD` environment variables. The GPG plugin reads `MAVEN_GPG_KEY` and `MAVEN_GPG_PASSPHRASE`. It does not use a `gpg` binary or `gpg-agent` (`useAgent` is false, `bestPractices` is true).

## Cut 0.1.0

[`.github/workflows/release.yml`](../.github/workflows/release.yml) runs on a push of a tag matching `v*`, and from **Run workflow**. It exits before deploy when the root POM version ends with `-SNAPSHOT`. On a `v*` tag, the tag name without the leading `v` must equal that version. `workflow_dispatch` on a branch does not check a tag, but it still refuses a SNAPSHOT.

1. Set the version to `0.1.0` in the root `pom.xml` `<version>` and in the `<parent><version>` of `czech-identifiers-core` and `czech-identifiers-jakarta-validation`. Commit that on its own, review it, and merge it to `main`. Keep `0.1.0-SNAPSHOT` until that commit.
2. Tag the release commit and push the tag. Do not tag a SNAPSHOT, and do not force-push a tag that already exists:

```bash
git checkout main
git pull origin main
git tag v0.1.0
git push origin v0.1.0
```

3. The workflow runs:

```bash
mvn -B -Prelease deploy -Dgpg.signer=bc
```

4. When the job succeeds, the deployment is **Validated**, not published. Open [Publishing deployments](https://central.sonatype.com/publishing/deployments) and press **Publish**. Central then syncs the artifacts to Maven Central. That sync takes some time.
5. After `0.1.0` is published, commit the next development version (for example `0.1.1-SNAPSHOT`) in the same three POM locations and merge it to `main`.

The release profile sets `autoPublish` to false on purpose. Do not flip it to publish from the workflow unless you intend to skip the manual check.

To build the bundle locally without uploading it, export `MAVEN_GPG_KEY` and `MAVEN_GPG_PASSPHRASE`, then run:

```bash
mvn -B -Prelease deploy -Dgpg.signer=bc -DskipUpload=true
```

`skipUpload` is the `central-publishing-maven-plugin` 0.12.0 user property. On a release version the plugin stages the artifacts, signs them, writes MD5, SHA-1, SHA-256 and SHA-512 checksums, and leaves `target/central-publishing/central-bundle.zip` in place, then stops before upload. On a `-SNAPSHOT` version the same flag skips the snapshot deploy and does not upload; the zip is the release-version output. `mvn -B verify` without `-Prelease` does not sign and does not need a key.

# macOS signing and notarization

As of this change, the release pipeline signs and notarizes the macOS build
with your Apple Developer ID. That removes the Gatekeeper warning and the
`xattr -cr` first-launch step. A fork without the secrets still builds an
unsigned macOS app, exactly as before.

No em dashes are used in this doc, per project convention.

## What changed in code

- `electron/package.json` `build.mac`: dropped `"identity": null`, turned on
  `hardenedRuntime`, `gatekeeperAssess: false`, an entitlements file, and
  `"notarize": true`.
- `electron/entitlements.mac.plist`: new Hardened Runtime entitlements
  (JIT for V8, plus a library-validation relaxation for the `better-sqlite3`
  native module).
- `.github/workflows/release.yml`: a dedicated "Set up macOS signing
  keychain" step imports the Developer ID cert into its own keychain and
  hands it to electron-builder via `CSC_KEYCHAIN` (electron-builder's own
  `CSC_LINK` import breaks at `set-key-partition-list` on the runner). The
  Package step provides the notarization credentials. On macOS with no
  `CSC_LINK`, the build stays unsigned so forks and secret-less runs still
  succeed.

Nothing works until you add the five secrets below. That part is yours: the
certificate and passwords are credentials, so they go straight into GitHub,
not through anyone else.

## The five GitHub repo secrets to add

Add each at: GitHub repo to Settings to Secrets and variables to Actions to
New repository secret.

| Secret | What it is | How to get it |
| --- | --- | --- |
| `CSC_LINK` | Your Developer ID Application certificate, as base64 | See "Export the certificate" below |
| `CSC_KEY_PASSWORD` | The password you set when exporting the .p12 | You choose it at export time |
| `APPLE_ID` | Your Apple Developer account email | The Apple ID you signed up with |
| `APPLE_APP_SPECIFIC_PASSWORD` | An app-specific password for notarization | appleid.apple.com to Sign-In and Security to App-Specific Passwords to generate one |
| `APPLE_TEAM_ID` | Your 10-character Team ID | developer.apple.com to Membership details |

### Export the certificate (for CSC_LINK)

On a Mac where the Developer ID Application certificate lives in your keychain:

1. Open Keychain Access, find "Developer ID Application: ... (TEAMID)".
2. Right-click it, Export, save as a `.p12` file, and set an export password.
   That password is your `CSC_KEY_PASSWORD`.
3. Base64-encode the file:

```bash
base64 -i DeveloperID.p12 -o csclink.txt
```

4. Paste the full contents of `csclink.txt` as the value of `CSC_LINK`.

If you do not yet have a Developer ID Application certificate, create one at
developer.apple.com to Certificates, Identifiers and Profiles to Certificates,
using the "Developer ID Application" type, then install it into your keychain
before exporting.

## How to test it

1. Add all five secrets.
2. Bump and tag a release as usual (`npm run release:bump`, push the `vX.Y.Z` tag),
   or run the Release workflow manually.
3. Watch the macOS job. The notarization upload adds a few minutes.
4. On a Mac, download the DMG and verify:

```bash
spctl -a -vvv -t install /Applications/Miqaat.app
codesign -dv --verbose=4 /Applications/Miqaat.app
```

`spctl` should report "accepted" and "source=Notarized Developer ID".

## After the first signed and notarized release

- Remove the macOS "first-launch workaround" (`xattr -cr`) section from
  `README.md`, since it no longer applies.
- The same Apple Developer membership covers the planned iOS app, so no
  second account is needed for mobile.

## Local development

You do not need any of this to run `npm run dev` or to build unsigned local
packages. On your own Mac, electron-builder auto-discovers a valid identity
from your keychain if one is present; set `CSC_IDENTITY_AUTO_DISCOVERY=false`
to force an unsigned local build.

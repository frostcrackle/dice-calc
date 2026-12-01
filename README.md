# Dice Calc

A small, offline Android dice calculator. No ads, no tracking, no network permission.

## Expressions

```
d6 + d4 + d100
2d6 + 3
(2 + 3) * 4
d%
d{1,1,2,2,3,6}
2{My Weighted Die}
```

- `d6`, `2d8`, `d100`, `d%` — standard dice.
- `d{1,1,2}` — a die whose faces are the listed values. Repeating a value makes it more likely.
- `{Name}` / `2{Name}` — a named custom die created in the Dice tab.
- `+ - * /` and parentheses.
- Unary `+` / `-`.

## Custom dice

Each face has a value and a weight. Weight is relative: a face with weight 3 is three times
as likely as a face with weight 1. Values may be negative. A die can have up to 1000 faces.

## Install / update with Obtainium

1. Install [Obtainium](https://github.com/ImranR98/Obtainium).
2. Add the repository URL: `https://github.com/frostcrackle/dice-calc`.
3. Obtainium watches GitHub Releases and installs the APK from the latest release.

Updates require the same signing key and a higher `versionCode`. Both are handled by the
release workflow.

## Releases

Pushing a tag builds and publishes the APK:

```bash
git tag v0.1.1
git push origin v0.1.1
```

The workflow reads these repository secrets:

- `KEYSTORE_BASE64` — base64 of the release keystore
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

`versionCode` comes from the GitHub Actions run number; `versionName` comes from the tag.

## Local build

Needs JDK 17 and Android SDK 35. `local.properties` should point at the SDK:

```properties
sdk.dir=/path/to/Android/Sdk
```

```bash
./gradlew testDebugUnitTest assembleDebug
```

Release builds outside CI need `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and
`KEY_PASSWORD` in the environment. Without them the release APK is unsigned.

## License

MIT

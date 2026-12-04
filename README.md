# Dice Calc

A small Android dice calculator, without ads or tracking. It runs fully offline, unless you add a Random.org API key.

## Expressions

```
d6 + d4 + d100
2d6 + 3
(2 + 3d5) * 4
d% / 2
d{1,1,2,2,3,6}
2{My Weighted Die}
```

- `d6`, `2d8`, `d100`, `d%` — standard dice.
- `d{1,1,2}` — a die whose faces are the listed values. Repeating a value makes it more likely.
- `{Name}` / `2{Name}` / `2d{Name}` — a named custom die created in the Dice tab. `{Name}` rolls
  one, `2{Name}` rolls two; the leading number is just the dice count.
- `+ - * /`, `^` or `**` for exponents, and parentheses.
- `>`, `>=`, `<`, `<=`, `=`, `==`, `!=` — comparisons return true or false.
- Unary `+` / `-`.

Ex: `d4 ^ 2` returns 1, 4, 9 or 16; `d6 >= 4` returns true or false.

Features:

Calculator-style Roll screen, multi-line support
Custom dice
Pure black background, for OLED screens
Get your own random.org api key for pure atmospheric noise (optional). Leave the field blank for pseudo-randomness.
Roll N times (at the cost of your random.org api bits and quota)
Statistics for recent rolls

## Randomness

The APK includes the `INTERNET` permission so this optional feature can work. Android grants
that permission at install time; the app does not make a network request while Random.org is
off. The key is encrypted with an Android Keystore key and stored app-privately.

On GrapheneOS, the per-app Network permission can be disabled. Dice Calc checks it before an
online roll and offers a shortcut to App info → Permissions when it is off. Stock Android has
no per-app INTERNET toggle; there, only an actual network failure can be detected.

Random.org's free Developer keys are limited (roughly 1,000 requests/day and 250,000 bits/day).
For a roll-by-roll app, that is fine for personal use but not for heavy use.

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

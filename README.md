# Dice Calc

A small Android dice calculator. No ads, no tracking. It runs fully offline unless you
optionally add a Random.org API key.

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
- `{Name}` / `2{Name}` / `2d{Name}` — a named custom die created in the Dice tab. `{Name}` rolls
  one, `2{Name}` rolls two; the leading number is just the dice count.
- `+ - * /`, `^` or `**` for exponents, and parentheses. Division returns decimals; decimal
  literals such as `1.5` are accepted.
- `>`, `>=`, `<`, `<=`, `=`, `==`, `!=` — comparisons return true or false.
- Unary `+` / `-`.

Examples: `d4 ^ 2` returns 1, 4, 9 or 16; `d6 >= 4` returns true or false.

The Roll screen has a calculator-style keypad: numbers, dice, arithmetic, exponent, parenthesis,
comparison keys, backspace/clear, and a Roll button. Tapping a number and then a die inserts a
count, so `98` followed by `d100` becomes `98d100`. The expression display wraps up to three
lines, so long expressions remain editable and selectable.

Holding backspace deletes once immediately, repeats at 3 characters/second after 0.75 seconds,
and speeds up to 10 characters/second after another 3 seconds.

Up to four custom dice appear in a row above the comparison keys. Star dice in the Dice tab to
choose which ones; empty slots are shown greyed out.

Settings also has an OLED black option: pure black surfaces in dark mode while keeping the
selected accent palette.

**Roll N times** repeats the current expression up to 100 times and shows the totals. With
Random.org enabled the batch is sent as one API request, but it still consumes Random.org bits
and counts against the key's quota.

## Appearance and statistics

Settings has a theme mode (System, Light, Dark) and color palettes: Mint, Ocean, Ember, Grape,
Slate, or Material You (Android 12+). An OLED option makes dark-mode backgrounds pure black
without changing accent or button colors.

The Stats tab records face frequencies for standard dice, custom dice and inline face dice.
Statistics are stored locally and can be cleared without affecting roll history.

## Randomness

By default the app uses Android's `SecureRandom`. It is a cryptographically strong local PRNG;
it is not physical entropy.

You can optionally paste a personal Random.org API key in **Settings → Random.org** to use
RANDOM.ORG's atmospheric-noise values. The key can stay saved while the **Use Random.org**
switch is off; in that case rolls use `SecureRandom` and no network request is made. If the
network, key, or quota fails, the app falls back to `SecureRandom` and shows a fallback notice.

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

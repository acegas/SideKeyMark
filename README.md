# Side Key Mark

A small Android app that shows you where the fingerprint sensor is, right when an app asks for it.

On phones like the Galaxy Z Fold 8, the fingerprint sensor is inside the side key. Once you have
folded, unfolded and rotated the phone a few times, it is easy to lose track of which edge that key
is on. Side Key Mark flashes an orange mark on the screen beside the key when a fingerprint prompt
opens, and removes it when the prompt closes.

![The mark stays beside the side key as the phone rotates](docs/rotation.svg)

## Features

- Appears only when a fingerprint prompt is open
- Follows the key in all four rotations
- Remembers a separate position for the cover screen and the main screen
- Ignores touches, so it never blocks what is under it
- Can also show for 3 seconds after you switch apps or rotate (off by default)
- Has no internet permission, ads or analytics

## Status

Early version (0.1), tried on one phone: a Samsung Galaxy Z Fold 8. It needs Android 9 or later.
It may work on other phones with a side-mounted sensor, but that is untested.

## Install

There is no prebuilt download yet, so [build the APK](#build) first. Then:

1. Open the APK on the phone and allow the install. On Samsung phones, Auto Blocker may stop it.
   If you turn Auto Blocker off, turn it back on afterward.
2. Open the app, tap **1**, and turn on the Side Key Mark accessibility service.
3. If the switch is grayed out, go to **Settings > Apps > Side Key Mark > ⋮ > Allow restricted
   settings**, then try again.
4. Tap **2** and drag the mark beside the side key. On a foldable, do this once folded and once unfolded.
5. Tap **3** to try it with a real fingerprint prompt.

## Privacy

Android's accessibility permission is powerful: it technically lets an app read the screen. This
app uses it for two things, noticing that a fingerprint prompt has opened and drawing the mark.

- It looks at the names of open windows, and checks window announcements for the word
  "fingerprint" (or "huella", for phones in Spanish).
- It keeps a log on the phone of app, class and system window names, so missed prompts can be
  diagnosed. It does not log on-screen text. You can clear the log in the app.
- It never sees your fingerprint. Android handles that.
- It has no internet permission, so it cannot send anything itself.

## Known limits

- Apps that draw their own fingerprint screen may not be detected.
- Some banking apps may object to any accessibility service from outside the Play Store. Turn the
  service off while you use them.
- Changing the screen resolution means placing the mark again.

**If a prompt is missed:** open the app right afterward, tap **Copy log**, and look for the line
naming the prompt's window. Add that name to `PromptTracker.matches()`. Check the log for app names
you would rather not share before posting it in an issue.

## Build

**Android Studio:** open the folder and run the `app` module. The Gradle files have not been
test-built yet, so they may need small fixes.

**Command line, without Google's SDK:** this is how the version tested on the phone was built. On
Ubuntu 24.04 with a JDK installed:

```sh
sudo apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 zip
./build.sh
```

The script runs the logic tests and writes `out/SideKeyMark.apk`. The first run creates a signing
key, `test-signing.jks`. Keep it: Android only installs an update over an existing copy if both are
signed with the same key. Do not commit it.

## How it works

| File | Job |
| --- | --- |
| `MarkService` | Accessibility service that watches for prompts and draws the mark |
| `PromptTracker` | Decides what counts as a prompt and when it has closed |
| `Geometry` | Converts the key's fixed position into screen coordinates for each rotation |
| `PlaceActivity` | Drag-to-place screen |
| `MainActivity` | Setup, test prompt, options and log |
| `Store` | Saved positions, settings and the log |

`PromptTracker` and `Geometry` use no Android classes, so `test/LogicTest.java` runs on any computer.

## Credits

- **Code, tests and documentation:** written by [Claude](https://claude.ai) (Claude Opus 5.6),
  Anthropic's AI model
- **Idea, direction and testing on the phone:** [@acegas](https://github.com/acegas)

This is a personal project. It is not affiliated with or endorsed by Samsung, Google or Anthropic.

## License

[MIT](LICENSE)

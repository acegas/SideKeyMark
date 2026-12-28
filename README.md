# Side Key Mark

A small Android app that shows you where the fingerprint sensor is, right when an app asks for it.

On phones like the Galaxy Z Fold 8, the fingerprint sensor is inside the side key. Once you have
folded, unfolded and rotated the phone a few times, it is easy to lose track of which edge that key
is on. Side Key Mark flashes a mark on the screen beside the key when a fingerprint prompt
opens, and removes it when the prompt closes.

![The mark stays beside the side key as the phone rotates](docs/rotation.svg)

![The app on an unfolded phone](docs/app.png)

## Features

- Appears only when a fingerprint prompt is open
- Follows the key in all four rotations
- Remembers a separate position for the cover screen and the main screen, and walks you through both
- Six styles and five colors to choose from (see [Styles](#styles))
- Ignores touches, so it never blocks what is under it
- Can also show for 3 seconds after you switch apps or rotate (off by default)
- Has no internet permission, ads or analytics

## Status

Early version (0.5). Version 0.1 was tried on a Samsung Galaxy Z Fold 8, and a later version works on a
second phone. The setup walkthrough, new in 0.5, has been tried in the Android emulator. It needs
Android 9 or later.
It may work on other phones with a side-mounted sensor, but that is untested.

## Install

Download the APK from the [latest release](https://github.com/digitalhen/SideKeyMark/releases/latest),
or [build it yourself](#build). Then:

1. Open the APK on the phone and allow the install. On Samsung phones, Auto Blocker may stop it.
   If you turn Auto Blocker off, turn it back on afterward.
2. Open the app and follow the walkthrough. It helps you turn on the accessibility service, place the
   mark beside the side key, pick a style and try it with a real fingerprint prompt. On a foldable, it
   asks you to fold or unfold the phone and place the mark on the other screen too.
3. If Android says **App was denied access** or the switch is grayed out, go to **Settings > Apps >
   Side Key Mark > ⋮ > Allow restricted settings**, then try again. The app has a shortcut to that page.

You can change everything later on the main screen, or tap **See the walkthrough again**.

## Styles

Pick one in the app under **Mark style**. Each preview moves the way the real mark does.

| Style | What it does | Inspired by |
| --- | --- | --- |
| Pill | A flashing bar (the default) | |
| Bezel bulge | The black bezel swells beside the key, with a colored rim | iOS 18 button presses |
| Bounce | A key shape bounces off the edge | Apple Pay's "Double Click to Pay" |
| Edge glow | A soft light at the edge | Siri's edge glow |
| Fingerprint | A tab with a fingerprint on it | Android's own side-sensor indicator |
| Arrows | Two arrows pointing at the key | |

## Privacy

Android's accessibility permission is powerful: it technically lets an app read the screen. This
app uses it for two things, noticing that a fingerprint prompt has opened and drawing the mark.

- It looks at the names of open windows, and checks window announcements for the word
  "fingerprint" (or "huella", for phones in Spanish).
- In Android's own system windows, it checks whether the fingerprint icon is there. It does not read
  the prompt's text.
- It keeps a log on the phone of app, class and system window names, so missed prompts can be
  diagnosed. It does not log on-screen text. You can clear the log in the app.
- It never sees your fingerprint. Android handles that.
- It has no internet permission, so it cannot send anything itself.

## Known limits

- Standard prompts have been checked on stock Android 15. Other Android versions may name things
  differently.
- Apps that draw their own fingerprint screen may not be detected.
- Some banking apps may object to any accessibility service from outside the Play Store. Turn the
  service off while you use them.
- Changing the screen resolution means placing the mark again.

**If a prompt is missed:** open the app right afterward, tap **Copy** under **Log**, and look for the line
naming the prompt's window. Add that name to `PromptTracker.matches()`. Check the log for app names
you would rather not share before posting it in an issue.

## Build

**Android Studio:** open the folder and run the `app` module. The release APK is built with these
Gradle files (Gradle 8.13, JDK 21), then signed separately.

**Command line, without Google's SDK:** this is how version 0.1, tested on the phone, was built. On
Ubuntu 24.04 with a JDK installed:

```sh
sudo apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 zip
./build.sh
```

The script runs the logic tests and writes `out/SideKeyMark.apk`. The first run creates a signing
key, `test-signing.jks`. Keep it: Android only installs an update over an existing copy if both are
signed with the same key. Do not commit it. Releases use a different key, so uninstall one before
installing the other.

## How it works

| File | Job |
| --- | --- |
| `MarkService` | Accessibility service that watches for prompts and draws the mark |
| `PromptTracker` | Decides what counts as a prompt and when it has closed |
| `Geometry` | Converts the key's fixed position into screen coordinates for each rotation |
| `MarkView` | Draws each style and runs its animation |
| `StylePicker` | The style previews and colors |
| `Ui` | Shared type, cards and buttons, in light and dark |
| `PlaceActivity` | Drag-to-place screen |
| `OnboardingActivity` | The first-run walkthrough |
| `MainActivity` | Setup, options and log |
| `TestPrompt` | Opens a real fingerprint prompt |
| `Store` | Saved positions, settings and the log |

`PromptTracker` and `Geometry` use no Android classes, so `test/LogicTest.java` runs on any computer.

## Credits

- **Code, tests and documentation:** written by [Claude](https://claude.ai) (Claude Opus 5.6),
  Anthropic's AI model
- **Idea, direction and testing on the phone:** [@acegas](https://github.com/acegas)

This is a personal project. It is not affiliated with or endorsed by Samsung, Google or Anthropic.

## License

[MIT](LICENSE). The bundled [Instrument Sans](https://github.com/Instrument/instrument-sans) font is
under the [SIL Open Font License](app/src/main/assets/fonts/OFL.txt).

# IntoVey

[简体中文](README.md) · English

An AI chat client for Android. Multiple personas, multiple conversations, swappable backgrounds — and everything stays on your own phone.

No server, no account, no cloud sync. You bring your own API key and point it at any OpenAI-compatible endpoint.

> The interface is currently Chinese only.

**Let me be upfront**: this is a hobby project. It is certainly not as capable as mature clients such as [Kelivo](https://github.com/Chevey339/kelivo) or NextChat, and the code was written casually without long-term polish or a large user base to shake out bugs. It works and the author uses it daily, but please treat it as a personal tool rather than something to depend on.

If you want a client for long-term, full-featured use, look at those mature projects first; if the combination of "roleplay + local storage + hackable" interests you, this can be a starting point.

---

## Features

**Glass effects**

Much of the interface is frosted glass: the top bar, message bubbles, input field, reasoning card, drawer, model picker and secondary pages all blur the wallpaper behind them in real time, giving the whole app a more polished look.

- Background opacity for the input field, bubbles and reasoning card can be adjusted under Settings → Gaussian blur
- Messages scrolling up under the top bar fade into blur instead of being cut off

**Personas and conversations**

Each persona has its own system prompt, avatar and chat background, and can hold many conversations. The drawer shows the two-level tree of persona → conversation.

**Models**

Add a provider (base URL + key), then attach any number of models under it — cheap and expensive side by side. 18 common provider templates are built in; `/models` can be used to detect what is available. Each conversation picks its own model.

**Thinking level**

Five levels: off / auto / low / medium / high. When enabled, a "deep thinking" card appears above the reply showing how long it thought, expandable to read the reasoning.

**Memory compression**

Long chats eventually overflow the context, so earlier parts can be compressed into summaries. You can keep several summaries and switch between them, and choose to keep the last few rounds verbatim.

**Inspiration replies**

When you are stuck for the next line, tap the bulb to the left of the input box and get three suggestions:

- tap the text → send it as is
- tap the pencil → put it in the input box and edit first
- tap refresh → generate three more
- tap the × or the area above → close it (works mid-generation too)

The suggestions are written from your side of the conversation, not as replies for the other person.

**Moving data**

- Pack your own backup (personas, conversations, messages, avatars and backgrounds); restore by merging or overwriting
- Import a [Kelivo](https://github.com/Chevey339/kelivo) backup directly

**Other**

Copy, regenerate, edit or delete messages, with long-press multi-select for bulk deletion; search the current conversation; light and dark themes with five text sizes; press feedback and entrance animations.

---

## Install

Download the latest `IntoVey-x.y-release.apk` from [Releases](../../releases) and copy it to your phone.

Android 8.0 (API 26) or newer.

The signing key is stable, so newer builds can be installed over older ones without losing chat history.

> One exception: 1.2 switched to a different certificate. Going from 1.0 to 1.2 requires exporting a backup, uninstalling the old build, installing the new one and importing the backup. From 1.2 onwards in-place upgrades work normally again.

---

## Build

You need JDK 17 and the Android SDK (compileSdk 35, buildTools 36.0.0).

```bash
./gradlew :app:assembleRelease
```

The APK lands in `app/build/outputs/apk/release/`.

**Signing**: the repository ships no certificate. Put a `keystore.properties` in the project root with four lines:

```
storeFile=keys/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without that file the build still works, the output is just unsigned.

---

## Where the data lives

Everything is inside the app's private directory, gone when you uninstall, never sent anywhere else:

```
settings.json            personas, providers, models, theme
conversations.json       conversation list
conv/<id>-messages.json  messages of one conversation
conv/<id>-summaries.json compression summaries
images/                  copies of avatars and backgrounds
```

Your API key is stored in plain text in `settings.json`. **That means backups contain the key too — be careful who you hand them to.**

---

## Privacy

- No analytics, no online licence check, no third-party SDKs
- The only outgoing request is the model endpoint you configured yourself
- Chat content never leaves your device; the author cannot see it

---

## Design references

The interface and interactions take cues from common chat clients (persona drawer, message action bar, inspiration replies and similar familiar patterns).

All code, icons and artwork are written from scratch; no source code or assets were copied from any project.

For data interop, a [Kelivo](https://github.com/Chevey339/kelivo) backup can be read by parsing its data format.

---

## License

MIT, see [LICENSE](LICENSE).

---

## Third party

- [Jetpack Compose](https://developer.android.com/jetpack/compose) / AndroidX — Apache-2.0
- [OkHttp](https://square.github.io/okhttp/) — Apache-2.0
- [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) — Apache-2.0
- [Kotlin](https://kotlinlang.org/) — Apache-2.0

The icons are self-drawn vector graphics; no third-party assets are used.

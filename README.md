# SCP Night Reader

An Android reader for the SCP Wiki (scp-wiki.wikidot.com). It loads the live wiki
and gives it a dark reading theme.

**[Download the latest APK](https://github.com/gvrubio/GVSCPReader/releases/latest)** (Android 8.0+)

## Screenshots

![The five reader themes: Dim, AMOLED, Sepia night, Red light and Terminal](docs/screenshots/themes.webp)

| Reader | SCP list | Settings |
|:---:|:---:|:---:|
| <img src="docs/screenshots/reader.webp" width="250" alt="SCP-173 in the Dim theme, fullscreen with clock and battery"> | <img src="docs/screenshots/list.webp" width="250" alt="Series I list with read progress on the tabs and the Latest read button"> | <img src="docs/screenshots/settings.webp" width="250" alt="Reader settings panel with the Custom theme colours"> |
| Clean article view, fullscreen with time and battery | Progress on every tab, read marks and "Latest read" | Settings in sections, with your own theme colours |

| Wide tables | Classification headers | Continue reading |
|:---:|:---:|:---:|
| <img src="docs/screenshots/table.webp" width="250" alt="A wide table scrolling sideways on its own"> | <img src="docs/screenshots/header.webp" width="250" alt="SCP-4999 classification header"> | <img src="docs/screenshots/next.webp" width="250" alt="Continue reading card at the end of SCP-173"> |
| Tables scroll sideways; the page never does | Designed headers keep their layout | Jump to the next article from the end of the page |

| Custom theme | Colour picker | Facilities |
|:---:|:---:|:---:|
| <img src="docs/screenshots/custom.webp" width="250" alt="SCP-049 in a custom dark blue theme"> | <img src="docs/screenshots/picker.webp" width="250" alt="Colour picker with swatches, hex code, RGB and lightness sliders"> | <img src="docs/screenshots/facilities.webp" width="250" alt="Facilities tab listing Foundation Sites with their locations"> |
| Any colours you like | Swatches, hex code, RGB and lightness sliders | Foundation Sites and Areas, each opening its dossier |

## Build

    JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew assembleRelease
    adb install app/build/outputs/apk/release/app-release.apk

The release APK is minified. It is signed with the release key when these are set in
`~/.gradle/gradle.properties` (outside the repo):

    GV_RELEASE_STORE_FILE=/path/to/release.jks
    GV_RELEASE_STORE_PASSWORD=...
    GV_RELEASE_KEY_ALIAS=...
    GV_RELEASE_KEY_PASSWORD=...

Without them it falls back to the debug key, so a fresh clone still builds an installable APK.

Debug builds (`./gradlew assembleDebug`) install as a separate app, `com.gv.scpreader.debug`,
next to the release one, and their WebView can be inspected from `chrome://inspect`.

### Donate button

The ⋮ menu has a "Donate ❤️" item that opens the author's Ko-fi page. It is controlled by
`showDonate` in `gradle.properties`. To build without it (for example, for Google Play,
which restricts external payment links), set `showDonate=false` there, or override it for
one build:

    ./gradlew assembleRelease -PshowDonate=false

## Features

### Reading
- Five night themes (Dim, AMOLED, Sepia night, Red light, Terminal) plus a **Custom** theme:
  pick background, text, link and heading colours from swatches, a hex code, red/green/blue
  sliders or a lightness slider. Light custom backgrounds get dark system bar icons.
- Pages never flash white. Wiki menus, sidebars, footers and ads are hidden.
- Text size and line spacing apply to every article the same way: themes that use smaller or
  larger base text are evened out, so body text matches from page to page.
- The toolbar shows the title, the object class (colour-coded) and the rating.
- A "Continue reading" card at the end of each article.

### Page layout
- Tables keep readable columns and scroll sideways on their own. Everything else fits the
  screen, so the page itself never scrolls sideways.
- Designed parts keep their look: classification headers, item cards, framed buttons and
  warning screens stay at their natural size (shrunk to fit if needed) instead of breaking.
- Side-by-side columns that get too narrow stack instead of breaking words; boxes pushed off
  screen by their margins are narrowed; long tab names wrap.
- Content warnings stay solid until you tap "Continue". Hidden black-bar text is revealed
  with a tap.
- Images linked over `http://` (in pages or their styling) are loaded over `https://`.

### Getting around
- Bottom bar: ◀ prev · ☰ list · 🎲 random · ★ bookmark · next ▶. Prev/next follow the
  official series order and skip unwritten slots. Joke SCPs work too.
- Tap paging: one tap near the left or right edge scrolls a screen back or forward (area
  adjustable, 10–45% per side). Volume keys turn the page too. Tap the toolbar to jump to the top.
- Fullscreen hides the system bars; a slim bar shows the time, battery and reading progress,
  at the top or the bottom.
- Opens scp-wiki / scpwiki.com links from other apps. Links to other sites open in your browser.

### SCP list
- Tabs for Bookmarks, History, All, Series I–X, Joke and **Facilities** (the Foundation's
  Sites and Areas, opening each dossier).
- Each tab shows your progress, as read/total or as a percentage (⋮ → "Show progress as %").
- Articles you left part way through show how far you got (e.g. 42%).
- **Latest read** jumps to the highest-numbered article you've read or started in that tab.
- Search by number, title or (for facilities) location. Hide read articles.
- Long-press an entry to mark it read, reset its progress or bookmark it; long-press a tab to mark the whole
  series read or unread (with undo).

### Progress and settings
- A page counts as read once you scroll past 90%. The app remembers where you stopped in each
  article, offers to resume there, and reopens your last page on launch.
- Reader settings are grouped into Theme, Text, Page, Turning pages and Screen.
- Export / import (⋮ menu) saves bookmarks, history, read marks, scroll positions and settings
  to a JSON file. Importing merges progress with what's already on the device.

## Testing the injected CSS/JS without a device

    ./gradlew testDebugUnitTest -PgvDumpDir=/some/dir --rerun-tasks

This writes the exact scripts the app injects into `/some/dir`. You can load them
into headless Chromium (for example as a Playwright init script) to preview pages.

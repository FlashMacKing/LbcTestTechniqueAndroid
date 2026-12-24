# Roadmap

What the app could become, one version at a time. Nothing on this page is built yet: the [README](../README.md) describes the app of today.

```mermaid
graph LR
    now(["Today, 1.0<br/>Browse, search,<br/>keep favourites"]) --> v1["1.1<br/>Everyone can<br/>use it"]
    v1 --> v2["1.2<br/>Favourites are<br/>easy to manage"]
    v2 --> v3["1.3<br/>There is a reason<br/>to come back"]
    v3 --> v4["2.0<br/>It works on<br/>all my devices"]
```

| Version | Goal | Features | Effort |
|---|---|---|---|
| [**1.1 For everyone**](#11-for-everyone) | No one is left out | French, older phones, crash reports | Small |
| [**1.2 My favourites**](#12-my-favourites) | Find and share what I saved | Sort, search, share, favourite albums | Medium |
| [**1.3 Discover**](#13-discover) | See what is new | "New" badge, notification, recently viewed, swipe | Medium |
| [**2.0 Everywhere**](#20-everywhere) | Continue on another device | Account, tablet layout, links | Large |

**Effort** is a first estimate for one developer. Small is up to a day for a feature and a week for a version. Medium is a few days for a feature and a few weeks for a version. Large is more.

## How the order was chosen

1. **Fix what excludes people first.** A new feature is worth nothing to someone who cannot read the app.
2. **Then the most value for the least work.** Favourites are already there, so improving them is quick.
3. **Last, what depends on others.** An account needs a server, so the Android team cannot deliver it alone.

## 1.1 For everyone

> "I can use the app in my language and on my old phone, and it does not crash."

| Feature | Today | After | Effort |
|---|---|---|---|
| **French** | The app is only in English | It follows the language of the phone | Small |
| **Older phones** | Made for Android 7, but never tested on it | Tested on Android 7, with its problems fixed | Medium |
| **Crash reports** | The team learns about a crash only if someone complains | The team sees it, and corrects it in the next version | Small |

- **To build it:** a second set of texts, an Android 7 emulator in the tests, and a crash report service that asks for consent.
- **Main risk:** French texts are longer, so every screen must be checked with large text.
- **It worked if:** at least 99.5% of sessions have no crash.

## 1.2 My favourites

> "I find what I saved, and I show it to a friend."

| Feature | Today | After | Effort |
|---|---|---|---|
| **Sort by last added** | Favourites follow the track number | The track saved yesterday is at the top | Small |
| **Search in favourites** | The search covers all tracks only | It also finds a track among my favourites | Small |
| **Share a track** | A track stays in the app | Its title and image go to any other app | Small |
| **Favourite albums** | A heart saves one track | A heart also saves a whole album | Medium |

- **To build it:** a date on each favourite and a table for albums, with a database migration. The search already exists, and Android provides the share menu.
- **Main risk:** the migration must not lose a favourite, so it is tested with the data of version 1.1.
- **It worked if:** more people open the Favourites tab every week. This needs a real analytics service, with consent.

## 1.3 Discover

> "I open the app and see at once what is new."

| Feature | Today | After | Effort |
|---|---|---|---|
| **"New" badge** | New albums arrive without a sign | They stand out until they are opened | Medium |
| **Notification** | I must open the app to know | The app tells me, if I turned this on | Medium |
| **Recently viewed** | I must search again for the track I saw | The last ones are one tap away | Small |
| **Swipe between tracks** | I go through a row of small images | A swipe opens the next track of the album | Medium |

- **To build it:** the feed has no dates, so each update compares its albums with the saved ones. The notification uses WorkManager to check once a day. The saved `ETag` makes that check almost free when nothing changed.
- **Main risk:** too many notifications make people remove an app. It is off by default, and sends one message at most per day.
- **It worked if:** more people come back within a week.

## 2.0 Everywhere

> "My favourites are on my phone and on my tablet."

| Feature | Today | After | Effort |
|---|---|---|---|
| **Favourites on all devices** | They stay on one phone, and a backup can restore them on a new one | A heart on the phone appears on the tablet | Large |
| **Tablet layout** | A tablet shows one page at a time | The album and its track are side by side | Medium |
| **Links that open the app** | A shared track is only text and an image | A tap on the link opens the track | Medium |

- **To build it:** an account, a server and a website. When two devices disagree, the last change wins.
- **Main risk:** personal data. The app must stay usable without an account, and an account can be deleted.
- **It worked if:** people with two devices use both.

## With every version

- **Update the libraries,** each in its own pull request. Spark and the Android Gradle plugin are at least one major version behind.
- **Read the crash reports** before starting new features.
- **Follow the same steps** as today: design, plan, build, check and review.

## Not planned, on purpose

| Idea | Why not | What would change my mind |
|---|---|---|
| **Pagination** | The first screen reads 100 albums ([decision](adr/0002-no-paging-yet.md)) | Slow lists on a real phone, or a server that sends pages |
| **Download only the changes** | Needs a server that lists them, and the `ETag` already avoids useless downloads ([decision](adr/0005-download-the-feed-only-when-it-changed.md)) | A much larger feed, or one that changes many times a day |
| **Bottom bar** | Two tabs show the only two places to go | A third main section |
| **Sort albums by artist or date** | The feed has neither | A richer feed |

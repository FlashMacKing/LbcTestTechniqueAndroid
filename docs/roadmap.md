# Roadmap

Four versions, each built around what the user can newly do. The technical work is attached to the feature that needs it, so nothing is improved "just in case". Nothing on this page is built yet: the [README](../README.md) describes the app of today.

```mermaid
graph LR
    now(["Today<br/>1.0"]) --> v1["1.1 For everyone<br/>French, accessible, reliable"]
    v1 --> v2["1.2 My favourites<br/>sort, search, share"]
    v2 --> v3["1.3 Discover<br/>new albums, swipe"]
    v3 --> v4["2.0 Everywhere<br/>account, all devices"]
```

**Size:** small is up to a day, medium is a few days, large is more than a week. These are first estimates.

## 1.1 For everyone

*"I can use the app in my language, on my phone, and it does not fail me."*

| Feature | What the user gets | Technical work it needs | Size |
|---|---|---|---|
| **French** | The app in the language of the phone | A second set of texts, checked with large text because French is longer | Small |
| **TalkBack** | People who cannot see the screen can use every feature | A full test with TalkBack, then fixes | Medium |
| **Older and real phones** | The app works on Android 7 as promised | Tests on API 24 and on a real phone. So far, only an emulator with Android 14 | Medium |
| **Updates that do not get stuck** | One broken track no longer blocks all new albums | Skip and count the broken ones. Crash reports, so that the team learns about problems | Medium |

**Why first:** the next features are worth little to someone who cannot read the app or whose app fails.

## 1.2 My favourites

*"I find what I saved, and I show it to a friend."*

| Feature | What the user gets | Technical work it needs | Size |
|---|---|---|---|
| **Sort by last added** | The track saved yesterday is at the top. Today, the order is the track number | A date on each favourite, with a database migration | Small |
| **Search in favourites** | Finds one track in a long list | Reuse the search of the Albums tab | Small |
| **Share a track** | Sends the title and the image to any app | The share sheet of Android, with no new permission | Small |
| **Favourite albums** | Saves a whole album with one tap | A table for albums, and a way to show both kinds in one tab. Needs a design first | Medium |

**How to know it works:** more people return to the Favourites tab. This needs real analytics, with the consent of the user, in place of the log of today.

## 1.3 Discover

*"I open the app and see at once what is new."*

| Feature | What the user gets | Technical work it needs | Size |
|---|---|---|---|
| **"New" badge** | New albums stand out after an update | The feed has no dates, so each update compares the album numbers with the saved ones | Medium |
| **Swipe between tracks** | Goes through an album without going back to the list | A pager in the details, which reads one album | Medium |
| **Cover animation** | The cover grows into the album, so the user knows where they are | Shared elements between screens, off when the phone reduces animations. Speed measured on a real phone first | Small |

**Why here:** the badge is useful only if people come back, which 1.2 encourages.

## 2.0 Everywhere

*"My favourites are on my phone and on my tablet."*

| Feature | What the user gets | Technical work it needs | Size |
|---|---|---|---|
| **Favourites on all devices** | A heart on the phone appears on the tablet. Today, a backup restores them on a new phone only | An account, a server, and a rule when two devices disagree | Large |
| **Tablet layout** | The album and its track side by side | Two panes on wide screens, with the same ViewModels | Medium |
| **Links that open the app** | A shared track opens in the app | A website that we control, and a check of each address received | Medium |

**Why last:** it needs a server, so it is the only version that the Android team cannot deliver alone.

## With every version

- **One update of the libraries,** each in its own pull request. Spark and the Android Gradle plugin are at least one major version behind.
- **One look at the crash reports** before starting the next features.

## Not planned, on purpose

| Idea | Why not | What would change my mind |
|---|---|---|
| **Pagination** | The first screen reads 100 albums ([decision](adr/0002-no-paging-yet.md)) | Slow lists on a real phone, or a server that sends pages |
| **Download only the changes** | Needs a server that lists them, and the `ETag` already avoids useless downloads ([decision](adr/0005-download-the-feed-only-when-it-changed.md)) | A much larger feed, or one that changes many times a day |
| **Bottom bar** | Two tabs show the only two places to go | A third main section |
| **Sort albums by artist or date** | The feed has neither | A richer feed |

## If I had one more week

French, sharing, the broken track, and a test on a real phone. The first two are quick and visible, and the others make sure that the app can be trusted.

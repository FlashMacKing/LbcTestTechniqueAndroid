# Roadmap

What I would do next, in which order, and why. Nothing on this page is built yet. What the app does today is in the [README](../README.md).

## How the order was chosen

1. **See problems before adding features.** A crash that nobody reports is a crash that nobody fixes.
2. **Protect what works.** Updates are easier when they are small and regular.
3. **Then add value for users,** starting with what helps the most people for the least work.
4. **Build for scale only when a number asks for it.** Each idea of that kind has a signal below.

Sizes: **small** is up to a day, **medium** is a few days, **large** is more than a week. These are estimates to refine when the work starts.

## 1. Before real users

| Step | Value | Size | Risk |
|---|---|---|---|
| **Crash and freeze reports** | The team learns about a problem from data, not from a bad review | Small | A new service receives data, so its privacy settings and the consent of users come first |
| **Test on Android 7, on a real phone and with TalkBack** | The app supports API 24, but was only used on an emulator with Android 14 | Medium | It can reveal problems that change the rest of this plan |
| **Accept a feed with one broken track** | Today, one track without a title makes the whole update fail | Small | Skipped tracks must be counted and reported, or a broken feed would stay unnoticed |
| **Real analytics** | Shows if people search, keep favourites or leave. Today, events only go to the log | Small | Same privacy questions as crash reports |

**Done when** a test crash appears in the reports, and the main path passes on the oldest supported version.

## 2. Keep it healthy

| Step | Value | Size | Risk |
|---|---|---|---|
| **Update the build tools and libraries** | Security fixes, and support for the next Android versions. Spark and the Android Gradle plugin are at least one major version behind | Medium | Major versions change behaviour. One pull request for each, with new screenshots after Spark |
| **Automatic update requests** | Small updates each week instead of a large one each year | Small | Noise, so patch versions are grouped |
| **Measure speed on a real phone** | Start time and scrolling get a number and a limit. Then a baseline profile can be judged by its effect | Medium | Results vary between runs, so limits need a margin |
| **A few tests on an emulator in CI** | Finds what JVM tests cannot see, on the minified app | Medium | Slow and sometimes unstable, so only the main path |

**Done when** each library is on a supported version, and the start time is known for a mid-range phone.

## 3. For users

| Step | Value | Size | Risk |
|---|---|---|---|
| **French** | The likely users are French, and the app is only in English | Small | Longer words, to check with large text |
| **Search and sort in favourites** | Useful once someone has more than a screen of favourites | Small | More controls on a simple screen |
| **Share a track** | People can send what they like | Small for text, medium for a link that opens the app | Links let other apps open a screen, so the address must be checked |
| **Animation from a cover to its album** | Shows where the user is going | Small | Must respect the setting that reduces animations |
| **Favourites on all devices** | Today, a backup restores them on a new phone, but two phones do not share them | Large | Needs accounts, a server, and rules for conflicts |

**Order inside this part:** to confirm with the analytics of part 1, not with my own taste.

## 4. Only when a signal asks for it

These are known solutions to problems that the app does not have today.

| Idea | Why not now | Signal to start |
|---|---|---|
| **Pagination** | No list needs it, because the first screen reads 100 albums ([decision](adr/0002-no-paging-yet.md)) | Slow lists on a real phone, or a server that sends pages |
| **Download only the changes** | Needs a server that can list them. The `ETag` already avoids useless downloads ([decision](adr/0005-download-the-feed-only-when-it-changed.md)) | A feed that is much larger, or that changes many times a day |
| **Text search in the database** | Searching 5,000 titles in memory follows each letter | Search that falls behind typing, or a much larger feed |
| **Update in the background** | The app checks at start and on return, which is enough for a feed that rarely changes | Users who often open the app offline and find old albums |
| **Bottom bar** | There are only two places to go, and tabs show both | A third main section |
| **Use-case classes** | They would only forward calls to a repository | Two ViewModels that share real logic |

## If I had one more week

1. Crash reports, and the tests on Android 7 and on a real phone.
2. The broken track and the French version.
3. The library updates, one by one.

This page is reviewed after each release: finished steps leave it, and the order follows what the reports and the analytics show.

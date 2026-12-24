# Search

Status: approved, 2026-12-24

> The [redesign](redesign.md) moves the search to the Albums tab, where it searches all tracks, and shows the number of results. The matching rules remain.

**Goal:** the user can find an album by the words in its title, online or offline.

## Layout

- **Portrait:** a search field between the top bar and the Favourites filter.
- **Wide screens:** the field and the filter share one line.

## States

| State | What the user sees |
|---|---|
| Empty field | All albums, or all favourites |
| Text, with matches | The matching albums, in the same order |
| Text, no match | "No results for …" and Clear search |
| Filter on, no favourites, empty field | "No favourites yet", as before |

Loading, error and empty feed show no search field, because there is nothing to search. A failed update keeps its notice.

## Interactions

- **Typing:** updates the list at once. An album matches when its title contains every typed word, in any order. Case and extra spaces do not matter.
- **With the filter on:** only favourites are searched.
- **New text:** shows the results from the top.
- **Clearing the text:** returns to the previous position in the list.
- **The keyboard's search key:** closes the keyboard.
- **Rotation, process death and return from the details:** keep the text.

## Components

| Part | Component |
|---|---|
| Field | Spark `TextField` with a search icon and a clear button |
| No results | The shared full-page message |

## Accessibility

- The field shows its label "Search albums" at all times, and its clear button is labelled.
- The number of results is announced politely, from a line that is not visible.
- All touch targets are at least 48 dp.

## Acceptance criteria

1. "qui est" shows only titles that contain both words.
2. Search works offline, and together with the Favourites filter.
3. A text with no match shows "No results for …", and Clear search brings the list back.
4. The text remains after rotation, process death and return from the details.
5. Clearing the text returns to the previous position.
6. Typing stays smooth with 5,000 albums, and no letter is lost.

## Known limit

In phone landscape, the open keyboard leaves room for only the top of the results. The search key closes it.

## Out of scope

Search by number, search history and suggestions.

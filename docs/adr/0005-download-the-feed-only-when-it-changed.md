# 0005. Download the feed only when it changed

Status: accepted, 2026-12-24

## Context

The app updated its data at every start and after every pull. Each time, it downloaded the whole feed, about 135 KB compressed, and rewrote 5,000 rows, even when nothing had changed. The server sends an `ETag`, a version label for the file, and answers `304 Not Modified` without a body when the app sends back the current one.

## Decision

- A `feed_version` table with a single row holds the `ETag` of the saved tracks. It is written in the same transaction as the tracks, so the two always match.
- The next request sends it in `If-None-Match`, but only when tracks are saved.
- `304` is a success. Nothing is written, so the screens do not read the database again.

## Alternatives

- **OkHttp's HTTP cache:** almost no code, but the app would still read and rewrite every row, unless it checked where the answer came from. The feed would also be stored twice.
- **DataStore for the `ETag`:** a second storage library, and no transaction shared with the tracks. A crash between the two writes could leave old tracks with a new `ETag`, and they would then never be updated.
- **Downloading only the new albums:** needs a server that can list changes and deletions. The feed is a fixed file.

## Consequences

- An unchanged feed costs one small request. One new album still means downloading the whole feed.
- People who update the app download the feed once more, because the first version of the table is empty.
- Any change to what the app saves from the feed must empty `feed_version` in a migration. Otherwise the server keeps answering that nothing changed.

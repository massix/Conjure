# Contributing to Conjure

This document covers how the project is organised, how to set up a development
environment, and how to test and build it.

## Project layout

| Path | Namespace | Purpose |
| --- | --- | --- |
| `src/conjure/main.clj` | `conjure.main` | CLI entry point (`-main`), argument handling, comic formatting, version reporting, offline error handling. |
| `src/conjure/xkcd/connector.clj` | `conjure.xkcd.connector` | HTTP client for the xkcd JSON API with timeout handling and JSON parsing. |
| `src/conjure/xkcd/cache.clj` | `conjure.xkcd.cache` | EDN file cache in `~/.cache/xkcd` (`store-comic`, `load-comic`, `delete-cache`). |
| `src/conjure/xkcd/core.clj` | `conjure.xkcd.core` | Combines connector and cache: `fetch-or-cache` and `fetch-random-comic`. |
| `src/conjure/kitty.clj` | `conjure.kitty` | Converts images to PNG base64 and emits Kitty graphics protocol escape sequences sized to the terminal. |
| `VERSION` | | Single source of truth for the project version; read by `build.clj` and `flake.nix`. |
| `build.clj` | `build` | `tools.build` tasks: `compile`, `uber`, `test`, `clean`. |
| `Justfile` | | Task runner recipes (`test`, `run`, `run-uber`, `build`, `uber`, `clean`). |
| `deps.edn` | | Dependencies (`clojure`, `data.json`, `jline`), paths, and `:dev`, `:test`, `:build` aliases. |
| `flake.nix`, `flake.lock` | | Nix flake providing a development shell and an installable package. |
| `test/conjure/` | `conjure.*-test` | Unit tests for `kitty`, `xkcd.connector`, `xkcd.cache`, `xkcd.core`, plus `conjure.test-helpers`. |
| `test/resources/` | | PNG/JPEG fixtures and their expected base64 output used by the image tests. |

## How it works

- **Fetching**: `conjure.xkcd.connector` performs HTTPS `GET` requests against
  `https://xkcd.com/info.0.json` (latest comic) or
  `https://xkcd.com/<id>/info.0.json` (specific comic) and parses the JSON
  response into a Clojure map with keyword keys. Requests use a 5-second
  connect/read timeout; a `404` resolves to `nil`.
- **Caching**: Comics fetched by id (including the comic picked by `random`)
  are cached as EDN files in `~/.cache/xkcd/<num>.edn`. Reading a cached comic
  does not hit the network, and an existing cache entry is never rewritten. The
  latest comic (no argument) is fetched directly and not cached.
- **Rendering**: `conjure.kitty` downloads the comic image, decodes and
  re-encodes it as PNG, base64-encodes it, and emits Kitty graphics protocol
  escape sequences (chunked at 4096 base64 characters per escape sequence). The
  image is sized to the current terminal: it is constrained either to the
  terminal width or to the terminal height minus five rows, whichever keeps the
  aspect ratio within bounds. Terminal dimensions are read through JLine.
- **Random comics**: `conjure.xkcd.core/fetch-random-comic` first fetches the
  latest comic to learn the current maximum comic number, then picks a random id
  in `1..latest` and uses the same fetch-or-cache path, retrying up to 3 times
  if a fetch returns nothing.

## CLI details

`conjure.main/-main` reads only the first positional argument:

- No argument: fetches and renders the latest comic.
- `random`: fetches and renders a random comic, trying up to 3 times.
- A positive integer: fetches that comic by number, using the cache when
  present.
- `-v`, `--version`, or `version`: prints `Conjure <version>` and exits with
  status 0.
- Anything else, including non-numeric or non-positive ids, prints
  `Invalid comic id: <arg>`.
- A comic that does not exist prints `Comic <id> not found`.
- Connection failures (`ConnectException`, `SocketTimeoutException`,
  `UnknownHostException`) print
  `It looks like you are not connected to the Internet :(`.

## Version

The `VERSION` file at the repository root is the single source of truth for the
version number.

- `build.clj` reads `VERSION` into `base-version` and appends `-SNAPSHOT` unless
  the `RELEASE` environment variable is set; that value names the uberjar,
  becomes its `version.txt` resource, and is recorded in its
  `Implementation-Version` manifest entry. `just uber` builds the snapshot
  variant, while `just uber true` sets `RELEASE=1` and builds the release
  variant.
- `flake.nix` sets the package's `version` attribute to the trimmed contents of
  `./VERSION` and builds the uberjar with `RELEASE=1`, so the packaged jar and
  its `version.txt` resource match the release version.

`conjure.main` reads the `version.txt` resource and prints `Conjure <version>`
for `-v`, `--version`, and `version`. When running from source (`just run`), the
resource is absent (it is only written by the `uber` task), so the version
reports as `Conjure dev`.

To bump the version, edit only the root `VERSION` file; the uberjar filename,
its `version.txt` resource, and the Nix package version all follow from it.

## Development environment

The repository ships a Nix flake (`flake.nix`) built on `flake-utils`, so it
provides its outputs for the systems that `flake-utils` supports. The default
dev shell includes:

- `clojure` and `openjdk27_headless`
- `just`
- `clojure-lsp` (editor/LSP support and diagnostics)
- `cljfmt` (Clojure formatting)

The `.envrc` uses `use flake`, so with direnv the shell loads automatically.
You can also enter it manually:

```sh
nix develop
```

The dev shell pins `openjdk27_headless`; the project does not declare a
different minimum JDK version.

## Running from source

The recipes below are defined in the `Justfile`.

```sh
just run            # latest comic
just run 1234       # specific comic by xkcd number
just run random     # random comic
just run --version  # print version and exit
```

`just run` executes `clojure -M -m conjure.main` and passes the arguments on.

## Tests

```sh
just test
```

`just test` runs `cognitect.test-runner` over `test/`. The tests exercise the
connector URL construction and fetching, the EDN cache (using a temporary cache
directory via `conjure.test-helpers/with-temp-cache`), fetch-or-cache and
random-comic logic with stubbed network calls, and image-to-base64 conversion
for the PNG/JPEG fixtures in `test/resources/`.

## Building

```sh
just build     # compile sources into target/classes
just uber      # build target/conjure-<version>-SNAPSHOT-standalone.jar
just uber true # build target/conjure-<version>-standalone.jar
just clean     # delete target/
```

To build the release uberjar and run it in one step:

```sh
just run-uber 42
```

`just run-uber` first builds the release uberjar (`just uber true`), then runs
it with `java -Djava.awt.headless=true -XX:TieredStopAtLevel=1`.

The flake also packages the release uberjar with a `conjure` launcher:

```sh
nix build                 # build packages.default into result/
result/bin/conjure --version
nix run .# -- --version
```

The package builds the uberjar from pre-fetched Maven dependencies wrapped with
`java -Djava.awt.headless=true -XX:TieredStopAtLevel=1 -jar`.

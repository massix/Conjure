# Conjure

Conjure is a small command-line tool that shows xkcd comics right in your
terminal. It fetches comic images and renders them inline using the Kitty
graphics protocol, displaying the comic number, title, image, and alt text.

## What it can do

- Display a specific xkcd comic by its number.
- Display the latest xkcd comic.
- Display a random xkcd comic.
- Cache comics locally so already-fetched comics are shown without new network
  calls.

## Prerequisites

- A terminal that supports the Kitty graphics protocol (for example, kitty).
  Conjure does not fall back to ASCII art; without graphics support the images
  will not render.
- Network access to xkcd.com when fetching comics that are not cached.

## Usage

```
conjure [argument]
```

| Argument | Result |
| --- | --- |
| *(none)* | Shows the latest comic. |
| `random` | Shows a random comic. |
| `<number>` | Shows the comic with that xkcd number. |
| `-v`, `--version`, `version` | Prints the version and exits. |

If a comic cannot be found, Conjure says so. If the network is unavailable, it
prints a short message explaining that you are not connected to the Internet.

Build and development instructions are in [`CONTRIBUTING.md`](CONTRIBUTING.md).

## Licence

The source code of this project is licensed under the MIT License. See the
[`LICENSE`](LICENSE) file for the full text.

xkcd comics are the work of Randall Munroe and are not covered by this
project's MIT licence. xkcd content is licensed under the
[Creative Commons Attribution-NonCommercial 2.5 License](https://xkcd.com/license.html);
if you reuse or share comics fetched with this tool, attribute xkcd.com and
respect the non-commercial terms.

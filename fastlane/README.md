fastlane documentation
----

# Installation

Make sure you have the latest version of the Xcode command line tools installed:

```sh
xcode-select --install
```

For _fastlane_ installation instructions, see [Installing _fastlane_](https://docs.fastlane.tools/#installing-fastlane)

# Available Actions

## Android

### android internal

```sh
[bundle exec] fastlane android internal
```

Build a signed release bundle and upload it to the internal testing track.

### android promote

```sh
[bundle exec] fastlane android promote
```

Move the newest internal testing release to production, for 20% of users first.

### android check_listing

```sh
[bundle exec] fastlane android check_listing
```

Check the store listing (texts, screenshots, feature graphic) with Google Play. Changes nothing.

### android listing

```sh
[bundle exec] fastlane android listing
```

Upload the store listing (texts, screenshots, feature graphic) to Google Play. Does not upload the app.

----

This README.md is auto-generated and will be re-generated every time [_fastlane_](https://fastlane.tools) is run.

More information about _fastlane_ can be found on [fastlane.tools](https://fastlane.tools).

The documentation of _fastlane_ can be found on [docs.fastlane.tools](https://docs.fastlane.tools).

# Contributing

PRs are welcome! For bigger changes please open an issue first, so we can talk about it before you put
work into it.

Before opening a PR:

- `./gradlew build` has to be green (tests + api check)
- if you changed the public API, run `./gradlew apiDump` and commit the changed `.api` file
- add a line to [CHANGELOG.md](CHANGELOG.md) if users will notice the change
- tests for new stuff, names in the style of the existing ones (`testXxx`, Samus, Zelda, Peach, Daisy)

Keep the code simple and close to the existing style. I'd rather have a few more lines that everyone
understands than something clever.

By contributing you agree that your code is licensed under AGPL-3.0 like the rest of the project.

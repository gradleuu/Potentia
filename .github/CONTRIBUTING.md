# Contributing to Potentia

Bug reports, ideas and pull requests are welcome.

## Reporting a bug or suggesting a feature

[Open an issue](https://github.com/gradleuu/Potentia/issues/new/choose) and pick a template. Search the existing issues first.

Report Monumentum and MonumentumApi problems in the [Monumentum repository](https://github.com/gradleuu/Monumentum/issues).

## Setting up the project

You need Git and JDK 21. Potentia doesn't build on its own. It is a submodule of Monumentum, so clone that repository:

```bash
git clone --recurse-submodules https://github.com/gradleuu/Monumentum.git
```

Run the Gradle commands below in the `Monumentum` folder. Make your commits in its `Potentia` folder, which is a separate Git repository.

Create a branch in the `Potentia` folder before you change anything, because a submodule starts without one:

```bash
git switch -c my-change
```

To open a pull request, fork Potentia and push the branch to your fork.

## Building and running

Build Potentia:

```bash
./gradlew :Potentia:build
```

Gradle puts the jar in `Potentia/build/libs/`.

Start Minecraft with Potentia:

```bash
./gradlew :Potentia:runClient
```

The development client includes [DevAuth](https://github.com/DJtheRedstoner/DevAuth), which signs in to your Minecraft account so you can join Monumenta. Add `-Ddevauth.enabled=true` to the JVM arguments of your run configuration to turn it on.

## Making a change

Follow [Monumenta's](https://www.playmonumenta.com/) rules. I won't accept changes that break them.

## Opening a pull request

1. Keep the pull request to one fix or feature.
2. Test the change in the game.
3. Describe what changed and how you tested it. Add a screenshot if the change is visible in the game.

Don't change `mod_version` in `gradle.properties`. I update it when I make a release.

Your contribution will use the project's [GPL-3.0-or-later license](../LICENSE.txt).

### Building

This repository is a submodule of [Monumentum](https://github.com/gradleuu/Monumentum) and only builds from there — it uses Monumentum's Gradle wrapper, version catalog and the `:MonumentumApi` project.

```sh
git clone --recursive https://github.com/gradleuu/Monumentum.git
cd Monumentum
./gradlew :Potentia:build
```
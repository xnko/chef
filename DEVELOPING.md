# Developing Chef

## Build

You need Java 21 and the Android SDK (platform 37.2 and build tools 37.0.0). Android Studio works, but isn't needed.
Set `ANDROID_HOME`, or write `sdk.dir=...` in `local.properties`.

1. Download the [photo model](https://huggingface.co/litert-community/LFM2.5-VL-450M/resolve/main/LFM2.5-VL-450M_int4_fixB_v0200.litertlm)
   (417 MB) and save it as `models/vision.litertlm`. Without it, Chef builds and runs but can't read photos.
2. Run the tests: `./gradlew :engine:test :app:testDebugUnitTest`
3. Build the app: `./gradlew :app:assembleRelease`. It ends up in `app/build/outputs/apk/release/app-release.apk`.

This build is signed with your computer's debug key. Android won't install it over the published Chef,
or the other way round: uninstall one first.

Chef must stay completely offline. Please don't add the internet permission, or anything that goes online through another app.

## The maintainer's scripts

`build.ps1`, `emulator.ps1` and `publish.ps1` do the same on Windows with portable tools in `..\..\tools`, so nothing
has to be installed. `publish.ps1` signs with the key in `..\..\keys`, which is not in this repository. Without that key,
nobody can update the Chef they have installed. The published version has the arm64 code only.

To release, raise `versionCode` and `versionName` in `app/build.gradle.kts` and run `publish.ps1`.

## The vision model

`models/vision.litertlm` (417 MB, not for Git) is built into the app. It is LFM2.5-VL-450M from Liquid AI:

    https://huggingface.co/litert-community/LFM2.5-VL-450M/resolve/main/LFM2.5-VL-450M_int4_fixB_v0200.litertlm
    sha256 a9367581f4add81dfc3e95e46ad407a0f0050119f37ffb0321de62142cd92451

Its licence (`models/vision-LICENSE.txt`, shipped in the app) doesn't cover commercial use by companies with a
yearly revenue of 10 million dollars or more. To use another `.litertlm` vision model, replace the file and check the wording of the question
in `Vision.kt`. `lab/` runs a model on photos on this PC. It needs Java 25.

## Layout

- `engine/`: plain Kotlin, no Android. `Planner` decides when each step should start, `Cook` holds
  the rules of a session, `Suggest` picks dishes, `Foods` turns the model's words into known foods.
- `docs/`: the website, uploaded by hand to Cloudflare Pages (`wrangler pages deploy docs --project-name offlinechef --branch main`).
- `app/`: `Larder` keeps the ingredients, `Vision` reads photos, `Kitchen` keeps the session, `Alarms` hands timers to the system alarm clock,
  `CookService` does the talking and the live countdown, and the rest is screens.

## How it looks

Aubergine for the kitchen, egg yolk for the next thing to tap, flame red only for a timer that needs an
answer. Dark cards mean act, pale cards mean wait. Every food and dish is drawn in code (`FoodArt`,
`DishArt`) with `Pen`, on a sheet of 100 by 100. The tests save all pictures and screens to
`app/build/screens`. The typefaces are Gabarito and Figtree, both under the SIL Open Font License
(`fonts-LICENSE.txt`, shipped in the app).

## What it suggests

Dishes that need nothing from the shop come first. After those come dishes that need one or two basics:
cheap foods that nearly every shop has, marked with a star in `foods.txt`. Dishes that need anything
else are only in the full recipe list. If nothing works with two basics, Chef offers the shortest list of them.

## Adding a recipe

Add it to `engine/src/main/resources/recipes.json`. Steps with `"handsOn": false` run by themselves
and need a timer. `after` lists the steps that must finish first. `uses` names the foods that will do for an
ingredient, as written in `foods.txt`, best one first. `"optional": true` keeps it off the shopping list, so say in the step what to do without it.
`"mix": true` means several of the foods can go in together, like the vegetables in a soup.
Name each ingredient in the step that first needs it, since the cooking screen shows it there with its amount.
Add a picture for the dish in `DishArt.kt`. The tests check every recipe.

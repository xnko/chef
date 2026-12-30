<img src="docs/img/banner.png" alt="Chef: cook what you already have">

**Chef is a free, open-source Android app that helps you cook with what's in your kitchen.** Take a photo of your food, pick a dish you can make with it, and cook along step by step.

**No account. No subscription. Completely offline.**

### [Download Chef for Android](../../releases/latest/download/Chef.apk)

Website: [offlinechef.pages.dev](https://offlinechef.pages.dev)

450 MB. Android 12 or newer, on a phone with a 64-bit ARM processor, which nearly all recent phones have. See [how to install](#how-to-install).

| | | | |
|:-:|:-:|:-:|:-:|
| <img src="docs/img/1-photo.png" alt="A photo of tomatoes, garlic and peppers, and the list Chef made from it"> | <img src="docs/img/2-dishes.png" alt="Dishes that need nothing from the shop come first"> | <img src="docs/img/3-cooking.png" alt="One cooking step with a large countdown"> | <img src="docs/img/4-timers.png" alt="Rice and chicken timers running together"> |

## What it does

- **Sees your food.** Chef lists what it finds in your photos. You correct the list, or type what it missed.
- **Uses what you have.** Dishes that need no shopping come first. The others need only one or two cheap basics, like onions or pasta.
- **Cooks with you.** It reads each step aloud, shows the amounts you need, and runs several timers at once. They ring even when the phone is locked.
- **Adapts.** If you run late, it moves the rest of the plan so that everything is still ready together.
- **33 everyday dishes**, from fried eggs on toast to roast chicken. Most let you swap vegetables and skip the extras.

## No account, no subscription, completely offline

There is nothing to sign up for and nothing to pay. After the download, Chef never uses the internet: it has no internet permission, so your photos and your list stay on your phone. There is no advertising and no tracking. You don't have to take our word for it: [the permissions](app/src/main/AndroidManifest.xml) and all the code are here. A small AI model inside the app reads the photos, which is why the download is large. More in the [privacy page](https://offlinechef.pages.dev/privacy.html).

## How to install

Chef isn't in an app store yet, so Android asks you a few extra questions.

1. On your phone, download [Chef.apk](../../releases/latest/download/Chef.apk). Use Wi-Fi, and have about 1.5 GB free.
2. Open the file. If Android says your browser may not install apps, tap **Settings**, allow it, and go back.
3. Tap **Install**. Android may warn that it doesn't know the app.

Some countries, starting with Brazil, Indonesia, Singapore and Thailand, now add a one-day wait before the first install from outside a store.

To update, install the new version over the old one. Chef never goes online, so it can't tell you about updates. You can press **Watch** on this page to hear about them.

## Good to know

- The photo model is small and makes mistakes. Look over the list before you choose a dish.
- Recipes don't list allergens. If you have an allergy, read the packets.
- Times are a guide. Make sure meat, fish and eggs are cooked through.
- Chef speaks English only, for now.

Something wrong, or a dish you miss? [Tell us here](../../issues). Please say which phone you have.

## Take part

Chef is written in Kotlin with Jetpack Compose. [DEVELOPING.md](DEVELOPING.md) explains how to build it, how the code is laid out and how to add a recipe, which is mostly a matter of editing [one file](engine/src/main/resources/recipes.json). Pull requests are welcome.

    git clone https://github.com/xnko/chef.git
    cd chef
    ./gradlew :engine:test

## Made with

- [LFM2.5-VL-450M](https://huggingface.co/LiquidAI/LFM2.5-VL-450M) by Liquid AI reads the photos ([licence](models/vision-LICENSE.txt))
- [LiteRT-LM](https://github.com/google-ai-edge/LiteRT-LM) by Google runs the model ([notices](app/src/main/assets/litert-NOTICES.txt))
- AndroidX, Jetpack Compose and Kotlin ([licence](app/src/main/assets/apache-LICENSE.txt))
- Gabarito and Figtree typefaces ([licence](app/src/main/assets/fonts-LICENSE.txt))
- The food photo in the pictures is by Geo Darwin, in the public domain (CC0)

## Licence

Chef's code, recipes and drawings are under the [MIT licence](LICENSE): use, change and share them as you like, and keep the copyright notice.

The parts listed under "Made with" keep their own licences. The one to know about is the photo model, which the app contains: its licence doesn't cover commercial use by companies with a yearly revenue of 10 million dollars or more.

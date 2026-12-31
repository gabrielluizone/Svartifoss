# Photos from Unsplash

The welcome screen of the phone app (`WelcomeActivity`) shows these photos, bundled as
`mobile/src/main/res/drawable-nodpi/welcome_photo_<key>.webp`. Each one was cropped to 2:3 (the road
and the waterfall closer in, so their subject sits above the text) and resized to 1200 × 1800,
as WebP, for the app.

They are used under the [Unsplash License](https://unsplash.com/license), which allows them to be
copied, modified and used for free, commercially too, without asking permission. Credit is not
required, but it is given: the app's Credits screen (Settings → Data & support → Credits) names
each photographer, as listed here.
The licence does not allow selling the photos as they are, unchanged, or compiling them into a
competing photo service.

| Key | Photographer | Unsplash photo |
| --- | --- | --- |
| waterfall | Sean Gatz | https://unsplash.com/photos/8wNRDxo9BOk |
| mist | Filip Kvasnak | https://unsplash.com/photos/MzXby629N3E |
| stars | Peter Herrmann | https://unsplash.com/photos/F3J8xS_DlsA |
| road | chmyphotography | https://unsplash.com/photos/qI5XixBb6TU |
| peak | Filip Kvasnak | https://unsplash.com/photos/dvpgwGK7HR8 |
| lamp | Alexander Fastovets | https://unsplash.com/photos/HfRZQzAZ0cg |

A photo added to `WelcomeSlideshow.photos` needs a row here; `WelcomePhotosTest` checks the two
against each other and against the files.

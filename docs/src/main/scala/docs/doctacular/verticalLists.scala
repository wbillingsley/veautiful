package docs.doctacular

import com.wbillingsley.veautiful.html.<
import docs.Common.markdown

def verticalLists = <.div(
  markdown("""# Vertical lists
    |
    |A vertical list shows several media, one above another, on the same page. Any of them can be pinned, so that they stay
    |in view as the page scrolls. For example, this keeps a video in view while you scroll through its slides:
    |
    |```scala
    |site.addVerticalList("my-talk",
    |  Pinned(Medium.Video(() => YouTube(youTubeVideoId))),
    |  Medium.Deck(() => myDeck)
    |)
    |```
    |
    |There is an example at [Video above slides](#/lists/video-above-slides).
    |
    |The items can be any `Medium`: a `Video`, `Audio`, `Deck`, `Page`, `OtherListPath`, or another `VerticalList`. If you pin more
    |than one, each sticks beneath the pinned items above it. (If you put one list inside another, only pin items in one of
    |them, as the two lists' pinned items would overlap.) Content that fills the whole window, such as a challenge with
    |a fixed size, isn't suited to being in a list.
    |
    |### As an alternative
    |
    |A vertical list is also a `Medium`, so it can be one of the alternatives for some content:
    |
    |```scala
    |site.add("my-talk",
    |  Alternative("Slide deck", Medium.Deck(() => myDeck)),
    |  Alternative("Watch the video with the slides", Medium.VerticalList(
    |    Pinned(Medium.Video(() => YouTube(youTubeVideoId))),
    |    Medium.Deck(() => myDeck)
    |  ))
    |)
    |```
    |
    |### Changing the size
    |
    |A pinned item only takes the height it needs, so an audio player is just a thin strip. To leave room for the rest of
    |the list, there is also a limit, which is 40% of the height of the window unless you change it. Videos are sized to
    |fit the limit, and anything else that is taller will scroll.
    |
    |To change the limit for one item, give `Pinned` a height, using any CSS length:
    |
    |```scala
    |Pinned(Medium.Video(() => YouTube(youTubeVideoId)), maxHeight = "25vh")
    |```
    |
    |To change it for the whole site:
    |
    |```scala
    |site.mediaListLayout.pinnedStyle.addRules("--pinned-max-height: 50vh;")
    |```
    |
    |You can also set `--pinned-background` (the default is `white`) and `--pinned-video-aspect-ratio` (the default is
    |`16 / 9`). The aspect ratio is applied to any `iframe` or `video` element that a pinned video's player produces.
    |""".stripMargin)
)

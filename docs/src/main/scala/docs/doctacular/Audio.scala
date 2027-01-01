package docs.doctacular

import com.wbillingsley.veautiful.html.{<, ^}
import com.wbillingsley.veautiful.doctacular.*
import docs.Common.markdown

case class AudioFile(url:String)

given AudioPlayer[AudioFile] with
  extension (a:AudioFile) def embeddedPlayer =
    <.audio(
      ^.attr("controls") := "controls", ^.attr("preload") := "metadata", ^.src := a.url,
      ^.attr("style") := "display: block; width: 100%;"
    )

/** Wikimedia Commons's example audio file */
val exampleAudio = AudioFile("https://upload.wikimedia.org/wikipedia/commons/transcoded/c/c8/Example.ogg/Example.ogg.mp3")

def audioIntro = <.div(
  markdown("""# Audio
    |
    |Audio, such as an episode of a podcast, works in the same way as [videos](#/pages/doctacular-videos). Audio is any data
    |type for which an audio player is given. For example, this is a class for audio files, and a player that uses the
    |browser's own controls:
    |
    |```scala
    |case class AudioFile(url:String)
    |
    |given AudioPlayer[AudioFile] with
    |  extension (a:AudioFile) def embeddedPlayer =
    |    <.audio(
    |      ^.attr("controls") := "controls", ^.attr("preload") := "metadata", ^.src := a.url,
    |      ^.attr("style") := "display: block; width: 100%;"
    |    )
    |```
    |
    |For a podcast service, the player would usually be an `iframe`, using the embed code from the service. Unlike a video
    |player, an audio player isn't given a width and height. It should choose its own height, and fit the width available.
    |
    |Adding audio to a site is then
    |
    |```scala
    |site.addAudio("episode-1", AudioFile("episode1.mp3"))
    |```
    |
    |There is also `Medium.Audio`, so audio can be an alternative to something else, or go in a
    |[vertical list](#/pages/doctacular-vertical-lists). For example, this keeps the player in view above a transcript:
    |
    |```scala
    |site.addVerticalList("episode-1",
    |  Pinned(Medium.Audio(() => AudioFile("episode1.mp3"))),
    |  Medium.Page(() => transcript)
    |)
    |```
    |
    |There is an example at [Audio above a page](#/lists/audio-above-page), which has this page beneath the player.
    |""".stripMargin)
)

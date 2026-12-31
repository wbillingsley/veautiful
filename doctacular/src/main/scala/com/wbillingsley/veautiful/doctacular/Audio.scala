package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.html.VDomContent

/**
  * To play audio (e.g. a podcast), we want to be able to produce an embedded player
  */
trait AudioResource {
  def embeddedPlayer:VDomContent
}

/**
  * A player for a kind of audio. This allows us to treat audio as data, and we can incorporate as audio anything
  * for which we have a given player.
  *
  * Unlike a video, audio isn't given dimensions. The player should choose its own height, and fit the width available.
  */
trait AudioPlayer[T]:
  extension (a:T) def embeddedPlayer:VDomContent

/**
  * Stores audio alongside its given player.
  *
  * The audio is not built until it is first shown, and is then kept. A site can contain a lot of content, and most visits
  * only look at some of it.
  */
class PlayableAudio[T : AudioPlayer](audio: => T) extends AudioResource {
  private lazy val loaded:T = audio

  def embeddedPlayer = loaded.embeddedPlayer
}

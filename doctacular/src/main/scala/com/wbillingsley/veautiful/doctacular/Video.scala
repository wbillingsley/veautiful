package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.html.VDomContent

/**
  * To play a video, we want to be able to produce an embedded player
  */
trait VideoResource {
  def embeddedPlayer(width:Int, height:Int):VDomContent
}

/**
  * A player for a kind of video. This allows us to treat videos as data, and we can incorporate as a video anything
  * for which we have a given player
  */
trait VideoPlayer[T]:
  extension (v:T) def embeddedPlayer(width:Int, height:Int):VDomContent

/**
  * To allow us to (effecitvely) store the video alongside its given player, we also define a PlayableVideo class
  * that captures these.
  *
  * The video is not built until it is first shown, and is then kept. A site can contain a lot of content, and most visits
  * only look at some of it.
  */
class PlayableVideo[T : VideoPlayer](video: => T) extends VideoResource {
  private lazy val loaded:T = video

  def embeddedPlayer(width:Int, height:Int) = loaded.embeddedPlayer(width, height)
}
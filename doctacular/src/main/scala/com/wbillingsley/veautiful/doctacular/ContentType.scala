package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.html.VHtmlContent

enum Medium:
  case Video[T](video: () => T)(using val player:VideoPlayer[T])
  case Audio[T](audio: () => T)(using val player:AudioPlayer[T])
  case Deck[T](deck: () => T)(using val player:DeckPlayer[T])
  case OtherListPath[T](content: () => T)(using val player:ListPathPlayer[T])
  case Page(f: () => VHtmlContent)

  /**
    * Several media, one above another. Items that are `Pinned` stay in view as the page scrolls. For example, this keeps a
    * video in view above its slides: `VerticalList(Pinned(Video(() => myVideo)), Deck(() => myDeck))`
    */
  case VerticalList(items: (Medium | Pinned)*)

/**
  * An item in a `Medium.VerticalList` that stays in view as the page scrolls.
  *
  * @param maxHeight the most height it can take, as a CSS length, e.g. `"25vh"`. An item that needs less (e.g. an audio
  *                  player) only takes what it needs. Videos are sized to fit, and anything else that is taller scrolls.
  *                  The default is the same for the whole site, and is set in `MediaListLayout.pinnedStyle`.
  */
case class Pinned(item: Medium, maxHeight:String = "var(--pinned-max-height)")

/*
 * This is simplified from Impressory, where we had adjective, noun, topic
 */
case class Alternative(descriptor:String, item: Medium)
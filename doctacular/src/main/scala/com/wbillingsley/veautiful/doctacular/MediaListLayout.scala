package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.Morphing
import com.wbillingsley.veautiful.html.{<, ^, DHtmlComponent, StyleSuite, Styling, VDomContent}
import org.scalajs.dom

/**
  * Content in a `Medium.VerticalList`, once it has been added to a site.
  *
  * @param pinnedMaxHeight if the item is pinned, the most height it can take
  */
case class MediaListItem(isVideo:Boolean, pinnedMaxHeight:Option[String], content: () => VDomContent)

/**
  * Shows different kinds of media, one above another. Pinned items stay in view as the page scrolls.
  *
  * It is kept while the site and name are the same, so that (for instance) videos aren't reloaded.
  */
case class DoctacularMediaList(site:Site, name:String)(items:Seq[MediaListItem])
  extends DHtmlComponent with Morphing(items) {

  val morpher = createMorpher(this)

  override def render = {
    val layout = site.mediaListLayout
    <.div(
      for item <- prop yield
        val styles = Seq(layout.itemStyle)
          ++ Option.when(item.pinnedMaxHeight.nonEmpty)(layout.pinnedStyle)
          ++ Option.when(item.pinnedMaxHeight.nonEmpty && item.isVideo)(layout.pinnedVideoStyle)
        <.div(^.cls := styles.map(_.className).mkString(" "),
          for h <- item.pinnedMaxHeight yield ^.InlineStylable("--item-max-height") := h,
          item.content()
        )
    )
  }

  private def pinnedElements:Seq[dom.HTMLElement] =
    for
      n <- domNode.toSeq
      (item, i) <- prop.zipWithIndex if item.pinnedMaxHeight.nonEmpty
      e <- Option(n.children(i))
    yield e.asInstanceOf[dom.HTMLElement]

  /**
    * Pinned items stick beneath the ones before them. The browser is also told how much of the page they cover, so that
    * Page Down doesn't skip what is behind them.
    */
  private def positionPinned():Unit = {
    val height = pinnedElements.foldLeft(0d) { (top, e) =>
      e.style.top = s"${top}px"
      top + e.offsetHeight
    }
    setScrollPadding(s"${height}px")
  }

  private def setScrollPadding(s:String):Unit =
    dom.document.documentElement.asInstanceOf[dom.HTMLElement].style.setProperty("scroll-padding-top", s)

  private val observer = dom.ResizeObserver((_, _) => positionPinned())

  override def afterAttach():Unit = {
    super.afterAttach()
    positionPinned()
    pinnedElements.foreach(e => observer.observe(e))
  }

  override def beforeDetach():Unit = {
    super.beforeDetach()
    observer.disconnect()
    setScrollPadding("")
  }
}

class MediaListLayout(site:Site) {

  given styleSet:StyleSuite = StyleSuite()

  val itemStyle = Styling("margin-bottom: 10px;").named("media-list-item").register()

  /**
    * Pinned items stay in view as the page scrolls, so their height is limited to leave room for the rest. These can be
    * changed with `addRules`, e.g. `site.mediaListLayout.pinnedStyle.addRules("--pinned-max-height: 50vh;")`
    *
    *  - `--pinned-max-height`, the most height a pinned item can take, unless its `Pinned` sets something else
    *  - `--pinned-background`. It should be opaque, as the rest of the list scrolls behind it.
    *  - `--pinned-video-aspect-ratio`, the shape of pinned videos, as width / height
    */
  val pinnedStyle = Styling(
    """--pinned-max-height: 40vh;
      |--pinned-background: white;
      |--pinned-video-aspect-ratio: 16 / 9;
      |position: sticky;
      |top: 0;
      |z-index: 1;
      |max-height: var(--item-max-height);
      |overflow: auto;
      |background: var(--pinned-background);
      |""".stripMargin).named("media-list-pinned").register()

  /** Pinned videos are sized to fit the maximum height, rather than using `videoLayout.videoDimensions` */
  val pinnedVideoStyle = Styling("").modifiedBy(
    " :is(iframe, video)" ->
      """display: block;
        |width: min(100%, calc(var(--item-max-height) * (var(--pinned-video-aspect-ratio))));
        |height: auto;
        |aspect-ratio: var(--pinned-video-aspect-ratio);
        |margin: 0 auto;
        |""".stripMargin
  ).named("media-list-pinned-video").register()

  def renderMediaList(site:Site, name:String, items:Seq[MediaListItem]):VDomContent =
    site.renderPage(DoctacularMediaList(site, name)(items))

  styleSet.install()

}

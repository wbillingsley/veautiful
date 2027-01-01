package com.wbillingsley.veautiful.templates

import com.wbillingsley.veautiful.Morphing
import com.wbillingsley.veautiful.html.{<, DHtmlComponent, VHtmlDiffNode, VDomNode, ^, Styling}
import com.wbillingsley.veautiful.logging.Logger
import org.scalajs.dom


object WindowWidthScaler {

  /**
    * The surround, that contains the slide deck.
    *
    * The content takes up its unscaled size in the browser's layout. `overflow` stops that making the surround scroll
    * separately from the page, and `contain` stops it making the page wider than a narrow window.
    */
  val scalerTopStyle = Styling(
    """position: relative;
      |height: 100%;
      |background: #d7d8d2;
      |overflow: hidden;
      |contain: inline-size;
      |""".stripMargin).modifiedBy(
    ".unscaled" -> "overflow: inherit; contain: none;"
  ).named("window-width-scaler-top").register()

  val scalerStyle = Styling(
    """transform-origin: top left;
      |position: relative;
      |box-shadow: 0 0 30px #888;
      |overflow: hidden;
      |""".stripMargin).named("window-width-scaler").register()

}

case class WindowWidthScaler(width: Int)(content:VDomNode, scaleToWindow:Boolean = true) extends DHtmlComponent with Morphing(content, scaleToWindow) {
  
  import WindowWidthScaler._

  val logger = Logger.getLogger(WindowWidthScaler.getClass)

  val morpher = createMorpher(this)

  var scale:Double = 1
  var left:Double = 0

  /** Scaling the content doesn't change the space it takes up in the page, so we need to set the height of the surround. */
  private var scaledHeight:Option[Double] = None

  def rescale() = for { n <- domNode } {
    val r = n.getBoundingClientRect()
    scale = r.width / width

    left = Math.max((r.width - scale * width) / 2, 0)

    // offsetHeight is the height before scaling
    scaledHeight = n.firstElementChild match {
      case e:dom.HTMLElement => Some(Math.ceil(e.offsetHeight * scale))
      case _ => None
    }

    logger.debug(s"Scale is now $scale")
  }

  val rescaleEventListener: (e:dom.Event) => Unit = { (_) =>
    rescale()
    rerender()
  }

  override def updateProp(p:(VDomNode, Boolean)):Unit = {
    super.updateProp(p)

    // The new content might not be the same height
    rescale()
    rerender()
  }

  // The space available can also change without the window resizing, e.g. when a site's sidebar has finished closing
  private val transitionEndListener: (e:dom.Event) => Unit = { (_) =>
    val oldScale = scale
    rescale()
    if (scale != oldScale) rerender()
  }

  // The content can change height without being re-rendered, e.g. when an image loads. This only watches the content, whose
  // unscaled size doesn't depend on the scale, so rescaling can't set it off again.
  private val contentObserver = dom.ResizeObserver((_, _) => {
    rescale()
    rerender()
  })

  override def afterAttach(): Unit = {
    super.afterAttach()
    for { n <- domNode; content <- Option(n.firstElementChild) } contentObserver.observe(content)
    dom.window.addEventListener("resize", rescaleEventListener)
    dom.window.addEventListener("transitionend", transitionEndListener)
    logger.debug(s"$this attached")

    rescale()
    rerender()
  }

  override def beforeDetach(): Unit = {
    super.beforeDetach()
    contentObserver.disconnect()
    dom.window.removeEventListener("resize", rescaleEventListener)
    dom.window.removeEventListener("transitionend", transitionEndListener)
  }

  override def render = {
    val (content, scaleToWindow) = prop

    <.div(^.cls := (if (scaleToWindow) s"${scalerTopStyle.className} window-width-scaler-top scaled" else s"${scalerTopStyle.className} window-scaler-top unscaled"),
      ^.attr("style") := scaledHeight.filter(_ => scaleToWindow).map(h => s"height: ${h}px;").getOrElse(""),
      <.div(^.cls := (if (scaleToWindow) s"${scalerStyle.className} window-width-scaler scaled" else s"${scalerStyle.className} window-scaler unscaled"),
        ^.attr("style") := (if (scaleToWindow) {
          s"transform: scale($scale); width: ${width}px; left: ${left}px; "
        } else {
          s"width: ${width}px; "
        }),
        content
      )
    )
  }

}
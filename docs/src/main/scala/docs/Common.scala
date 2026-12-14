package docs

import com.wbillingsley.veautiful.html.{<, Markup, SVG, VDomNode, ^}

import scala.scalajs.js
import scala.scalajs.js.annotation._

@js.native
@JSImport("highlight.js", JSImport.Default)
object HLJS extends js.Object:
  def highlight(code:String, d:js.Dictionary[String]):js.Dynamic = js.native
  def getLanguage(lang:String):js.Dynamic = js.native

/** A marked instance. (Since marked 8, code highlighting is an extension rather than an option to parse.) */
@js.native
@JSImport("marked", "Marked")
class Marked(extensions:js.Any*) extends js.Object:
  def parse(s:String):String = js.native
  def parseInline(s:String):String = js.native

@js.native
@JSImport("marked-highlight", "markedHighlight")
def markedHighlight(options:js.Dictionary[js.Any]):js.Any = js.native

val markdownParser = new Marked(markedHighlight(js.Dictionary(
  "highlight" -> { (code:String, lang:String) =>
    import scalajs.js.DynamicImplicits.truthValue
    val l = if HLJS.getLanguage(lang) then lang else "plaintext"
    HLJS.highlight(code, js.Dictionary("language" -> l)).value
  }
)))

given marked:Markup = Markup({ (s:String) => markdownParser.parse(s) })

val markedInline:Markup = Markup({ (s:String) => markdownParser.parseInline(s) })


/**
  * Common UI components to all the views
  */
object Common {

  def markdown(s:String):VDomNode = marked.div(s)
  
  /** The logo, as a data URL bundled by webpack from branding/ (see docs/webpack.config.js) */
  @js.native
  @JSImport("veautiful-branding/veautiful-logo-with-baseline.svg", JSImport.Namespace)
  private val logoUrl:String = js.native

  /** The logo image, placed in the coordinates of the logo's own viewBox (-14 0 412 404) */
  private def logoImage = SVG.image(
    ^.href := logoUrl,
    ^.attr("x") := -14, ^.attr("y") := 0, ^.attr("width") := 412, ^.attr("height") := 404
  )

  def logo(w:Int, h:Int) = <.svg(^.attr("viewBox") := "-14 0 412 404", ^.attr("width") := w, ^.attr("height") := h, ^.attr("style") := s"margin: ${h/8}px;",
    logoImage
  )

  /** The Doctacular logo, as a data URL bundled by webpack from branding/ (see docs/webpack.config.js) */
  @js.native
  @JSImport("veautiful-branding/doctacular-logo.svg", JSImport.Namespace)
  private val doctacularLogoUrl:String = js.native

  def doctacularLogo(w:Int, h:Int) = <.img(
    ^.src := doctacularLogoUrl, ^.alt := "Doctacular logo",
    ^.attr("width") := w, ^.attr("height") := h
  )

  def logoWithTitle(w:Int, h:Int) = <.svg(
    ^.attr("viewBox") := "-14 0 412 550", ^.attr("width") := w, ^.attr("height") := h, ^.attr("style") := s"margin: ${h/8}px;",
    logoImage,
    SVG.g(
      SVG.text(^.attr("x") := 192, ^.attr("y") := 396,
        ^.attr("style") :=
          """font-family: "Times New Roman", serif;
            |font-size: 96px;
            |dominant-baseline: text-before-edge;
            |text-anchor: middle;
            |fill: #004479d0;
            |text-transform: lowercase;
            |font-weight: 400;
            |font-style: italic;
            |""".stripMargin,
        "Veautiful"
      ),
      SVG.path(
        ^.attr("style") :=
          """stroke: #ff930080;
            |stroke-width: 7;
            |fill: transparent;
            |""".stripMargin, ^.attr("d") := "M 82 524 l 210 0"
        
      )
    )
  )

}

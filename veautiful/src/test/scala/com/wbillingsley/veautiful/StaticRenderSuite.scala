package com.wbillingsley.veautiful

import munit.FunSuite
import com.wbillingsley.veautiful.html.{<, ^, SVG, StaticRender, StaticRenderException, StyleSuite, Styling}
import com.wbillingsley.veautiful.html.{CustomElementChild, DElement, DHtmlComponent, PredefinedElementChild}
import org.scalajs.dom
import scala.scalajs.js

/** These run in plain Node.js, without even the stand-ins in FakeDom */
class StaticRenderSuite extends FunSuite {

  import StaticRender.{toHtml, toSvg}
  import PredefinedElementChild.InlineStyle

  class Counter(val n:Int) extends DHtmlComponent {
    def render = <.p(s"Count $n")
  }

  test("there is no document in the test environment") {
    assertEquals(js.typeOf(js.Dynamic.global.document), "undefined")
  }

  test("nested HTML, with attributes in the order given") {
    val bp = <.div(^.attr("z") := "1", ^.cls := "a", ^.attr("b") := 2,
      <.p("Hello ", <.b("World")), Seq(<.i("x"), <.i("y")), <.span()
    )
    assertEquals(toHtml(bp),
      """<div z="1" class="a" b="2"><p>Hello <b>World</b></p><i>x</i><i>y</i><span></span></div>""")
    assertEquals(toHtml(bp), toHtml(bp))
  }

  test("optional attributes are left out if they are None") {
    assertEquals(toHtml(<.a(^.attr("href") ?= Some("x"), ^.attr("title") ?= None)), """<a href="x"></a>""")
  }

  test("text and attributes are escaped") {
    assertEquals(toHtml(<.p(^.attr("title") := "\"a\" & <b>", "\"a\" & <b>")),
      """<p title="&quot;a&quot; &amp; &lt;b&gt;">"a" &amp; &lt;b&gt;</p>""")
  }

  test("void elements have no closing tag in HTML") {
    assertEquals(toHtml(<.div(<.br(), <.img(^.src := "a.png"), <.hr())), """<div><br><img src="a.png"><hr></div>""")
  }

  test("style and script are raw text in HTML, and can't be closed early") {
    assertEquals(toHtml(<.style("a > b { color: red; }")), "<style>a > b { color: red; }</style>")
    intercept[StaticRenderException](toHtml(<.style("</STYLE><p>")))
  }

  test("inline styles are merged with the style attribute") {
    assertEquals(
      toHtml(<.div(InlineStyle("color", "red"), ^.attr("id") := "x", ^.style := "margin: 0;", ^.minHeight := "5px")),
      """<div id="x" style="margin: 0; color: red; min-height: 5px"></div>""")
    assertEquals(toHtml(<.div(^.minHeight := "5px")), """<div style="min-height: 5px"></div>""")
  }

  test("listeners, keys, and reconcilers are left out") {
    assertEquals(
      toHtml(<.button(^.onClick --> fail("clicked"), ^.key := "k", ^.reconciler := reconcilers.Reconciler.default, "Go")),
      "<button>Go</button>")
  }

  test("common properties become attributes") {
    assertEquals(
      toHtml(<.input(^.prop("value") := "a\"b", ^.prop("checked") := true, ^.prop("disabled") := false, ^.prop("foo") := 1)),
      """<input value="a&quot;b" checked="">""")
    assertEquals(toHtml(<.textarea(^.prop("value") := "a<b")), "<textarea>a&lt;b</textarea>")
  }

  test("innerHTML is written as it is in HTML, but refused in an SVG file") {
    val bp = <.div(^.prop.innerHTML := "a<br>b")
    assertEquals(toHtml(bp), "<div>a<br>b</div>")
    intercept[StaticRenderException](toSvg(SVG.svg(SVG.foreignObject(bp))))
  }

  test("an SVG document has an xmlns on its root, and closes its empty elements") {
    val bp = SVG.svg(^.attr("viewBox") := "0 0 10 10", SVG.g(SVG.circle(^.attr("r") := 5)), SVG.text("A & B"))
    assertEquals(toSvg(bp),
      """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10"><g><circle r="5"/></g><text>A &amp; B</text></svg>""")
    assertEquals(toHtml(<.p(bp)),
      """<p><svg viewBox="0 0 10 10"><g><circle r="5"/></g><text>A &amp; B</text></svg></p>""")
  }

  test("xmlns isn't repeated if it is already set, and xlink is declared if it is used") {
    assertEquals(
      toSvg(SVG.svg(^.attr("xmlns") := "http://www.w3.org/2000/svg", SVG.use(^.attr("xlink:href") := "#a"))),
      """<svg xmlns="http://www.w3.org/2000/svg"><use xmlns:xlink="http://www.w3.org/1999/xlink" xlink:href="#a"/></svg>""")
  }

  test("HTML in a foreignObject has an xmlns on each outer element, and is valid XML") {
    assertEquals(toSvg(SVG.svg(SVG.foreignObject(<.div("a", <.br(), <.span()), <.p("b")))),
      """<svg xmlns="http://www.w3.org/2000/svg"><foreignObject>""" +
        """<div xmlns="http://www.w3.org/1999/xhtml">a<br/><span></span></div>""" +
        """<p xmlns="http://www.w3.org/1999/xhtml">b</p></foreignObject></svg>""")
  }

  test("an SVG document must start with an svg element") {
    val e = intercept[StaticRenderException](toSvg(SVG.g()))
    assert(e.getMessage.contains("<g>"), e.getMessage)
  }

  test("components and mutable elements fail, saying what and where they are") {
    val e = intercept[StaticRenderException](toHtml(<.div(<.p(Counter(1)))))
    assert(e.getMessage.contains("Counter"), e.getMessage)
    assert(e.getMessage.contains("div > p"), e.getMessage)

    val e2 = intercept[StaticRenderException](toHtml(<.div(<.mutable.p("a"))))
    assert(e2.getMessage.contains("DElement"), e2.getMessage)
  }

  test("onVNode can supply a blueprint or markup for a component") {
    val bp = <.div(Counter(1))
    assertEquals(toHtml(bp, { case c:Counter => Some(<.b(c.n.toString)); case _ => None }), "<div><b>1</b></div>")
    val asString:VNode[?] => Option[String] = _ => Some("<hr>")
    assertEquals(toHtml(bp, asString), "<div><hr></div>")
  }

  test("custom modifiers are applied") {
    object Custom extends CustomElementChild[dom.Element] {
      def applyTo[TT <: dom.Element](d:DElement[TT]) = d(^.attr("b") := "2", "text", <.i("child"))
    }
    assertEquals(toHtml(<.p(^.attr("a") := "1", Custom, ^.attr("c") := "3")),
      """<p a="1" b="2" c="3">text<i>child</i></p>""")
  }

  test("custom modifiers that need the DOM fail with a clear error") {
    object NeedsDom extends CustomElementChild[dom.Element] {
      def applyTo[TT <: dom.Element](d:DElement[TT]) = dom.document.createElement("p")
    }
    val e = intercept[StaticRenderException](toHtml(<.p(NeedsDom)))
    assert(e.getMessage.contains("NeedsDom"), e.getMessage)
  }

  test("dynamic elements are written with their current values") {
    val v = PushVariable("a")()
    val bp = <.dynamic.p(^.attr("title") <-- v.dynamic, for x <- v.dynamic yield <.b(x))
    assertEquals(toHtml(bp), """<p title="a"><b>a</b></p>""")
    v.value = "b"
    assertEquals(toHtml(<.div(bp)), """<div><p title="b"><b>b</b></p></div>""")
  }

  /** A suite with predictable class names */
  class TestSuite extends StyleSuite {
    private var count = 0
    override def randomName = { count += 1; s"style$count" }
  }

  test("collects the CSS of the stylings that are used, in the order they were registered") {
    given suite:StyleSuite = TestSuite()
    val first = Styling("color: red;").modifiedBy(" > b" -> "color: blue;").register()
    val unused = Styling("color: green;").register()
    val third = Styling("margin: 0;").withAtRules("@media print" -> "margin: 1px;").register()
    val bp = SVG.svg(^.cls := third, SVG.g(^.cls := (first, "other")))

    val css = StaticRender.css(bp, Seq(suite))
    assertEquals(css, suite.cssFor(Set(first.className, third.className)))
    assert(!css.contains("green"), css)
    assert(css.indexOf("color: red;") < css.indexOf("margin: 0;"), css)
    assert(css.contains("@media print"), css)

    val svg = toSvg(bp, Seq(suite))
    assert(svg.contains(s"""class="${third.className}"><style>"""), svg)
    assert(svg.contains(s".${first.className} &gt; b {"), svg)
    assertEquals(svg, toSvg(bp, Seq(suite)))
    assertEquals(toSvg(SVG.svg(), Seq(suite)), """<svg xmlns="http://www.w3.org/2000/svg"/>""")
  }

  test("a styling that is only on the outer svg element is included") {
    given suite:StyleSuite = TestSuite()
    val s = Styling("color: red;").register()
    assertEquals(toSvg(SVG.svg(^.cls := s), Seq(suite)),
      s"""<svg xmlns="http://www.w3.org/2000/svg" class="${s.className}"><style>${suite.cssFor(Set(s.className))}</style></svg>""")
  }

  test("the CSS of a whole suite includes its global rules") {
    val suite = StyleSuite()
    suite.addGlobalRules("body { margin: 0; }")
    val s = Styling("color: red;")(using suite).register()
    assert(suite.css.contains("body { margin: 0; }"))
    assert(suite.css.contains(s".${s.className} {"))
  }

}

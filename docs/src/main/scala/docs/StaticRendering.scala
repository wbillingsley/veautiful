package docs

import com.wbillingsley.veautiful.html.<

def staticRendering = <.div(
  Common.markdown(
    """# Rendering to text
      |
      |`StaticRender` writes a blueprint out as HTML or SVG text, for instance to save a diagram as an image file or to
      |put it into a generated document. It doesn't need a browser, so it also works in Node.js.
      |
      |Write the diagram as a function that returns a blueprint. A component in your site can hold any state and call the
      |same function.
      |
      |```scala
      |import com.wbillingsley.veautiful.html.{<, ^, SVG, StaticRender, StyleSuite, Styling}
      |
      |given diagramStyles:StyleSuite = StyleSuite()
      |val diagramStyle = Styling("font-family: sans-serif;").modifiedBy(
      |  " circle" -> "fill: aliceblue; stroke: steelblue;"
      |).register()
      |
      |def diagram(label:String) = SVG.svg(^.cls := diagramStyle, ^.attr("viewBox") := "0 0 100 100",
      |  SVG.circle(^.attr("cx") := 50, ^.attr("cy") := 50, ^.attr("r") := 40),
      |  SVG.text(^.attr("x") := 50, ^.attr("y") := 50, label)
      |)
      |
      |// The text of a standalone .svg file, including the styles it uses
      |val svgFile = StaticRender.toSvg(diagram("Hello"), styles = Seq(diagramStyles))
      |
      |// To go inside an HTML document
      |val html = StaticRender.toHtml(<.figure(diagram("Hello")))
      |```
      |
      |Use `toSvg` for files and `toHtml` for anything going into an HTML page. SVG files are XML, which has slightly
      |different rules.
      |
      |## Styles
      |
      |`toSvg` includes the `Styling`s that are used on elements *inside* the blueprint, if you pass it their suites.
      |It can't know about styles that the diagram would inherit from the page around it. So, if you want to render a
      |diagram to text, put its `Styling` on an element in the diagram, such as the `svg`, as above.
      |
      |For HTML, `StaticRender.css(blueprint, suites)` gives you the same CSS to put in the document's `head`. Neither
      |includes the suites' global rules. `myStyleSuite.css` gives you the whole stylesheet, with its global rules.
      |
      |Class names are random, so they differ each time your program runs. If you need the same text from every run, for
      |example because you keep the files in git, override `randomName` in your suite:
      |
      |```scala
      |given diagramStyles:StyleSuite = new StyleSuite {
      |  private var count = 0
      |  override def randomName = { count += 1; s"diagram-$count" }
      |}
      |```
      |
      |## What can be rendered
      |
      |- Elements, text, attributes, inline styles, and custom modifiers that don't need the DOM are written out.
      |- Event listeners and keys are left out.
      |- Of the properties, only `value`, `checked`, `selected`, `disabled`, and `innerHTML` are written. `value` is left
      |  out on a `select`: set `selected` on its option instead. `innerHTML` can't be used with `toSvg`.
      |- Dynamic elements (`<.dynamic`) are written with their current values.
      |- Components, `<.mutable` elements, markup nodes, and other `VNode`s throw a `StaticRenderException`, which says
      |  what was found and where.
      |
      |If you need to include a component, pass a function that says what to write for it. It can return a blueprint, or a
      |string of markup that will be written as it is:
      |
      |```scala
      |StaticRender.toHtml(page, onVNode = {
      |  case d:DiagramComponent => Some(diagram(d.label))
      |  case _ => None
      |})
      |```
      |""".stripMargin
  )
)

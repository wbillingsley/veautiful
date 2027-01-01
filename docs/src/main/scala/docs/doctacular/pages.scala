package docs.doctacular

import com.wbillingsley.veautiful.html._
import org.scalajs.dom

import docs.Common._

val pages = <.div(
  markdown(
    s"""# Pages
      | 
      |A page in a Doctacular site is made up of Veautiful `VHtmlContent`.
      |
      |For instance we can define a page simply as
      |
      |```scala
      |import com.wbillingsley.veautiful.html.*
      |import HTML.*
      |
      |def myPage = div(
      |  h1("My page"),
      |  p("Here is some content")
      |)
      |```
      |
      |We could then add that to a table of contents
      |
      |```scala
      |site.toc = site.Toc(
      |  "Home" -> site.HomeRoute, 
      |
      |  // "My page" is the text to put in the table of contents navigation
      |  // "my-page" is the string we want to appear in the page's URL route
      |  "My page" -> site.addPage("my-page", myPage)
      |)
      |```
      |
      |## Markdown
      |
      |Commonly, we'll want to use some markdown in the page. 
      |
      |There are many ways to install a markdown parser into your site. For example, larger sites might import one from npm using
      |Vite or Webpack. For a tiny site, e.g. a presentation, the simplest is a script tag in the HTML page. Put it before your
      |own script, so that the parser is there by the time your code runs:
      |
      |```html
      |<script src="https://cdnjs.cloudflare.com/ajax/libs/marked/4.2.5/marked.min.js"></script>
      |<script src="myapp.main.js"></script>
      |```
      |
      |Then tell Veautiful how to call it:
      |
      |```scala
      |import com.wbillingsley.veautiful.html.*
      |import com.wbillingsley.veautiful.doctacular.*
      |import scala.scalajs.js
      |
      |val site = Site()
      |
      |given marked:Markup = Markup { (s:String) => js.Dynamic.global.marked.parse(s).asInstanceOf[String] }
      |```
      |
      |This puts the `Markup` component into a named given parameter.
      |
      |Essentially:
      |
      |* So long as it's in the package, or imported, methods that look for a given Markup component (e.g. `DeckBuilder.markdownSlide`) will just work
      |* Because it's named, we can call `marked.div(string)` to insert parsed Markdown anywhere else we want, e.g. in the middle of a page.
      |
      |### Interspersing Markdown with interactive content
      |
      |In pages, I tend to recommend having the outer element be just a `VHtmlContent` `div`, because that
      |makes it easier later to add interactive components (as we can intersperse markdown and Veautiful elements under the div).
      |
      |e.g.
      |
      |```scala
      |import com.wbillingsley.veautiful.html.*
      |import HTML.*
      |
      |def myPage = div(
      |  marked.div(
      |    "# Marked.js content!"
      |  ),
      |  someWidget,
      |  marked.div(
      |    "More *markdown* content!"
      |  )
      |)
      |```
      |
      |""".stripMargin)
)
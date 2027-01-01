package docs.doctacular

import com.wbillingsley.veautiful.html._
import org.scalajs.dom

import docs.Common._

val challenges = <.div(
  markdown(
    s"""# Challenges
      |
      |`Challenges` are full-screen landscape tutorials that are divided into levels and stages.
      |
      |To understand them, perhaps first take a look at a couple of examples:
      |
      |* [Turtle Graphics from Thinking About Programming](https://theintelligentbook.com/thinkingaboutprogramming/#/challenges/turtleGraphics/0/0)
      |* [Git locally from Supercollaborative](https://theintelligentbook.com/supercollaborative/#/challenges/gitLocalTutorial/0/0)
      |
      |### Fixed or responsive
      |
      |By default, a challenge has fixed dimensions (1920 x 1080). Like a slide deck, it is scaled to fit the window. You can lay out an activity
      |knowing exactly how much space there is, and nothing will go off the screen on a different monitor.
      |
      |The dimensions are for the whole challenge. The navigation takes 240px on the left and the header takes 50px at the top, so by default each
      |stage has 1680 x 1030 to work with. (If there is something in the top right box, that only takes space from the header.)
      |
      |For books and other reading, you might prefer a responsive challenge. Text stays at its normal size and wraps to fit the window. If a
      |stage is long, the page scrolls, while the title and navigation stay in place. In a narrow window, the levels go below the content.
      |
      |```scala
      |site.addChallenge("my-activity", myActivity)
      |site.addChallenge("my-activity", myActivity, Challenge.Sizing.Fixed(1280, 720))
      |site.addChallenge("my-book", myBook, Challenge.Sizing.Responsive)
      |```
      |
      |Scaling to the window cancels out the browser's zoom, so the header of a fixed challenge includes a button (⛶) to exit full screen, which
      |turns the scaling off. The challenge is then an ordinary page that can be zoomed and scrolled. The choice is kept as the user moves between
      |stages. If you write your own header, include `Challenge.scalingToggle(c)` in it. Responsive challenges don't need the button, as the
      |browser's zoom already works.
      |
      |### Levels
      |
      |Challenges are divided into levels, that are then divided into stages. This is the internal definition of the Level class:
      |
      |```scala
      |/** A Level has a name and a sequence of Stages */
      |case class Level(name:String)(val stages:Seq[Stage])
      |```
      |
      |As you can see, a Level is simply a named sequence of stages. Levels are equal if they have the same name, so it doesn't matter
      |whether you define your challenge in a `val` or a `def`: its stages are kept as the user moves around within a level.
      |
      |### Stages
      |
      |Stages implement the `Stage` trait. These are `DHtmlComponent`s (i.e. [stateful components](${docs.site.router.path(docs.site.PageRoute("stateful-components"))})) that also have:
      |
      |* `kind:String`, which changes the icon that is shown for the stage
      |* `completion:Completion`, which is `Open`, `Incomplete`, or `Complete`. Completed stages have a tick as their icon
      |
      |Typically, a site will declare some set of stage classes. e.g.
      |
      |```scala
      |  class MarkdownStage(content:String) extends Challenge.Stage:
      |    val kind = "text"
      |    def completion = Challenge.Open
      |    override def render = <.div(marked.div(content))
      |```
      |
      |If there's something for the user to do, `completion` needs to change when they've done it. In that case, return a `DynamicValue`, such as from
      |a state variable. The challenge listens to it, so the tick appears in the navigation straight away:
      |
      |```scala
      |  class ButtonStage extends Challenge.Stage:
      |    val kind = "exercise"
      |
      |    private val progress = stateVariable[Challenge.Completion](Challenge.Incomplete)
      |    def completion = progress.dynamic
      |
      |    override def render = <.div(
      |      <.button("Click me", ^.onClick --> { progress.value = Challenge.Complete(mark = Some(1), medal = None) })
      |    )
      |```
      |
      |There are some exercises that do this in the [example challenge](#/challenges/challenges/1/1).
      |
      |#### Saving progress
      |
      |A state variable is forgotten when the page is reloaded. Where to keep the user's progress is up to your site, as the challenge only needs a
      |`DynamicValue`. For example, this keeps whether a stage is complete in the browser's local storage:
      |
      |```scala
      |  def savedCompletion(id:String)(onChange: => Unit) =
      |    val done = Challenge.Complete(mark = Some(1), medal = None)
      |    val initial = if dom.window.localStorage.getItem(id) == "complete" then done else Challenge.Incomplete
      |
      |    PushVariable[Challenge.Completion](initial) { c =>
      |      dom.window.localStorage.setItem(id, if c == done then "complete" else "incomplete")
      |      onChange
      |    }
      |```
      |
      |In the stage, it takes the place of the state variable. `requestUpdate()` re-renders the stage, as a state variable would:
      |
      |```scala
      |    private val progress = savedCompletion("button-stage")(requestUpdate())
      |```
      |
      |To sync with a server or a learning management system, send the change there instead. If the saved progress arrives after the page has
      |loaded, set the variable when it does, and the navigation will update.
      |
      |Later, I'll provide a set of these, but at the moment, sites are still settling on what seems to work best in terms of layout.
      |
      |A challenge can then be built as a sequence of levels:
      |
      |```scala
      |def myChallenge = Seq(
      |  Level("Intro")(Seq(
      |    YouTubeStage(someVideo),
      |    MarkdownStage(someContent),
      |    ExerciseStage(someExercise)
      |  )),
      |  Level("Summary")(Seq(
      |    MarkdownStage(someContent),
      |    ExerciseStage(someExercise)
      |  ))
      |)
      |```
      |
      |They can then be added to a site
      |
      |```scala
      |import site.given
      |
      |site.toc = site.Toc(
      |  // Preceeding routes
      |
      |  "My challenge" -> site.addChallenge("my-challenge", myChallenge)
      |)
      |```
      |
      |The challenge isn't built until the user first visits it, and is then kept. It's best to define it using `def` (or `lazy val`), as above.
      |Scala builds all the `val`s in an object together, so if it were a `val`, using anything else in the same object would build it too.
      |
      |### Matching your site
      |
      |Challenges take their colours and fonts from the site. These settings affect both pages and challenges:
      |
      |```scala
      |// Colours for the sidebar, and for a challenge's navigation and header
      |site.pageLayout.themeStyle.addRules("--site-nav-background: aliceblue; --site-nav-border: none;")
      |
      |// Headings and other content, including a challenge's title
      |site.pageLayout.contentStyle.addRules(" h1" -> "font-family: 'Times New Roman', serif; color: #004479;")
      |```
      |
      |To make challenges different from the rest of the site, set any of these variables:
      |
      |```scala
      |Challenge.defaultTheme.addRules(
      |  "--challenge-header-background: #444;" +
      |  "--challenge-header-color: white;" +
      |  "--challenge-nav-background: white;" +
      |  "--challenge-nav-border: 1px solid lightgrey;" +
      |  "--challenge-active-background: #eee;" +
      |  "--challenge-accent: purple;" +
      |  "--challenge-stage-active-color: purple;" +
      |  "--challenge-stage-complete-color: green;" +
      |  "--challenge-stage-background: white;" +
      |  "--challenge-divider: 1px solid lightgrey;"
      |)
      |
      |// The title is an h1, so its colour comes from the site's headings unless you change it here
      |Challenge.defaultTheme.addRules(" .challenge-header .challenge-name" -> "color: white; font-family: sans-serif;")
      |```
      |
      |### Changing the icons
      |
      |The icons are set in the CSS, as Unicode characters or simple shapes, so sites don't need to download an icon font. To change one, add a rule to
      |`Challenge.defaultTheme`, using the same selector as the original:
      |
      |```scala
      |Challenge.defaultTheme.addRules(
      |  // The full screen button. It also has the class `scaled` or `unscaled`, if you want a different icon for each
      |  " .challenge-header .scaling-toggle::before" -> "content: '⤢';",
      |
      |  // Video stages
      |  " .stage-progress .stage-icon.video-stage::before" -> "content: '►'; background: none; clip-path: none;",
      |
      |  // Your own kinds of stage. If a stage's `kind` is "exercise", its icon has the class `exercise-stage`
      |  " .stage-progress .stage-icon.default-stage.exercise-stage::before" -> "content: '✎'; background: none; clip-path: none;"
      |)
      |```
      |
      |The home icon is `" .challenge-header .home-icon::before"`. The circle and triangle for stages are shapes drawn in the CSS, so that they
      |are the same size in every font. That is why the rules above turn off the `background` and `clip-path` to show a character instead. Icons are
      |drawn in the link's text colour, so to change it, set `color` on `.stage-link`.
      |
      |The tick for completed stages is `" .stage-progress .stage-links .stage-link.complete .stage-icon::before"`.
      |
      |### What shows in the DOM
      |
      |At any time, one `Level` (including all its `Stages`) is loaded into the DOM, with only the current Stage made visible. This helps to ensure that
      |clicking `Next` and `Back` doesn't causes too many video or resource re-loads.
      |
      |""".stripMargin),
)
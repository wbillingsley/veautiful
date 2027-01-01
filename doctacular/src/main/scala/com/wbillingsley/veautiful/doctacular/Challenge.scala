package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.{DynamicSource, DynamicValue, Morphing}
import com.wbillingsley.veautiful.html.{<, DElement, SVG, Styling, DHtmlModifier, DHtmlComponent, DDomContent, ^, CustomElementChild, VHtmlElement}
import com.wbillingsley.veautiful.templates.{Sequencer, WindowScaler, templateStyleSuite}
import Sequencer.LayoutFunc

object Challenge {

  val challengeHeaderHeight = "50px"
  val challengeNavWidth = "240px"

  // Colours default to the site's (see PageLayout.themeStyle), or to the same colours as a site if there isn't one.
  // Each can be changed just for challenges by setting its variable, e.g.
  // Challenge.defaultTheme.addRules("--challenge-nav-background: white;")
  val challengeNavBackground = "var(--challenge-nav-background, var(--site-nav-background, #f9f9ff))"
  val challengeNavBorder = "var(--challenge-nav-border, var(--site-nav-border, 1px solid rgba(0,0,0,0.7)))"
  val challengeHeaderBackground = s"var(--challenge-header-background, $challengeNavBackground)"
  val challengeHeaderColour = "var(--challenge-header-color, inherit)"
  val challengeActiveBackground = "var(--challenge-active-background, var(--site-nav-active-background, #ffffff80))"
  val challengeAccent = "var(--challenge-accent, var(--site-nav-accent, orange))"

  /** Between levels, and between the buttons in the header. Translucent grey, so it shows on light and dark colours. */
  val challengeDivider = "var(--challenge-divider, 1px solid rgba(128,128,128,0.35))"

  private val iconHover = "opacity: 0.65;"

  /**
    * The styling for challenges. Navigation is all on the left, so that it is still on screen when the challenge is wider than
    * the window (because the user has zoomed in). The previous and next buttons follow the list of levels. If the list is
    * too long to fit, it scrolls, so the buttons are always shown.
    *
    * This includes the icons, which are in `::before` rules. To change it, call
    * `addRules` with the same selector as the rule here, as rules added to a selector come after the existing ones.
    */
  val defaultTheme:Styling = Styling(
    s"""display: grid;
      |grid-template-areas: var(--challenge-areas, "header header top-right" "nav stage stage");
      |grid-template-columns: var(--challenge-columns, $challengeNavWidth minmax(0, 1fr) auto);
      |grid-template-rows: $challengeHeaderHeight var(--challenge-rows, minmax(0, 1fr));
      |height: var(--challenge-height, 100%);
      |""".stripMargin).modifiedBy(
    " .challenge-header" ->
      s"""grid-area: header;
        |position: relative;
        |border-bottom: $challengeNavBorder;
        |background: $challengeHeaderBackground;
        |color: $challengeHeaderColour;""".stripMargin,
    // A line above the navigation, for the dividers between the buttons to meet. If the header has a border, this is drawn
    // on top of it, so there aren't two lines.
    " .challenge-header::after" ->
      s"""content: "";
        |position: absolute;
        |left: 0;
        |bottom: -1px;
        |width: var(--challenge-header-line-width, $challengeNavWidth);
        |border-bottom: $challengeDivider;""".stripMargin,
    " .challenge-header .home-link" ->
      s"""width: 60px;
        |border-right: $challengeDivider;
        |float: left;
        |margin-right: 25px;
        |line-height: 50px;
        |color: inherit;
        |font-size: 26px;
        |text-align: center;""".stripMargin,
    " .challenge-header .home-icon::before" -> """content: "⌂";""",
    " .challenge-header .scaling-toggle" ->
      s"""float: left;
        |width: 60px;
        |height: 50px;
        |margin: 0 25px 0 0;
        |padding: 0;
        |border: none;
        |border-right: $challengeDivider;
        |background: transparent;
        |color: inherit;
        |font-size: 26px;
        |line-height: 50px;
        |text-align: center;
        |cursor: pointer;""".stripMargin,
    // Sits flush against the home link, taking up its right margin
    " .challenge-header .home-link + .scaling-toggle" -> "margin-left: -25px;",
    // All the icon buttons fade slightly on hover. (This is on the icon, so that the dividers don't fade with it.)
    " .challenge-header .home-link:hover" -> "text-decoration: none;",
    " .challenge-header .home-link:hover > *" -> iconHover,
    " .challenge-header .scaling-toggle:hover::before" -> iconHover,
    " .stage-progress .stage-link:hover .stage-icon" -> iconHover,
    " .challenge-header .scaling-toggle:focus:not(:focus-visible)" -> "outline: none;",
    " .challenge-header .scaling-toggle:focus-visible" -> "outline: 2px solid currentColor; outline-offset: -5px;",
    " .challenge-header .scaling-toggle::before" -> """content: "⛶";""",
    " .challenge-header .challenge-name" ->
      // Lines up with the text in a textColumn. It is an h1, so its font and colour come from the site's headings.
      s"""position: absolute;
        |left: var(--challenge-title-left, calc($challengeNavWidth + 50px));
        |right: 10px;
        |margin: 0;
        |overflow: hidden;
        |white-space: nowrap;
        |text-overflow: ellipsis;
        |font-size: 26px;
        |line-height: $challengeHeaderHeight;""".stripMargin,
    " .challenge" -> "grid-area: stage; background: var(--challenge-stage-background, white);",
    " .countdown-box" ->
      s"""border-bottom: $challengeNavBorder;
       |grid-area: top-right;
       |color: $challengeHeaderColour;
       |background: $challengeHeaderBackground;""".stripMargin,
    " .challenge-nav" ->
      s"""grid-area: nav;
        |display: flex;
        |flex-direction: column;
        |border-right: $challengeNavBorder;
        |background: $challengeNavBackground;""".stripMargin,
    " .stage-progress " -> "overflow-y: auto;",
    " .stage-progress .progress-level" -> s"padding: 10px; border-bottom: $challengeDivider;",
    " .stage-progress .progress-level.level-active" ->
      s"padding-right: 7px; border-right: 3px solid $challengeAccent; background: $challengeActiveBackground;",
    " .stage-progress .stage-links" -> "display: flex; flex-wrap: wrap; gap: 6px; margin-top: 6px;",
    // The built-in shapes are drawn in CSS, in the link's colour, because the size and position of characters such as
    // ● and ▶ varies between fonts. To use a character instead, set its `content`, `background: none`, and `clip-path: none`
    " .stage-progress .stage-icon::before" ->
      """content: "";
        |display: flex;
        |align-items: center;
        |justify-content: center;
        |width: 24px;
        |height: 24px;
        |font-size: 24px;
        |background: currentColor;""".stripMargin,
    " .stage-progress .stage-icon.default-stage::before" -> "clip-path: circle(43%);",
    // An equilateral triangle, with equal space to its left and right
    " .stage-progress .stage-icon.video-stage::before" -> "clip-path: polygon(11% 5%, 89% 50%, 11% 95%);",
    " .stage-progress .progress-level.level-active a.stage-link.stage-active" ->
      // Darker than the accent, as a small orange icon is hard to see on a light background
      "color: var(--challenge-stage-active-color, #d97000);",
    // A completed stage's icon is a tick. (This has more classes than the other icon rules need, so that it is used even if a
    // site has set its own icon for that kind of stage.)
    " .stage-progress .progress-level .stage-link.complete" -> "color: var(--challenge-stage-complete-color, #2a7a3b);",
    " .stage-progress .stage-links .stage-link.complete .stage-icon::before" ->
      """content: "✓"; font-weight: bold; background: none; clip-path: none;""",
    " .stage-progress .progress-level .stage-link" -> "font-size: 14px; line-height: 1; text-decoration: none; color: inherit;",
    " .page-controls" -> "flex: none; padding: 10px;"
  ).named("challenge-theme").register()

  /**
    * Put around a challenge that has `Sizing.Responsive`. The challenge is an ordinary page that scrolls (so the usual
    * keys work), with the header and navigation staying in place. In a narrow window (or if the user has zoomed in a long
    * way), nothing stays in place, and the navigation goes below the stage.
    *
    * At-rules can't have modifiers, so what differs in a narrow window is set using CSS variables.
    */
  val responsiveTheme:Styling = Styling(
    s"""--challenge-height: auto;
      |--challenge-rows: auto;
      |--challenge-sticky: sticky;
      |--challenge-header-position: sticky;
      |--challenge-nav-height: calc(100vh - $challengeHeaderHeight);
      |--challenge-controls-order: 0;
      |--challenge-gutter: 50px;
      |--challenge-split: minmax(0, 1fr) minmax(0, 1fr);
      |""".stripMargin).modifiedBy(
    // Only the active stage takes up space. The others stay in the DOM, but mustn't make the page longer.
    " .v-sequencer-slide.active" -> "position: relative; height: auto;",
    " .v-sequencer-slide.inactive" -> "height: 0; overflow: hidden;",
    " .challenge-wrapper" -> "min-height: 100vh;",
    // An element can only stick within its grid area, so these cover every row
    " .challenge-wrapper .challenge-header" -> s"grid-row: 1 / -1; $stickyTop",
    " .challenge-wrapper .countdown-box" -> s"grid-row: 1 / -1; $stickyTop",
    " .challenge-wrapper .challenge-nav" ->
      s"position: var(--challenge-sticky); top: $challengeHeaderHeight; align-self: start; height: var(--challenge-nav-height);",
    " .challenge-wrapper .page-controls" -> "order: var(--challenge-controls-order);",
    " .challenge-wrapper .text-column" -> "margin: 50px var(--challenge-gutter);",
    " .challenge-wrapper .split2" -> "grid-template-columns: var(--challenge-split);"
  ).withAtRules(
    "@media (max-width: 800px)" ->
      """--challenge-areas: "header top-right" "stage stage" "nav nav";
        |--challenge-columns: minmax(0, 1fr) auto;
        |--challenge-rows: auto auto;
        |--challenge-sticky: static;
        |--challenge-header-position: relative;
        |--challenge-nav-height: auto;
        |--challenge-controls-order: -1;
        |--challenge-title-left: 85px;
        |--challenge-header-line-width: 100%;
        |--challenge-gutter: 20px;
        |--challenge-split: minmax(0, 1fr);""".stripMargin
  ).named("challenge-responsive-theme").register()

  // Tells the browser that the header covers the top of the page, so that Page Down doesn't skip the lines beneath it
  templateStyleSuite.addGlobalRules(
    s"""@media (min-width: 801px) {
       |  html:has(.${responsiveTheme.className}) { scroll-padding-top: $challengeHeaderHeight; }
       |}""".stripMargin)

  private def stickyTop =
    s"position: var(--challenge-header-position); top: 0; z-index: 1; align-self: start; height: $challengeHeaderHeight; box-sizing: border-box;"

  def hgutter = <.div(^.cls := "row hgutter")

  def card(s:String)(ac: DHtmlModifier *) = <.div(^.cls := "card",
    <.div(^.cls := "card-body",
      <.div(^.cls := "card-title", <.h4(s)),
      <.div(ac:_*)
    )
  )

  def card(ac: DHtmlModifier *) = <.div(^.cls := "card",
    <.div(^.cls := "card-body",
      <.div(ac:_*)
    )
  )

  def cardText(ac: DHtmlModifier *) = <.div(^.cls := "card-text", <.div(ac:_*))

  val textColumnStyling = Styling("margin-top: 50px; margin-left: 50px; margin-right: 50px;").named("challenge-text-column").register()
  def textColumn(ac: DHtmlModifier *) = <.div(^.cls := s"text-column ${textColumnStyling.className}", <.div(ac:_*))

  def textAndEx(left: DHtmlModifier *)(right: DHtmlModifier *) = {
    split(textColumn(left:_*))(right:_*)
  }

  val split2Styling = Styling("display: grid; grid-template-columns: 1fr 1fr;").named("challenge-split").register()
  def split(l:DHtmlModifier*)(r:DHtmlModifier*) = <.div(^.cls := s"split2 ${split2Styling.className}",
    <.div(l:_*),
    <.div(r:_*)
  )


  /** How a challenge is sized */
  enum Sizing {
    /**
      * Stages always have the same dimensions, and are scaled to fit the window. Whatever the size of the user's screen,
      * they see exactly what was designed. Suits class activities and interactive exercises.
      *
      * The width and height are for the whole challenge. The navigation takes 240px of the width and the header 50px of
      * the height, so by default a stage has 1680 x 1030.
      */
    case Fixed(width:Int = 1920, height:Int = 1080)

    /** Text keeps its normal size, and flows to fit the window. If a stage is long, the page scrolls. Suits books and reading. */
    case Responsive
  }

  /** A Stage within a Level */
  trait Stage extends DHtmlComponent {

    /**
      * Stages can be marked complete or partially complete. This is used, for instance, in Circuits Up! to visualise progress.
      *
      * Where this is kept is up to the stage. If it can change, return a `DynamicValue`, and the challenge will update its
      * navigation whenever the value changes. That could come from a state variable (`myStateVariable.dynamic`), or from
      * something that saves the user's progress. If it is just a `Completion`, a change only shows when the challenge next
      * renders.
      */
    def completion:Completion | DynamicValue[Completion]

    /** The "kind" of Stage changes the icon shown for it. */
    def kind:String

  }

  /**
    * A Level has a name and a sequence of Stages.
    *
    * Levels are equal if they have the same name. Stages are components, so two of them usually aren't equal even if
    * they have the same content. If they counted, a level that was defined in a `def` would never equal itself.
    */
  case class Level(name:String)(val stages:Seq[Stage])

  sealed trait Completion {
    def cssClass:String
  }
  case object Open extends Completion {
    val cssClass = "open"
  }
  case object Incomplete extends Completion {
    val cssClass = "incomplete"
  }
  case class Complete(mark:Option[Double], medal:Option[String]) extends Completion {
    def cssClass = "complete " + medal.getOrElse("")
  }

  /** A stage's completion at the moment */
  def currentCompletion(s:Stage):Completion = s.completion match {
    case c:Completion => c
    case d:DynamicValue[Completion] @unchecked => d.immediateValue
  }

  type HomePath = (Challenge) => String
  type LevelPath = (Challenge, Int) => String
  type StagePath = (Challenge, Int, Int) => String

  def defaultHomeIcon = <.span(^.cls := "home-icon")

  /**
    * Whether the user has asked for challenges to be scaled to the window (or not). None if they haven't said.
    * This is kept here, rather than in the Challenge, so that the user's choice also applies to other challenges, and
    * lasts if they leave a challenge and come back.
    */
  private var userScaleToWindow:Option[Boolean] = None

  /**
    * A button that lets the user turn off scaling the challenge to the window. While a challenge is scaled, the
    * browser's zoom has no visible effect (the challenge just shrinks to fit again), so users who need to magnify
    * the page need a way to turn it off.
    *
    * It is included in the default header. If you write your own header, include it there. It is best kept near the
    * top left, so it is still on screen when the challenge is larger than the window.
    *
    * It is None for responsive challenges, as they aren't scaled and the browser's zoom already works.
    */
  def scalingToggle(c:Challenge) = Option.when(c.sizing != Sizing.Responsive) {
    <.button(^.cls := (if c.isScaledToWindow then "scaling-toggle scaled" else "scaling-toggle unscaled"),
      ^.attr("type") := "button",
      ^.attr("aria-label") := (if c.isScaledToWindow then "Exit full screen" else "Full screen"),
      ^.attr("title") := (
        if c.isScaledToWindow then "Exit full screen, so you can zoom in and scroll"
        else "Full screen (fit to the window)"
      ),
      ^.onClick --> c.toggleScaleToWindow()
    )
  }

  def defaultHeader(homePath:HomePath, homeIcon: => DDomContent = defaultHomeIcon) = { (c:Challenge) =>
    <.div(
      <.a(^.cls := "home-link", ^.href := homePath(c), ^.attr("aria-label") := "Home", homeIcon),
      scalingToggle(c),
      <.h1(^.cls := "challenge-name", c.levels(c.level).name)
    )
  }

  def defaultTopRight() = { (c:Challenge) => <.div() }

  /**
    * The icon for a kind of stage. The icon itself is set in `defaultTheme`, in a `::before` rule, so sites
    * can change it or give their own kinds of stage an icon. A stage of kind "text" has the class `text-stage`, etc.
    */
  def stageIcon(kind:String) =
    <.span(^.cls := (if kind == "video" then "stage-icon video-stage" else s"stage-icon default-stage $kind-stage"))

  def progressTile(level:Level, i:Int, levelPath: LevelPath, stagePath: StagePath) = { (c:Challenge) =>

    def levelActive = c.level == i

    def stageActive(j:Int) = c.level == i && c.stage == j

    <.div(^.cls := (if (levelActive) "progress-level level-active" else "progress-level"),
      <.div(^.cls := "level-name",
        <.a(^.href := levelPath(c, i), level.name)
      ),
      <.div(^.cls := "stage-links",
        for {
          (s, j) <- level.stages.zipWithIndex
        } yield {
          val completion = currentCompletion(s)
          val completed = completion match {
            case Complete(_, _) => ", completed"
            case _ => ""
          }
          val label = s"${level.name}: stage ${j + 1} (${s.kind}$completed)"
          <.a(^.cls := s"stage-link ${if (stageActive(j)) "stage-active" else ""} ${completion.cssClass}",
            ^.href := stagePath(c, i, j),
            ^.attr("title") := label, ^.attr("aria-label") := label,
            ^.attr("aria-current") := (if stageActive(j) then "page" else "false"),
            stageIcon(s.kind)
          )
        }
      )
    )
  }

  def defaultProgressBlock(levels:Seq[Challenge.Level], levelPath: LevelPath, stagePath: StagePath) = { (c:Challenge) =>
    <.div(^.cls := "progress-block",
      for {
        (l, i) <- levels.zipWithIndex
      } yield progressTile(l, i, levelPath, stagePath)(c)
    )
  }

  def defaultPageControls(levels:Seq[Challenge.Level], levelPath: LevelPath, stagePath: StagePath) = { (c:Challenge) =>
    <.div(^.cls := "btn-group",
      for { (l, s) <- c.previous } yield <.a(^.cls := "btn btn-outline-secondary",
        ^.href := stagePath(c, l, s), s"Previous"
      ),
      for { (l, s) <- c.next } yield <.a(^.cls := "btn btn-outline-secondary",
        ^.href := stagePath(c, l, s), s"Next"
      )
    )
  }

  def apply(levels: Seq[Challenge.Level], homePath: HomePath, levelPath: LevelPath, stagePath: StagePath, homeIcon: => DDomContent = defaultHomeIcon, scaleToWindow:Boolean = true, sizing:Sizing = Sizing.Fixed()) = {
    new Challenge(levels,
      defaultHeader(homePath, homeIcon),
      defaultTopRight(),
      defaultProgressBlock(levels, levelPath, stagePath),
      defaultPageControls(levels, levelPath, stagePath),
      scaleToWindow,
      sizing
    )
  }
}


/**
  * A self-paced interactive tutorial. By default, it is laid out in a fixed resolution (that then auto-scales to fit in
  * the screen), but it can also be responsive. See [[Challenge.Sizing]].
  * 
  * It is divided into `Level`s that have a title and are themselves divided into `Stage`s. 
  * 
  * The Levels of one Stage are held in the DOM at any time. This hopefully makes a good trade-off between wanting 
  * movement back and forth between stages not to cause re-loads of slow-to-load items (e.g. videos), but not keeping
  * the entire tree loaded into the DOM at once.
  * 
  * If the size is fixed, the user can turn the scaling off, using the button in the default header, so that they can use the browser's zoom.
  * `scaleToWindow` sets whether it is scaled if the user hasn't chosen.
  */
class Challenge(val levels: Seq[Challenge.Level],
                val header: (Challenge) => DDomContent,
                val tr: (Challenge) => DDomContent,
                val progressBlock: (Challenge) => DDomContent,
                val pageControls: (Challenge) => DDomContent,
                scaleToWindow:Boolean = true,
                val sizing:Challenge.Sizing = Challenge.Sizing.Fixed()
               ) extends DHtmlComponent {

  var level:Int = 0
  var stage:Int = 0

  private var attached = false

  private val completionListener:DynamicSource.ClearListener = _ => if attached then requestUpdate()

  private def dynamicCompletions:Seq[DynamicValue[Challenge.Completion]] =
    for l <- levels; s <- l.stages; d <- s.completion match {
      case _:Challenge.Completion => None
      case d:DynamicValue[Challenge.Completion] @unchecked => Some(d)
    } yield d

  /** Dynamic values only notify a listener once, so this is called each time the challenge renders */
  private def listenToCompletion():Unit = dynamicCompletions.foreach(_.subscribe(completionListener))

  override def animationUpdate(now:Double, dt:Double):Unit = if attached then super.animationUpdate(now, dt)

  override def afterAttach():Unit = {
    super.afterAttach()
    attached = true
    listenToCompletion()
  }

  override def beforeDetach():Unit = {
    attached = false
    dynamicCompletions.foreach(_.unsubscribe(completionListener))
    super.beforeDetach()
  }

  /** Whether the challenge is currently being scaled to fit the window */
  def isScaledToWindow:Boolean = Challenge.userScaleToWindow.getOrElse(scaleToWindow)

  /** Turns scaling to the window on or off. The choice applies to all challenges, until the page is reloaded. */
  def toggleScaleToWindow():Unit = {
    Challenge.userScaleToWindow = Some(!isScaledToWindow)
    rerender()
  }

  /** The level and stage number preceeding this one */
  def previous:Option[(Int, Int)] = {
    if (level <= 0 && stage <= 0) None else Some(
      if (stage > 0) (level, stage - 1) else (level - 1, levels(level - 1).stages.length - 1)
    )
  }

  /** The level and stage number after this one */
  def next:Option[(Int, Int)] = {
    if (level >= levels.length - 1 && stage >= levels(level).stages.length -1 ) None else Some(
      if (stage >= levels(level).stages.length - 1) (level + 1, 0) else (level, stage + 1)
    )
  }

  /** Show a particular level and stage */
  def show(l:Int, s:Int) = {
    level = l
    stage = s
    rerender()
  }

  def elements = {
    levels(level).stages
  }

  /** Levels are rendered as a slide deck. This gives access to the slides. */
  def levelSlides:VSlides = {
    val Challenge.Sizing.Fixed(width, height) = sizing match {
      case f:Challenge.Sizing.Fixed => f
      case Challenge.Sizing.Responsive => Challenge.Sizing.Fixed() // The dimensions aren't used
    }
    VSlides(width, height, elements, layout=Layout)
  }

  object Layout extends VSlides.Layout:
    def apply(s:VSlides, node:VHtmlElement, i:Int) = {
      <.div(^.cls := s"challenge-wrapper ${Challenge.defaultTheme.className}",
        <.div(^.cls := "challenge-header", header(Challenge.this)),
        <.div(^.cls := "challenge", node),
        <.div(^.cls := "countdown-box", tr(Challenge.this)),
        <.div(^.cls := "challenge-nav",
          <.div(^.cls := "stage-progress", progressBlock(Challenge.this)),
          <.div(^.cls := "page-controls", pageControls(Challenge.this))
        )
      ).build()
    }

  def render = {
    if attached then listenToCompletion()

    val slides = levelSlides

    // Keyed by level, so that stages are kept in the DOM within a level, but replaced when the level changes
    val sequencer = Sequencer(key = Some(s"level-$level"))(slides.laidOut, stage, layout = Sequencer.bareLayout)

    sizing match {
      case Challenge.Sizing.Fixed(_, _) =>
        <.div(WindowScaler(slides.width, slides.height)(sequencer, isScaledToWindow))
      case Challenge.Sizing.Responsive =>
        <.div(<.div(^.cls := Challenge.responsiveTheme.className, sequencer))
    }
  }

}

/**
  * Plays a challenge within a Site. As with decks, the level and stage are properties it can morph, so when the route
  * changes to another stage, the same Challenge is kept and only shows a different stage.
  *
  * It has the site's theme and content styles, so that it matches the site's pages.
  */
case class DoctacularChallengePlayer(
  site:Site, name:String, levels:Seq[Challenge.Level], sizing:Challenge.Sizing = Challenge.Sizing.Fixed()
)(
  level:Int = 0, stage:Int = 0
) extends DHtmlComponent with Morphing((level, stage)) {
  val morpher = createMorpher(this)

  private def path(subpath:Int*) = site.router.path(site.ListPathRoute("challenges", name, subpath.map(_.toString).toList))

  private val challenge = Challenge(
    levels = levels,
    homePath = _ => site.router.path(site.HomeRoute),
    levelPath = (_, l) => path(l),
    stagePath = (_, l, s) => path(l, s),
    sizing = sizing
  )

  override def render = {
    val (level, stage) = prop
    challenge.level = level
    challenge.stage = stage
    <.div(^.cls := s"${site.pageLayout.themeStyle.className} ${site.pageLayout.contentStyle.className}", challenge)
  }
}

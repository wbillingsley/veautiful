package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.{MakeItSo, Morphing}
import com.wbillingsley.veautiful.html.{<, StyleSuite, Styling, DHtmlComponent, VDomContent, DHtmlContent, ^}

class PageLayout(site:Site) {

  given styleSet:StyleSuite = StyleSuite()

  /**
    * Colours shared by the site's pages and its challenges, as CSS variables. To change them, use `addRules`, e.g.
    * `site.pageLayout.themeStyle.addRules("--site-nav-background: aliceblue;")`
    *
    *  - `--site-nav-background`, the background of the sidebar (and a challenge's navigation and header)
    *  - `--site-nav-border`, the border between the sidebar and the content
    *  - `--site-nav-active-background`, the background of the current page (or level) in the sidebar
    *  - `--site-nav-accent`, the colour of the bar marking the current page (or level) in the sidebar
    */
  val themeStyle = Styling(
    """--site-nav-background: #f9f9ff;
      |--site-nav-border: 1px solid rgba(0,0,0,0.7);
      |--site-nav-active-background: #ffffff80;
      |--site-nav-accent: orange;
      |""".stripMargin).named("site-theme").register()

  val leftSideBarAndContentStyle = Styling(
    """display: grid;
      |grid-template-columns: 300px auto;
      |min-height: 100vh;
      |transition: grid-template-columns 0.3s;
      |""".stripMargin).modifiedBy(
    ".closed" -> "grid-template-columns: 0px auto;"
  ).named("page-layout").register()

  val leftSideBarStyle = Styling(
    """border-right: var(--site-nav-border);
      |background: var(--site-nav-background);
      |position: sticky;
      |top: 0;
      |height: 100vh;
      |overflow-y: auto;
      |padding: 5px;
      |transition: transform 0.25s;
      |""".stripMargin).modifiedBy(
    ".closed" -> "transform: translateX(-300px);"
  ).named("page-sidebar").register()

  /** Provided so that style modifications can hook into it */
  val contentStyle = Styling("").named("page-content").register()

  val contentContainerStyle = Styling(
    """width: 100%;
      |margin-left: auto;
      |margin-right: auto;
      |padding-left: 15px;
      |padding-right: 15px;
      |""".stripMargin).withAtRules(
    "@media (min-width: 576px)" -> "max-width: 540px;",
    "@media (min-width: 768px)" -> "max-width: 720px;",
    "@media (min-width: 992px)" -> "max-width: 960px;",
    "@media (min-width: 1200px)" -> "max-width: 1140px;",
  ).named("page-content-container").register()

  val contentContainerSidebarOpenStyle = Styling(
    """width: 100%;
      |margin-left: auto;
      |margin-right: auto;
      |padding-left: 15px;
      |padding-right: 15px;
      |""".stripMargin).withAtRules(
    "@media (min-width: 876px)" -> "max-width: 540px;",
    "@media (min-width: 1068px)" -> "max-width: 720px;",
    "@media (min-width: 1292px)" -> "max-width: 960px;",
    "@media (min-width: 1500px)" -> "max-width: 1140px;",
  ).named("page-content-container-sidebar-open").register()

  val tocStyles = Map[Int, Styling](
    0 -> Styling(
      """list-style: none;
        |padding-inline-start: 0;
        |font-size: 16px;
        |""".stripMargin).named("toc-top").register(),
    -1 -> Styling(
      """list-style: none;
        |padding-inline-start: 0;
        |margin: 0 0 0 15px;
        |font-size: 16px;
        |""".stripMargin).named("toc-nested").register()
  )

  val tocItemStyles = Map[Int, Styling](
    0 -> Styling(
      """margin: 15px 0 0 15px;
        |font-weight: bold;
        |""".stripMargin).named("toc-item-top").register(),
    -1 -> Styling(
      """margin: 5px 0 0 0;
        |""".stripMargin).modifiedBy(
      ".active" ->
        """border-right: 3px solid var(--site-nav-accent);
          |background: var(--site-nav-active-background);
          |""".stripMargin
    ).named("toc-item-nested").register()
  )

  val sideBarToggleStyle = Styling(
    """border-radius: 3px;
      |border: var(--site-nav-border);
      |border-left: none;
      |position: sticky;
      |top: 0;
      |margin-left: -2px;
      |background: var(--site-nav-background);
      |""".stripMargin).modifiedBy(
    ":hover" -> "filter: brightness(85%);"
  ).named("page-sidebar-toggle").register()

  val sideBarSymbolStyle = Styling(
    """display: flex;
      |width: 20px;
      |height: 30px;
      |background: repeating-linear-gradient(
      |  0deg, rgba(0,0,0,0) 0px, rgb(0,0,0,0) 5px, #aaa 5px, #aaa 9px, rgba(0,0,0,0) 9px, rgb(0,0,0,0) 13px, #aaa 13px, #aaa 17px, rgba(0,0,0,0) 17px, rgb(0,0,0,0) 21px, #aaa 21px, #aaa 25px
      |)
      |""".stripMargin).named("page-sidebar-symbol").register()
  
  val tocLogoContainerStyling = Styling(
    """text-align: center
      |""".stripMargin).named("toc-logo").register()


  /** A stateful component allowing us to open and close the sidebar */
  case class SideBarAndLayout()(name:String, left: () => VDomContent, right: () => VDomContent, var open:Boolean = true) extends DHtmlComponent with Morphing((name, left, right)) {

    val morpher = createMorpher(this)

    def sideBarToggle = <.button(^.cls := sideBarToggleStyle.className, ^.onClick ==> { (_) =>
        open = !open
        rerender()
      }, <.div(^.cls := sideBarSymbolStyle.className)
    )

    override def render = {
      val (name, l, r) = prop

      <.div(^.cls := s"${themeStyle.className} ${leftSideBarAndContentStyle.className} ${if open then "" else "closed"}",
        <.aside(^.cls := (if open then leftSideBarStyle.className else s"${leftSideBarStyle.className} closed"),
          l(),
        ),
        <.div(
          sideBarToggle,
          <.div(^.cls := (
              contentStyle,
              if open then contentContainerSidebarOpenStyle.className else contentContainerStyle.className
            ),
            r()
          )
        )
      )
    }

  }

  //private val slideToggle = SideBarAndLayout()(() => <.div(), () => <.div())

  def renderPage(site:Site, contentFunction: => VDomContent) = {
    SideBarAndLayout()(scala.util.Random.nextString(4), () => leftSideBar(site), () => contentFunction)
  }

  def leftSideBar(site:Site) = renderToc(site, site.toc)

  def renderToc(site:Site, toc:site.Toc, depth:Int = 0):DHtmlContent = {
    <.ul(^.cls := tocStyles.getOrElse(depth, tocStyles(-1)).className,
      for {
        entry <- toc.entries
      } yield {
        val itemStyle = tocItemStyles.getOrElse(depth, tocItemStyles(-1))
        
        entry match {
          case (title:String, r:site.Route) =>
            val path = site.router.path(r)
            <.li(
              ^.cls := (if (site.router.route == r) then s"${itemStyle.className} active" else itemStyle.className),
              <.a(^.href := path, title)
            )
          case (title:String, t:site.Toc) =>
            <.div(
              <.p(^.cls := itemStyle.className,
                title
              ), renderToc(site, t, depth + 1)
            )
          case n:site.TocNodeLink =>
            <.div(^.cls := tocLogoContainerStyling.className, n.render)
          case c:site.CustomTocElement => c.render
        }
      }
    )
  }

  styleSet.install()

}


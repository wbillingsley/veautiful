package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.Blueprint
import com.wbillingsley.veautiful.html.{<, Attacher, VDomContent, VDomNode, HistoryRouter, ^, PathDSL}
import PathDSL.Compose._

import scala.collection.mutable
import scala.util.Try

/**
  * A Doctacular site. 
  * 
  * At the moment, pages, decks, and home are done mutably. This is because sites are generally so simple (just set up
  */
class Site() {

  sealed trait Route
  case object HomeRoute extends Route
  case class PageRoute(name:String) extends Route
  case class DeckRoute(name:String, slide:Int) extends Route
  case class FullScreenDeckRoute(name:String, slide:Int) extends Route
  case class VideoRoute(name:String) extends Route
  case class AudioRoute(name:String) extends Route
  case class MediaListRoute(name:String) extends Route
  case class ListPathRoute(kind:String, name:String, subpath:List[String]) extends Route
  
  trait CustomRoute extends Route {
    def render():VDomContent

    def path:String
  }

  case class Toc(entries: TocEntry*) {
    export entries.isEmpty
  }

  trait CustomTocElement {
    def render:VDomContent
  }
  
  class TocNodeLink(node: => VDomContent, val route: Route) extends CustomTocElement {
    def render = <.a(^.href := router.path(route), node)
  }
  
  object TocLine extends CustomTocElement {
    def render = <("hr")
  }

  type TocEntry = (String, Route) | (String, Toc) | CustomTocElement
  
  private var pages:mutable.Map[String, () => VDomContent] = mutable.Map.empty
  private var decks:mutable.Map[String, () => DeckResource] = mutable.Map.empty
  private var videos:mutable.Map[String, () => VideoResource] = mutable.Map.empty
  private var audio:mutable.Map[String, () => AudioResource] = mutable.Map.empty
  private var otherListPathContent:mutable.Map[(String, String), () => ListPathResource] = mutable.Map.empty

  private var mediaLists:mutable.Map[String, Seq[MediaListItem]] = mutable.Map.empty

  private var alternativeMap:mutable.Map[Route, Seq[(Route, Alternative)]] = mutable.Map.empty
  def alternativesTo(r:Route):Seq[(Route, Alternative)] = alternativeMap.getOrElse(r, Seq.empty)
  
  var home:() => VDomContent = () => <.div("No home page has been set yet")
  var toc = Toc()
  
  var pageLayout = PageLayout(this)
  def renderPage(f: => VDomContent):VDomContent = pageLayout.renderPage(this, f)
  
  var deckLayout = DeckLayout(this)
  def renderDeck(name:String, page:Int) = deckLayout.renderDeckGallery(this, name, decks(name)(), page)
  def renderDeckFS(name:String, page:Int) = deckLayout.renderDeckFS(this, name, decks(name)(), page)
  
  var videoLayout = VideoLayout(this)
  def renderVideo(name:String) = videoLayout.renderVideo(this, name, videos(name)())

  var audioLayout = AudioLayout(this)
  def renderAudio(name:String) = audioLayout.renderAudio(this, name, audio(name)())

  var mediaListLayout = MediaListLayout(this)
  def renderMediaList(name:String) = mediaListLayout.renderMediaList(this, name, mediaLists(name))

  def addPage(name:String, content: => VDomContent):PageRoute = {
    pages.put(name, () => content)
    PageRoute(name)
  }

  /** Plays challenges, at a particular sizing */
  class ChallengePlayer(sizing:Challenge.Sizing) extends ListPathPlayer[Seq[Challenge.Level]] {
    def kind = "challenges"

    def defaultSubpath = List("0", "0")

    extension (levels:Seq[Challenge.Level]) {
      def view(name:String, subpath:List[String]):VDomContent = {
        val (level, stage) = subpath match {
          case Nil => (0, 0)
          case l :: Nil => (l.toInt, 0)
          case l :: s :: _ => (l.toInt, s.toInt)
        }
        DoctacularChallengePlayer(Site.this, name, levels, sizing)(level, stage)
      }

    }
  }

  given ListPathPlayer[Seq[Challenge.Level]] = ChallengePlayer(Challenge.Sizing.Fixed())

  // Built-in support for VSlides
  given DeckPlayer[VSlides] with 
    extension (v:VSlides) {
      // We need to at least be able to put the deck on the screen
      def defaultView(name:String):VDomContent = <.div(DoctacularVSlidesGallery(site=Site.this, deckName=name, deck=v)(0))

      // Optionally, we might be able to directly play the deck full-screen
      def fullScreenPlayer = Some((name:String, slide:Int) => <.div(DoctacularFSVSlidesPlayer(site=Site.this, deckName=name, deck=v)(slide)))
    } 

  
  def addDeckResource(name:String, deckResource:DeckResource):DeckRoute = {
    decks.put(name, () => deckResource)
    DeckRoute(name, 0)
  }

  def addDeck[T : DeckPlayer](name:String, content: => T):DeckRoute = {
    addDeckResource(name, PlayableDeck(content))
  }

  def addVideoResource(name: String, videoResource:VideoResource):VideoRoute = {
    videos.put(name, () => videoResource)
    VideoRoute(name)
  }

  /**
    * Adds a challenge.
    *
    * @param sizing whether it has fixed dimensions that are scaled to the window (the default), or is responsive
    */
  def addChallenge(
    name:String, content: => Seq[Challenge.Level], sizing:Challenge.Sizing = Challenge.Sizing.Fixed()
  ):ListPathRoute = {
    addOther(name, content)(using ChallengePlayer(sizing))
  }

  def addOtherResource(name:String, customResource:ListPathResource):ListPathRoute = {
    otherListPathContent.put((customResource.kind, name), () => customResource)
    ListPathRoute(customResource.kind, name, customResource.defaultSubpath)
  }
  
  def addOther[T : ListPathPlayer](name:String, content: => T):ListPathRoute = {
    addOtherResource(name, PlayableListPathResource(content))
  }

  def addVideo[T : VideoPlayer](name: String, video: => T):VideoRoute = {
    addVideoResource(name, PlayableVideo(video))
  }
  
  def addAudioResource(name: String, audioResource:AudioResource):AudioRoute = {
    audio.put(name, () => audioResource)
    AudioRoute(name)
  }

  /** Adds audio, e.g. an episode of a podcast */
  def addAudio[T : AudioPlayer](name: String, content: => T):AudioRoute = {
    addAudioResource(name, PlayableAudio(content))
  }

  /** Adds a single item, of any medium */
  def addMedium(name:String, item:Medium):Route = item match {
    case Medium.Page(f) => addPage(name, f())
    case d:Medium.Deck[_] => addDeckResource(name, PlayableDeck(d.deck())(using d.player))
    case v:Medium.Video[_] => addVideoResource(name, PlayableVideo(v.video())(using v.player))
    case a:Medium.Audio[_] => addAudioResource(name, PlayableAudio(a.audio())(using a.player))
    case o:Medium.OtherListPath[_] => addOtherResource(name, PlayableListPathResource(o.content())(using o.player))
    case Medium.VerticalList(items*) => addVerticalList(name, items*)
  }

  /**
    * Adds a page showing several media, one above another. Items that are `Pinned` stay in view as the page scrolls.
    *
    * Each item is also added to the site, as `name-item0`, `name-item1`, etc., so any links that its player makes will work.
    */
  def addVerticalList(name:String, items:(Medium | Pinned)*):MediaListRoute = {
    val added = for (item, i) <- items.zipWithIndex yield
      val (medium, pinnedMaxHeight) = item match {
        case Pinned(m, maxHeight) => (m, Some(maxHeight))
        case m:Medium => (m, None)
      }
      val route = addMedium(s"$name-item$i", medium)
      val isVideo = medium match {
        case Medium.Video(_) => true
        case _ => false
      }
      MediaListItem(isVideo, pinnedMaxHeight, () => embedded(route))

    mediaLists.put(name, added)
    MediaListRoute(name)
  }

  /** The content at a route, without the page around it, so that it can be placed inside another page */
  private def embedded(route:Route):VDomContent = route match {
    case PageRoute(name) => pages(name)()
    case DeckRoute(name, _) => <.div(^.cls := deckLayout.slideGalleryBorder.className, decks(name)().defaultView(name))
    case VideoRoute(name) =>
      val (w, h) = videoLayout.videoDimensions
      videos(name)().embeddedPlayer(w, h)
    case AudioRoute(name) => audio(name)().embeddedPlayer
    case ListPathRoute(kind, name, subpath) => otherListPathContent((kind, name))().view(name, subpath)
    case MediaListRoute(name) => DoctacularMediaList(this, name)(mediaLists(name))
    case _ => <.div()
  }

  /** Adds an item along with several "alternatives". For instance, a slide deck and a video of the presentation. */
  def add(name:String, first:Alternative, alternatives:Alternative*):Route = {
    val firstRoute = addMedium(name, first.item)
    
    val remainder = for
      (alt, i) <- alternatives.zipWithIndex
      route = addMedium(name + s"-alt$i", alt.item)
    yield (route, alt)
    
    // Map every route to a sequence of the alternatives
    val all = (firstRoute, first) +: remainder
    for (r, a) <- all do
      val rest = all.filter(_ != (r, a))
      alternativeMap(r) = rest

    // return the primary route
    firstRoute
  }

  object intParam {
    def unapply(s:String):Option[Int] = (Try { s.toInt }).toOption
  }
  
  object router extends HistoryRouter[Route] {

    var route:Route = HomeRoute

    override def path(r:Route):String = r match {
      case HomeRoute => /#.stringify
      case PageRoute(name) => (/# / "pages" / name).stringify
      case DeckRoute(name, page) => (/# / "decks" / name / page.toString).stringify
      case FullScreenDeckRoute(name, page) => (/# / "decks" / name / page.toString / "fullscreen").stringify
      case VideoRoute(name) => (/# / "videos" / name).stringify
      case AudioRoute(name) => (/# / "audio" / name).stringify
      case MediaListRoute(name) => (/# / "lists" / name).stringify
      case ListPathRoute(kind, name, subpath) => subpath.foldLeft(/# / kind / name)((path, element) => path / element).stringify
      case c:CustomRoute => c.path
    }

    override def routeFromLocation(): Route = PathDSL.hashPathList() match {
      case "decks" :: name :: intParam(page) :: "fullscreen" :: _ => FullScreenDeckRoute(name, page)
      case "decks" :: name :: intParam(page) :: _ => DeckRoute(name, page)
      case "decks" :: name :: _ => DeckRoute(name, 0)
      case "pages" :: name :: _ => PageRoute(name)
      case "videos" :: name :: _ => VideoRoute(name)
      case "audio" :: name :: _ if audio.contains(name) => AudioRoute(name)
      case "lists" :: name :: _ if mediaLists.contains(name) => MediaListRoute(name)
      case kind :: name :: subpath if otherListPathContent.contains((kind, name)) => ListPathRoute(kind, name, subpath)
      case _ => HomeRoute
    }
    
    def render = {
      route match {
        case HomeRoute => home()
        case PageRoute(name) if pages.contains(name) => renderPage(pages(name)())
        case DeckRoute(name, slide) if decks.contains(name) => renderDeck(name, slide)
        case FullScreenDeckRoute(name, slide) if decks.contains(name) => renderDeckFS(name, slide)
        case VideoRoute(name) if videos.contains(name) => renderVideo(name)
        case AudioRoute(name) if audio.contains(name) => renderAudio(name)
        case MediaListRoute(name) if mediaLists.contains(name) => renderMediaList(name)
        case ListPathRoute(kind, name, subpath) if otherListPathContent.contains((kind, name)) => otherListPathContent((kind, name))().view(name, subpath)
        case custom:CustomRoute => custom.render()
        case _ => home()
      }
    }

  }

  /**
    * Attaches the site to a DOM element in the document. Call this to launch your site...
    */
  def attachTo(node:org.scalajs.dom.Element):Unit = {
    val route = Attacher.newRoot(node)
    route.render(router)
  }
  
  def attachToBody():Unit = attachTo(org.scalajs.dom.document.body)
  
}



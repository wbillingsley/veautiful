package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.html.{<, VDomContent}

/** Content added to a site should be built when it is first shown, and only once. */
class LazyContentSuite extends munit.FunSuite {

  case class Content(s:String)

  given ListPathPlayer[Content] with
    def kind = "test"
    def defaultSubpath = List("0")
    extension (c:Content) def view(name:String, subpath:List[String]):VDomContent = <.div(c.s)

  given DeckPlayer[Content] with
    extension (c:Content) {
      def defaultView(name:String):VDomContent = <.div(c.s)
      def fullScreenPlayer = None
    }

  given VideoPlayer[Content] with
    extension (c:Content) def embeddedPlayer(width:Int, height:Int):VDomContent = <.div(c.s)

  given AudioPlayer[Content] with
    extension (c:Content) def embeddedPlayer:VDomContent = <.div(c.s)

  var built = 0
  def content = { built += 1; Content("test") }

  override def beforeEach(context:BeforeEach):Unit = built = 0

  test("List path content") {
    val r = PlayableListPathResource(content)
    assertEquals((r.kind, r.defaultSubpath), ("test", List("0")))
    assertEquals(built, 0)
    r.view("a", Nil)
    r.view("a", List("1"))
    assertEquals(built, 1)
  }

  test("Decks") {
    val r = PlayableDeck(content)
    assertEquals(built, 0)
    r.defaultView("a")
    r.fullScreenPlayer
    assertEquals(built, 1)
  }

  test("Audio") {
    val r = PlayableAudio(content)
    assertEquals(built, 0)
    r.embeddedPlayer
    r.embeddedPlayer
    assertEquals(built, 1)
  }

  test("Videos") {
    val r = PlayableVideo(content)
    assertEquals(built, 0)
    r.embeddedPlayer(1, 1)
    r.embeddedPlayer(1, 1)
    assertEquals(built, 1)
  }

}

package com.wbillingsley.veautiful

import munit.FunSuite
import com.wbillingsley.veautiful.html.*
import com.wbillingsley.veautiful.reconcilers.Reconciler
import org.scalajs.dom
import scala.scalajs.js

/** Which kept children a reconciler asks to update, and how dynamic elements use that */
class ChildUpdateSuite extends FunSuite {

  // Changing a dynamic value schedules an update through the Animator, which needs a window
  override def beforeAll():Unit = FakeDom.installWindow()

  /** A VNode that counts how often it is asked to update. Needs no DOM. */
  class CountingNode extends VNode[dom.Node] with Update {
    var updates = 0
    def update():Unit = updates += 1

    var domNode:Option[dom.Node] = None
    def attach():dom.Node = { val n = (new js.Object).asInstanceOf[dom.Node]; domNode = Some(n); n }
    def detach():Unit = domNode = None
  }

  /** A Blueprint that counts how often it is built */
  class CountingBlueprint extends Blueprint[CountingNode](classOf[CountingNode]) {
    var builds = 0
    def build() = { builds += 1; CountingNode() }
  }

  test("The default reconciler asks a kept child to update even if its target is the same instance") {
    val child = CountingNode()
    val d = DElement[dom.Element]("div")(child)
    d.makeItSo(DElement[dom.Element]("div")(child))
    assertEquals(child.updates, 1)
  }

  test("The isolated reconciler leaves alone a kept child whose target is the same instance") {
    val child = CountingNode()
    val d = DElement[dom.Element]("div")(^.reconciler := Reconciler.isolated, child)
    d.makeItSo(DElement[dom.Element]("div")(^.reconciler := Reconciler.isolated, child))
    assertEquals(child.updates, 0)
  }

  test("The isolated reconciler still updates a kept child that has a different target") {
    val d = DElement[dom.Element]("div")(^.reconciler := Reconciler.isolated, <.span(^.attr("title") := "a"))
    d.makeItSo(DElement[dom.Element]("div")(^.reconciler := Reconciler.isolated, <.span(^.attr("title") := "b")))
    d.children.head match {
      case span:DElement[?] => assertEquals(span.attributeValue("title"), Some("b"))
      case other => fail(s"Expected a DElement, got $other")
    }
  }

  test("onlyIf(false) leaves the children and their contents alone") {
    val child = CountingNode()
    val d = DElement[dom.Element]("div")(^.reconciler := Reconciler.onlyIf(false), child)
    d.makeItSo(DElement[dom.Element]("div")(^.reconciler := Reconciler.onlyIf(false), child, "extra"))
    assertEquals(child.updates, 0)
    assertEquals(d.children.size, 1)
  }

  test("A dynamic element asks its static children to update when a dynamic value changes") {
    val child = CountingNode()
    val text = PushVariable("a")()
    val de = <.dynamic.div(child, text.dynamic.map(t => t: ElementChild[dom.html.Element])).build()
    de.resync()
    text.value = "b"
    de.resync()
    assertEquals(child.updates, 2)
    assert(de.inner.children.contains(Text("b")))
  }

  test("A dynamic element with the isolated reconciler leaves its static children alone") {
    val child = CountingNode()
    val text = PushVariable("a")()
    val de = <.dynamic.div(
      ^.reconciler := Reconciler.isolated,
      child,
      text.dynamic.map(t => t: ElementChild[dom.html.Element])
    ).build()
    de.resync()
    text.value = "b"
    de.resync()
    assertEquals(child.updates, 0)
    assert(de.inner.children.contains(Text("b")))
  }

  test("A dynamic element builds its static children once per blueprint") {
    val bp = CountingBlueprint()
    val text = PushVariable("a")()
    val de = <.dynamic.div(bp, text.dynamic.map(t => t: ElementChild[dom.html.Element])).build()
    de.resync()
    text.value = "b"
    de.resync()
    assertEquals(bp.builds, 1)

    // A new blueprint (e.g. from a parent re-rendering) is built afresh
    de.makeItSo(<.dynamic.div(bp, text.dynamic.map(t => t: ElementChild[dom.html.Element])).build())
    de.resync()
    assertEquals(bp.builds, 2)
  }

}

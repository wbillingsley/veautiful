package com.wbillingsley.veautiful

import munit.FunSuite
import com.wbillingsley.veautiful.html.*
import org.scalajs.dom
import scala.scalajs.js

/**
  * These run without a DOM (plain Node.js), so they test DynamicElements unattached,
  * checking the state of the inner DElement that would be applied to the DOM node.
  */
class DynamicElementSuite extends FunSuite {

  test("dynamic attribute is set under its own name") {
    val cls = PushVariable("big")()
    val de = <.dynamic.div(^.attr("class") <-- cls.dynamic).build()
    de.resync()
    assertEquals(de.inner.attributeValue("class"), Some("big"))
    assertEquals(de.inner.attributeValue("div"), None)
  }

  test("dynamic attribute is set under its own name when there are also dynamic children") {
    val cls = PushVariable("big")()
    val text = PushVariable("hello")()
    val de = <.dynamic.div(
      ^.attr("class") <-- cls.dynamic,
      text.dynamic.map(t => t: ElementChild[dom.html.Element])
    ).build()
    de.resync()
    assertEquals(de.inner.attributeValue("class"), Some("big"))
    assertEquals(de.inner.attributeValue("div"), None)
  }

  test("dynamic property keeps its JavaScript type") {
    val checked = PushVariable[js.Any](true)()
    val de = <.dynamic.input(^.prop("checked") <-- checked.dynamic).build()
    de.resync()
    assertEquals(de.inner.propertyValue("checked").map(js.typeOf(_)), Some("boolean"))
  }

  test("dynamic property is set under its own name when there are also dynamic children") {
    val checked = PushVariable[js.Any](true)()
    val text = PushVariable("hello")()
    val de = <.dynamic.input(
      ^.prop("checked") <-- checked.dynamic,
      text.dynamic.map(t => t: ElementChild[dom.html.Input])
    ).build()
    de.resync()
    assertEquals(de.inner.propertyValue("checked").map(js.typeOf(_)), Some("boolean"))
    assertEquals(de.inner.propertyValue("input"), None)
  }

  test("containsDynamicChildren finds dynamic sources nested in an Iterable") {
    val text = PushVariable("hello")()
    val bp = <.dynamic.div(Seq(text.dynamic.map(t => t: ElementChild[dom.html.Element])))
    assert(bp.containsDynamicChildren)
    assert(!(<.dynamic.div("static").containsDynamicChildren))
  }

  test("mutable builder sets a key only when one is given") {
    val builder = DElementBuilder[dom.html.Element]("html", NS)
    assertEquals(builder.apply[dom.html.Element]("div", "k", NS).key, Some("k"))
    assertEquals(builder.apply[dom.html.Element]("div", "", NS).key, None)
  }

  test("resync does not duplicate static children") {
    val cls = PushVariable("big")()
    val de = <.dynamic.div(^.attr("class") <-- cls.dynamic, "hello", <.span("x")).build()
    de.resync()
    de.resync()
    de.resync()
    assertEquals(de.inner.children.size, 2)
  }

  test("subscriptions are released on detach") {
    val cls = PushVariable("big")()
    val text = PushVariable("hello")()
    val de = <.dynamic.div(
      ^.attr("class") <-- cls.dynamic,
      text.dynamic.map(t => t: ElementChild[dom.html.Element])
    ).build()
    de.resync()
    assert(cls.dynamic.ready && text.dynamic.ready)
    de.afterDetach()
    // A DynamicValue clears itself when its last subscriber leaves
    assert(!cls.dynamic.ready && !text.dynamic.ready)
  }

  test("resync does not force upstream values to recompute") {
    val cls = PushVariable("big")()
    var computed = 0
    val upper = cls.dynamic.map { c => computed += 1; c.toUpperCase }
    val de = <.dynamic.div(^.attr("class") <-- upper).build()
    de.resync()
    de.resync()
    assertEquals(computed, 1)
    assertEquals(de.inner.attributeValue("class"), Some("BIG"))
  }

  test("nested dynamic elements are resynced when the parent is about to attach") {
    val title = PushVariable("t")()
    val outer = <.dynamic.div(<.dynamic.span(^.attr("title") <-- title.dynamic)).build()
    outer.beforeAttach()
    outer.inner.children.head match {
      case child:DynamicElement[?] => assertEquals(child.inner.attributeValue("title"), Some("t"))
      case other => fail(s"Expected a DynamicElement, got $other")
    }
  }

}

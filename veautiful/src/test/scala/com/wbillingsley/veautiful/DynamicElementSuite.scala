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

}

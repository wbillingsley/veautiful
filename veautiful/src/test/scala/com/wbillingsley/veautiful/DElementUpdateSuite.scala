package com.wbillingsley.veautiful

import munit.FunSuite
import com.wbillingsley.veautiful.html.*
import org.scalajs.dom
import scala.scalajs.js

import FakeDom.*

class DElementUpdateSuite extends FunSuite {

  test("properties are applied when the node is created") {
    val d = attached("input")(^.prop("value") := "hello")
    assertEquals(d.fake.value, "hello": js.Any)
  }

  test("inline styles are applied when the node is created") {
    val d = attached("div")(PredefinedElementChild.InlineStyle("color", "red"))
    assertEquals(d.fake.style.values.get("color"), Some("red"))
  }

  test("an unchanged property is not written again on update") {
    val d = attached("input")(^.prop("value") := "hello")
    val before = d.fake.valueWrites
    d.makeItSo(DElement[dom.Element]("input")(^.prop("value") := "hello"))
    assertEquals(d.fake.valueWrites, before)
  }

  test("a changed property is written on update") {
    val d = attached("input")(^.prop("value") := "hello")
    d.makeItSo(DElement[dom.Element]("input")(^.prop("value") := "world"))
    assertEquals(d.fake.value, "world": js.Any)
  }

  test("a property changed in the DOM (e.g. by the user) is put back on update") {
    val d = attached("input")(^.prop("value") := "hello")
    d.fake.value = "user typed this"
    d.makeItSo(DElement[dom.Element]("input")(^.prop("value") := "hello"))
    assertEquals(d.fake.value, "hello": js.Any)
  }

  test("unchanged inline styles are not rewritten on update") {
    import PredefinedElementChild.InlineStyle
    val d = attached("div")(InlineStyle("color", "red"), InlineStyle("width", "10px"))
    val before = d.fake.style.writes
    d.makeItSo(DElement[dom.Element]("div")(InlineStyle("color", "red"), InlineStyle("width", "10px")))
    assertEquals(d.fake.style.writes, before)
  }

  test("inline style updates only touch the styles that changed") {
    import PredefinedElementChild.InlineStyle
    val d = attached("div")(InlineStyle("color", "red"), InlineStyle("width", "10px"), InlineStyle("height", "5px"))
    val before = d.fake.style.writes
    d.makeItSo(DElement[dom.Element]("div")(InlineStyle("color", "blue"), InlineStyle("width", "10px")))
    assertEquals(d.fake.style.writes - before, 2) // set color, remove height
    assertEquals(d.fake.style.values.toMap, Map("color" -> "blue", "width" -> "10px"))
  }

}

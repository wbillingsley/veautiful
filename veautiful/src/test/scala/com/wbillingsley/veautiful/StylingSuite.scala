package com.wbillingsley.veautiful

import munit.FunSuite
import com.wbillingsley.veautiful.html.{StyleSuite, Styling}

class StylingSuite extends FunSuite {

  given suite:StyleSuite = new StyleSuite { override def randomName = "random" }

  test("a styling's class name is random unless it is named") {
    assertEquals(Styling("color: red;").className, "random")
    assertEquals(Styling("color: red;").named("warning").className, "warning-random")
  }

  test("stylings with the same name have different class names") {
    given StyleSuite = StyleSuite()
    assertNotEquals(Styling("").named("a").className, Styling("").named("a").className)
  }

  test("the name is kept, whichever order the builder methods are called in") {
    val before = Styling("color: red;").named("a").modifiedBy(":hover" -> "color: blue;").withAtRules("@media print" -> "margin: 0;")
    val after = Styling("color: red;").modifiedBy(":hover" -> "color: blue;").withAtRules("@media print" -> "margin: 0;").named("a")
    for s <- Seq(before, after) do
      assertEquals(s.className, "a-random")
      assertEquals(s.modifiers, Map("" -> "color: red;", ":hover" -> "color: blue;"))
      assertEquals(s.atRules, Seq("@media print" -> "margin: 0;"))
  }

  test("names are made safe to use in a class name") {
    assertEquals(Styling("").named("TOC link.active").className, "TOC-link-active-random")
    assertEquals(Styling("").named("2nd").className, "_2nd-random")
    assertEquals(Styling("").named(" ").className, "random")
  }

  test("the stylesheet uses the whole class name") {
    Styling("color: red;").named("warning").register()
    assert(suite.css.contains(".warning-random {"), suite.css)
  }

}

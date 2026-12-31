package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.html.<

class ChallengeSuite extends munit.FunSuite {

  // Deliberately not a case class, so two stages with the same content are not equal
  class TestStage(content:String) extends Challenge.Stage {
    def completion = Challenge.Open
    def kind = "text"
    def render = <.div(content)
  }

  def levels = Seq(
    Challenge.Level("One")(Seq(TestStage("a"), TestStage("b"))),
    Challenge.Level("Two")(Seq(TestStage("c")))
  )

  test("Levels are equal if their names are equal") {
    assertNotEquals(levels.head.stages, levels.head.stages)
    assertEquals(levels, levels)
    assertNotEquals(levels(0), levels(1))
  }

}

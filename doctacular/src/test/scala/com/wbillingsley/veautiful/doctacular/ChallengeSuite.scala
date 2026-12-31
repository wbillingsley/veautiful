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

  test("A site's challenge player is kept when only the stage changes, even if the levels are re-evaluated") {
    // Creating a Site needs a document, which the test environment doesn't have. The player only uses it to make links.
    val site:Site = null
    val player = DoctacularChallengePlayer(site, "test", levels)(0, 0)

    assertEquals(player, DoctacularChallengePlayer(site, "test", levels)(0, 1))
    assertNotEquals(player, DoctacularChallengePlayer(site, "other", levels)(0, 0))
    assertNotEquals(player, DoctacularChallengePlayer(site, "test", levels.take(1))(0, 0))
  }

  test("The full screen button is only for challenges with a fixed size") {
    def challenge(sizing:Challenge.Sizing) = Challenge(levels, _ => "", (_, _) => "", (_, _, _) => "", sizing = sizing)

    assert(challenge(Challenge.Sizing.Fixed()).isScaledToWindow)
    assert(Challenge.scalingToggle(challenge(Challenge.Sizing.Fixed())).nonEmpty)
    assert(Challenge.scalingToggle(challenge(Challenge.Sizing.Responsive)).isEmpty)
  }

}

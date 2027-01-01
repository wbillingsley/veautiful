package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.PushVariable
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

  test("A stage's completion can be a plain value or a dynamic value") {
    val variable = PushVariable[Challenge.Completion](Challenge.Incomplete)()

    class DynamicStage extends Challenge.Stage {
      def completion = variable.dynamic
      def kind = "exercise"
      def render = <.div()
    }

    val stage = DynamicStage()
    assertEquals[Any, Any](Challenge.currentCompletion(TestStage("a")), Challenge.Open)
    assertEquals[Any, Any](Challenge.currentCompletion(stage), Challenge.Incomplete)

    val completed = Challenge.Complete(Some(1), None)
    variable.value = completed
    assertEquals[Any, Any](Challenge.currentCompletion(stage), completed)
  }

  test("Stages that keep their completion in an ordinary variable still work") {
    abstract class ExerciseStage extends Challenge.Stage {
      def kind = "exercise"
      def isComplete = completion match {
        case Challenge.Complete(_, _) => true
        case _ => false
      }
    }

    object Exercise extends ExerciseStage {
      var completion: Challenge.Completion = Challenge.Open
      def render = <.div()
    }

    assert(!Exercise.isComplete)
    Exercise.completion = Challenge.Complete(Some(1), None)
    assert(Exercise.isComplete)
    assertEquals[Any, Any](Challenge.currentCompletion(Exercise), Exercise.completion)
  }

  test("The full screen button is only for challenges with a fixed size") {
    def challenge(sizing:Challenge.Sizing) = Challenge(levels, _ => "", (_, _) => "", (_, _, _) => "", sizing = sizing)

    assert(challenge(Challenge.Sizing.Fixed()).isScaledToWindow)
    assert(Challenge.scalingToggle(challenge(Challenge.Sizing.Fixed())).nonEmpty)
    assert(Challenge.scalingToggle(challenge(Challenge.Sizing.Responsive)).isEmpty)
  }

}

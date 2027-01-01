package docs
package examples

import com.wbillingsley.veautiful.doctacular.Challenge

/**
  * The example challenges. They have the same content, arranged differently. Apart from the text at the start and end,
  * the stages are in a package for each topic.
  */
object ChallengeExample {

  /** For a challenge with a fixed size */
  def levels = createLevels(using Arrangement.SideBySide)

  /** For a responsive challenge */
  def responsiveLevels = createLevels(using Arrangement.Stacked)

  private def createLevels(using Arrangement) = Seq(
    Challenge.Level("Introduction")(Seq(introduction)),
    Challenge.Level("Circuits and digital electronics")(circuits.stages ++ digital.stages),
    games.level,
    simulations.level,
    Challenge.Level("Making your own")(Seq(makingYourOwn))
  )

  private def introduction(using arrangement:Arrangement) = MarkdownStage(
    s"""## Challenges
      |
      |Challenges are a widget designed originally for hour-of-code style outreach experiences. They are a series of stages,
      |such as things to read, videos, and exercises, that are grouped into levels.
      |
      |The levels are listed in the navigation, with an icon for each stage. When you complete an exercise, its icon changes to
      |a tick.
      |
      |${arrangement match {
          case Arrangement.SideBySide =>
            """This challenge has a fixed size, and is scaled to fit your window, like a slide deck. There is also a
              |[responsive version](#/challenges/challenges-responsive/0/0) with the same content.""".stripMargin
          case Arrangement.Stacked =>
            """This challenge is responsive. Text stays at its normal size and wraps to fit your window, and if a stage is long,
              |the page scrolls. Try making the window narrower. There is also a
              |[fixed size version](#/challenges/challenges/0/0) with the same content.""".stripMargin
        }}
      |
      |The examples come from open educational resources that were made with Veautiful. Each has a link to where it's from.
      |""".stripMargin)

  private def makingYourOwn(using Arrangement) = MarkdownStage(
    """## Making your own
      |
      |Each level is made up of `Stage`s. A stage is a component with a `kind`, which chooses its icon, and a `completion`,
      |which is `Open`, `Incomplete`, or `Complete`.
      |
      |If the completion comes from a state variable, the navigation updates whenever you set it:
      |
      |```scala
      |val progress = stateVariable[Completion](Incomplete)
      |def completion = progress.dynamic
      |```
      |
      |There's more in the [documentation for challenges](#/pages/doctacular-challenges), and the code for these examples is
      |[on GitHub](https://github.com/wbillingsley/veautiful/tree/master/docs/src/main/scala/docs/examples).
      |""".stripMargin)

}

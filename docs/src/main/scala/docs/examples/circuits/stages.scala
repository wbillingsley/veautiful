package docs
package examples
package circuits

import com.wbillingsley.veautiful.doctacular.Challenge
import docs.doctacular.YouTube

def stages(using Arrangement):Seq[Challenge.Stage] = Seq(
  VideoStage(
    YouTube("0bcvcJwUE-8"),
    "The first video from [Circuits Up!](https://theintelligentbook.com/circuitsup/#/circuits/0/0), on currents, voltages, and resistances."
  ),
  ExerciseStage(
    "From [Circuits Up!](https://theintelligentbook.com/circuitsup/#/circuits/2/0), a set of videos and exercises on how computers work.",
    Common.markdown(
      """## Ohm's Law
        |
        |Resistance is the relationship between the voltage across two nodes and the current that flows between them. It's
        |defined as `V = IR`.
        |
        |In this circuit, a voltage source supplies 5V to a resistor. Vary the resistance, and see how it charts the current
        |that flows through the resistor.
        |
        |The stage is complete when there are at least 30 points on the chart.
        |""".stripMargin)
  )(OhmsLaw(30)(_)),
  ExerciseStage(
    "Adapted from [Circuits Up!](https://theintelligentbook.com/circuitsup/#/circuits/3/2)",
    Common.markdown(
      """## Voltage dividers
        |
        |With two resistors in a row, the same current flows through both. So, by Ohm's Law, the larger resistance has more of
        |the voltage across it. This is called a *voltage divider*, because the resistors divide the supply's voltage between
        |them.
        |
        |Change the resistances so that V<sub>2</sub> is 2V.
        |""".stripMargin)
  )(VoltageDivider(2)(_))
)

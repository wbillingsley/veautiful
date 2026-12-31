package docs
package examples
package simulations

import com.wbillingsley.veautiful.doctacular.Challenge

def level(using Arrangement) = Challenge.Level("Simple rules, surprising results")(Seq(
  ExerciseStage(
    "Adapted from [AI4P](https://theintelligentbook.com/ai4p/#/decks/heuristics/0), a little open book on how machines think.",
    Common.markdown(
      """## Should you switch?
        |
        |You're on a game show. There's a car behind one of the doors, and goats behind the others.
        |
        |After you pick a door, the host (who knows where the car is) opens another to show you a goat. Then you can stay with
        |the door you picked, or switch to the other one that's still closed. Does it matter which you do?
        |
        |This is called the Monty Hall problem. Play at least three games each way to find out. You might need a few more to be
        |convinced.
        |""".stripMargin)
  )(MontyHall(3)(_)),
  ExerciseStage(
    "Adapted from the workshops on the [Lava Maze](https://www.wbillingsley.com/lavamaze/) site.",
    Common.markdown(
      """## The Game of Life
        |
        |In Conway's Game of Life, whether each cell is alive in the next step depends on its eight neighbours:
        |
        |* A living cell stays alive if it has two or three living neighbours
        |* An empty cell comes to life if it has exactly three
        |
        |Press Play to see a glider cross the grid. Then clear it, and click some cells to make a pattern that stays exactly the
        |same when you press Step. (Four cells is enough.)
        |""".stripMargin)
  )(Life()(_))
))

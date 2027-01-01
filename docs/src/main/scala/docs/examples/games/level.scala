package docs
package examples
package games

import com.wbillingsley.veautiful.doctacular.Challenge

private val source =
  "From [Bits for Brains](https://www.wbillingsley.com/faroutscience2026/#/decks/bitsForBrains/0), a talk for Far Out Science. " +
  "It's also in [AI4P](https://theintelligentbook.com/ai4p/), a little open book on how machines think."

def level(using Arrangement) = Challenge.Level("Small games")(Seq(
  ExerciseStage(source, Common.markdown(
    """## Cards of Doom
      |
      |We take turns to take 1, 2, or 3 cards. Whoever takes the last card, the Card of Doom, *loses*.
      |
      |The computer goes first. To complete the stage, beat it.
      |
      |There are few enough cards that you could work out every way the game can go. But there's also a pattern to how many
      |cards you want to leave, that would let you win with any number of cards.
      |""".stripMargin)
  )(CardsOfDoom(13)(_)),
  ExerciseStage(source, Common.markdown(
    """## Fifteen
      |
      |This is a game for two players (or play both sides yourself). Take turns to take a number. The first player to have three
      |numbers that add up to 15 wins.
      |
      |To complete the stage, play a game to the end. Then rearrange the numbers into a square, and play again. Does it remind
      |you of another game?
      |""".stripMargin)
  )(Fifteen()(_)),
  ExerciseStage(source, Common.markdown(
    """## Noughts and Crosses
      |
      |There are only 5,478 positions that a game of noughts and crosses can be in. That's more than you or I can remember,
      |but it's peanuts to a computer. Before each move, this one looks ahead to every way the game could end.
      |
      |That means it can't be beaten, so to complete the stage, hold it to a draw. You are crosses, and go first.
      |""".stripMargin)
  )(NoughtsAndCrosses()(_))
))

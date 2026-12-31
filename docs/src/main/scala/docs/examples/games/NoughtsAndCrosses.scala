package docs
package examples
package games

import com.wbillingsley.veautiful.html.{<, ^, DHtmlComponent, Styling}

object NoughtsAndCrosses {

  enum Player(val symbol:String):
    case Nought extends Player("◯")
    case Cross extends Player("✕")

    def other = if this == Nought then Cross else Nought

  private val lines = Seq(
    Seq(0, 1, 2), Seq(3, 4, 5), Seq(6, 7, 8),
    Seq(0, 3, 6), Seq(1, 4, 7), Seq(2, 5, 8),
    Seq(0, 4, 8), Seq(2, 4, 6)
  )

  /** The nine squares, and whose turn it is. Crosses go first. */
  case class Board(squares:Vector[Option[Player]] = Vector.fill(9)(None), toPlay:Player = Player.Cross) {
    val winner:Option[Player] = Player.values.find(p => lines.exists(_.forall(i => squares(i).contains(p))))

    def moves:Seq[Int] = if winner.nonEmpty then Seq.empty else squares.indices.filter(squares(_).isEmpty)
    def isOver = moves.isEmpty
    def play(i:Int) = Board(squares.updated(i, Some(toPlay)), toPlay.other)

    /** How good the board is for the player whose turn it is, if both sides play their best. Winning sooner scores higher. */
    def score:Int = scores.getOrElseUpdate(this, calculateScore)

    private def calculateScore:Int =
      if winner.nonEmpty then -1 - squares.count(_.isEmpty) // The other player just won
      else if isOver then 0
      else moves.map(i => -play(i).score).max

    def bestMove:Int = moves.maxBy(i => -play(i).score)
  }

  /**
    * The scores worked out so far. Different orders of moves lead to the same position. Without this, the computer's first
    * reply would look at about 60,000 boards, rather than a few thousand.
    */
  private val scores = scala.collection.mutable.Map.empty[Board, Int]

  val styling = Styling("").modifiedBy(
    " .board" -> "display: grid; grid-template-columns: repeat(3, 4em); gap: 0.4em; margin: 1em 0;",
    " .board button" ->
      """width: 100%; aspect-ratio: 1; padding: 0; border: 1px solid #aaa; border-radius: 6px; background: #f8f8f8;
        |font: inherit; font-size: 2.25em; line-height: 1; font-weight: bold; cursor: pointer;""".stripMargin,
    " .board button:disabled" -> "cursor: default;",
    " .board .Nought" -> "background: #eef6ff; color: #3b82f6;",
    " .board .Cross" -> "background: #fff5f5; color: #ef4444;"
  ).register()
}

/** Noughts and crosses against a computer that never loses. To complete it, draw. */
class NoughtsAndCrosses()(onComplete: () => Unit) extends DHtmlComponent {
  import NoughtsAndCrosses.*

  private val board = stateVariable(Board())

  private def play(i:Int):Unit =
    val played = board.value.play(i)
    board.value = if played.isOver then played else played.play(played.bestMove)
    if board.value.isOver && board.value.winner.isEmpty then onComplete()

  override def render = <.div(^.cls := styling.className,
    <.p(board.value.winner match {
      case Some(Player.Cross) => "You win!"
      case Some(Player.Nought) => "The computer wins."
      case None if board.value.isOver => "It's a draw! That's the best anyone can do."
      case None => s"Your turn (${Player.Cross.symbol})"
    }),
    <.div(^.cls := "board",
      for (square, i) <- board.value.squares.zipWithIndex yield
        <.button(^.cls := square.map(_.toString).getOrElse("empty"), ^.prop.disabled := (square.nonEmpty || board.value.isOver),
          ^.attr("aria-label") := s"Square ${i + 1}: ${square.map(_.toString).getOrElse("empty")}",
          ^.onClick --> play(i), square.map(_.symbol).getOrElse("")
        )
    ),
    <.div(^.cls := "controls", <.button(^.onClick --> { board.value = Board() }, "New game"))
  )
}

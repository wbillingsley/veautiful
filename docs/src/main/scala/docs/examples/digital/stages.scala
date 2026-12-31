package docs
package examples
package digital

import com.wbillingsley.veautiful.html.<
import com.wbillingsley.veautiful.doctacular.Challenge

import scala.util.Random

private def randomTargets = Seq.fill(5)(1 + Random.nextInt(255))

def stages(using Arrangement):Seq[Challenge.Stage] = Seq(
  ExerciseStage(
    "From [Circuits Up!](https://theintelligentbook.com/circuitsup/#/binary/0/0)",
    Common.markdown(
      """## Counting in binary
        |
        |Sometimes, counting is easier to understand just by watching it. So, let's show a counter incrementing every
        |half-second, in 8-bit binary.
        |""".stripMargin),
    Clock(8)(n => Binary.table(n)),
    Common.markdown(
      """When we count in decimals, we have the digits `0` to `9`. Go past `9` and we run out of symbols and have to move to the
        |next column: `10`. So, children are taught the columns of decimal: the 1s, the 10s, the 100s, and so on, which are the
        |powers of 10. For example, 127 is
        |
        |1 × 10<sup>2</sup> + 2 × 10<sup>1</sup> + 7 × 10<sup>0</sup> = 100 + 20 + 7
        |
        |In digital logic, however, we have two fundamental states: high and low, or on and off. We only have two numerals to
        |work with, so our columns are the powers of 2. In base 2 (*binary*), 127 looks like
        |""".stripMargin),
    Binary.table(127, powers = true),
    <.p("Click the binary digits to match each target number.")
  )(MatchTheNumbers(randomTargets)(_)),
  ExerciseStage(
    "From [Circuits Up!](https://theintelligentbook.com/circuitsup/#/binary/0/1)",
    Common.markdown(
      """## Counting in hexadecimal
        |
        |Decimal numbers, e.g. `127`, are short and fairly easy to think about. Binary numbers, e.g. `01111111`, can be a little
        |long to be memorable, and converting between the two is a hard mental exercise. So, there is another format that many
        |computer scientists use: *hexadecimal*, or base 16.
        |
        |The numbers `0` to `15` can be represented in a four bit "nibble". Because the decimal digits run out at 9, we then
        |use the letters `A` to `F` for the numbers `10` to `15`.
        |""".stripMargin),
    Clock(4)(n => Binary.table(n, bits = 4, hex = true)),
    Common.markdown(
      """Every four bits correspond to one hexadecimal numeral. So, to show the value of an 8-bit number (or *byte*), our
        |hexadecimal number will be two numerals long.
        |""".stripMargin),
    Clock(8)(n => Binary.table(n, hex = true)),
    Common.markdown(
      """To show that a number is written in hexadecimal, programmers will prepend `#` or `0x`. For example, `#FF` or `0xFF` is
        |the number 255.
        |
        |Click the binary digits to match each target, which this time is in hexadecimal.
        |""".stripMargin)
  )(MatchTheNumbers(randomTargets, hex = true)(_))
)

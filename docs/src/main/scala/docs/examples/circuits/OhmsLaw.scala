package docs
package examples
package circuits

import com.wbillingsley.veautiful.html.{<, DHtmlComponent}
import com.wbillingsley.wren.*

/** Varying a resistor charts the current through it. To complete it, plot enough points. */
class OhmsLaw(pointsNeeded:Int)(onComplete: () => Unit) extends DHtmlComponent {

  private val supply = VoltageSource((30, 120), Orientation.North, initial = Some(5))
  private val resistor = Resistor((190, 120), Orientation.South, r = Some(5000))

  private val circuit = Circuit(Seq(
    supply, resistor,
    Wire(supply.t2, resistor.t1, 30 -> 50, 190 -> 50),
    Wire(resistor.t2, supply.t1, 190 -> 190, 30 -> 190),
    ValueLabel("V" -> "cc", supply.voltage, (55, 125)),
    ValueLabel("I" -> "1", resistor.t1.current, (70, 25), symbol = Seq(ValueLabel.currentArrow((70, 40), Orientation.East))),
    ValueLabel("R" -> "1", resistor.resistance, (210, 110)),
    // The slider starts in the middle, at 5kΩ
    ValueSlider(resistor.resistance, (210, 120), min = "100", max = "9900", step = "100", onUpdate = () => recalculate())
  ), 345, 210)

  private val propagator = ConstraintPropagator(circuit.components.flatMap(_.constraints) :+
    EqualityConstraint("Kirchhoff's Voltage Law", Seq(supply.voltage, resistor.voltage))
  )

  /** The current that has been found for each resistance */
  private val points = stateVariable(Map.empty[Double, Double])

  private def recalculate():Unit =
    propagator.clearCalculations()
    propagator.resolve()
    circuit.rerender()

    for (r, _) <- resistor.resistance.value; (i, _) <- resistor.t1.current.value do
      points.value = points.value.updated(r, i)
      if points.value.size >= pointsNeeded then onComplete()

  propagator.resolve()

  private val plot = Plot(
    xMax = 10000, xLabel = "Resistance", formatX = r => s"${(r / 1000).toInt}k",
    yMax = 0.05, yLabel = "Current", formatY = i => s"${(i * 1000).round}mA"
  )

  override def render = <.div(circuit, plot(points.value.toSeq))
}

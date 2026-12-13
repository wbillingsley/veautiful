package com.wbillingsley.veautiful

import com.wbillingsley.veautiful.html.*
import org.scalajs.dom
import scala.collection.mutable
import scala.scalajs.js

/**
  * Minimal stand-ins for DOM nodes, so that we can test DOM updates in plain Node.js (no jsdom) and count
  * how many writes an update makes.
  */
object FakeDom {

  class FakeStyle extends js.Object {
    val values: mutable.Map[String, String] = mutable.Map.empty
    var writes = 0

    def setProperty(n:String, v:String):Unit = { writes += 1; values(n) = v }
    def removeProperty(n:String):String = { writes += 1; values.remove(n).getOrElse("") }
    def getPropertyValue(n:String):String = values.getOrElse(n, "")
  }

  class FakeElement extends js.Object {
    val style = new FakeStyle
    val attrs: mutable.Map[String, String] = mutable.Map.empty
    var parentNode: js.Any = null

    def setAttribute(n:String, v:String):Unit = attrs(n) = v
    def removeAttribute(n:String):Unit = attrs.remove(n)
    def addEventListener(t:String, f:js.Any, capture:Boolean):Unit = ()
    def removeEventListener(t:String, f:js.Any, capture:Boolean):Unit = ()

    /** A property with a setter, so we can count writes */
    var valueWrites = 0
    private var _value:js.Any = ""
    def value:js.Any = _value
    def value_=(v:js.Any):Unit = { valueWrites += 1; _value = v }
  }

  /** A DElement that creates a FakeElement instead of a real DOM node */
  class FakeDElement(name:String, val fake:FakeElement = new FakeElement) extends DElement[dom.Element](name) {
    override protected def createNode():dom.Element = fake.asInstanceOf[dom.Element]
  }

  /** Builds a FakeDElement with the given modifiers, attached to its fake node */
  def attached(name:String)(modifiers:ElementChild[dom.Element]*):FakeDElement = {
    val d = FakeDElement(name)
    d(modifiers*)
    d.attach()
    d
  }

}

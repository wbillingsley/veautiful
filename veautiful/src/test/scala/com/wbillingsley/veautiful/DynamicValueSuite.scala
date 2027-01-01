package com.wbillingsley.veautiful

import munit.FunSuite

class DynamicValueSuite extends FunSuite {

  test("map recomputes after its source changes") {
    val pv = PushVariable(1)()
    val doubled = pv.dynamic.map(_ * 2)
    assertEquals(doubled.subscribe(_ => ()), 2)
    pv.value = 5
    assertEquals(doubled.subscribe(_ => ()), 10)
  }

  test("flatMap clears when the outer value changes") {
    val outer = PushVariable(1)()
    val inner = PushVariable(10)()
    val fm = outer.dynamic.flatMap(o => inner.dynamic.map(_ + o))

    var cleared = 0
    assertEquals(fm.subscribe(_ => cleared += 1), 11)
    outer.value = 2
    assertEquals(cleared, 1)
    assertEquals(fm.subscribe(_ => ()), 12)
  }

  test("flatMap clears when the inner value changes") {
    val outer = PushVariable(1)()
    val inner = PushVariable(10)()
    val fm = outer.dynamic.flatMap(o => inner.dynamic.map(_ + o))

    var cleared = 0
    assertEquals(fm.subscribe(_ => cleared += 1), 11)
    inner.value = 20
    assertEquals(cleared, 1)
    assertEquals(fm.subscribe(_ => ()), 21)
  }

  test("flatMap stops listening to an inner value it no longer uses") {
    val useA = PushVariable(true)()
    val a = PushVariable("a")()
    val b = PushVariable("b")()
    val fm = useA.dynamic.flatMap(u => if u then a.dynamic else b.dynamic)

    var cleared = 0
    assertEquals(fm.subscribe(_ => cleared += 1), "a")
    useA.value = false
    assertEquals(fm.subscribe(_ => cleared += 1), "b")
    assertEquals(cleared, 1)

    a.value = "a2" // no longer a dependency
    assertEquals(cleared, 1)
    b.value = "b2"
    assertEquals(cleared, 2)
  }

  test("PushVariable does not notify when set to an equal value") {
    var updates = 0
    val pv = PushVariable(1)(_ => updates += 1)
    var cleared = 0
    pv.dynamic.subscribe(_ => cleared += 1)

    pv.value = 1
    assertEquals(updates, 0)
    assertEquals(cleared, 0)

    pv.value = 2
    assertEquals(updates, 1)
    assertEquals(cleared, 1)
  }

  test("PushVariable.refresh notifies even if the value is unchanged") {
    var updates = 0
    val pv = PushVariable(1)(_ => updates += 1)
    var cleared = 0
    pv.dynamic.subscribe(_ => cleared += 1)

    pv.refresh()
    assertEquals(updates, 1)
    assertEquals(cleared, 1)
  }

}

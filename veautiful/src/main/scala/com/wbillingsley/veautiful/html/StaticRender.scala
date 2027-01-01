package com.wbillingsley.veautiful.html

import com.wbillingsley.veautiful.{Blueprint, DynamicSource, VNode}
import org.scalajs.dom

import scala.collection.mutable
import scala.scalajs.js
import scala.util.control.NonFatal

/** Thrown when a blueprint contains something that can't be written out as text */
class StaticRenderException(message:String, cause:Throwable = null) extends RuntimeException(message, cause)

/**
  * Writes blueprints out as text, e.g. to save a diagram as an image file or put it in a static document.
  *
  * This doesn't need a DOM, so it also works in plain Node.js.
  *
  * Only blueprints can be written out. VNodes, such as components and `<.mutable` elements, hold state and manage their
  * own DOM nodes, so by default finding one throws a StaticRenderException. To include them, pass an `onVNode` function
  * that returns what to write in their place: either a blueprint, or a string of markup that is written as it is.
  * Dynamic elements are written using their values at the time.
  *
  * Event listeners and keys are left out, as are properties other than `value`, `checked`, `selected`, `disabled`,
  * and `innerHTML`.
  */
object StaticRender {

  /** Returns what to write in place of a VNode, or None if it can't be written. A String is taken to be markup. */
  type VNodeRenderer = VNode[?] => Option[String | Blueprint[VNode[dom.Node]]]

  private val noVNodes:VNodeRenderer = _ => None

  /** Writes a blueprint as HTML. Any SVG inside it is written as it should be inside an HTML document. */
  def toHtml(bp:Blueprint[VNode[dom.Node]], onVNode:VNodeRenderer = noVNodes):String =
    StaticRenderer(xml = false, onVNode).blueprint(bp, NS, Nil)

  /**
    * Writes an `<svg>` blueprint as a standalone SVG document. As SVG files are XML, so is any HTML inside it: for
    * example, a line break is written as `<br/>`.
    *
    * @param styles Stylings from these suites that are used in the blueprint are included in a `<style>` element.
    *               A Styling is only found if its class is on an element inside the blueprint.
    */
  def toSvg(bp:Blueprint[VNode[dom.Node]], styles:Seq[StyleSuite] = Seq.empty, onVNode:VNodeRenderer = noVNodes):String =
    StaticRenderer(xml = true, onVNode).svgDocument(bp, styles)

  /**
    * The CSS for the Stylings that are used in a blueprint, e.g. to put in the `<head>` of an HTML document.
    * A Styling is only found if its class is on an element inside the blueprint. This doesn't include the suites'
    * global rules: for everything in a suite, use `StyleSuite.css`.
    */
  def css(bp:Blueprint[VNode[dom.Node]], styles:Seq[StyleSuite], onVNode:VNodeRenderer = noVNodes):String = {
    val renderer = StaticRenderer(xml = false, onVNode)
    renderer.blueprint(bp, NS, Nil)
    renderer.css(styles)
  }

}

/**
  * A DElement that is never attached. It records what is applied to it, in order, and leaves child blueprints unbuilt.
  *
  * Extending DElement means that custom modifiers can be applied to it as usual.
  */
private class RecordingElement(val name:String, val ns:String) extends DElement[dom.Element](name, None, ns) {
  import PredefinedElementChild.*

  val attributes:mutable.LinkedHashMap[String, String] = mutable.LinkedHashMap.empty
  val properties:mutable.LinkedHashMap[String, js.Any] = mutable.LinkedHashMap.empty
  val content:mutable.Buffer[String | VNode[?] | Blueprint[?]] = mutable.Buffer.empty

  override def apply(ac:ElementChild[dom.Element]*):DElement[dom.Element] = {
    ac.foreach(record)
    this
  }

  /** Accepts the modifiers of both ordinary and dynamic elements */
  def record(modifier:Any):Unit = modifier match {
    case b:Blueprint[?] => content += b
    case s:String => content += s
    case c:CustomElementChild[?] =>
      try super.apply(c.asInstanceOf[CustomElementChild[dom.Element]])
      catch {
        case e:StaticRenderException => throw e
        case NonFatal(e) => throw StaticRenderException(
          s"Can't render <$name> as text: its custom modifier ${c.getClass.getName} failed, perhaps because it needs the DOM", e
        )
      }
    case m:(VNode[?] | PredefinedElementChild) => super.apply(m.asInstanceOf[ElementChild[dom.Element]])
    case DynamicModifier.DynamicAttr(n, v) => attrs(AttrVal(n, currentValue(v).toString))
    case DynamicModifier.DynamicProp(n, v) => prop(PropVal(n, currentValue(v)))
    case d:DynamicSource[?] => record(currentValue(d))
    case i:Iterable[?] => i.foreach(record)
  }

  /** Reads a dynamic value without staying subscribed to it */
  private def currentValue[V](source:DynamicSource[V]):V = {
    val listener:DynamicSource.ClearListener = _ => ()
    try source.subscribe(listener) finally source.unsubscribe(listener)
  }

  override def attrs(as:AttrVal*) = {
    for a <- as do attributes(a.name) = a.value
    super.attrs(as*)
  }

  override def setAttribute(a:AttrVal):Unit = attrs(a)

  override def prop(p:PropVal) = {
    properties(p.name) = p.value
    super.prop(p)
  }

  override def setProperty(p:PropVal):Unit = prop(p)

  override def addChildren(ac:VNode[dom.Node]*) = {
    content ++= ac
    super.addChildren(ac*)
  }

  override def updateChildren(to:collection.Seq[VNode[dom.Node] | Blueprint[VNode[dom.Node]]]):Unit = {
    content.clear()
    content ++= to
  }
}

/**
  * Does the work of a single call to StaticRender
  *
  * @param xml whether to write XML (for SVG files) rather than HTML
  */
private class StaticRenderer(xml:Boolean, onVNode:StaticRender.VNodeRenderer) {

  /** All the class names we have come across */
  private val classNames:mutable.Set[String] = mutable.Set.empty

  def css(suites:Seq[StyleSuite]):String = suites.map(_.cssFor(classNames)).filter(_.nonEmpty).mkString("\n")

  def svgDocument(bp:Blueprint[?], suites:Seq[StyleSuite]):String = recorded(bp) match {
    case Some(root) if root.name == "svg" && root.ns == svgNS =>
      val inner = contentOf(root, List("svg"))
      val rules = css(suites) // after contentOf, which finds the classes that are used
      val style = if rules.isEmpty then "" else s"<style>${escapeText(rules)}</style>"
      tag(root, "", style + inner)
    case Some(other) => throw StaticRenderException(s"An SVG document must have <svg> as its outer element, not <${other.name}>")
    case None => throw StaticRenderException(s"An SVG document must have <svg> as its outer element, not ${bp.getClass.getName}")
  }

  /** @param path the names of the elements we are inside, innermost first */
  def blueprint(bp:Blueprint[?], parentNS:String, path:List[String]):String = recorded(bp) match {
    case Some(el) => tag(el, parentNS, contentOf(el, el.name :: path))
    case None =>
      // Some other kind of blueprint. We can only find out what it makes by building it.
      val built = try bp.build() catch {
        case NonFatal(e) => throw StaticRenderException(
          s"Can't render ${bp.getClass.getName}${location(path)} as text: building it failed, perhaps because it needs the DOM", e
        )
      }
      built match {
        case v:VNode[?] => vnode(v, parentNS, path)
        case other => throw StaticRenderException(s"Can't render ${other.getClass.getName}${location(path)} as text")
      }
  }

  private def recorded(bp:Blueprint[?]):Option[RecordingElement] = bp match {
    case b:DElementBlueprint[?] => 
      val el = RecordingElement(b.name, b.ns)
      b.modifiersForAny.foreach(el.record)
      Some(el)
    case b:DEBlueprint[?] => 
      val el = RecordingElement(b.name, b.ns)
      b.modifiersForAny.foreach(el.record)
      Some(el)
    case _ => None
  }

  private def vnode(v:VNode[?], parentNS:String, path:List[String]):String = v match {
    case Text(s) => escapeText(s)
    case _ => onVNode(v) match {
      case Some(markup:String) => markup
      case Some(bp:Blueprint[?]) => blueprint(bp, parentNS, path)
      case None => throw StaticRenderException(
        s"Can't render ${v.getClass.getName}${location(path)} as text, because it is a VNode rather than a blueprint. " +
          "Use a blueprint instead, or pass an onVNode function that says what to write for it."
      )
    }
  }

  private def location(path:List[String]) =
    if path.isEmpty then "" else path.reverse.mkString(" (inside ", " > ", ")")

  private def contentOf(el:RecordingElement, path:List[String]):String = {
    val isHtml = el.ns == htmlNS
    for c <- el.attributes.get("class") do classNames ++= c.split("[ \t\n\f\r]+")

    def children = el.content.map {
      case s:String => escapeText(s)
      case b:Blueprint[?] => blueprint(b, el.ns, path)
      case v:VNode[?] => vnode(v, el.ns, path)
    }.mkString

    // In an HTML document (but not in XML), these contain raw text, in which escapes aren't recognised
    if !xml && isHtml && StaticRenderer.rawTextElements.contains(el.name) then
      val text = el.content.map {
        case s:String => s
        case Text(s) => s
        case other => throw StaticRenderException(s"<${el.name}> can only contain text, not ${other.getClass.getName}")
      }.mkString
      if text.toLowerCase.contains(s"</${el.name}") then
        throw StaticRenderException(s"The text of a <${el.name}> can't contain </${el.name}")
      text
    else
      el.properties.get("innerHTML").filter(isPresent) match {
        case Some(_) if xml => throw StaticRenderException(
          s"Can't include the innerHTML property${location(path)} in an SVG file, as HTML is often not valid XML"
        )
        case Some(markup) => markup.toString + children
        case None if isHtml && el.name == "textarea" && el.properties.contains("value") =>
          el.properties.get("value").filter(isPresent).fold("")(v => escapeText(v.toString))
        case None => children
      }
  }

  private def tag(el:RecordingElement, parentNS:String, content:String):String = {
    val isHtml = el.ns == htmlNS
    val attributes = attributesOf(el)

    val namespaces = if !xml then Seq.empty else
      Seq(
        Option.when(el.ns != parentNS)("xmlns" -> el.ns),
        Option.when(attributes.keysIterator.exists(_.startsWith("xlink:")))("xmlns:xlink" -> "http://www.w3.org/1999/xlink")
      ).flatten.filterNot((n, _) => attributes.contains(n))

    val open = "<" + el.name + (namespaces ++ attributes).map((n, v) => s""" $n="${escapeAttribute(v)}"""").mkString

    if isHtml && StaticRenderer.voidElements.contains(el.name) then open + (if xml then "/>" else ">")
    else if !isHtml && content.isEmpty then open + "/>"
    else s"$open>$content</${el.name}>"
  }

  /** The attributes to write, including those that come from properties and inline styles */
  private def attributesOf(el:RecordingElement):mutable.LinkedHashMap[String, String] = {
    val attributes = el.attributes.clone()

    if el.ns == htmlNS then
      for (name, value) <- el.properties do name match {
        case "checked" | "selected" | "disabled" =>
          if js.DynamicImplicits.truthValue(value.asInstanceOf[js.Dynamic]) then attributes(name) = "" else attributes -= name
        // A textarea's value is its content, and a select's is determined by its options
        case "value" if el.name != "textarea" && el.name != "select" =>
          if isPresent(value) then attributes(name) = value.toString else attributes -= name
        case _ => ()
      }

    // Inline styles are applied on top of any style attribute, so they come after it
    val declarations = el.styles.filter(_.value.nonEmpty).map(s => s"${s.name}: ${s.value}")
    if declarations.nonEmpty then
      val existing = attributes.get("style").map(_.trim.stripSuffix(";")).filter(_.nonEmpty)
      attributes("style") = (existing ++ declarations).mkString("; ")

    attributes
  }

  private def isPresent(v:js.Any):Boolean = v != null && !js.isUndefined(v)

  private def escapeText(s:String):String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

  private def escapeAttribute(s:String):String = escapeText(s).replace("\"", "&quot;")

}

private object StaticRenderer {
  /** HTML elements that have no content or closing tag */
  val voidElements = Set(
    "area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr"
  )

  val rawTextElements = Set("script", "style")
}

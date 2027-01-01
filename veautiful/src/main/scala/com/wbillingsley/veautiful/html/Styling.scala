package com.wbillingsley.veautiful.html

/**
  * A set of CSS rules, with a generated class name
  *
  * @param name put at the start of the class name, so that people can recognise it in the browser's inspector. 
  *             It doesn't need to be unique, as the class name still includes a random part.
  */
class Styling(
  val initialModifiers: Map[String, String] = Map.empty, 
  val initialAtRules: Seq[(String, String)] = Seq.empty,
  val name: Option[String] = None
)(using ss:StyleSuite) {

  def this(just:String)(using ss:StyleSuite) = this(Map("" -> just))

  private var _modifiers = initialModifiers
  def modifiers = _modifiers
  
  private var _atRules = initialAtRules
  def atRules = _atRules
   
  val className:String = name.map(Styling.toIdentifier).filter(_.nonEmpty) match {
    case Some(n) => s"$n-${ss.randomName}"
    case None => ss.randomName
  }

  /** Builder notation for creating a Styling whose class name starts with a readable name */
  def named(name:String) = Styling(modifiers, atRules, Some(name))
  
  /** Builder notation for creating a Styling with additional modifiers */
  def modifiedBy(pairs:(String, String)*) = Styling(modifiers ++ pairs, atRules, name)

  /** Builder notation for creating a Styling with additional At-Rules */
  def withAtRules(pairs:(String, String)*) = Styling(modifiers, atRules ++ pairs, name)
  
  /** Merges two Map[String, String], appending where there are keys in common */
  private def merge(m1:Map[String, String], m2:Map[String, String]):Map[String, String] = {
    val keys = m1.keySet ++ m2.keySet
    (for { k <- keys } yield {
      k -> (m1.getOrElse(k, "") + m2.getOrElse(k, ""))
    }).toMap
  }
  
  /** To allow sites to customise styles, we do provide mutable methods for adding rules */
  def addRules(m:Map[String, String]):Unit = {
    _modifiers = merge(_modifiers, m)
    ss.update()
  }
  
  /** To allow sites to customise styles, we do provide mutable methods for adding rules */
  def addRules(m:(String,String)*):Unit = {
    _modifiers = merge(_modifiers, m.toMap)
    ss.update()
  }

  def addRules(s:String):Unit = addRules(Map("" -> s))
  
  def register() = ss.register(this)
}

object Styling {
  /** Makes a name safe to start a CSS class name with, e.g. "TOC link" becomes "TOC-link" */
  private def toIdentifier(name:String):String = {
    def isLetter(c:Char) = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
    def isDigit(c:Char) = c >= '0' && c <= '9'

    val safe = name.trim.map(c => if isLetter(c) || isDigit(c) || c == '_' || c == '-' then c else '-')
    // Class names can't start with a digit, or a hyphen and a digit
    if safe.headOption.exists(c => isDigit(c) || c == '-') then "_" + safe else safe
  }
}

class StyleSuite() {
  
  import scala.collection.mutable
  import scala.util.Random
  
  private var installed = false

  /** Kept in the order they were registered, so that the CSS is always generated in the same order */
  private val stylings:mutable.LinkedHashMap[String, Styling] = mutable.LinkedHashMap.empty
  
  private val globalRules:mutable.Buffer[String] = mutable.Buffer.empty
  
  def randomName = {
    // This should generate a character within 0x1000 and 0xD7FF. 0xD7FF is the upper limit of the Basic Multilingual Plane
    // Stopping here avoids the issue of running into the range where "surrogate pairs" (two characters) are used to 
    // represent a higher character, for instance, that could make a generated name invalid.
    def nextChar():Char = (Random.nextInt(0xc7ff) + 0x1000).toChar

    val length = 8

    val arr = new Array[Char](length)
    var i = 0
    while (i < length) {
      arr(i) = nextChar()
      i += 1
    }
    new String(arr)
  }
  
  val name = randomName
  
  private lazy val styleElement = render
  
  def install():Unit = if !installed then {
    val r = styleElement.attach()
    org.scalajs.dom.document.head.appendChild(r)
    installed = true
  }
  
  def update():Unit =
    if installed then styleElement.makeItSo(render)

  /**
    * Adds text that it put into the generated CSS stylesheet.
    * 
    * A place to put "global rules" that are not attached to classes, such as your font-family, body background, etc.
    * Also useful for keyframes for animations.
    */
  def addGlobalRules(s:String):Unit =
    globalRules.append(s)
    update()
  
  private def generateCss(included:Seq[Styling]):String = {
    (for {
      s <- included
      (m, rules) <- s.modifiers.toSeq
    } yield
      s"""
         |.${s.className}$m {
         |  $rules
         |}
         |""".stripMargin + generateAtRules(s)).mkString("\n")
  }

  /** The text of this suite's stylesheet, including its global rules. This doesn't need the suite to be installed. */
  def css:String = globalRules.mkString("\n") + "\n" + generateCss(stylings.values.toSeq)

  /** The CSS for just those stylings whose class names are given, in the order they were registered */
  def cssFor(classNames:collection.Set[String]):String =
    generateCss(stylings.values.filter(s => classNames.contains(s.className)).toSeq)
  
  private def generateAtRules(s:Styling):String = {
    (for {
      (atRule, rules) <- s.atRules
    } yield
      s"""$atRule {
         |  .${s.className} {
         |    $rules
         |  }
         |}
         |""".stripMargin).mkString("\n")
  }
  
  def register(s:Styling):Styling = { 
    stylings.put(s.className, s)
    update()
    s
  }

  def render = <.style(^.attr("id") := name, ^.attr("type") := "text/css",
    globalRules.mkString("\n"), "\n", 
    generateCss(stylings.values.toSeq)
  ).build()



}


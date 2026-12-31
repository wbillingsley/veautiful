package docs.doctacular

import com.wbillingsley.veautiful.html.{<, ^, unique}
import com.wbillingsley.veautiful.doctacular._
import docs.Common.markdown

def otherContent = <.div(
  markdown("""# Other kinds of content
    | 
    |Just as VSlides aren't the only slides and YouTube isn't the only video, `Challenge`s might not be the only kind of tutorial content you want.
    |
    |Doctacular provides a way to add any kind of content and connect it into the page heirarchy. The class you implement depends on the URL scheme you
    |are using. 
    |
    |If your path can be represented as a list of strings, e.g. `tutorials/my-tutorial/1/3`, then the class to implement to add a new content type is 
    |`ListPathPlayer`. Below is the player used for challenges:
    |
    |```scala
    |given ListPathPlayer[Seq[Challenge.Level]] with
    |    // This string appears in the URL. E.g. challenges/my-challenge/3/2
    |    def kind = "challenges"
    |
    |    // When the content is added to the site, what subpath should the link go to?
    |    // e.g. in this case, we want to go to level 0, stage 0
    |    def defaultSubpath = List("0", "0")
    |
    |    extension (levels:Seq[Challenge.Level]) {
    |      // The method to implement to render this kind of content
    |      def view(name:String, subpath:List[String]):VDomContent = {
    |
    |        // Work out what to show from the subpath in your content
    |        val (level, stage) = subpath match {
    |          case Nil => (0, 0)  // challenges/my-challenge goes to Level 0, Stage 0
    |          case l :: Nil => (l.toInt, 0)   // challenges/my-challenge/3 goes to Level 3, Stage 0
    |          case l :: s :: _ => (l.toInt, s.toInt)  // challenges/my-challenge/3/2 goes to Level 3, Stage 2
    |        }
    |
    |        // Return the content to show. This is a component that morphs, so it is kept as the user moves between stages
    |        DoctacularChallengePlayer(site, name, levels)(level, stage)
    |      }
    |    }
    |```
    |
    |## Adding the content to the site
    |
    |This should seem familiar from Decks, Videos, Pages, etc
    |
    |```scala
    |site.toc = site.Toc(
    |  // Preceeding routes, etc
    |
    |  "My Special Content" -> addOther("my-content", myContent)
    |)
    |```
    |
    |As with decks, videos, and challenges, the content isn't built until the user first visits it. After that, it is kept.
    |""".stripMargin
  )
)
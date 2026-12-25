// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

/** A physical growing area shared by inspections over time. */
final case class FarmPlot(plotId: String, plotName: String, drainageCondition: String,
                          sunlight: String, irrigationAvailable: Boolean, soilPH: Double, source: String):
  override def toString: String = plotName

object FarmPlot:
  // ai-assisted: #6
  // why: Existing CSV rows and new plots should use the same names on every screen.
  private val wordStart = """(?U)\b\p{L}""".r

  def formatName(name: String): String =
    val clean = name.strip.replaceAll("(?U)\\s+", " ").toLowerCase(java.util.Locale.ROOT)
    wordStart.replaceAllIn(clean, letter => letter.matched.capitalize)

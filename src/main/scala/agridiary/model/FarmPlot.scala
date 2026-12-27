// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep plot IDs independent of display names so inspections keep their links.
package agridiary.model

/** A physical growing area shared by inspections over time. */
final case class FarmPlot(plotId: String, plotName: String, drainageCondition: String,
                          sunlight: String, irrigationAvailable: Boolean, soilPH: Double, source: String):
  /** Show the plot name in selectors. */
  override def toString: String = plotName

// ai-assisted: #14
// why: Check the same soil pH limits on import and on entry.
/** Rules shared by plot imports and the plot editor. */
object FarmPlot:
  private val MinPH = 0.0
  private val MaxPH = 14.0

  /** Reject missing or out-of-range readings, including NaN. */
  def validPH(value: Double): Boolean = value >= MinPH && value <= MaxPH

  // ai-assisted: #9
  // why: Existing CSV rows and new plots should use the same names on every screen.
  private val wordStart = """(?U)\b\p{L}""".r

  /** Normalise spaces and capitalise the start of each word. */
  def formatName(name: String): String =
    val clean = name.strip.replaceAll("(?U)\\s+", " ").toLowerCase(java.util.Locale.ROOT)
    wordStart.replaceAllIn(clean, letter => letter.matched.capitalize)

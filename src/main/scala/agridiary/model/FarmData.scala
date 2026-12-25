// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

/** An immutable snapshot shared by the five screens. */
final case class FarmData(inspections: List[PestInspection], weather: List[WeatherRecord],
                          plots: List[FarmPlot], treatments: List[TreatmentRecord],
                          requirements: List[CropRequirement]):
  /** Match by stable ID even when a table has been sorted. */
  def inspection(id: String): Option[PestInspection] = inspections.find(_.inspectionId == id)

  /** Display a clear label for historical records with no plot. */
  def plotName(id: Option[String]): String =
    plots.find(plot => id.contains(plot.plotId)).map(_.plotName).getOrElse("Unassigned")

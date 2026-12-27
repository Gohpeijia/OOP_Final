// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep linked inspections, plots, weather and treatments in one immutable snapshot.
package agridiary.model

import java.time.LocalDate

/** An immutable snapshot shared by the five screens. */
final case class FarmData(inspections: List[PestInspection], weather: List[WeatherRecord],
                          plots: List[FarmPlot], treatments: List[TreatmentRecord],
                          requirements: List[CropRequirement]):
  /** Match by stable ID even when a table has been sorted. */
  def inspection(id: String): Option[PestInspection] = inspections.find(_.inspectionId == id)

  // ai-assisted: #14
  // why: Weather, planting and treatment use the same dates, even when observations are missing.
  /** Advice needs an observation on the exact inspection date. */
  def weatherOn(day: LocalDate): Option[WeatherRecord] = weather.find(_.date == day)

  /** Include the selected day and its six preceding calendar days. */
  def weatherWeek(end: LocalDate): List[WeatherRecord] =
    val previousWeek = end.minusWeeks(1)
    weather.filter(row => row.date.isAfter(previousWeek) && !row.date.isAfter(end))

  /** Display a clear label for historical records with no plot. */
  def plotName(id: Option[String]): String =
    plots.find(plot => id.contains(plot.plotId)).map(_.plotName).getOrElse("Unassigned")

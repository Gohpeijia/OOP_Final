// Goh Pei Jia | 25128737
// ai-assisted: #4
// why: Assess soil, drainage and irrigation separately from the crop and weather checklist.
package agridiary.service

import agridiary.model.*
import java.time.LocalDate

/** Compare the chosen crop with the plot and the planting day's weather. */
final class PlantingService(farm: FarmService):
  val methods = List("Direct sowing", "Transplanting")
  private val WeatherEstimate = "Use weather estimate"
  val soilChecks = WeatherEstimate :: WeatherRecord.Soils
  private val WeekDays = 7

  /** A soil override still requires a temperature recorded on the planting date. */
  def assessPlot(crop: CropRequirement, plot: FarmPlot, day: LocalDate, check: String): String =
    farm.data.weatherOn(day) match
      case None => "Insufficient data. Save a weather record with a temperature for the planting date."
      case Some(weather) =>
        val soil = if check == WeatherEstimate then weather.soil else check
        evaluate(crop, plot, soil, weather.temperatureC)

  private def evaluate(crop: CropRequirement, plot: FarmPlot, soil: String, temperature: Double): String =
    soil match
      case WeatherRecord.Wet => "Postpone. Soil is wet. Recheck drainage before planting."
      case WeatherRecord.Dry if !plot.irrigationAvailable => "Postpone. Soil is dry and irrigation is unavailable."
      case condition if WeatherRecord.Soils.contains(condition) =>
        val warnings = List(
          Option.when(condition == WeatherRecord.Dry)("Check irrigation and moisten the soil first."),
          Option.when(plot.drainageCondition == "Poor")("Check for standing water because drainage is poor."),
          Option.when(condition == WeatherRecord.PartiallyWet)("Check soil moisture before working the bed."),
          Option.when(!crop.withinRange(temperature))(s"Temperature is outside the range for ${crop.crop}.")
        ).flatten
        if warnings.nonEmpty then warnings.mkString("Caution. ", " ", "")
        else s"Suitable for ${crop.crop} based on soil, drainage and temperature."
      case _ => "Insufficient data. Choose a soil check."

  // ai-assisted: #18
  // why: A rounded crop limit could make the displayed range disagree with the planting verdict.
  private def temperatureCheck(crop: CropRequirement, day: LocalDate): String =
    val range = crop.temperatureRange
    farm.data.weatherOn(day) match
      case Some(record) =>
        val status = if crop.withinRange(record.temperatureC) then "within" else "outside"
        s"${record.temperatureText} °C is $status the ${crop.crop} range of $range."
      case None => s"Temperature not checked. Add a reading in Weather for $day. ${crop.crop} range: $range."

  // ai-assisted: #14
  // why: Use the same seven-day window for planting and the weather summary.
  /** Show the same-day temperature comparison separately from the seven-day summary. */
  def buildChecklist(crop: CropRequirement, plot: FarmPlot, day: LocalDate, method: String): List[String] =
    val days = farm.data.weatherWeek(day)
    val pests = farm.data.inspections.filter(row => row.crop == crop.crop && row.plotId.contains(plot.plotId) &&
      row.isSighting && !row.date.isAfter(day)).map(_.pest).distinct.sorted
    val preparation = if method == "Transplanting" then "Harden off seedlings and check roots."
                      else "Prepare a fine seedbed and check sowing depth."
    List(s"${plot.plotName}   |   Drainage: ${plot.drainageCondition}   |   Sunlight: ${plot.sunlight}   |   pH: ${plot.soilPH}",
      s"Last 7 days: ${days.size} observed, ${days.count(_.isRainy)} rainy, ${WeekDays - days.size} missing.",
      if days.exists(_.date == day) then "Weather recorded for the selected date." else "No weather for the selected date.",
      if pests.isEmpty then "No earlier sightings for this crop on this plot." else "Check for earlier pests: " + pests.mkString(", "),
      preparation, crop.checklistFocus,
      temperatureCheck(crop, day), crop.sourceTitle)

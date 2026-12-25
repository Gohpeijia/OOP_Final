// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Separate reporting and rule selection from the controls that present the results.
package agridiary.service

import agridiary.model.*
import java.time.LocalDate

/** Check soil, drainage and recent records before planting. */
final class PlantingService(farm: FarmService):
  val methods = List("Direct sowing", "Transplanting")
  val soilChecks = List("Use weather estimate", "Dry", "Workable", "Partially Wet", "Wet")
  private val WeekDays = 7

  /** A direct plot check overrides the farm-wide estimate. */
  def assessPlot(plot: FarmPlot, day: LocalDate, check: String): String =
    val soil = if check == soilChecks.head then farm.data.weather.find(_.date == day).map(_.soil) else Some(check)
    soil match
      case None => "Insufficient data. Record weather or check the plot soil."
      case Some("Wet") => "Postpone. Soil is wet. Recheck drainage before planting."
      case Some("Dry") if !plot.irrigationAvailable => "Postpone. Soil is dry and irrigation is unavailable."
      case Some("Dry") => "Caution. Check irrigation and moisten the soil first."
      case _ if plot.drainageCondition == "Poor" => "Caution. Check for standing water because drainage is poor."
      case Some("Partially Wet") => "Caution. Check soil moisture before working the bed."
      case _ => "Suitable based on the soil and drainage check. Confirm local conditions."

  /** Temperature is reference information only. */
  def buildChecklist(crop: CropRequirement, plot: FarmPlot, day: LocalDate, method: String): List[String] =
    val days = farm.data.weather.filter(row => row.date.isAfter(day.minusDays(WeekDays)) && !row.date.isAfter(day))
    val pests = farm.data.inspections.filter(row => row.crop == crop.crop && row.plotId.contains(plot.plotId) &&
      row.affected > 0 && !row.date.isAfter(day)).map(_.pest).distinct.sorted
    val preparation = if method == "Transplanting" then "Harden off seedlings and check roots."
                      else "Prepare a fine seedbed and check sowing depth."
    List(s"${plot.plotName}   |   Drainage: ${plot.drainageCondition}   |   Sunlight: ${plot.sunlight}   |   pH: ${plot.soilPH}",
      s"Last 7 days: ${days.size} observed, ${days.count(_.weather == "Rain")} rainy, ${WeekDays - days.size} missing.",
      if days.exists(_.date == day) then "Weather recorded for the selected date." else "No weather for the selected date.",
      if pests.isEmpty then "No earlier sightings for this crop on this plot." else "Check for earlier pests: " + pests.mkString(", "),
      preparation, crop.checklistFocus,
      f"General growing range: ${crop.minTemperatureC}%.0f to ${crop.maxTemperatureC}%.0f °C. Verify locally.",
      crop.sourceTitle)

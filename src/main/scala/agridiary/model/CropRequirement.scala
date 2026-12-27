// Goh Pei Jia | 25128737
// ai-assisted: #4
// why: Keep each temperature range and its source together for the planting checklist.
package agridiary.model

/** Read-only planting guidance from the supplied crop reference table. */
final case class CropRequirement(crop: String, minTemperatureC: Double, maxTemperatureC: Double,
                                 checklistFocus: String, sourceTitle: String, sourceUrl: String):
  // ai-assisted: #22
  // why: Reject invalid limits and display the same precision used for planting decisions.
  /** Both temperatures must be usable and the minimum must come first. */
  def validRange: Boolean =
    minTemperatureC.isFinite && maxTemperatureC.isFinite && minTemperatureC <= maxTemperatureC

  /** Include fractional degrees when the reference supplies them. */
  def temperatureRange: String =
    s"${WeatherRecord.formatTemperature(minTemperatureC)} to ${WeatherRecord.formatTemperature(maxTemperatureC)} °C"

  /** Both endpoints of the published range are included. */
  def withinRange(temperatureC: Double): Boolean =
    temperatureC >= minTemperatureC && temperatureC <= maxTemperatureC

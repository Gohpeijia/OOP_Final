// Goh Pei Jia | 25128737
// ai-assisted: #2
// why: Keep the rain level and estimated soil condition consistent for each observation.
package agridiary.model

import java.time.LocalDate

/** One farm-wide observation for a calendar date. */
final case class WeatherRecord(weatherId: String, date: LocalDate, weather: String,
                               rainLevel: String, soil: String, notes: String, temperatureC: Double):
  /** Display whole degrees without a trailing decimal in the form and CSV. */
  def temperatureText: String = WeatherRecord.formatTemperature(temperatureC)

  // ai-assisted: #14
  // why: Use the same weather categories in summaries, input validation and planting advice.
  /** Count only days with recorded rain. */
  def isRainy: Boolean = weather == WeatherRecord.Rain

/** Values used by both the CSV records and the weather form. */
object WeatherRecord:
  val Rain = "Rain"
  val Heavy = "Heavy"
  val Wet = "Wet"
  val Dry = "Dry"
  val PartiallyWet = "Partially Wet"
  val Conditions = List("Hot", "Cloudy", "Wind", Rain)
  val Levels = List("Light", Heavy)
  val Soils = List(Dry, "Workable", PartiallyWet, Wet)

  // ai-assisted: #18
  // why: Reject invalid temperature inputs on load and edit.
  /** The weather editor and CSV import require the same numeric reading. */
  def parseTemperature(text: String): Option[Double] = text.trim.toDoubleOption.filter(_.isFinite)

  // ai-assisted: #18
  // why: Fix temperature display by stripping trailing zeros.
  /** Show a Celsius value without unnecessary trailing zeros. */
  def formatTemperature(degrees: Double): String = BigDecimal(degrees).bigDecimal.stripTrailingZeros.toPlainString

  /** Estimate soil moisture only for a rainy observation. */
  def rainSoil(level: String): String = if level == Heavy then Wet else PartiallyWet

  /** Check that saved combinations agree with the form's rain rule. */
  def valid(row: WeatherRecord): Boolean =
    row.temperatureC.isFinite && Conditions.contains(row.weather) && (if row.isRainy then
      Levels.contains(row.rainLevel) && row.soil == rainSoil(row.rainLevel)
    else row.rainLevel == "None" && Soils.contains(row.soil))

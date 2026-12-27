// Goh Pei Jia | 25128737
// ai-assisted: #2
// why: Reject duplicate dates while allowing edits to the observation already on that date.
package agridiary.service

import agridiary.model.*
import agridiary.model.FarmError.Invalid
import java.time.LocalDate

/** Shared rules for the editor and the stored observation. */
final class WeatherService(farm: FarmService):
  // ai-assisted: #14
  // why: Reuse the model categories and the same week as the planting checklist.
  val conditions = WeatherRecord.Conditions
  val levels = WeatherRecord.Levels
  val soils = WeatherRecord.Soils

  /** Only rain observations use a rain level. */
  def raining(condition: String): Boolean = condition == WeatherRecord.Rain

  /** Estimate soil moisture when raining. */
  def rainSoil(level: String): String = WeatherRecord.rainSoil(level)

  /** Exclude the ID under edit. */
  def validateDate(day: LocalDate, previous: Option[WeatherRecord]): Boolean =
    farm.data.weatherOn(day).forall(row => previous.exists(_.weatherId == row.weatherId))

  /** Missing days do not count as dry. */
  def summariseWeek(end: LocalDate): String =
    val week = farm.data.weatherWeek(end)
    s"7 days ending $end   |   Observed days: ${week.size}   |   Rainy days: ${week.count(_.isRainy)}"

  /** Require a numeric temperature for both new and edited observations. */
  def saveWeather(previous: Option[WeatherRecord], date: Option[LocalDate], condition: String,
                  level: String, soil: String, notes: String, temperature: String): Either[FarmError, Unit] =
    val records = farm.data.weather
    for
      day <- date.toRight(Invalid("Choose a weather date."))
      reading <- WeatherRecord.parseTemperature(temperature)
        .toRight(Invalid("Enter a temperature in °C, such as 27.5."))
      _ <- Either.cond(validateDate(day, previous), (), Invalid("Weather exists for this date. Select its row to edit."))
      _ <- Either.cond(conditions.contains(condition), (), Invalid("Choose the weather."))
      rain = raining(condition)
      _ <- Either.cond(if rain then levels.contains(level) else soils.contains(soil), (),
        Invalid("Choose a rain level or soil condition."))
      id = previous.fold(FarmService.nextId("W", records.map(_.weatherId)))(_.weatherId)
      row = WeatherRecord(id, day, condition, if rain then level else "None",
        if rain then rainSoil(level) else soil, notes.trim, reading)
      _ <- farm.commit(farm.data.copy(weather = FarmService.replace(records, row, _.weatherId == id)))
    yield ()

  /** Remove one observation by ID. */
  def delete(item: WeatherRecord): Either[FarmError, Unit] =
    farm.commit(farm.data.copy(weather = farm.data.weather.filterNot(_.weatherId == item.weatherId)))

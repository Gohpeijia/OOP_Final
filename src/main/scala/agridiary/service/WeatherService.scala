// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Make the same data checks available to forms and tests.
package agridiary.service

import agridiary.model.*
import agridiary.model.FarmError.Invalid
import java.time.LocalDate

/** Shared rules for the editor and the stored observation. */
final class WeatherService(farm: FarmService):
  val conditions = List("Hot", "Cloudy", "Wind", "Rain")
  val levels = List("Light", "Heavy")
  val soils = List("Dry", "Workable", "Partially Wet", "Wet")
  private val WeekDays = 7

  /** Only rain observations use a rain level. */
  def raining(condition: String): Boolean = condition == "Rain"

  /** Estimate soil moisture when raining. */
  def rainSoil(level: String): String = if level == "Heavy" then "Wet" else "Partially Wet"

  /** Exclude the ID under edit. */
  def validateDate(day: LocalDate, previous: Option[WeatherRecord]): Boolean =
    !farm.data.weather.exists(row => row.date == day && !previous.exists(_.weatherId == row.weatherId))

  /** Missing days do not count as dry. */
  def summariseWeek(end: LocalDate): String =
    val week = farm.data.weather.filter(row => !row.date.isAfter(end) && row.date.isAfter(end.minusDays(WeekDays)))
    s"7 days ending $end   |   Observed days: ${week.size}   |   Rainy days: ${week.count(row => raining(row.weather))}"

  /** Derive rain and soil consistently regardless of the caller. */
  def saveWeather(previous: Option[WeatherRecord], date: Option[LocalDate], condition: String,
                  level: String, soil: String, notes: String): Either[FarmError, Unit] =
    val records = farm.data.weather
    for
      day <- date.toRight(Invalid("Choose a weather date."))
      _ <- Either.cond(validateDate(day, previous), (), Invalid("Weather exists for this date. Select its row to edit."))
      _ <- Either.cond(conditions.contains(condition), (), Invalid("Choose the weather."))
      rain = raining(condition)
      _ <- Either.cond(if rain then levels.contains(level) else soils.contains(soil), (),
        Invalid("Choose a rain level or soil condition."))
      id = previous.fold(FarmService.nextId("W", records.map(_.weatherId)))(_.weatherId)
      row = WeatherRecord(id, day, condition, if rain then level else "None",
        if rain then rainSoil(level) else soil, notes.trim)
      _ <- farm.commit(farm.data.copy(weather = FarmService.replace(records, row, _.weatherId == id)))
    yield ()

  /** Remove one observation by ID. */
  def delete(item: WeatherRecord): Either[FarmError, Unit] =
    farm.commit(farm.data.copy(weather = farm.data.weather.filterNot(_.weatherId == item.weatherId)))

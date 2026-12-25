// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

import java.time.LocalDate

/** One farm-wide observation for a calendar date. */
final case class WeatherRecord(weatherId: String, date: LocalDate, weather: String,
                               rainLevel: String, soil: String, notes: String)

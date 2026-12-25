// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

/** A pest-specific rule selected at run time. */
trait PestTreatmentStrategy:
  /** Give a practical check and explain the weather context. */
  def recommend(inspection: PestInspection, weather: WeatherRecord): String

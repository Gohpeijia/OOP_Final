// Goh Pei Jia | 25128737
// ai-assisted: #3
// why: Give each pest rule the same interface so the service can switch rules by pest.
package agridiary.model

/** A pest-specific rule selected at run time. */
trait PestTreatmentStrategy:
  /** Give a practical check and explain the weather context. */
  def recommend(inspection: PestInspection, weather: WeatherRecord): String

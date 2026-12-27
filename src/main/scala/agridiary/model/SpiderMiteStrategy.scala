// Goh Pei Jia | 25128737
// ai-assisted: #3
// why: Use dry soil to prompt an irrigation check alongside leaf inspection.
package agridiary.model

/** Mite checks focus on leaf undersides. */
final class SpiderMiteStrategy extends PestTreatmentStrategy:
  // ai-assisted: #14
  // why: Match the same weather values as the diary and planting checks.
  /** Use dryness to prioritise checking for water stress. */
  override def recommend(inspection: PestInspection, weather: WeatherRecord): String =
    if weather.soil == WeatherRecord.Dry then "Dry conditions can favour mites. Check irrigation and inspect leaf undersides."
    else "Check speckled leaves for webbing and mites underneath. Compare with nearby plants."

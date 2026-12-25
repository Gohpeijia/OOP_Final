// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

/** Mite checks focus on leaf undersides. */
final class SpiderMiteStrategy extends PestTreatmentStrategy:
  /** Use dryness to prioritise checking for water stress. */
  override def recommend(inspection: PestInspection, weather: WeatherRecord): String =
    if weather.soil == "Dry" then "Dry conditions can favour mites. Check irrigation and inspect leaf undersides."
    else "Check speckled leaves for webbing and mites underneath. Compare with nearby plants."

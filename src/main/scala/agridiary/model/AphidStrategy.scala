// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

/** Targets colonies on new growth. */
final class AphidStrategy extends PestTreatmentStrategy:
  /** Choose a check for wet or dry foliage. */
  override def recommend(inspection: PestInspection, weather: WeatherRecord): String =
    if weather.weather == "Rain" then "Check young shoots after the rain. Recount aphids before taking action."
    else "Inspect curled leaves and shoot tips for aphid colonies. Check nearby plants for spread."

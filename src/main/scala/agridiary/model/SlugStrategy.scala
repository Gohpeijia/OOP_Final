// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

/** Slugs shelter under damp debris. */
final class SlugStrategy extends PestTreatmentStrategy:
  /** Prioritise damp areas when looking for shelter. */
  override def recommend(inspection: PestInspection, weather: WeatherRecord): String =
    if weather.soil == "Wet" then "Wet soil favours slug activity. Check bed edges at dusk and remove loose boards."
    else "Look under pots and debris for slugs and slime trails. Recheck at dusk."

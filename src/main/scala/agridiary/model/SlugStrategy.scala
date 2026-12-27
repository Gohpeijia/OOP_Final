// Goh Pei Jia | 25128737
// ai-assisted: #3
// why: Use wet soil to prioritise damp hiding places during slug checks.
package agridiary.model

/** Slugs shelter under damp debris. */
final class SlugStrategy extends PestTreatmentStrategy:
  // ai-assisted: #14
  // why: Match the same weather values as the diary and planting checks.
  /** Prioritise damp areas when looking for shelter. */
  override def recommend(inspection: PestInspection, weather: WeatherRecord): String =
    if weather.soil == WeatherRecord.Wet then "Wet soil favours slug activity. Check bed edges at dusk and remove loose boards."
    else "Look under pots and debris for slugs and slime trails. Recheck at dusk."

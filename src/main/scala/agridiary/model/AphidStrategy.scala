// Goh Pei Jia | 25128737
// ai-assisted: #3
// why: Use rainfall to decide when to inspect young shoots for aphids.
package agridiary.model

/** Targets colonies on new growth. */
final class AphidStrategy extends PestTreatmentStrategy:
  // ai-assisted: #14
  // why: Match the same weather values as the diary and planting checks.
  /** Choose a check for wet or dry foliage. */
  override def recommend(inspection: PestInspection, weather: WeatherRecord): String =
    if weather.isRainy then "Check young shoots after the rain. Recount aphids before taking action."
    else "Inspect curled leaves and shoot tips for aphid colonies. Check nearby plants for spread."

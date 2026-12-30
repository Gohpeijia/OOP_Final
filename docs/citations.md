# External Sources and Citations

## 1. Libraries and Development Tools

| Library    | Version    | Purpose                                         | Licence                            | URL                                                                          |
|------------|------------|-------------------------------------------------|------------------------------------|------------------------------------------------------------------------------|
| Scala      | 3.3.5      | Programming language and standard library       | Apache License 2.0                 | https://www.scala-lang.org/license/                                          |
| ScalaFX    | 21.0.0-R32 | GUI development and observable properties       | BSD 3-Clause                       | https://github.com/scalafx/scalafx                                           |
| OpenJFX    | 21.0.4     | FXML loading, controls, charts and graphics     | GPL v2 with Classpath Exception    | https://github.com/openjdk/jfx                                               |
| MUnit      | 1.0.0      | Automated unit testing                          | Apache License 2.0                 | https://github.com/scalameta/munit                                           |
| sbt        | 2.0.2      | Build automation and dependency management      | Apache License 2.0                 | https://github.com/sbt/sbt                                                   |
| Oracle JDK | 21.0.11    | Java runtime, file handling and date operations | Oracle No-Fee Terms and Conditions | https://www.oracle.com/java/technologies/javase/jdk21-archive-downloads.html |

## 2. Agricultural References

The Planting screen uses five fields from [cropRequirements.csv](../src/main/resources/data/cropRequirements.csv). It uses `crop` to select a row, compares the planting day's temperature with `minTemperatureC` and `maxTemperatureC`, and displays `checklistFocus` and `sourceTitle` in the preparation checklist.

To verify a temperature range, match the title in the app's checklist to the linked title in the table. The **Where to check** column points to the relevant passage.

| Crop     | Temperature range                 | Source title shown in the checklist                                                                | Where to check                          | Licence or copyright notice                                                               |
|----------|-----------------------------------|----------------------------------------------------------------------------------------------------|-----------------------------------------|-------------------------------------------------------------------------------------------|
| Tomato   | 18–32°C (general growing climate) | [Segalanya Tentang Tumbuhan - Tomato](https://fazlisyam.com/tomato/)                               | Second paragraph                        | All rights reserved                                                                       |
| Chilli   | 20–30°C (general growing climate) | [Jabatan Pertanian Malaysia - Pakej Teknologi Cili (2007)](https://fliphtml5.com/pzmjo/gnia/CILI/) | Section 4.1, Faktor Iklim               | © Jabatan Pertanian. All rights reserved                                                  |
| Cucumber | 24–32°C (ideal)                   | [Mudah Tani - Cucumber](https://mudahtani.my/en/crops/timun)                                       | Climate Requirements, Ideal temperature | © 2026 Mudah Tani. All rights reserved. [Terms of Use, §6](https://mudahtani.my/en/terms) |
| Eggplant | 25–35°C (ideal)                   | [Mudah Tani - Terung](https://mudahtani.my/ms/tanaman/eggplant)                                    | Keperluan Iklim, Suhu ideal             | © 2026 Mudah Tani. All rights reserved. [Terms of Use, §6](https://mudahtani.my/en/terms) |

The publications supply the temperature ranges. The project applies its own rules to the planting decision. A temperature outside the range triggers **Caution** unless wet soil or dry soil without irrigation already requires **Postpone**.

## 3. Pest Management and Treatment Advice

The following University of Minnesota Extension guides support the inspection advice on the Treatment screen. The farmer records the action taken and can link a later inspection to compare infestation rates.

| Pest and strategy                   | What the guide supports                                                                                      | Publication and URL                                                                                                                       | Licence or copyright notice                                   |
|-------------------------------------|--------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------|
| Aphids (`AphidStrategy`)            | Check new shoots and the undersides of young leaves for colonies. Curling can be a sign of feeding damage.   | [Aphids in home yards and gardens](https://extension.umn.edu/garden-and-home/yard-and-garden/yard-and-garden-insects/aphids)              | © Regents of the University of Minnesota. All rights reserved |
| Slugs (`SlugStrategy`)              | Look in damp areas in the evening and check under boards, pots and plant debris where slugs hide.            | [Slugs in home gardens](https://extension.umn.edu/garden-and-home/yard-and-garden/yard-and-garden-insects/slugs)                          | © Regents of the University of Minnesota. All rights reserved |
| Spider mites (`SpiderMiteStrategy`) | Hot, dry weather favours spider mites. Inspect the undersides of speckled leaves for mites and fine webbing. | [Twospotted spider mites in home gardens](https://extension.umn.edu/garden-and-home/yard-and-garden/yard-and-garden-insects/spider-mites) | © Regents of the University of Minnesota. All rights reserved |

<!-- // ai-assisted: #18
// why: Distinguish the recorded action in T003 from what its follow-up results can establish. -->
The [treatment records](../src/main/resources/data/treatments.csv) illustrate two actions described in these guides. T001, T003 and T004 record a water spray to dislodge aphids. T002 records the removal of loose boards where slugs can shelter.

This project uses the weather on the inspection date to select a prompt. The editable seven-day reminder and the [follow-up matching rules](../src/main/scala/agridiary/service/FarmValidation.scala) are project design decisions. A lower infestation rate at the next inspection does not establish that the treatment caused the decrease.

## 4. Dataset Sources

<!-- // ai-assisted: #7
// why: The sample IDs in pestInspections.csv and weather.csv follow date order. Later edits keep existing IDs stable. -->
<!-- // ai-assisted: #10
// why: Save plots in the same plots.csv that supplies the plot selectors. -->
<!-- // ai-assisted: #11
// why: Keep edits in pestInspections.csv, weather.csv and treatments.csv visible in the working project. -->
The pest inspection, weather, farm plot and treatment
datasets contain simulated records created for this
project to demonstrate application functionality,
data validation and dashboard analysis.

These records do not represent actual farm observations.

The weather records W001–W042 use simulated daily temperatures added for the demonstration. W043 and W044 contain the demo readings. The user entries are W045 (26 December), W047 (23 December) and W048 (27 December 2026). The inspection file contains 68 original checks and four user entries, P069–P072. Section 2 lists the sources for the crop temperature ranges used for comparison.

## 5. External Code and Assets

No third-party code snippets, images, icons or CSS templates were directly copied into this project.

The [AI interaction log](../ai/interaction_log.md) records AI assistance separately.

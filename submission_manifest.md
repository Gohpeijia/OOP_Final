# PRG2104 submission manifest

**This project** · Goh Pei Jia · 25128737 · Tier 3  
Checklist updated on 31 December 2026.

## Self-reported metrics

| Metric                                                   |  Required |                                                                                                  Measured |
|----------------------------------------------------------|----------:|----------------------------------------------------------------------------------------------------------:|
| FXML views with `fx:controller`                          |       ≥ 4 |                                                                                                         7 |
| UI imports in `model/`                                   |         0 |                                                                                                         0 |
| File I/O or SQL references in `controller/`              |         0 |                                                                                                         0 |
| Classes and traits in `src/main/scala`                   |       ≥ 8 |                                                                                                        31 |
| Unit tests passing                                       |       ≥ 8 |                                                                                                        46 |
| Distinct `// ai-assisted: #N` numbers in `src/`          |       ≥ 5 |                                                                                                        17 |
| Entries in [the interaction log](ai/interaction_log.md)  |      ≥ 12 |                                                                                                        18 |
| Distinct dates in [the development log](docs/dev_log.md) |       ≥ 8 |                                                                                                         7 |
| Words in [the personal reflection](docs/reflection.md)   |   350–700 |                                                                                                       525 |
| Words in [the AI reflection](docs/ai_reflection.md)      |   300–500 |                                                                                                       462 |
| Clean compile with `-Wunused:all` and zero warnings      |       Yes |                                                                                                       Yes |
| B → sub-domain / D → signature feature / C → pattern     | As per ID | B7 → Crop Pest & Weather Diary<br>D7 → Analytics dashboard with live pie and line charts<br>C3 → Strategy |

The development log has 12 entries on seven distinct dates, 21–27 December 2026. The interaction log has 18 entries. Seventeen entry numbers appear in `src/`, and the JavaFX warning in #17 is referenced in `build.sbt`. Word counts include Markdown headings and code, using whitespace as the separator.

## Final verification

The checks ran in a separate copy containing `build.sbt`, `project/build.properties` and `src/` with JDK 21.0.11, Scala 3.3.5 and sbt 2.0.2. The build used the local sbt cache. The default test task skipped unchanged tests, so all three suites were run explicitly.

| Check                                                                                           | Result                                                                    |
|-------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------|
| `sbt clean compile`                                                                             | Passed with zero warnings                                                 |
| `sbt "testOnly agridiary.DiarySuite agridiary.IntegritySuite agridiary.CodeQualitySuite -- +v"` | 27 + 17 + 2 passed, 0 failed, 0 errors                                    |
| `sbt "Test/runMain agridiary.ScreenCheck"`                                                      | Passed for five screens, the plot dialog, both live charts and CSV reload |

### Completed checks

- [x] Build files, Scala sources, seven FXML views, a shared stylesheet, five data tables and tests are present.
- [x] The model and controllers pass the import checks. `FarmService.open` accepts a repository dependency.
- [x] [README.md](README.md) covers setup, running the app, five features, D7, C3 and AI use.
- [x] [Design](docs/design.md), [UML](docs/UML.png), [citations](docs/citations.md), both reflections and the development log are present.
- [x] The README includes the sample dashboard totals and treatment examples.
- [x] The AI reflection includes two before-and-after code reviews.
- [x] All source tag numbers have corresponding entries in Template 2.
- [x] All 18 entries in the [interaction log](ai/interaction_log.md) have matching references in the source or build file.
- [x] The cover page is complete, the ZIP is packaged and the viva is booked.
- [x] Reviewed the dates in the development and AI interaction logs.
- [x] Confirmed the signatures and signing dates on the [declaration](ai/declaration.md) and this manifest.
- [x] Checked that `Project_25128737.zip` contains the latest project files.
- [x] `docs/demo.mp4` runs for 4 minutes 30 seconds and shows all five screens.

The [design notes](docs/design.md#what-i-planned-before-implementation) distinguish the 21 December ScalaFX setup from the 22 December design and implementation work. Entry #17 records the warning retrospectively. The original prompt for the later module-path change remains unverified.

## Submission checks

- [ ] The [development log](docs/dev_log.md) covers 7 of the 8 required dates.
- [ ] Check that the ZIP on Teams matches the latest local version.

## Student confirmation

I have checked the figures and checklist against my final submission.

Student signature: PeiiJiaaa        Date: 27/12/2026

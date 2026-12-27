// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Exercise editing and persistence through the services without changing the working diary.
package agridiary

import agridiary.model.*
import agridiary.service.*
import java.nio.file.{Files, Path}
import java.time.LocalDate
import scala.util.Try
import TestDiary.temp

/** Exercise services without starting the GUI or using the user's working files. */
final class DiarySuite extends munit.FunSuite:
  private val Today = LocalDate.of(2026, 12, 22)
  private val Tomorrow = Today.plusDays(1)
  private def value[A](result: Try[A]): A = result.fold(problem => fail(problem.toString), identity)

  private def repository(directory: Path) =
    new CsvFarmRepository(directory)

  private lazy val sample = temp(dir => value(repository(dir).load()))

  // ai-assisted: #14
  // why: Unit tests and screen tests share isolated fixtures independent of the editable CSV files.
  private def open(failSave: Boolean = false): FarmService =
    value(FarmService.open(new TestDiary.Memory(sample, failSave)))

  private def row(id: String): PestInspection = sample.inspection(id).getOrElse(fail(id))
  private def add(farm: FarmService, affected: String, total: String, notes: String = "") =
    new PestAnalysisService(farm).saveInspection(None, Some(Tomorrow), "Chilli", "Aphids",
      sample.plots.headOption, affected, total, notes)

  test("read the five starting tables and retain unknown counts"):
    assertEquals(sample.inspections.size, 68)
    assertEquals(sample.weather.size, 44)
    assertEquals(sample.plots.size, 3)
    assertEquals(sample.requirements.size, 4)
    assertEquals(sample.treatments.map(_.treatmentId), List("T001", "T002"))
    assertEquals(row("P063").infestationRate(), None)
    assertEquals(row("P067").infestationRate(), Some(0.0))

  // ai-assisted: #7
  // why: Keep the sample chronological while protecting references when a later entry is backdated.
  test("sample IDs follow inspection dates and backdated additions keep existing links"):
    val inspections = sample.inspections
    val dates = inspections.map(_.date)
    assertEquals(dates, dates.sorted)
    assertEquals(inspections.map(_.inspectionId), (1 to inspections.size).toList.map(n => f"P$n%03d"))
    val farm = open()
    val earlier = LocalDate.of(2026, 11, 8)
    val saved = new PestAnalysisService(farm).saveInspection(None, Some(earlier), "Tomato",
      "Aphids", sample.plots.headOption, "1", "10", "Backdated check")
    assert(saved.isRight)
    assertEquals(farm.data.inspection("P069").map(_.date), Some(earlier))
    assertEquals(farm.data.inspections.take(inspections.size), inspections)
    assertEquals(farm.data.treatments, sample.treatments)

  // ai-assisted: #7
  // why: Only the sample is numbered by date. A backdated entry must keep existing IDs stable.
  test("weather sample IDs follow dates and later additions take the next ID"):
    val days = sample.weather
    assertEquals(days.map(_.date), days.map(_.date).sorted)
    assertEquals(days.map(_.weatherId), (1 to days.size).toList.map(n => f"W$n%03d"))
    val farm = open()
    val earlier = LocalDate.of(2026, 11, 8)
    val saved = new WeatherService(farm).saveWeather(None, Some(earlier), "Hot", "", "Dry", "", "33")
    assert(saved.isRight)
    assertEquals(farm.data.weather.find(_.date == earlier).map(_.weatherId), Some("W045"))
    assertEquals(farm.data.weather.take(days.size), days)

  // ai-assisted: #8
  // why: A new plot must keep the same ID through CSV reloads and later inspections.
  test("new plots and linked inspections survive a restart"):
    temp: directory =>
      def reopen = value(FarmService.open(repository(directory)))
      val farm = reopen
      val name = "North, \"Lower\" Bed"
      val created = farm.addPlot("  north, \"lower\" bed  ", "Good", "Full", true, "6.5")
      val plot = created.fold(problem => fail(problem.message), identity)
      assertEquals(plot, FarmPlot("PL004", name, "Good", "Full", true, 6.5, "User"))
      val saved = new PestAnalysisService(farm).saveInspection(None, Some(Tomorrow),
        "Tomato", "Aphids", Some(plot), "1", "5", "")
      assert(saved.isRight)
      val restored = reopen
      assertEquals(restored.data, farm.data)
      assertEquals(restored.data.inspections.last.plotId, Some("PL004"))
      assertEquals(new DashboardService(restored).report(None, None, None, None, Some(plot), "Daily").trend,
        List(Tomorrow -> 1))
      assertEquals(restored.addPlot("South", "Poor", "Shade", false, "7").map(_.plotId), Right("PL005"))
      assertEquals(reopen.data, restored.data)

  // ai-assisted: #9
  // why: Verify that formatting changes names without changing their plot IDs.
  test("old and new plot names use the same capitalisation without changing IDs"):
    temp: directory =>
      val path = directory.resolve("plots.csv")
      val original = value(FarmService.open(repository(directory)))
      assert(original.addPlot("Plot D", "Good", "Full", false, "7").isRight)
      Files.writeString(path, Files.readString(path).replace("Plot D", "plot D"))
      val farm = value(FarmService.open(repository(directory)))
      assertEquals(farm.data.plotName(Some("PL004")), "Plot D")
      assert(farm.addPlot("PLOT d", "Good", "Full", false, "7").isLeft)
      val added = farm.addPlot("north  PLOT e", "Good", "Full", true, "6.5")
      assertEquals(added.map(_.plotName), Right("North Plot E"))
      val csv = Files.readString(path)
      assert(csv.contains("PL004,Plot D,"))
      assert(csv.contains("PL005,North Plot E,"))

  // ai-assisted: #10
  // why: A missing project CSV must not silently select a different copy.
  test("a missing project file cannot be replaced with a different copy"):
    TestDiary.files.foreach: name =>
      temp: directory =>
        val repo = repository(directory)
        val before = value(repo.load())
        val path = directory.resolve(name)
        Files.delete(path)
        assert(repo.load().isFailure)
        assert(repo.save(before).isFailure)
        assert(Files.notExists(path))

  // ai-assisted: #11
  // why: Verify the weather columns and keep the source linked to the original ID.
  test("weather edits preserve the eight-column format and source by ID"):
    temp: directory =>
      val farm = value(FarmService.open(repository(directory)))
      val weather = new WeatherService(farm)
      val record = farm.data.weather.find(_.weatherId == "W044")
      assert(weather.saveWeather(record, Some(Today), "Cloudy", "", "Workable", "Updated", "28").isRight)
      val csv = Files.readString(directory.resolve("weather.csv"))
      assert(csv.linesIterator.next() == "weatherId,date,weather,rainLevel,soil,temperatureC,notes,source")
      assert(csv.contains("W044,2026-12-22,Cloudy,None,Workable,28,Updated,Demo"))
      assert(value(repository(directory).load()).weather == farm.data.weather)

  test("invalid or duplicate plots leave the diary unchanged"):
    val farm = open()
    List(" ", " pLot a ").foreach: name =>
      assert(farm.addPlot(name, "Good", "Full", false, "6.5").isLeft)
    List("", "abc", "-1", "14.1", "NaN", "Infinity").foreach: ph =>
      assert(farm.addPlot("Plot D", "Good", "Full", false, ph).isLeft)
    assert(farm.addPlot("Plot D", "", "Full", true, "6").isLeft)
    assert(farm.addPlot("Plot D", "Good", "", true, "6").isLeft)
    assertEquals(farm.data, sample)

  test("storage failure does not publish a new plot"):
    val farm = open(failSave = true)
    assertEquals(farm.addPlot("Plot D", "Good", "Full", true, "6.5"), Left(FarmError.Storage))
    assertEquals(farm.data, sample)

  // ai-assisted: #5
  // why: Check that both charts count sightings rather than individual affected plants.
  test("both charts count sightings, not zero checks or affected plants"):
    val chart = new DashboardService(open())
    val report = chart.report(None, None, None, None, None, "Weekly")
    assertEquals(report.byPest, Map("Aphids" -> 25, "Slugs" -> 25, "SpiderMites" -> 17))
    assertEquals(report.trend.map(_._2).sum, 67)
    assert(report.trend.forall(_._1.getDayOfWeek.getValue == 1))
    assert(report.summary.contains("320") && report.summary.contains("Rainy days: 12"))

  test("crop and plot filters do not hide farm-wide rain"):
    val report = new DashboardService(open()).report(None, None, Some("Tomato"), Some("Aphids"),
      sample.plots.headOption, "Monthly")
    val matching = sample.inspections.count(row => row.plotId.contains("PL001") && row.crop == "Tomato" &&
      row.pest == "Aphids" && row.affected > 0 && row.date.getMonth == Today.getMonth)
    assertEquals(report.trend, List(Today.withDayOfMonth(1) -> matching))
    assert(report.summary.contains("Rainy days: 12"))

  test("empty, nonnumeric, negative and impossible counts fail without publishing"):
    val farm = open()
    List(("", "12"), ("bad", "7"), ("3", "0"), ("-1", "5"), ("6", "5")).foreach: (affected, total) =>
      assert(add(farm, affected, total).isLeft)
    assertEquals(farm.data, sample)

  test("new records require a plot and a sample size"):
    val pests = new PestAnalysisService(open())
    assert(pests.saveInspection(None, Some(Today), "Tomato", "Slugs", None, "2", "8", "").isLeft)
    assert(add(open(), "1", "").isLeft)

  test("add, edit and delete update the dashboard and grouped lists"):
    val farm = open()
    val pests = new PestAnalysisService(farm)
    val dashboard = new DashboardService(farm)
    def report = dashboard.report(Some(Tomorrow), Some(Tomorrow), None, None, None, "Daily")
    assert(add(farm, "1", "10").isRight)
    val added = farm.data.inspections.last
    assertEquals(report.trend, List(Tomorrow -> 1))
    assertEquals(pests.groupByPest()("Aphids").size, 26)
    assert(pests.saveInspection(Some(added), Some(Tomorrow), "Chilli", "Aphids",
      sample.plots.headOption, "0", "10", "checked").isRight)
    assert(report.byPest.isEmpty && report.trend.isEmpty)
    assert(pests.delete(added).isRight)
    assertEquals(farm.data, sample)

  test("failed disk write leaves state unchanged"):
    val farm = open(failSave = true)
    assertEquals(add(farm, "2", "10"), Left(FarmError.Storage))
    assertEquals(farm.data, sample)

  // ai-assisted: #2
  // why: Distinguish editing a weather record from adding a duplicate date.
  test("editing today's weather is allowed and duplicates are blocked"):
    val farm = open()
    val weather = new WeatherService(farm)
    val today = farm.data.weather.find(_.date == Today)
    assert(weather.saveWeather(None, Some(Today), "Rain", "Light", "Dry", "", "26").isLeft)
    assert(weather.saveWeather(today, Some(Today), "Rain", "Heavy", "Dry", "", "24").isRight)
    assertEquals(farm.data.weather.find(_.date == Today).map(_.soil), Some("Wet"))
    assert(weather.saveWeather(None, Some(Tomorrow), "Hot", "Light", "Dry", "", "32").isRight)
    assertEquals(farm.data.weather.last.rainLevel, "None")

  // ai-assisted: #3
  // why: Adding a plot alone must not make an unknown sampling method comparable.
  test("a plot alone cannot identify the sampling method, but a confirmed method enables matching"):
    temp: directory =>
      val farm = value(FarmService.open(repository(directory)))
      val pests = new PestAnalysisService(farm)
      val treatments = new TreatmentService(farm)
      val actionDay = LocalDate.of(2026, 12, 21)
      val plot = farm.data.plots.find(_.plotId == "PL002")
      def original = farm.data.inspection("P052").getOrElse(fail("Missing P052"))
      def update(method: Option[String]) =
        pests.saveInspection(Some(original), Some(original.date), "Cucumber", "Slugs",
          plot, "4", "20", "Rechecked", method)
      assert(update(None).isRight)
      assertEquals(original.inspectionMethod, "")
      assert(treatments.candidates(original, actionDay).isEmpty)
      assert(update(Some("Random sample")).isRight)
      assert(treatments.candidates(original, actionDay).exists(_.inspectionId == "P067"))
      assertEquals(value(repository(directory).load()).inspection("P052"), Some(original))

  test("full and systematic inspections reload and only match their own sampling method"):
    temp: directory =>
      val farm = value(FarmService.open(repository(directory)))
      val pests = new PestAnalysisService(farm)
      val methods = List("Full inspection", "Systematic sampling")
      for day <- List(Today, Tomorrow); method <- methods do
        assert(pests.saveInspection(None, Some(day), "Tomato", "Aphids", farm.data.plots.headOption,
          "2", "20", "", Some(method)).isRight)
      val reopened = value(FarmService.open(repository(directory)))
      val treatments = new TreatmentService(reopened)
      val initial = reopened.data.inspections.takeRight(4).take(2)
      assertEquals(initial.map(_.inspectionMethod), methods)
      initial.foreach: first =>
        val matches = treatments.candidates(first, Today)
        assertEquals(matches.map(_.inspectionMethod), List(first.inspectionMethod))

  test("the action date is excluded and the following day is eligible"):
    val farm = open()
    val first = row("P059")
    val check = row("P066")
    val treatments = new TreatmentService(farm)
    assert(!treatments.candidates(first, check.date).contains(check))
    assert(treatments.candidates(first, check.date.minusDays(1)).contains(check))

  test("protect both ends of treatment links"):
    val pests = new PestAnalysisService(open())
    assert(pests.delete(row("P059")).isLeft)
    assert(pests.delete(row("P066")).isLeft)

  // ai-assisted: #3
  // why: Distinguish relative reduction from the percentage-point change.
  test("T001 separates percentage points from relative reduction"):
    val service = new TreatmentService(open())
    assertEquals(service.compareRates(row("P059"), row("P066")), Some(-15.0))
    assert(service.outcome(row("P059"), Some(row("P066"))).contains("60.0%"))
    assert(service.outcome(row("P064"), None).contains("pending"))
    assertEquals(service.compareRates(row("P059"), row("P067")), None)

  test("the selected pest and available weather determine advice"):
    val service = new TreatmentService(open())
    assert(service.recommend(row("P059")).contains("aphid"))
    assert(service.recommend(row("P060")).contains("slug"))
    assert(service.recommend(row("P064")).contains("mite"))
    assert(service.recommend(row("P064").copy(date = Tomorrow)).contains("No weather"))

  // ai-assisted: #4
  // why: Check that the selected soil observation overrides a weather estimate.
  test("a direct soil check overrides weather and missing dates are acknowledged"):
    val service = new PlantingService(open())
    val plot = sample.plots.head
    val crop = sample.requirements.head
    assert(service.assessPlot(crop, plot, Tomorrow, service.soilChecks.head).startsWith("Insufficient"))
    assert(service.assessPlot(crop, plot, Today, "Wet").startsWith("Postpone"))
    assert(service.assessPlot(crop, plot, Tomorrow, "Workable").startsWith("Insufficient"))
    assert(service.assessPlot(crop, plot, Today, "Workable").startsWith("Suitable"))
    val checklist = service.buildChecklist(sample.requirements.head, plot, Today, service.methods.head)
    assert(checklist.exists(_.contains("Aphids")))

  test("planting checks both limits and changes verdict with the selected crop"):
    val farm = open()
    val weather = new WeatherService(farm)
    val planting = new PlantingService(farm)
    val cucumber = sample.requirements.find(_.crop == "Cucumber").getOrElse(fail("Missing cucumber"))
    val eggplant = sample.requirements.find(_.crop == "Eggplant").getOrElse(fail("Missing eggplant"))
    val plot = sample.plots.head
    def record(degrees: String): Unit =
      assert(weather.saveWeather(farm.data.weatherOn(Today), Some(Today), "Cloudy", "", "Workable", "", degrees).isRight)
    def verdict(crop: CropRequirement): String = planting.assessPlot(crop, plot, Today, planting.soilChecks.head)
    List("24", "32").foreach: limit =>
      record(limit)
      assert(verdict(cucumber).startsWith("Suitable"))
    record("23.9")
    assert(verdict(cucumber).startsWith("Caution"))
    record("33")
    assert(verdict(cucumber).startsWith("Caution"))
    assert(verdict(eggplant).startsWith("Suitable"))
    assert(planting.assessPlot(cucumber, plot, Today, "Workable").contains("outside"))
    assert(planting.assessPlot(cucumber, plot, Today, "Wet").startsWith("Postpone"))
    assert(planting.assessPlot(cucumber, plot.copy(irrigationAvailable = false), Today, "Dry").startsWith("Postpone"))
    assert(planting.buildChecklist(cucumber, plot, Today, planting.methods.head).exists(_.contains("33 °C is outside")))

  test("temperatures are required for new and edited records even when notes mention degrees"):
    temp: directory =>
      val store = repository(directory)
      val farm = value(FarmService.open(store))
      val weather = new WeatherService(farm)
      def save(reading: String) =
        weather.saveWeather(farm.data.weatherOn(Tomorrow), Some(Tomorrow), "Hot", "", "Workable", "around 32", reading)
      List("", "  ", "abc", "NaN", "Infinity").foreach(input => assert(save(input).isLeft))
      assertEquals(farm.data.weatherOn(Tomorrow), None)
      assert(save(" 27.5 ").isRight)
      assertEquals(value(store.load()).weatherOn(Tomorrow).map(_.temperatureC), Some(27.5))
      assert(save("34").isRight)
      assert(save("").isLeft)
      assertEquals(value(store.load()).weatherOn(Tomorrow).map(_.temperatureC), Some(34.0))
      assertEquals(farm.data.weatherOn(Tomorrow).map(_.temperatureC), Some(34.0))

  test("reopen three edited CSV files including quotes, commas and non-ASCII notes"):
    temp: directory =>
      def contents = TestDiary.files.map(name => name -> Files.readString(directory.resolve(name))).toMap
      val before = contents
      def reopen = value(FarmService.open(repository(directory)))
      val farm = reopen
      val note = "Check, \"north\" plot · 番茄"
      assert(add(farm, "2", "12", note).isRight)
      assert(new WeatherService(farm).saveWeather(None, Some(Tomorrow), "Rain", "Light", "Dry", note, "26").isRight)
      assert(new TreatmentService(farm).record(None, Some(row("P059")), Some(Today.minusDays(1)),
        "Checked, again", Some(row("P066")), Some(Tomorrow), note).isRight)
      assertEquals(reopen.data, farm.data)
      assertEquals(reopen.data.weather.last.soil, "Partially Wet")
      val after = contents
      assertEquals(after.keySet.filter(name => before(name) != after(name)),
        Set("pestInspections.csv", "weather.csv", "treatments.csv"))
      assertEquals(scala.util.Using.resource(Files.list(directory))(_.count()), 5L)

  test("bad CSV is reported instead of silently replacing saved data"):
    temp: directory =>
      val path = directory.resolve("weather.csv")
      Files.writeString(path, "weatherId,date\nW001,broken\n")
      assert(repository(directory).load().isFailure)
      assert(Files.readString(path).contains("broken"))

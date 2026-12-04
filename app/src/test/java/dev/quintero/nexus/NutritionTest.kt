package dev.quintero.nexus

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.feature.nutrition.GeminiPlateAiAnalyzer
import dev.quintero.nexus.feature.nutrition.MealType
import dev.quintero.nexus.feature.nutrition.NutritionActivityLevel
import dev.quintero.nexus.feature.nutrition.NutritionDailyMetricDto
import dev.quintero.nexus.feature.nutrition.NutritionDailyMetricEntity
import dev.quintero.nexus.feature.nutrition.NutritionDomainHelper
import dev.quintero.nexus.feature.nutrition.NutritionGoalType
import dev.quintero.nexus.feature.nutrition.NutritionMealLogDto
import dev.quintero.nexus.feature.nutrition.NutritionMealLogEntity
import dev.quintero.nexus.feature.nutrition.NutritionProfileDto
import dev.quintero.nexus.feature.nutrition.NutritionProfileEntity
import dev.quintero.nexus.feature.nutrition.NutritionRepository
import dev.quintero.nexus.feature.nutrition.OpenFoodFactsClient
import dev.quintero.nexus.sync.MisCosasSyncEngine
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NutritionTest {

    private lateinit var context: Context
    private lateinit var db: NexusDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NexusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun domainHelper_calculatesMifflinTargetsAndScalesProductGrams() {
        val profile = NutritionDomainHelper.calculateTargets(
            weightKg = 80.0,
            targetWeightKg = 75.0,
            heightCm = 180,
            ageYears = 25,
            activity = NutritionActivityLevel.MODERATE,
            goal = NutritionGoalType.DEFICIT
        )
        // BMR = 800 + 1125 - 125 + 5 = 1805
        // TDEE = 1805 * 1.55 = 2798 -> Deficit (-400) = 2398 kcal
        assertEquals(2398, profile.dailyCalorieGoal)
        assertEquals(168, profile.proteinGoalG)
        assertEquals(3040, profile.waterGoalMl)

        val surplusProfile = NutritionDomainHelper.calculateTargets(
            weightKg = 78.0,
            targetWeightKg = 84.0,
            heightCm = 180,
            ageYears = 24,
            activity = NutritionActivityLevel.ACTIVE,
            goal = NutritionGoalType.BULK_HIGH,
            customDailyCalories = 3150
        )
        assertEquals(3150, surplusProfile.dailyCalorieGoal)
        assertTrue(surplusProfile.carbsGoalG >= 380)

        val offClient = OpenFoodFactsClient()
        val oats = offClient.offlineSpanishCatalog.first { it.barcode == "4008713700626" }
        val (kcal, pro, carb, fat) = NutritionDomainHelper.scaleProductForGrams(oats, 50)
        assertEquals(186, kcal)
        assertEquals(7, pro)
        assertEquals(30, carb)
        assertEquals(4, fat)
    }

    @Test
    fun openFoodFactsClient_parsesApiJsonAndSearchesOfflineCatalog() = runBlocking {
        val client = OpenFoodFactsClient()
        val sampleJson = JSONObject(
            """
            {
              "product_name_es": "Queso Fresco Batido 0%",
              "brands": "Hacendado",
              "nutriscore_grade": "a",
              "serving_quantity": 125,
              "nutriments": {
                "energy-kcal_100g": 46.0,
                "proteins_100g": 8.1,
                "carbohydrates_100g": 3.5,
                "fat_100g": 0.1
              }
            }
            """.trimIndent()
        )
        val parsed = client.parseProductJson("8480000105000", sampleJson)
        assertEquals("Queso Fresco Batido 0%", parsed.name)
        assertEquals("Hacendado", parsed.brand)
        assertEquals("A", parsed.nutriScore)
        assertEquals(46, parsed.caloriesPer100g)
        assertEquals(8, parsed.proteinPer100g)
        assertEquals(125, parsed.servingGramsDefault)

        val searchRes = client.searchProductsByName("avena")
        assertTrue(searchRes.isSuccess)
        assertTrue(searchRes.getOrNull().orEmpty().any { it.name.contains("Avena", ignoreCase = true) })
    }

    @Test
    fun geminiAnalyzer_parsesStructuredJsonAndSupportsSmartFallback() = runBlocking {
        val analyzer = GeminiPlateAiAnalyzer()
        val rawGeminiResponse = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\"dishName\":\"Pechuga de Pollo con Batata Asada\",\"estimatedTotalGrams\":360,\"totalCalories\":510,\"proteinGrams\":45,\"carbsGrams\":58,\"fatGrams\":9,\"detectedIngredients\":[\"Pollo a la plancha (180g)\",\"Batata asada (180g)\"],\"confidenceNote\":\"Alto en proteína magra\"}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = analyzer.parseGeminiGenerateContentResponse(rawGeminiResponse)
        assertNotNull(parsed)
        assertEquals("Pechuga de Pollo con Batata Asada", parsed?.dishName)
        assertEquals(510, parsed?.totalCalories)
        assertEquals(45, parsed?.proteinGrams)
        assertEquals(2, parsed?.detectedIngredients?.size)

        val fallback = analyzer.analyzePlatePhoto(
            bitmap = null,
            userHint = "Poke de salmón, quinoa y aguacate",
            apiKey = ""
        )
        assertTrue(fallback.isSuccess)
        assertEquals(615, fallback.getOrNull()?.totalCalories)

        // Test OCR parsing of a back-of-package Nutrition Table
        val sampleBackLabelOcr = """
            INFORMACIÓN NUTRICIONAL por 100 g
            Valor energético 1335 kJ / 316 kcal
            Grasas 7,5 g
            de las cuales saturadas 1,1 g
            Hidratos de carbono 52,0 g
            de los cuales azúcares 2,4 g
            Proteínas 8,6 g
            Sal 1,2 g
        """.trimIndent()
        val labelResult = analyzer.parseNutritionTableFromOcrText(
            rawOcrText = sampleBackLabelOcr,
            userHint = "Tortitas de trigo"
        )
        assertNotNull(labelResult)
        assertEquals(316, labelResult?.totalCalories)
        assertEquals(9, labelResult?.proteinGrams)
        assertEquals(52, labelResult?.carbsGrams)
        assertEquals(8, labelResult?.fatGrams)

        // Test OCR identification of the Almendras 0% Sal Añadida 200g front package
        val almondsFrontOcr = "0% SAL AÑADIDA ADICIONADO 200g SIN GLUTEN"
        val almondsResult = analyzer.analyzeBitmapWithOcrAndOpenFoodFacts(
            ocrText = almondsFrontOcr,
            userHint = ""
        )
        assertNotNull(almondsResult)
        assertTrue(almondsResult?.dishName?.contains("Almendras", ignoreCase = true) == true)
        assertEquals(179, almondsResult?.totalCalories) // 30g serving of 598 kcal/100g almonds = 179 kcal

        // Test EAN extraction from QR URLs and Tortitas barcode 8480012029107
        val offClient = OpenFoodFactsClient()
        assertEquals(
            "8480012029107",
            offClient.extractEanFromRawCode("https://www.grupoifa.es/producto/8480012029107?qr=1")
        )
        val tortitasRes = offClient.fetchProductByBarcode("8480012029107")
        assertTrue(tortitasRes.isSuccess)
        assertTrue(tortitasRes.getOrNull()?.name?.contains("Tortitas", ignoreCase = true) == true)
    }

    @Test
    fun repository_seedsPersistsAndRoundtripsBackupJson() = runBlocking {
        val repo = NutritionRepository(context, db.nutritionDao())
        repo.ensureSeededIfEmpty()

        val initialMeals = repo.getAllMealLogs()
        val initialProfile = repo.getProfileOrDefault()
        assertTrue("Expected seeded meals", initialMeals.size >= 2)
        assertTrue(initialProfile.dailyCalorieGoal >= 1200)

        val customMeal = NutritionMealLogEntity(
            id = "meal-custom-1",
            dateIso = "2026-11-14",
            mealType = MealType.DINNER.name,
            foodName = "Salmón al horno con espárragos",
            brandOrSource = "Gemini IA",
            servingGrams = 310,
            calories = 490,
            proteinG = 42,
            carbsG = 12,
            fatG = 28,
            nutriScore = "A"
        )
        repo.saveMealLog(customMeal)
        repo.saveDailyMetric(
            NutritionDailyMetricEntity(
                dateIso = "2026-11-14",
                waterMl = 2250,
                loggedWeightKg = 77.6
            )
        )

        val allMealsAfter = repo.getAllMealLogs()
        val allMetricsAfter = repo.getAllDailyMetrics()
        assertTrue(allMealsAfter.any { it.id == "meal-custom-1" })

        val json = repo.exportBackupJson(initialProfile, allMealsAfter, allMetricsAfter)
        db.nutritionDao().deleteAllMealLogs()
        assertTrue(repo.getAllMealLogs().isEmpty())

        val importRes = repo.importBackupJson(json)
        assertTrue(importRes.isSuccess)
        assertEquals(allMealsAfter.size, importRes.getOrNull())
        assertTrue(repo.getAllMealLogs().any { it.id == "meal-custom-1" && it.calories == 490 })
    }

    @Test
    fun migration4To5_matchesCompiledRoomSchema() {
        val roomColsProfile = readTableColumns(db.openHelper.writableDatabase, "nutrition_profile")
        val roomColsMeals = readTableColumns(db.openHelper.writableDatabase, "nutrition_meal_logs")
        val roomColsMetrics = readTableColumns(db.openHelper.writableDatabase, "nutrition_daily_metrics")

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(sqDb: SupportSQLiteDatabase) {
                        sqDb.execSQL("CREATE TABLE IF NOT EXISTS night_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL)")
                    }

                    override fun onUpgrade(sqDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.use {
            val rawDb = it.writableDatabase
            NexusDatabase.MIGRATION_4_5.migrate(rawDb)

            assertEquals(roomColsProfile, readTableColumns(rawDb, "nutrition_profile"))
            assertEquals(roomColsMeals, readTableColumns(rawDb, "nutrition_meal_logs"))
            assertEquals(roomColsMetrics, readTableColumns(rawDb, "nutrition_daily_metrics"))
        }
    }

    @Test
    fun openFoodFactsClient_extractsEanFromGs1QrUrlsAndBarcodes() {
        val client = OpenFoodFactsClient()
        assertEquals("8480000105042", client.extractEanFromRawCode("8480000105042"))
        assertEquals("8480000105042", client.extractEanFromRawCode("01084800001050421526123110LOTE42"))
        assertEquals("8480000105042", client.extractEanFromRawCode("]Q3(01)08480000105042(15)261231"))
        assertEquals("8480000105042", client.extractEanFromRawCode("https://id.gs1.org/01/08480000105042/10/ABC"))
        assertNull(client.extractEanFromRawCode("https://example.com/carta-restaurante"))
    }

    @Test
    fun openFoodFactsClient_parsesDirectQrNutritionJsonAndTextPayloads() {
        val client = OpenFoodFactsClient()

        val jsonProduct = client.parseDirectQrNutritionPayload(
            """{"name":"Bowl Pollo Teriyaki","kcal":165,"protein":18,"carbs":14,"fat":4,"grams":320}"""
        )
        assertNotNull(jsonProduct)
        assertEquals("Bowl Pollo Teriyaki", jsonProduct?.name)
        assertEquals(165, jsonProduct?.caloriesPer100g)
        assertEquals(18, jsonProduct?.proteinPer100g)
        assertEquals(14, jsonProduct?.carbsPer100g)
        assertEquals(4, jsonProduct?.fatPer100g)
        assertEquals(320, jsonProduct?.servingGramsDefault)

        val textProduct = client.parseDirectQrNutritionPayload(
            "Tupper Arroz con Pavo\n148 kcal | Prot: 16g | Carbs: 17g | Grasas: 2g"
        )
        assertNotNull(textProduct)
        assertEquals("Tupper Arroz con Pavo", textProduct?.name)
        assertEquals(148, textProduct?.caloriesPer100g)
        assertEquals(16, textProduct?.proteinPer100g)
        assertEquals(17, textProduct?.carbsPer100g)
        assertEquals(2, textProduct?.fatPer100g)
    }

    @Test
    fun syncEngine_mergesNutritionWithLwwAndMealTombstones() {
        val topicA = MisCosasSyncEngine.deriveNutritionTopic("user@example.com", "dGVzdC1rZXk=")
        val topicB = MisCosasSyncEngine.deriveNutritionTopic("  USER@example.com ", "dGVzdC1rZXk=")
        assertTrue(topicA.startsWith("nexus_nutrition_"))
        assertEquals(topicA, topicB)

        val localProfile = NutritionProfileEntity(
            weightKg = 75.0,
            targetWeightKg = 77.0,
            dailyCalorieGoal = 2400,
            updatedAtMillis = 100L
        )
        val remoteProfile = NutritionProfileDto(
            weightKg = 76.2,
            targetWeightKg = 78.0,
            dailyCalorieGoal = 2850,
            proteinGoalG = 170,
            carbsGoalG = 350,
            fatGoalG = 85,
            waterGoalMl = 3000,
            updatedAtMillis = 500L
        )

        val localMeals = listOf(
            NutritionMealLogEntity(
                id = "m-1",
                dateIso = "2026-11-24",
                foodName = "Avena local",
                calories = 320,
                updatedAtMillis = 100L
            ),
            NutritionMealLogEntity(
                id = "m-delete",
                dateIso = "2026-11-24",
                foodName = "Snack borrado",
                calories = 150,
                updatedAtMillis = 200L
            )
        )
        val remoteMeals = listOf(
            NutritionMealLogDto(
                id = "m-1",
                dateIso = "2026-11-24",
                foodName = "Avena con whey",
                calories = 460,
                proteinG = 34,
                updatedAtMillis = 400L
            ),
            NutritionMealLogDto(
                id = "m-2",
                dateIso = "2026-11-24",
                foodName = "Salmón con arroz",
                calories = 710,
                proteinG = 46,
                updatedAtMillis = 450L
            )
        )
        val localMetrics = listOf(
            NutritionDailyMetricEntity(
                dateIso = "2026-11-24",
                waterMl = 1200,
                updatedAtMillis = 100L
            )
        )
        val remoteMetrics = listOf(
            NutritionDailyMetricDto(
                dateIso = "2026-11-24",
                waterMl = 2250,
                loggedWeightKg = 76.2,
                updatedAtMillis = 600L
            )
        )

        val result = MisCosasSyncEngine.mergeNutrition(
            localProfile = localProfile,
            localMealLogs = localMeals,
            localDailyMetrics = localMetrics,
            localTombstones = mapOf("m-delete" to 900L),
            remoteProfile = remoteProfile,
            remoteMealLogs = remoteMeals,
            remoteDailyMetrics = remoteMetrics,
            remoteTombstones = emptyMap()
        )

        assertTrue(result.changedLocal)
        assertFalse(result.shouldPushBack)
        assertEquals(2850, result.mergedProfile.dailyCalorieGoal)
        assertEquals(76.2, result.mergedProfile.weightKg, 0.01)
        assertEquals(2, result.mergedMealLogs.size)
        assertNull(result.mergedMealLogs.find { it.id == "m-delete" })
        assertEquals("Avena con whey", result.mergedMealLogs.first { it.id == "m-1" }.foodName)
        assertEquals(2250, result.mergedDailyMetrics.first { it.dateIso == "2026-11-24" }.waterMl)
        assertTrue(result.mergedTombstones.containsKey("m-delete"))
    }

    @Test
    fun geminiAnalyzer_skipsThoughtPartsParsesItemizedFoodsAndRanksDiscoveredModels() {
        val analyzer = GeminiPlateAiAnalyzer()

        val responseWithThoughtAndItems = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "thought": true,
                        "text": "Veo un plato blanco con 4 filetes de pechuga de pollo a la plancha..."
                      },
                      {
                        "text": "```json\n{\"dishName\":\"Pechuga de pollo a la plancha con patata cocida\",\"visualDescription\":\"Plato blanco con 4 filetes de pechuga de pollo dorados a la plancha y un plato aparte con patata cocida en trozos.\",\"estimatedTotalGrams\":340,\"totalCalories\":435,\"proteinGrams\":52,\"carbsGrams\":32,\"fatGrams\":9,\"confidencePercent\":92,\"items\":[{\"name\":\"Filetes de pechuga de pollo a la plancha\",\"quantityLabel\":\"4 filetes medianos\",\"estimatedGrams\":220,\"calories\":330,\"proteinGrams\":49,\"carbsGrams\":0,\"fatGrams\":8},{\"name\":\"Patata cocida\",\"quantityLabel\":\"1 ración pequeña\",\"estimatedGrams\":120,\"calories\":105,\"proteinGrams\":3,\"carbsGrams\":32,\"fatGrams\":1}],\"confidenceNote\":\"Estimación visual de pechuga sin rebozar.\"}\n```"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = analyzer.parseGeminiGenerateContentResponse(
            rawResponseJson = responseWithThoughtAndItems,
            modelUsed = "gemini-3.5-flash-lite"
        )
        assertNotNull(parsed)
        assertEquals("Pechuga de pollo a la plancha con patata cocida", parsed?.dishName)
        assertTrue(parsed?.visualDescription?.contains("4 filetes") == true)
        assertEquals("gemini-3.5-flash-lite", parsed?.modelUsed)
        assertEquals(92, parsed?.confidencePercent)
        assertEquals(2, parsed?.itemizedFoods?.size)
        assertEquals("4 filetes medianos", parsed?.itemizedFoods?.first()?.quantityLabel)
        assertEquals(220, parsed?.itemizedFoods?.first()?.estimatedGrams)
        assertEquals(2, parsed?.detectedIngredients?.size)
        assertTrue(parsed?.detectedIngredients?.first()?.contains("4 filetes medianos") == true)

        val modelsJson = """
            {
              "models": [
                { "name": "models/text-embedding-004", "supportedGenerationMethods": ["embedContent"] },
                { "name": "models/gemini-2.5-flash-preview-tts", "supportedGenerationMethods": ["generateContent"] },
                { "name": "models/gemini-2.0-flash", "supportedGenerationMethods": ["generateContent"] },
                { "name": "models/gemini-2.5-flash", "supportedGenerationMethods": ["generateContent"] },
                { "name": "models/gemini-4-hydrogen", "supportedGenerationMethods": ["generateContent"] },
                { "name": "models/gemini-3.5-flash-lite", "supportedGenerationMethods": ["generateContent"] }
              ]
            }
        """.trimIndent()

        val ranked = analyzer.rankDiscoveredModelsFromJson(modelsJson)
        assertFalse(ranked.any { it.contains("embedding") || it.contains("tts") || it.contains("2.0") })
        assertEquals("gemini-3.5-flash-lite", ranked.first())
        assertTrue(ranked.contains("gemini-4-hydrogen"))
        assertTrue(ranked.contains("gemini-2.5-flash"))
    }

    @Test
    fun domainHelper_rescalesMealsExtractsRecentsDetectsSmartQueriesAndMacroSplits() {
        val baseEntry = NutritionMealLogEntity(
            id = "m-base",
            dateIso = "2026-12-04",
            mealType = MealType.LUNCH.name,
            foodName = "Pechuga a la plancha",
            brandOrSource = "Gemini IA · Foto",
            servingGrams = 200,
            calories = 330,
            proteinG = 62,
            carbsG = 0,
            fatG = 8,
            ingredientsSummary = "Pollo 200g",
            updatedAtMillis = 500L
        )
        val scaledHalf = NutritionDomainHelper.rescaleMealLogForGrams(baseEntry, 100)
        assertEquals(100, scaledHalf.servingGrams)
        assertEquals(165, scaledHalf.calories)
        assertEquals(31, scaledHalf.proteinG)
        assertEquals(4, scaledHalf.fatG)

        val clampedMin = NutritionDomainHelper.rescaleMealLogForGrams(baseEntry, 0)
        assertEquals(1, clampedMin.servingGrams)
        val clampedMax = NutritionDomainHelper.rescaleMealLogForGrams(baseEntry, 9000)
        assertEquals(5000, clampedMax.servingGrams)

        val logs = listOf(
            baseEntry,
            baseEntry.copy(id = "m-old", calories = 310, updatedAtMillis = 100L),
            baseEntry.copy(
                id = "m-scan-1",
                foodName = "Yogur +Proteínas",
                brandOrSource = "Hacendado · EAN",
                servingGrams = 120,
                calories = 62,
                barcode = "8480000105042",
                ingredientsSummary = "",
                updatedAtMillis = 400L
            ),
            baseEntry.copy(
                id = "m-scan-old",
                foodName = "Yogur +Proteínas",
                brandOrSource = "Hacendado · EAN",
                servingGrams = 120,
                calories = 60,
                barcode = "8480000105042",
                ingredientsSummary = "",
                updatedAtMillis = 200L
            ),
            baseEntry.copy(
                id = "m-ai-2",
                foodName = "Salmón con arroz",
                brandOrSource = "Gemini Vision",
                servingGrams = 340,
                calories = 540,
                barcode = "",
                ingredientsSummary = "",
                updatedAtMillis = 600L
            ),
            baseEntry.copy(
                id = "m-ai-2-dup",
                foodName = "  salmón con arroz  ",
                brandOrSource = "Gemini IA",
                servingGrams = 170,
                calories = 270,
                barcode = "",
                ingredientsSummary = "",
                updatedAtMillis = 300L
            )
        )

        val recents = NutritionDomainHelper.extractRecentUniqueFoods(logs, limit = 8)
        // Deduplicates (foodName, servingGrams) keeping latest (m-base replaces m-old; m-scan-1 replaces m-scan-old;
        // m-ai-2 and m-ai-2-dup differ in servingGrams so both appear)
        assertEquals(4, recents.size)
        assertEquals(330, recents.first { it.foodName == "Pechuga a la plancha" }.calories)
        assertEquals(62, recents.first { it.foodName == "Yogur +Proteínas" }.calories)

        val aiPlates = NutritionDomainHelper.extractRecentAiPlates(logs, limit = 5)
        assertEquals(2, aiPlates.size)
        assertEquals("Salmón con arroz", aiPlates.first().foodName)

        val scanned = NutritionDomainHelper.extractRecentScannedBarcodes(logs, limit = 6)
        assertEquals(1, scanned.size)
        assertEquals("m-scan-1", scanned.first().id)

        assertTrue(NutritionDomainHelper.looksLikeBarcodeOrQrPayload("8480000105042"))
        assertTrue(NutritionDomainHelper.looksLikeBarcodeOrQrPayload("https://id.gs1.org/01/08480000105042"))
        assertTrue(NutritionDomainHelper.looksLikeBarcodeOrQrPayload("(01)08480000105042"))
        assertTrue(NutritionDomainHelper.looksLikeBarcodeOrQrPayload("{\"name\":\"Test\",\"kcal\":120}"))
        assertFalse(NutritionDomainHelper.looksLikeBarcodeOrQrPayload("yogur griego"))
        assertFalse(NutritionDomainHelper.looksLikeBarcodeOrQrPayload("123"))
        assertFalse(NutritionDomainHelper.looksLikeBarcodeOrQrPayload("   "))

        val (pPct, cPct, fPct) = NutritionDomainHelper.computeMacroCalorieSplitPercent(
            proteinG = 180,
            carbsG = 240,
            fatG = 80
        )
        assertEquals(100, pPct + cPct + fPct)
        assertEquals(30, pPct)
        assertEquals(40, cPct)
        assertEquals(30, fPct)

        val (zP, zC, zF) = NutritionDomainHelper.computeMacroCalorieSplitPercent(0, 0, 0)
        assertEquals(100, zP + zC + zF)
    }

    private fun readTableColumns(db: SupportSQLiteDatabase, tableName: String): Map<String, String> {
        val map = linkedMapOf<String, String>()
        db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            val typeIdx = cursor.getColumnIndex("type")
            val notNullIdx = cursor.getColumnIndex("notnull")
            val pkIdx = cursor.getColumnIndex("pk")
            while (cursor.moveToNext()) {
                val colName = cursor.getString(nameIdx)
                val colSpec = "${cursor.getString(typeIdx)}|nn=${cursor.getInt(notNullIdx)}|pk=${cursor.getInt(pkIdx)}"
                map[colName] = colSpec
            }
        }
        return map
    }
}

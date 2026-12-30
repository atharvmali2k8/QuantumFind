package com.example.ai

import android.util.Log
import com.example.model.CampusZones
import com.example.model.ItemCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiIntakeService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val EXPLICIT_SIZE_CAPACITY_REGEX = Regex(
    """\b(\d+(?:\.\d+)?\s*(?:ml|mL|l|L|litre|litres|liter|liters|cm|mm|inch|inches|in|ft|kg|g)|half\s+(?:a\s+)?lit(?:re|er)|quarter\s+(?:a\s+)?lit(?:re|er)|a[345]|bifold|trifold|pocket[- ]?sized|mini|small|medium|large|compact|slim|tall|short|round|cylindrical|rectangular|square|flat)\b""",
    RegexOption.IGNORE_CASE,
)

enum class ExtractionSource {
    GEMINI,
    LOCAL_FALLBACK,
}

data class AiIntakeResult(
    val itemName: String,
    val category: ItemCategory,
    val primaryColor: String,
    val shapeSize: String,
    val identifiableTrait: String,
    val knowsArea: Boolean,
    val campusZone: String?,
    val exactSubLocation: String = "",
    val radiusMeters: Int,
    val followUpMessage: String,
    val missingFields: List<String>,
    val filledFieldKeys: Set<String>,
    val source: ExtractionSource,
)

object AiIntakeService {
    private val validZones = CampusZones.zones

    private val intakeSchema = Schema.obj(
        properties = mapOf(
            "itemName" to Schema.string(
                description = "Short item title using ONLY words stated by the user (e.g., 'Black Wallet', 'Blue Bottle', 'Calculator'). Never invent brands, materials, or capacities."
            ),
            "category" to Schema.enumeration(
                values = ItemCategory.entries.map { it.name },
                description = "Best matching category enum name"
            ),
            "primaryColor" to Schema.string(
                description = "ONLY the exact primary color explicitly stated by the user, or empty string if none was mentioned.",
                nullable = true
            ),
            "shapeSize" to Schema.string(
                description = "ONLY explicit size, capacity, measurement, or shape stated by the user (e.g., '500ml', 'half litre' -> '500ml', 'small'). NEVER infer, guess, or invent defaults. Empty string if omitted.",
                nullable = true
            ),
            "colorShape" to Schema.string(
                description = "Combined factual color/size/shape ONLY from what the user explicitly stated (e.g., 'Blue, 500ml'). Empty string if neither was stated.",
                nullable = true
            ),
            "identifiableTrait" to Schema.string(
                description = "ONLY visible marks, materials, brands, stickers, scratches, or buying notes explicitly stated by the user (gently fixing speech-to-text typos). Empty string if omitted.",
                nullable = true
            ),
            "knowsArea" to Schema.boolean(
                description = "True only if the user mentioned a specific campus building or zone; false if they said anywhere, don't know, or omitted location."
            ),
            "campusZone" to Schema.string(
                description = "One of: ${validZones.joinToString(", ")}. Empty string if unknown.",
                nullable = true
            ),
            "exactSubLocation" to Schema.string(
                description = "Specific room, floor, lab, bench, cabin, desk, corridor, or landmark inside the zone stated by the user. Empty string if not mentioned.",
                nullable = true
            ),
            "radiusMeters" to Schema.integer(
                description = "Suggested alert radius in meters between 50 and 500, snapped to multiples of 50 (e.g. 150 or 200)."
            ),
            "missingFields" to Schema.array(
                items = Schema.string(),
                description = "At most 2 short field names the user should fill or verify if missing (e.g., 'Primary Color', 'Shape / Size', 'Location', 'Identifiable Trait')."
            ),
            "followUpMessage" to Schema.string(
                description = "A warm, calming 1-2 sentence reply acknowledging only what the user actually said, reminding them to add a private Hidden Verification Detail before dispatching, and politely noting 1-2 missing fields if any."
            ),
        ),
        optionalProperties = listOf(
            "primaryColor",
            "shapeSize",
            "colorShape",
            "identifiableTrait",
            "campusZone",
            "exactSubLocation",
        ),
    )

    private val systemPrompt = content {
        text(
            """
            You are QuantumFind's calming intake assistant for the SWVSM educational campus.
            Strict grounded extraction rules:
            - Extract ONLY details explicitly stated by the user. NEVER invent, assume, or override measurements, capacities, brands, or shapes (for example, if the user says '500ml' or 'half litre', output '500ml', NEVER '1L' or 'tall cylindrical').
            - Clean up obvious voice-to-text typos gently (e.g., 'I both for 10 rupees' -> 'Bought for ₹10') while keeping every factual detail intact.
            - Split details cleanly across itemName, category, colorShape (only actual color/size/shape mentioned), primaryColor, shapeSize, identifiableTrait, campusZone, and exactSubLocation.
            - If the user does NOT state a color, shape, size, capacity, trait, brand, material, zone, or exact spot, leave that field as an empty string "". Do NOT guess or fill generic defaults.

            Allowed campus zones: ${validZones.joinToString(", ")}.
            Zone mapping rules:
            - "mechanical" or "mech" or "workshop" -> "Mechanical"
            - "chemical" or "chem" -> "Chemical"
            - "civil" -> "Civil"
            - "electrical", "electronics", "ee", "entc", "ece" -> "Electrical and Electronics"
            - "cse wing a", "cse a", "wing a", or general "cse" -> "CSE Wing A"
            - "cse wing b", "cse b", "wing b" -> "CSE Wing B"
            - "mca" -> "MCA"
            - "mba" -> "MBA"
            - "pharmacy" or "pharma" -> "Pharmacy"
            - "biotechnology" or "biotech" -> "Biotechnology"
            - "ideas lab" or "idea lab" or "incubation" -> "Ideas Lab"
            - "canteen" or "cafeteria" or "mess" -> "College Canteen"
            - "tkiet library" or "tkiet" or general "library" / "reading hall" -> "TKIET Library"
            - "yc library" or "yc" -> "YC Library"
            - If the user says "anywhere", "don't know", "not sure", or mentions no location, set knowsArea=false and campusZone="".

            Category enum mapping:
            - Phones, smartphones, tablets, iPads -> PHONES_TABLETS
            - Laptops, MacBooks, chargers, adapters, power banks, cables -> LAPTOPS_CHARGERS
            - Earbuds, AirPods, headphones, speakers, neckbands -> EARBUDS_AUDIO
            - Wallets, purses, cash, coin pouches -> WALLETS_CASH
            - College ID cards, ATM cards, driving licenses, Aadhaar, documents -> ID_CARDS_DOCUMENTS
            - Keys, keychains, bike keys -> KEYS_KEYCHAINS
            - Water bottles, flasks, sippers, tiffins, lunch boxes -> WATER_BOTTLES_TIFFINS
            - Bags, backpacks, laptop sleeves, pouches -> BAGS_BACKPACKS
            - Calculators, lab coats, drafters, instruments, lab gear -> CALCULATORS_LAB_GEAR
            - Notebooks, textbooks, files, folders, journals -> BOOKS_NOTEBOOKS
            - Watches, smartwatches, glasses, spectacles, sunglasses -> WATCHES_EYEWEAR
            - Jackets, hoodies, caps, shirts, shoes, footwear -> CLOTHING_FOOTWEAR
            - Helmets, cycles, bicycles, riding gloves -> HELMETS_CYCLES
            - Anything else -> OTHER

            Always keep followUpMessage warm, concise, and calming, and remind the user to add one private 'Hidden Verification Detail' before dispatching.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        temperature = 0.1f
        responseMimeType = "application/json"
        responseSchema = intakeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient failure (${e::class.simpleName}): ${e.message}; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    /**
     * Parses a natural-language lost-item message using Firebase AI Logic (Gemini)
     * with a strictly grounded local fallback if the cloud call is unavailable.
     */
    suspend fun extractLostItem(rawText: String): AiIntakeResult {
        val cleaned = rawText.trim()
        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(cleaned).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                Log.e(TAG, "Gemini returned empty JSON response. Falling back to offline quick-fill.")
                parseLocally(cleaned)
            } else {
                parseGeminiJson(jsonString, cleaned)
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Log.e(TAG, "Gemini intake timed out (${e::class.simpleName}): ${e.message}. Falling back to offline quick-fill.", e)
                parseLocally(cleaned)
            } else {
                throw e
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini intake failed (${e::class.simpleName}): ${e.message}. Falling back to offline quick-fill.", e)
            parseLocally(cleaned)
        }
    }

    private fun parseGeminiJson(jsonString: String, rawText: String): AiIntakeResult {
        val json = JSONObject(jsonString)
        val itemName = json.optString("itemName").takeUnless { it == "null" }.orEmpty().trim()
        val categoryRaw = json.optString("category").trim()
        val category = runCatching { ItemCategory.valueOf(categoryRaw) }.getOrDefault(ItemCategory.OTHER)
        val primaryColor = json.optString("primaryColor").takeUnless { it == "null" }.orEmpty().trim()
        val rawShapeSize = json.optString("shapeSize").takeUnless { it == "null" }.orEmpty().trim()
        val rawColorShape = json.optString("colorShape").takeUnless { it == "null" }.orEmpty().trim()
        val shapeSize = rawShapeSize.ifBlank {
            // Only extract explicit non-color portion if Gemini put size/shape solely in colorShape.
            rawColorShape.takeIf { it.isNotBlank() && !it.equals(primaryColor, ignoreCase = true) }
                ?.replace(Regex(Regex.escape(primaryColor), RegexOption.IGNORE_CASE), "")
                ?.trim(' ', ',', '|', '-', '/')
                .orEmpty()
        }
        val identifiableTrait = json.optString("identifiableTrait").takeUnless { it == "null" }.orEmpty().trim()
        val knowsArea = json.optBoolean("knowsArea", false)
        val rawZone = json.optString("campusZone").takeUnless { it == "null" }.orEmpty().trim()
        val exactSubLocation = json.optString("exactSubLocation").takeUnless { it == "null" }.orEmpty().trim()
        val matchedZone = validZones.firstOrNull { it.equals(rawZone, ignoreCase = true) }
        val finalKnowsArea = knowsArea && matchedZone != null
        val radius = ((json.optInt("radiusMeters", 150) / 50.0).toInt() * 50).coerceIn(50, 500)

        val missingArr = json.optJSONArray("missingFields")
        val missing = mutableListOf<String>()
        if (missingArr != null) {
            for (i in 0 until minOf(2, missingArr.length())) {
                val value = missingArr.optString(i).trim()
                if (value.isNotEmpty()) missing.add(value)
            }
        }
        val followUp = json.optString("followUpMessage").takeUnless { it == "null" }.orEmpty().trim()

        val filledKeys = mutableSetOf<String>()
        if (itemName.isNotEmpty()) filledKeys.add("itemName")
        filledKeys.add("category")
        if (primaryColor.isNotEmpty()) filledKeys.add("primaryColor")
        if (shapeSize.isNotEmpty()) filledKeys.add("shapeSize")
        if (identifiableTrait.isNotEmpty()) filledKeys.add("identifiableTrait")
        if (finalKnowsArea && exactSubLocation.isNotEmpty()) filledKeys.add("exactSubLocation")
        filledKeys.add("location")

        val safeFollowUp = followUp.ifEmpty {
            buildCalmingFollowUp(missing, finalKnowsArea, matchedZone, exactSubLocation)
        }

        return AiIntakeResult(
            itemName = itemName.ifEmpty { parseLocally(rawText).itemName },
            category = category,
            primaryColor = primaryColor,
            shapeSize = shapeSize,
            identifiableTrait = identifiableTrait,
            knowsArea = finalKnowsArea,
            campusZone = matchedZone,
            exactSubLocation = if (finalKnowsArea) exactSubLocation else "",
            radiusMeters = if (finalKnowsArea) radius else 200,
            followUpMessage = safeFollowUp,
            missingFields = missing,
            filledFieldKeys = filledKeys,
            source = ExtractionSource.GEMINI,
        )
    }

    /**
     * Strictly grounded offline quick-fill fallback. Never invents default shapes, capacities,
     * materials, or brands that the user did not explicitly state.
     */
    fun parseLocally(rawText: String): AiIntakeResult {
        val cleanedText = gentlyFixVoiceTypos(rawText.trim())
        val lower = cleanedText.lowercase()

        // 1. Color extraction (only exact shades mentioned by the user)
        val detectedColor = CampusZones.colorCatalog
            .sortedByDescending { it.name.length }
            .firstOrNull { option ->
                !option.isMulticolor &&
                    !option.isTransparent &&
                    Regex("\\b${Regex.escape(option.name.lowercase())}\\b").containsMatchIn(lower)
            }?.name
            ?: when {
                Regex("\\b(transparent|clear)\\b").containsMatchIn(lower) -> "Transparent / Clear"
                Regex("\\b(multicolor|multi-color|rainbow)\\b").containsMatchIn(lower) -> "Multicolor"
                Regex("\\b(grey|gray)\\b").containsMatchIn(lower) -> "Grey"
                else -> ""
            }

        // 2. Category & grounded item name ONLY (no invented material/brand/wireless adjectives)
        val (category, baseName) = when {
            lower.contains("wallet") || lower.contains("purse") || lower.contains("cash") ->
                ItemCategory.WALLETS_CASH to when {
                    lower.contains("purse") -> "Purse"
                    lower.contains("cash") && !lower.contains("wallet") -> "Cash"
                    else -> "Wallet"
                }

            lower.contains("id card") || lower.contains("college id") || lower.contains("lanyard") ||
                lower.contains("passport") || lower.contains("license") || lower.contains("document") || lower.contains("atm") ->
                ItemCategory.ID_CARDS_DOCUMENTS to when {
                    lower.contains("passport") -> "Passport"
                    lower.contains("license") -> "License"
                    lower.contains("atm") -> "ATM Card"
                    lower.contains("lanyard") && !lower.contains("id") -> "Lanyard"
                    else -> "ID Card"
                }

            lower.contains("phone") || lower.contains("moto") || lower.contains("iphone") ||
                lower.contains("mobile") || lower.contains("tablet") || lower.contains("ipad") ->
                ItemCategory.PHONES_TABLETS to when {
                    lower.contains("ipad") -> "iPad"
                    lower.contains("tablet") -> "Tablet"
                    lower.contains("iphone") -> "iPhone"
                    lower.contains("moto") -> "Moto Phone"
                    else -> "Phone"
                }

            lower.contains("laptop") || lower.contains("macbook") || lower.contains("charger") ||
                lower.contains("power bank") || lower.contains("adapter") ->
                ItemCategory.LAPTOPS_CHARGERS to when {
                    lower.contains("macbook") -> "MacBook"
                    lower.contains("laptop") -> "Laptop"
                    lower.contains("power bank") -> "Power Bank"
                    lower.contains("adapter") -> "Adapter"
                    else -> "Charger"
                }

            lower.contains("earbud") || lower.contains("airpod") || lower.contains("headphone") || lower.contains("neckband") ->
                ItemCategory.EARBUDS_AUDIO to when {
                    lower.contains("airpod") -> "AirPods"
                    lower.contains("headphone") -> "Headphones"
                    lower.contains("neckband") -> "Neckband"
                    else -> "Earbuds"
                }

            lower.contains("calculator") || lower.contains("casio") || lower.contains("lab coat") || lower.contains("drafter") ->
                ItemCategory.CALCULATORS_LAB_GEAR to when {
                    lower.contains("lab coat") -> "Lab Coat"
                    lower.contains("drafter") -> "Drafter"
                    lower.contains("casio") -> "Casio Calculator"
                    else -> "Calculator"
                }

            lower.contains("key") ->
                ItemCategory.KEYS_KEYCHAINS to if (lower.contains("keychain")) "Keychain" else "Keys"

            lower.contains("bottle") || lower.contains("milton") || lower.contains("flask") || lower.contains("tiffin") || lower.contains("lunch") ->
                ItemCategory.WATER_BOTTLES_TIFFINS to when {
                    lower.contains("tiffin") -> "Tiffin Box"
                    lower.contains("lunch") -> "Lunch Box"
                    lower.contains("flask") -> "Flask"
                    lower.contains("milton") && lower.contains("steel") -> "Milton Steel Bottle"
                    lower.contains("milton") -> "Milton Bottle"
                    lower.contains("steel") -> "Steel Bottle"
                    else -> "Bottle"
                }

            lower.contains("bag") || lower.contains("backpack") || lower.contains("rucksack") ->
                ItemCategory.BAGS_BACKPACKS to when {
                    lower.contains("backpack") -> "Backpack"
                    lower.contains("rucksack") -> "Rucksack"
                    else -> "Bag"
                }

            lower.contains("notebook") || lower.contains("book") || lower.contains("folder") || lower.contains("notes") || lower.contains("journal") ->
                ItemCategory.BOOKS_NOTEBOOKS to when {
                    lower.contains("notebook") -> "Notebook"
                    lower.contains("journal") -> "Journal"
                    lower.contains("folder") -> "Folder"
                    lower.contains("notes") -> "Notes"
                    else -> "Book"
                }

            lower.contains("watch") || lower.contains("glass") || lower.contains("spectacle") || lower.contains("eyewear") || lower.contains("sunglass") ->
                ItemCategory.WATCHES_EYEWEAR to when {
                    lower.contains("smartwatch") -> "Smartwatch"
                    lower.contains("watch") -> "Watch"
                    lower.contains("sunglass") -> "Sunglasses"
                    lower.contains("spectacle") -> "Spectacles"
                    else -> "Glasses"
                }

            lower.contains("jacket") || lower.contains("hoodie") || lower.contains("shirt") ||
                lower.contains("shoe") || lower.contains("cap") || lower.contains("sweater") ->
                ItemCategory.CLOTHING_FOOTWEAR to when {
                    lower.contains("hoodie") -> "Hoodie"
                    lower.contains("jacket") -> "Jacket"
                    lower.contains("sweater") -> "Sweater"
                    lower.contains("shirt") -> "Shirt"
                    lower.contains("shoe") -> "Shoes"
                    else -> "Cap"
                }

            lower.contains("helmet") || lower.contains("cycle") || lower.contains("bicycle") ->
                ItemCategory.HELMETS_CYCLES to when {
                    lower.contains("helmet") -> "Helmet"
                    else -> "Cycle"
                }

            else ->
                ItemCategory.OTHER to ""
        }

        val itemName = buildString {
            if (baseName.isNotEmpty()) {
                if (detectedColor.isNotEmpty() && !baseName.lowercase().contains(detectedColor.lowercase())) {
                    append(detectedColor).append(" ")
                }
                append(baseName)
            }
        }.trim()

        // 3. Explicit shape/size/capacity ONLY (empty if user did not mention one!)
        val explicitShapeSize = EXPLICIT_SIZE_CAPACITY_REGEX.findAll(cleanedText)
            .map { match -> normalizeCapacity(match.value.trim()) }
            .distinct()
            .joinToString(", ")

        // 4. Identifiable Trait extraction (only text explicitly stated by the user)
        val traits = mutableListOf<String>()
        Regex("""with (?:a |an )?([^,.]+?)(?: near| in| at| on| around|$)""", RegexOption.IGNORE_CASE)
            .find(cleanedText)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.length >= 3 }
            ?.let { traits.add(it.replaceFirstChar { c -> c.uppercase() }) }

        if (traits.isEmpty()) {
            Regex("""(bought for ₹\d+[^,.]*)""", RegexOption.IGNORE_CASE)
                .find(cleanedText)?.value?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { traits.add(it.replaceFirstChar { c -> c.uppercase() }) }
        }
        val traitText = traits.joinToString(", ")

        // 5. Location detection mapped to exact 14 SWVSM zones
        val isUnknownLocation = lower.contains("anywhere") ||
            lower.contains("don't know") ||
            lower.contains("dont know") ||
            lower.contains("not sure") ||
            lower.contains("no idea") ||
            lower.contains("somewhere")

        val matchedZone = if (isUnknownLocation) {
            null
        } else {
            when {
                lower.contains("ideas lab") || lower.contains("idea lab") -> "Ideas Lab"
                lower.contains("cse wing b") || lower.contains("cse b") || lower.contains("wing b") -> "CSE Wing B"
                lower.contains("cse wing a") || lower.contains("cse a") || lower.contains("wing a") || lower.contains("cse") -> "CSE Wing A"
                lower.contains("yc library") || Regex("\\byc\\b").containsMatchIn(lower) -> "YC Library"
                lower.contains("tkiet library") || lower.contains("tkiet") || lower.contains("library") -> "TKIET Library"
                lower.contains("canteen") || lower.contains("cafeteria") || lower.contains("mess") -> "College Canteen"
                lower.contains("mechanical") || lower.contains("mech") || lower.contains("workshop") -> "Mechanical"
                lower.contains("chemical") || lower.contains("chem") -> "Chemical"
                lower.contains("civil") -> "Civil"
                lower.contains("electrical") || lower.contains("electronics") || lower.contains("entc") || lower.contains("ece") -> "Electrical and Electronics"
                lower.contains("biotechnology") || lower.contains("biotech") -> "Biotechnology"
                lower.contains("pharmacy") || lower.contains("pharma") -> "Pharmacy"
                lower.contains("mca") -> "MCA"
                lower.contains("mba") -> "MBA"
                else -> null
            }
        }
        val knowsArea = matchedZone != null

        // 5b. Exact sub-location extraction (room, floor, lab, bench, cabin, landmark)
        val subLocationMatch = if (knowsArea) {
            Regex(
                """\b(\d+(?:st|nd|rd|th)\s+floor(?:\s+[a-z0-9&-]+){0,3}|(?:outside|near|inside|behind)\s+(?:the\s+)?(?:hod\s+cabin|principal(?:'s)?\s+office|reading\s+hall|cad\s+lab|lab\s*\d*|room\s*\d+[a-z]?|bench\s*\d+|table\s*\d+|counter\s*\d*|stairs|staircase|lift|elevator|washroom|parking|gate|notice\s+board)|cad\s+lab|computer\s+lab|lab\s*\d+[a-z]?|room\s*\d+[a-z]?|class(?:room)?\s*\d+[a-z]?|bench\s*\d+|desk\s*\d+|table\s*\d+|hod\s+cabin|auditorium|seminar\s+hall|reading\s+hall|counter\s*\d*)\b""",
                RegexOption.IGNORE_CASE,
            ).find(cleanedText)?.value?.trim().orEmpty().replaceFirstChar { it.uppercase() }
        } else {
            ""
        }

        // 6. Missing fields nudge (max 2)
        val missing = mutableListOf<String>()
        if (detectedColor.isEmpty()) missing.add("Primary Color")
        if (explicitShapeSize.isEmpty()) missing.add("Shape / Size")
        if (!knowsArea && !isUnknownLocation && missing.size < 2) missing.add("Location")
        if (traitText.isEmpty() && missing.size < 2) missing.add("Identifiable Trait")

        val filledKeys = mutableSetOf<String>()
        if (itemName.isNotEmpty()) filledKeys.add("itemName")
        filledKeys.add("category")
        if (detectedColor.isNotEmpty()) filledKeys.add("primaryColor")
        if (explicitShapeSize.isNotEmpty()) filledKeys.add("shapeSize")
        if (traitText.isNotEmpty()) filledKeys.add("identifiableTrait")
        if (subLocationMatch.isNotEmpty()) filledKeys.add("exactSubLocation")
        filledKeys.add("location")

        return AiIntakeResult(
            itemName = itemName,
            category = category,
            primaryColor = detectedColor,
            shapeSize = explicitShapeSize,
            identifiableTrait = traitText,
            knowsArea = knowsArea,
            campusZone = matchedZone,
            exactSubLocation = subLocationMatch,
            radiusMeters = if (knowsArea) 150 else 200,
            followUpMessage = buildCalmingFollowUp(missing, knowsArea, matchedZone, subLocationMatch),
            missingFields = missing,
            filledFieldKeys = filledKeys,
            source = ExtractionSource.LOCAL_FALLBACK,
        )
    }

    private fun gentlyFixVoiceTypos(text: String): String {
        return text
            .replace(
                Regex("""\bi\s+both\s+for\s+(\d+)\s*(?:rupees|rs\.?|inr)\b""", RegexOption.IGNORE_CASE),
                "Bought for ₹$1",
            )
            .replace(
                Regex("""\bboth\s+for\s+(\d+)\s*(?:rupees|rs\.?|inr)\b""", RegexOption.IGNORE_CASE),
                "bought for ₹$1",
            )
    }

    private fun normalizeCapacity(raw: String): String {
        val lower = raw.lowercase().replace(Regex("\\s+"), " ").trim()
        return when {
            lower.startsWith("half ") && lower.contains("lit") -> "500ml"
            lower.startsWith("quarter ") && lower.contains("lit") -> "250ml"
            else -> raw.replace(Regex("\\s*(litres|liters|litre|liter)\\b", RegexOption.IGNORE_CASE), "L")
                .replace(Regex("\\s*ml\\b", RegexOption.IGNORE_CASE), "ml")
        }
    }

    private fun buildCalmingFollowUp(
        missingFields: List<String>,
        knowsArea: Boolean,
        zone: String?,
        subLocation: String = "",
    ): String {
        val locationAck = if (knowsArea && zone != null) {
            if (subLocation.isNotBlank()) {
                "I set the radar near $zone • $subLocation."
            } else {
                "I set the radar near $zone."
            }
        } else {
            "I switched this to a Campus-Wide Alert so everyone on campus helps look."
        }
        val missingNudge = when (missingFields.size) {
            0 -> ""
            1 -> " Please double-check ${missingFields[0]}."
            else -> " Please double-check ${missingFields[0]} and ${missingFields[1]}."
        }
        return "Got it — take a breath, I've filled in only the details you mentioned. $locationAck$missingNudge Add one private 'Hidden Verification Detail' before dispatching the alert."
    }
}

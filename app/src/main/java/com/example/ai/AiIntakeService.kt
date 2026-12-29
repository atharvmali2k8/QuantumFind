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
                description = "Clean short title of the lost item, e.g. 'Black Leather Wallet', 'Blue Milton Steel Bottle'"
            ),
            "category" to Schema.enumeration(
                values = ItemCategory.entries.map { it.name },
                description = "Best matching category enum name"
            ),
            "primaryColor" to Schema.string(
                description = "Primary color if mentioned, or empty string if omitted",
                nullable = true
            ),
            "shapeSize" to Schema.string(
                description = "Concise shape/size inferred or stated, e.g. 'Compact bifold wallet', '1L cylindrical steel bottle'",
                nullable = true
            ),
            "identifiableTrait" to Schema.string(
                description = "Specific visible mark, material, brand, tear, sticker, dent, or scratch",
                nullable = true
            ),
            "knowsArea" to Schema.boolean(
                description = "True only if the user mentioned a specific campus building or zone; false if they said anywhere, don't know, or omitted location"
            ),
            "campusZone" to Schema.string(
                description = "One of: ${validZones.joinToString(", ")}. Empty string if unknown.",
                nullable = true
            ),
            "radiusMeters" to Schema.integer(
                description = "Suggested alert radius in meters between 50 and 500, snapped to multiples of 50 (e.g. 150 or 200)"
            ),
            "missingFields" to Schema.array(
                items = Schema.string(),
                description = "At most 2 short field names the user should double-check if missing or vague (e.g., 'Primary Color', 'Location', 'Identifiable Trait')"
            ),
            "followUpMessage" to Schema.string(
                description = "A warm, calming 1-2 sentence reply reassuring the user, reminding them to add a private Hidden Verification Detail before dispatching, and politely noting 1-2 missing fields if any."
            ),
        ),
        optionalProperties = listOf("primaryColor", "shapeSize", "identifiableTrait", "campusZone"),
    )

    private val systemPrompt = content {
        text(
            """
            You are QuantumFind's calming intake assistant for the SWVSM educational campus.
            Extract structured lost-item details from a stressed student's short message.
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
            Do NOT invent a color if none was stated—leave primaryColor empty so the user knows to double-check it.
            Always keep followUpMessage warm, concise, and calming, and remind the user to add one private 'Hidden Verification Detail' before dispatching.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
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
            Log.w(TAG, "Primary Gemini model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    /**
     * Parses a messy natural-language lost-item message using Firebase AI Logic (Gemini)
     * with a smart local keyword fallback if the cloud call is unavailable.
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
                Log.w(TAG, "Gemini returned empty JSON; using local keyword parser fallback.")
                parseLocally(cleaned)
            } else {
                parseGeminiJson(jsonString, cleaned)
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Log.w(TAG, "Gemini intake timed out; switching to local keyword parser.", e)
                parseLocally(cleaned)
            } else {
                throw e
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini intake failed; switching to local keyword parser.", e)
            parseLocally(cleaned)
        }
    }

    private fun parseGeminiJson(jsonString: String, rawText: String): AiIntakeResult {
        val json = JSONObject(jsonString)
        val itemName = json.optString("itemName").trim()
        val categoryRaw = json.optString("category").trim()
        val category = runCatching { ItemCategory.valueOf(categoryRaw) }.getOrDefault(ItemCategory.OTHER)
        val primaryColor = json.optString("primaryColor").takeUnless { it == "null" }.orEmpty().trim()
        val shapeSize = json.optString("shapeSize").takeUnless { it == "null" }.orEmpty().trim()
        val identifiableTrait = json.optString("identifiableTrait").takeUnless { it == "null" }.orEmpty().trim()
        val knowsArea = json.optBoolean("knowsArea", false)
        val rawZone = json.optString("campusZone").takeUnless { it == "null" }.orEmpty().trim()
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
        val followUp = json.optString("followUpMessage").trim()

        val filledKeys = mutableSetOf<String>()
        if (itemName.isNotEmpty()) filledKeys.add("itemName")
        filledKeys.add("category")
        if (primaryColor.isNotEmpty()) filledKeys.add("primaryColor")
        if (shapeSize.isNotEmpty()) filledKeys.add("shapeSize")
        if (identifiableTrait.isNotEmpty()) filledKeys.add("identifiableTrait")
        filledKeys.add("location")

        val safeFollowUp = followUp.ifEmpty {
            buildCalmingFollowUp(missing, finalKnowsArea, matchedZone)
        }

        return AiIntakeResult(
            itemName = itemName.ifEmpty { parseLocally(rawText).itemName },
            category = category,
            primaryColor = primaryColor,
            shapeSize = shapeSize,
            identifiableTrait = identifiableTrait,
            knowsArea = finalKnowsArea,
            campusZone = matchedZone,
            radiusMeters = if (finalKnowsArea) radius else 200,
            followUpMessage = safeFollowUp,
            missingFields = missing,
            filledFieldKeys = filledKeys,
            source = ExtractionSource.GEMINI,
        )
    }

    /**
     * Deterministic smart keyword parser fallback for zero-error offline reliability.
     */
    fun parseLocally(rawText: String): AiIntakeResult {
        val lower = rawText.lowercase()

        // 1. Color extraction (match longest catalog shade with word boundaries to avoid false positives like "covered" -> "Red")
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
                Regex("\\b(grey|gray)\\b").containsMatchIn(lower) -> "Space Grey"
                else -> ""
            }

        // 2. Category & Item Name / Shape heuristics
        val (category, baseName, defaultShape) = when {
            lower.contains("wallet") || lower.contains("purse") || lower.contains("cash") ->
                Triple(ItemCategory.WALLETS_CASH, "Leather Wallet", "Compact bifold wallet")
            lower.contains("id card") || lower.contains("college id") || lower.contains("lanyard") ||
                lower.contains("passport") || lower.contains("license") || lower.contains("document") || lower.contains("atm") ->
                Triple(ItemCategory.ID_CARDS_DOCUMENTS, "SWVSM ID Card", "Standard ID card")
            lower.contains("phone") || lower.contains("moto") || lower.contains("iphone") ||
                lower.contains("mobile") || lower.contains("tablet") || lower.contains("ipad") ->
                Triple(ItemCategory.PHONES_TABLETS, if (lower.contains("moto")) "Moto Phone" else "Smartphone", "Slim rectangular device")
            lower.contains("laptop") || lower.contains("macbook") || lower.contains("charger") ||
                lower.contains("power bank") || lower.contains("adapter") ->
                Triple(
                    ItemCategory.LAPTOPS_CHARGERS,
                    if (lower.contains("laptop") || lower.contains("macbook")) "Laptop" else "Charger",
                    if (lower.contains("laptop") || lower.contains("macbook")) "Slim notebook laptop" else "Compact adapter and cable",
                )
            lower.contains("earbud") || lower.contains("airpod") || lower.contains("headphone") || lower.contains("neckband") ->
                Triple(ItemCategory.EARBUDS_AUDIO, "Wireless Earbuds", "Pocket-sized charging case")
            lower.contains("calculator") || lower.contains("casio") || lower.contains("lab coat") || lower.contains("drafter") -> {
                val brand = if (lower.contains("casio")) "Casio Calculator" else "Scientific Calculator"
                Triple(ItemCategory.CALCULATORS_LAB_GEAR, brand, "Handheld rectangular calculator")
            }
            lower.contains("key") ->
                Triple(ItemCategory.KEYS_KEYCHAINS, "Keys", "Metal key ring set")
            lower.contains("bottle") || lower.contains("milton") || lower.contains("flask") || lower.contains("tiffin") || lower.contains("lunch") -> {
                val name = when {
                    lower.contains("tiffin") || lower.contains("lunch") -> "Tiffin Box"
                    lower.contains("milton") && lower.contains("steel") -> "Milton Steel Bottle"
                    lower.contains("milton") -> "Milton Bottle"
                    lower.contains("steel") -> "Steel Water Bottle"
                    else -> "Water Bottle"
                }
                Triple(
                    ItemCategory.WATER_BOTTLES_TIFFINS,
                    name,
                    if (lower.contains("tiffin") || lower.contains("lunch")) "Stackable lunch box" else "Tall cylindrical bottle, ~1L",
                )
            }
            lower.contains("bag") || lower.contains("backpack") || lower.contains("rucksack") ->
                Triple(ItemCategory.BAGS_BACKPACKS, "Backpack", "Standard campus backpack")
            lower.contains("notebook") || lower.contains("book") || lower.contains("folder") || lower.contains("notes") || lower.contains("journal") ->
                Triple(ItemCategory.BOOKS_NOTEBOOKS, "Notebook", "A4 ruled notebook")
            lower.contains("watch") || lower.contains("glass") || lower.contains("spectacle") || lower.contains("eyewear") || lower.contains("sunglass") ->
                Triple(
                    ItemCategory.WATCHES_EYEWEAR,
                    if (lower.contains("watch")) "Wristwatch" else "Eyewear",
                    if (lower.contains("watch")) "Standard wrist size" else "Framed glasses",
                )
            lower.contains("jacket") || lower.contains("hoodie") || lower.contains("shirt") ||
                lower.contains("shoe") || lower.contains("cap") || lower.contains("sweater") ->
                Triple(ItemCategory.CLOTHING_FOOTWEAR, "Apparel Item", "Personal clothing / footwear")
            lower.contains("helmet") || lower.contains("cycle") || lower.contains("bicycle") ->
                Triple(
                    ItemCategory.HELMETS_CYCLES,
                    if (lower.contains("helmet")) "Helmet" else "Bicycle",
                    if (lower.contains("helmet")) "Full/half-face helmet" else "Standard campus cycle",
                )
            else ->
                Triple(ItemCategory.OTHER, "Lost Campus Item", "")
        }

        val itemName = buildString {
            if (detectedColor.isNotEmpty() && !baseName.lowercase().contains(detectedColor.lowercase())) {
                append(detectedColor).append(" ")
            }
            if (category == ItemCategory.WALLETS_CASH && lower.contains("leather") && !baseName.contains("Leather")) {
                append("Leather Wallet")
            } else {
                append(baseName)
            }
        }.trim()

        // 3. Identifiable Trait extraction
        val traits = mutableListOf<String>()
        Regex("""with (?:a |an )?([^,.]+?)(?: near| in| at| on| around|$)""", RegexOption.IGNORE_CASE)
            .find(rawText)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.length >= 3 }
            ?.let { traits.add(it.replaceFirstChar { c -> c.uppercase() }) }

        if (traits.isEmpty()) {
            when {
                lower.contains("torn corner") -> traits.add("Torn corner")
                lower.contains("scratch") -> traits.add("Visible scratch")
                lower.contains("dent") -> traits.add("Small dent")
                lower.contains("sticker") -> traits.add("Has sticker")
                lower.contains("crack") -> traits.add("Small crack")
                lower.contains("leather") -> traits.add("Leather finish")
                lower.contains("steel") -> traits.add("Brushed steel body")
                lower.contains("casio") -> traits.add("Casio branding")
                lower.contains("milton") -> traits.add("Milton branding")
            }
        }
        val traitText = traits.joinToString(", ")

        // 4. Location detection mapped to exact 14 SWVSM zones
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

        // 5. Missing fields nudge (max 2)
        val missing = mutableListOf<String>()
        if (detectedColor.isEmpty()) missing.add("Primary Color")
        if (!knowsArea && !isUnknownLocation) missing.add("Location")
        if (traitText.isEmpty() && missing.size < 2) missing.add("Identifiable Trait")

        val filledKeys = mutableSetOf<String>()
        filledKeys.add("itemName")
        filledKeys.add("category")
        if (detectedColor.isNotEmpty()) filledKeys.add("primaryColor")
        if (defaultShape.isNotEmpty()) filledKeys.add("shapeSize")
        if (traitText.isNotEmpty()) filledKeys.add("identifiableTrait")
        filledKeys.add("location")

        return AiIntakeResult(
            itemName = itemName,
            category = category,
            primaryColor = detectedColor,
            shapeSize = defaultShape,
            identifiableTrait = traitText,
            knowsArea = knowsArea,
            campusZone = matchedZone,
            radiusMeters = if (knowsArea) 150 else 200,
            followUpMessage = buildCalmingFollowUp(missing, knowsArea, matchedZone),
            missingFields = missing,
            filledFieldKeys = filledKeys,
            source = ExtractionSource.LOCAL_FALLBACK,
        )
    }

    private fun buildCalmingFollowUp(
        missingFields: List<String>,
        knowsArea: Boolean,
        zone: String?,
    ): String {
        val locationAck = if (knowsArea && zone != null) {
            "I set the radar near $zone."
        } else {
            "I switched this to a Campus-Wide Alert so everyone on campus helps look."
        }
        val missingNudge = when (missingFields.size) {
            0 -> ""
            1 -> " Please double-check ${missingFields[0]}."
            else -> " Please double-check ${missingFields[0]} and ${missingFields[1]}."
        }
        return "Got it — take a breath, I've filled in the details below. $locationAck$missingNudge To keep your item safe from false claims, please add one private 'Hidden Verification Detail' before dispatching the alert."
    }
}

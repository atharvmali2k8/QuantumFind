package com.example.model

enum class ItemCategory(val displayName: String, val defaultHighPriority: Boolean) {
    PHONES_TABLETS("Phones & Tablets", true),
    LAPTOPS_CHARGERS("Laptops & Chargers", true),
    EARBUDS_AUDIO("Earbuds & Audio", true),
    WALLETS_CASH("Wallets & Cash", true),
    ID_CARDS_DOCUMENTS("ID Cards & Documents", true),
    KEYS_KEYCHAINS("Keys & Keychains", true),
    WATER_BOTTLES_TIFFINS("Water Bottles & Tiffins", false),
    BAGS_BACKPACKS("Bags & Backpacks", true),
    CALCULATORS_LAB_GEAR("Calculators & Lab Gear", false),
    BOOKS_NOTEBOOKS("Books & Notebooks", false),
    WATCHES_EYEWEAR("Watches & Eyewear", false),
    CLOTHING_FOOTWEAR("Clothing & Footwear", false),
    HELMETS_CYCLES("Helmets & Cycles", true),
    OTHER("Other", false),
}

data class ColorOption(
    val name: String,
    val hex: Long,
    val isMulticolor: Boolean = false,
    val isTransparent: Boolean = false,
)

enum class FeedFilter(val label: String) {
    ALL("All"),
    HIGH_PRIORITY("High Priority"),
    CAMPUS_WIDE("Campus-Wide"),
    ELECTRONICS("Electronics"),
    WALLETS_IDS("Wallets & IDs"),
    OTHER("Other"),
}

enum class AlertTab(val label: String) {
    ALL("All"),
    CLAIMS("My Claims"),
    DISPATCHED("Dispatched"),
}

enum class UrgencyLevel(val label: String) {
    HIGH("HIGH PRIORITY"),
    STANDARD("STANDARD"),
}

enum class ClaimStatus {
    OPEN,
    PENDING_REVIEW,
}

enum class AlertType {
    DISPATCHED,
    CLAIM_SUBMITTED,
    CAMPUS_BROADCAST,
}

data class CampusLatLng(
    val latitude: Double,
    val longitude: Double,
)

object CampusZones {
    // SWVSM / TKIET Warananagar campus center (Kolhapur, Maharashtra)
    val campusCenter = CampusLatLng(16.8540, 74.1970)

    val zones = listOf(
        "Mechanical",
        "Chemical",
        "Civil",
        "Electrical and Electronics",
        "CSE Wing A",
        "CSE Wing B",
        "MCA",
        "MBA",
        "Pharmacy",
        "Biotechnology",
        "Ideas Lab",
        "College Canteen",
        "TKIET Library",
        "YC Library",
    )

    // Approximate per-zone offsets around SWVSM / TKIET Warananagar (16.8540, 74.1970)
    // so markers for distinct campus zones stay clearly separated on the satellite map.
    val zoneCoordinates: Map<String, CampusLatLng> = mapOf(
        "Mechanical" to CampusLatLng(16.85466, 74.19629),
        "Chemical" to CampusLatLng(16.85496, 74.19699),
        "Civil" to CampusLatLng(16.85451, 74.19769),
        "Electrical and Electronics" to CampusLatLng(16.85406, 74.19604),
        "CSE Wing A" to CampusLatLng(16.85406, 74.19699),
        "CSE Wing B" to CampusLatLng(16.85366, 74.19729),
        "MCA" to CampusLatLng(16.85336, 74.19659),
        "MBA" to CampusLatLng(16.85316, 74.19739),
        "Pharmacy" to CampusLatLng(16.85506, 74.19789),
        "Biotechnology" to CampusLatLng(16.85426, 74.19814),
        "Ideas Lab" to CampusLatLng(16.85371, 74.19644),
        "College Canteen" to CampusLatLng(16.85331, 74.19594),
        "TKIET Library" to CampusLatLng(16.85386, 74.19769),
        "YC Library" to CampusLatLng(16.85296, 74.19689),
    )

    fun coordinatesFor(zone: String?): CampusLatLng {
        if (zone.isNullOrBlank()) return campusCenter
        return zoneCoordinates.entries.firstOrNull {
            it.key.equals(zone.trim(), ignoreCase = true)
        }?.value ?: campusCenter
    }

    val handoffSpots = listOf(
        "Main Security Gate",
        "Department Office",
        "TKIET Library Desk",
        "Student Welfare Cell",
    )

    val userRoles = listOf(
        "Student",
        "Teaching Staff",
        "Non-Teaching Staff",
        "Office Staff",
        "Worker",
        "Admin",
    )

    val institutions = listOf(
        "Tatyasaheb Kore Institute of Engineering and Technology (TKIET), Warananagar",
        "TKIET Polytechnic, Warananagar",
        "Tatyasaheb Kore College of Pharmacy (B.Pharm & M.Pharm), Warananagar",
        "Tatyasaheb Kore College of Pharmacy (D.Pharm), Warananagar",
        "Tatyasaheb Kore Institute of Veterinary & Animal Science (TKIVAS), Warananagar",
        "Tatyasaheb Kore Industrial Training Institute (I.T.I.), Warananagar",
        "Tatyasaheb Kore Training Cum Production Centre (T.C.P.C.), Warananagar",
        "Yashwantrao Chavan Warana Mahavidyalaya (YCWM), Warananagar",
        "Tatyasaheb Kore College of Architecture, Warananagar",
        "Tatyasaheb Kore Shikshanshastra Mahavidyalaya (B.Ed.), Warananagar",
        "Savitribai Vishwanath Kore D.Ed. College, Warananagar",
        "Warana School of Law, Warananagar",
        "Warana University, Warananagar",
        "Tatyasaheb Kore Military Academy (TKMA), Vinaynagar",
        "SWVSM Schools (English Academy / Warana Vidyalaya / Vidyamandir)",
        "SWVSM Central Administration & Staff",
    )

    val colorCatalog: List<ColorOption> = listOf(
        // Blacks & Greys
        ColorOption("Black", 0xFF111827),
        ColorOption("Matte Black", 0xFF1C1C1E),
        ColorOption("Jet Black", 0xFF0A0A0A),
        ColorOption("Charcoal", 0xFF36454F),
        ColorOption("Graphite", 0xFF4B5563),
        ColorOption("Space Grey", 0xFF53565A),
        ColorOption("Slate Grey", 0xFF64748B),
        ColorOption("Dark Grey", 0xFF404040),
        ColorOption("Metallic Grey", 0xFF7D8590),
        ColorOption("Gunmetal", 0xFF2C3539),
        ColorOption("Ash Grey", 0xFFB2BEB5),
        ColorOption("Cool Grey", 0xFF94A3B8),
        ColorOption("Light Grey", 0xFFD1D5DB),
        ColorOption("Smoke Grey", 0xFF848884),
        ColorOption("Pewter", 0xFF899499),
        ColorOption("Silver", 0xFFC0C0C0),
        // Whites, Creams & Neutrals
        ColorOption("White", 0xFFFFFFFF),
        ColorOption("Pearl White", 0xFFF8F9FA),
        ColorOption("Off-White", 0xFFF5F5F0),
        ColorOption("Ivory", 0xFFFFFFF0),
        ColorOption("Cream", 0xFFFFFDD0),
        ColorOption("Beige", 0xFFF5F5DC),
        ColorOption("Champagne", 0xFFF7E7CE),
        ColorOption("Sand", 0xFFC2B280),
        ColorOption("Taupe", 0xFF8B7D6B),
        ColorOption("Greige", 0xFFBEB9AD),
        ColorOption("Khaki", 0xFFC3B091),
        ColorOption("Stone", 0xFFA8A29E),
        // Blues
        ColorOption("Navy Blue", 0xFF001F54),
        ColorOption("Midnight Blue", 0xFF191970),
        ColorOption("Dark Blue", 0xFF0F2C59),
        ColorOption("Royal Blue", 0xFF2563EB),
        ColorOption("Cobalt Blue", 0xFF0047AB),
        ColorOption("Electric Blue", 0xFF007BFF),
        ColorOption("Sapphire Blue", 0xFF0F52BA),
        ColorOption("Denim Blue", 0xFF1560BD),
        ColorOption("Steel Blue", 0xFF4682B4),
        ColorOption("Slate Blue", 0xFF6A5ACD),
        ColorOption("Cornflower Blue", 0xFF6495ED),
        ColorOption("Azure", 0xFF007FFF),
        ColorOption("Sky Blue", 0xFF38BDF8),
        ColorOption("Baby Blue", 0xFF89CFF0),
        ColorOption("Ice Blue", 0xFFD6EEF8),
        ColorOption("Powder Blue", 0xFFB0E0E6),
        ColorOption("Deep Teal", 0xFF0F766E),
        ColorOption("Teal", 0xFF14B8A6),
        // Cyans & Greens
        ColorOption("Cyan", 0xFF06B6D4),
        ColorOption("Turquoise", 0xFF40E0D0),
        ColorOption("Aqua", 0xFF00CED1),
        ColorOption("Mint Green", 0xFF6EE7B7),
        ColorOption("Seafoam Green", 0xFF93E9BE),
        ColorOption("Sage Green", 0xFF9CAF88),
        ColorOption("Pistachio", 0xFF93C572),
        ColorOption("Lime Green", 0xFF84CC16),
        ColorOption("Neon Green", 0xFF39FF14),
        ColorOption("Green", 0xFF16A34A),
        ColorOption("Grass Green", 0xFF22C55E),
        ColorOption("Emerald Green", 0xFF059669),
        ColorOption("Jade", 0xFF00A86B),
        ColorOption("Bottle Green", 0xFF006A4E),
        ColorOption("Forest Green", 0xFF228B22),
        ColorOption("Pine Green", 0xFF01796F),
        ColorOption("Olive Green", 0xFF556B2F),
        ColorOption("Army Green", 0xFF4B5320),
        // Reds, Pinks & Maroons
        ColorOption("Red", 0xFFDC2626),
        ColorOption("Bright Red", 0xFFEF4444),
        ColorOption("Crimson", 0xFFDC143C),
        ColorOption("Scarlet", 0xFFFF2400),
        ColorOption("Cherry Red", 0xFFB91C1C),
        ColorOption("Brick Red", 0xFFCB4154),
        ColorOption("Maroon", 0xFF800000),
        ColorOption("Burgundy", 0xFF800020),
        ColorOption("Wine Red", 0xFF722F37),
        ColorOption("Oxblood", 0xFF4A0404),
        ColorOption("Coral", 0xFFFF7F50),
        ColorOption("Salmon", 0xFFFA8072),
        ColorOption("Rose Pink", 0xFFF43F5E),
        ColorOption("Hot Pink", 0xFFFF1493),
        ColorOption("Magenta", 0xFFD946EF),
        ColorOption("Pink", 0xFFEC4899),
        ColorOption("Dusty Pink", 0xFFDCAE96),
        ColorOption("Baby Pink", 0xFFFBCFE8),
        // Purples
        ColorOption("Purple", 0xFF7E22CE),
        ColorOption("Violet", 0xFF8B5CF6),
        ColorOption("Royal Purple", 0xFF6B21A8),
        ColorOption("Plum", 0xFF6D285E),
        ColorOption("Eggplant", 0xFF4B2840),
        ColorOption("Orchid", 0xFFDA70D6),
        ColorOption("Mauve", 0xFFE0B0FF),
        ColorOption("Lilac", 0xFFC8A2C8),
        ColorOption("Lavender", 0xFFDDD6FE),
        // Yellows & Oranges
        ColorOption("Yellow", 0xFFEAB308),
        ColorOption("Lemon Yellow", 0xFFFACC15),
        ColorOption("Canary Yellow", 0xFFFFEF00),
        ColorOption("Mustard Yellow", 0xFFD9A404),
        ColorOption("Amber", 0xFFF59E0B),
        ColorOption("Honey", 0xFFEB9605),
        ColorOption("Orange", 0xFFF97316),
        ColorOption("Burnt Orange", 0xFFCC5500),
        ColorOption("Rust", 0xFFB7410E),
        ColorOption("Terracotta", 0xFFE2725B),
        ColorOption("Peach", 0xFFFFCBA4),
        ColorOption("Apricot", 0xFFFBCEB1),
        // Browns & Earth Tones
        ColorOption("Brown", 0xFF78350F),
        ColorOption("Dark Brown", 0xFF4A2511),
        ColorOption("Espresso", 0xFF3C280D),
        ColorOption("Chocolate Brown", 0xFF5C3317),
        ColorOption("Walnut", 0xFF6E473B),
        ColorOption("Chestnut", 0xFF954535),
        ColorOption("Cognac", 0xFF9A463D),
        ColorOption("Tan", 0xFFD2B48C),
        ColorOption("Camel", 0xFFC19A6B),
        ColorOption("Caramel", 0xFFA86420),
        // Metallics & Special Finishes
        ColorOption("Gold", 0xFFD4AF37),
        ColorOption("Champagne Gold", 0xFFE6C88C),
        ColorOption("Rose Gold", 0xFFB76E79),
        ColorOption("Copper", 0xFFB87333),
        ColorOption("Bronze", 0xFFCD7F32),
        ColorOption("Brass", 0xFFB5A642),
        ColorOption("Chrome", 0xFFE5E7EB),
        ColorOption("Titanium", 0xFF878681),
        ColorOption("Starlight", 0xFFF0EAD6),
        ColorOption("Transparent / Clear", 0xFFFFFFFF, isTransparent = true),
        ColorOption("Frosted Clear", 0xFFE2E8F0, isTransparent = true),
        ColorOption("Multicolor", 0xFFFFFFFF, isMulticolor = true),
    )

    fun findColorOption(name: String): ColorOption? {
        val normalized = name.trim()
        if (normalized.isEmpty()) return null
        return colorCatalog.firstOrNull { it.name.equals(normalized, ignoreCase = true) }
    }
}

fun determineUrgency(category: ItemCategory, itemName: String): UrgencyLevel {
    val lower = itemName.lowercase()
    val isStandardKeyword = lower.contains("bottle") ||
        lower.contains("tiffin") ||
        lower.contains("calculator") ||
        lower.contains("notebook") ||
        lower.contains("umbrella") ||
        lower.contains("pen")
    val isUrgentKeyword = lower.contains("phone") ||
        lower.contains("tablet") ||
        lower.contains("ipad") ||
        lower.contains("wallet") ||
        lower.contains("cash") ||
        lower.contains("id card") ||
        lower.contains("passport") ||
        lower.contains("key") ||
        lower.contains("earbud") ||
        lower.contains("airpod") ||
        lower.contains("laptop") ||
        lower.contains("macbook") ||
        lower.contains("atm") ||
        lower.contains("license") ||
        lower.contains("helmet") ||
        lower.contains("cycle") ||
        lower.contains("bike")
    return when {
        isUrgentKeyword -> UrgencyLevel.HIGH
        isStandardKeyword -> UrgencyLevel.STANDARD
        category.defaultHighPriority -> UrgencyLevel.HIGH
        else -> UrgencyLevel.STANDARD
    }
}

fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diffMinutes = ((nowMillis - timestampMillis) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMinutes < 1 -> "Just now"
        diffMinutes < 60 -> "${diffMinutes}m ago"
        diffMinutes < 1440 -> "${diffMinutes / 60}h ago"
        else -> "${diffMinutes / 1440}d ago"
    }
}

fun formatZoneWithSubLocation(
    campusZone: String?,
    exactSubLocation: String?,
): String {
    val zone = campusZone?.trim().orEmpty()
    val sub = exactSubLocation?.trim().orEmpty()
    return when {
        zone.isNotEmpty() && sub.isNotEmpty() -> "$zone • $sub"
        zone.isNotEmpty() -> zone
        sub.isNotEmpty() -> sub
        else -> "SWVSM"
    }
}

fun formatAlertScope(
    isCampusWide: Boolean,
    campusZone: String?,
    radiusMeters: Int?,
    exactSubLocation: String? = null,
): String {
    return if (isCampusWide || campusZone.isNullOrBlank()) {
        "Campus-Wide Alert (SWVSM)"
    } else {
        "Within ${radiusMeters ?: 200}m of ${formatZoneWithSubLocation(campusZone, exactSubLocation)}"
    }
}

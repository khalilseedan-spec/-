package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "world_clocks")
data class WorldClockEntity(
    @PrimaryKey val zoneId: String,
    val arabicCity: String,
    val arabicCountry: String,
    val sortOrder: Int = 0
)

data class CityCatalogItem(
    val zoneId: String,
    val arabicCity: String,
    val arabicCountry: String
)

object WorldCitiesCatalog {
    val cities: List<CityCatalogItem> = listOf(
        CityCatalogItem("Asia/Riyadh", "الرياض", "المملكة العربية السعودية"),
        CityCatalogItem("Asia/Riyadh#makkah", "مكة المكرمة", "المملكة العربية السعودية"),
        CityCatalogItem("Asia/Dubai", "دبي", "الإمارات العربية المتحدة"),
        CityCatalogItem("Africa/Cairo", "القاهرة", "مصر"),
        CityCatalogItem("Asia/Amman", "عمّان", "الأردن"),
        CityCatalogItem("Asia/Jerusalem", "القدس", "فلسطين"),
        CityCatalogItem("Asia/Beirut", "بيروت", "لبنان"),
        CityCatalogItem("Asia/Damascus", "دمشق", "سوريا"),
        CityCatalogItem("Asia/Baghdad", "بغداد", "العراق"),
        CityCatalogItem("Asia/Kuwait", "الكويت", "الكويت"),
        CityCatalogItem("Asia/Qatar", "الدوحة", "قطر"),
        CityCatalogItem("Asia/Bahrain", "المنامة", "البحرين"),
        CityCatalogItem("Asia/Muscat", "مسقط", "عُمان"),
        CityCatalogItem("Asia/Aden", "صنعاء", "اليمن"),
        CityCatalogItem("Africa/Khartoum", "الخرطوم", "السودان"),
        CityCatalogItem("Africa/Tripoli", "طرابلس", "ليبيا"),
        CityCatalogItem("Africa/Tunis", "تونس", "تونس"),
        CityCatalogItem("Africa/Algiers", "الجزائر", "الجزائر"),
        CityCatalogItem("Africa/Casablanca", "الدار البيضاء", "المغرب"),
        CityCatalogItem("Europe/Istanbul", "إسطنبول", "تركيا"),
        CityCatalogItem("Europe/London", "لندن", "المملكة المتحدة"),
        CityCatalogItem("Europe/Paris", "باريس", "فرنسا"),
        CityCatalogItem("Europe/Berlin", "برلين", "ألمانيا"),
        CityCatalogItem("Europe/Madrid", "مدريد", "إسبانيا"),
        CityCatalogItem("Europe/Rome", "روما", "إيطاليا"),
        CityCatalogItem("Europe/Moscow", "موسكو", "روسيا"),
        CityCatalogItem("America/New_York", "نيويورك", "الولايات المتحدة"),
        CityCatalogItem("America/Chicago", "شيكاغو", "الولايات المتحدة"),
        CityCatalogItem("America/Los_Angeles", "لوس أنجلوس", "الولايات المتحدة"),
        CityCatalogItem("America/Toronto", "تورونتو", "كندا"),
        CityCatalogItem("Asia/Tokyo", "طوكيو", "اليابان"),
        CityCatalogItem("Asia/Seoul", "سيول", "كوريا الجنوبية"),
        CityCatalogItem("Asia/Singapore", "سنغافورة", "سنغافورة"),
        CityCatalogItem("Asia/Kuala_Lumpur", "كوالالمبور", "ماليزيا"),
        CityCatalogItem("Asia/Jakarta", "جاكرتا", "إندونيسيا"),
        CityCatalogItem("Asia/Karachi", "كراتشي", "باكستان"),
        CityCatalogItem("Asia/Kolkata", "مومباي", "الهند"),
        CityCatalogItem("Australia/Sydney", "سيدني", "أستراليا")
    )

    fun resolveTimeZoneId(storedZoneId: String): String = storedZoneId.substringBefore("#")
}

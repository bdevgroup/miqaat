import Foundation

/// A Hijri (Islamic) date resolved for display: day number, month index, the
/// English transliteration and Arabic month names, and the AH year.
struct HijriDate: Equatable {
    let day: Int
    let month: Int        // 1...12
    let year: Int
    let monthEn: String
    let monthAr: String
}

/// Computes the Hijri date offline using Foundation's Umm al-Qura calendar —
/// the same civil Islamic calendar used across the Gulf. The desktop fetches
/// this from its server; on device we compute it locally so it works offline.
enum HijriCalendar {
    /// English transliterations, matching the desktop's month labels.
    private static let english = [
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
        "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Shaban",
        "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah",
    ]

    private static let arabic = [
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    ]

    /// Resolve the Hijri date for `date` in the given time zone.
    static func date(for date: Date, timeZone: TimeZone) -> HijriDate {
        var cal = Calendar(identifier: .islamicUmmAlQura)
        cal.timeZone = timeZone
        let c = cal.dateComponents([.year, .month, .day], from: date)
        let month = c.month ?? 1
        let idx = min(max(month - 1, 0), 11)
        return HijriDate(
            day: c.day ?? 1,
            month: month,
            year: c.year ?? 1,
            monthEn: english[idx],
            monthAr: arabic[idx]
        )
    }
}

import SwiftUI

/// Miqāt brand tokens, shared with the desktop/mobile sunrise mark.
/// Gold on warm near-black.
enum Theme {
    static let gold = Color(hex: 0xDFAE56)
    static let goldSoft = Color(hex: 0xE6B45A)
    static let background = Color(hex: 0x0E0C0A)
    static let panel = Color(hex: 0x17130F)
    static let line = Color(hex: 0x2C241B)
    static let ink = Color(hex: 0xF3ECE1)
    static let muted = Color(hex: 0xB6A892)
    static let faint = Color(hex: 0x8A7D6B)
}

extension Color {
    /// Build a `Color` from a 24-bit RGB hex literal, e.g. `0xDFAE56`.
    init(hex: UInt32, alpha: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: alpha
        )
    }
}

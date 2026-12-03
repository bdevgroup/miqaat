import SwiftUI

/// Miqāt brand tokens — the canonical `.miqat` theme from the desktop
/// (`client/src/styles/globals.css`): warm near-black surfaces, cream ink,
/// amber accent. Values are the exact HSL tokens the desktop uses, so the two
/// apps read as the same product.
enum Theme {
    // Surfaces
    static let background = Color(h: 40, s: 0.14, l: 0.05) // #0e0d0b
    static let card       = Color(h: 40, s: 0.14, l: 0.08)
    static let secondary  = Color(h: 40, s: 0.14, l: 0.14)
    static let border     = Color(h: 40, s: 0.14, l: 0.16)

    // Text
    static let ink   = Color(h: 40, s: 0.33, l: 0.94) // foreground (cream)
    static let muted = Color(h: 36, s: 0.10, l: 0.63) // muted-foreground
    static let faint = Color(h: 36, s: 0.10, l: 0.50)

    // Accent (amber #d4a86a) + its badge pair
    static let primary   = Color(h: 33, s: 0.51, l: 0.62)
    static let accent    = Color(h: 33, s: 0.51, l: 0.22) // badge background
    static let accentInk = Color(h: 33, s: 0.51, l: 0.78) // badge text

    // Back-compat aliases used by earlier views.
    static let gold     = primary
    static let goldSoft = Color(h: 33, s: 0.51, l: 0.70)
    static let panel    = card
    static let line     = border
}

extension Color {
    /// Build a `Color` from HSL, matching the desktop's CSS `hsl(h s% l%)`
    /// tokens. `h` in degrees (0–360); `s` and `l` in 0–1.
    init(h: Double, s: Double, l: Double, opacity: Double = 1) {
        let c = (1 - abs(2 * l - 1)) * s
        let hp = h / 60
        let x = c * (1 - abs(hp.truncatingRemainder(dividingBy: 2) - 1))
        let (r, g, b): (Double, Double, Double)
        switch hp {
        case 0..<1: (r, g, b) = (c, x, 0)
        case 1..<2: (r, g, b) = (x, c, 0)
        case 2..<3: (r, g, b) = (0, c, x)
        case 3..<4: (r, g, b) = (0, x, c)
        case 4..<5: (r, g, b) = (x, 0, c)
        default:    (r, g, b) = (c, 0, x)
        }
        let m = l - c / 2
        self.init(.sRGB, red: r + m, green: g + m, blue: b + m, opacity: opacity)
    }

    /// Build a `Color` from a 24-bit RGB hex literal, e.g. `0xD4A86A`.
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

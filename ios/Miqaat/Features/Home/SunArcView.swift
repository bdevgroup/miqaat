import SwiftUI

/// The ambient sundial watermark from the desktop hero (`NextPrayerBanner`'s
/// `AmbientSundial`): a shallow arc with the sun riding along it at the current
/// solar-phase position `t`, with rays and a soft halo. Drawn in the same
/// 100x60 coordinate space as the desktop SVG, scaled to fit.
struct SunArcView: View {
    /// Sun position along the arc, 0 (Fajr) … 1 (Isha).
    var t: Double
    /// Arc + baseline stroke colour (the phase's text colour).
    var stroke: Color
    /// Sun dot + ray colour (the phase's sun colour).
    var sun: Color

    @State private var pulse = false

    // Quadratic bezier control points, matching the desktop geometry.
    private var sunPoint: CGPoint {
        let u = min(1, max(0, t))
        let mu = 1 - u
        let x = mu * mu * 10 + 2 * mu * u * 50 + u * u * 90
        let y = mu * mu * 50 + 2 * mu * u * -5 + u * u * 50
        return CGPoint(x: x, y: y)
    }

    var body: some View {
        GeometryReader { geo in
            let sx = geo.size.width / 100
            let sy = geo.size.height / 60
            let s = min(sx, sy)
            let p = CGPoint(x: sunPoint.x * s, y: sunPoint.y * s)

            ZStack(alignment: .topLeading) {
                // Arc
                Path { path in
                    path.move(to: CGPoint(x: 10 * s, y: 50 * s))
                    path.addQuadCurve(
                        to: CGPoint(x: 90 * s, y: 50 * s),
                        control: CGPoint(x: 50 * s, y: -5 * s)
                    )
                }
                .stroke(stroke.opacity(0.55), lineWidth: 0.8 * s)

                // Dashed baseline
                Path { path in
                    path.move(to: CGPoint(x: 6 * s, y: 50 * s))
                    path.addLine(to: CGPoint(x: 94 * s, y: 50 * s))
                }
                .stroke(stroke.opacity(0.4),
                        style: StrokeStyle(lineWidth: 0.4 * s, dash: [1.2 * s, 2.5 * s]))

                // Rays — 8 at 45°, pulsing gently.
                ForEach(0..<8, id: \.self) { i in
                    let a = Double(i) * 45 - 90
                    let rad = a * .pi / 180
                    Path { path in
                        path.move(to: CGPoint(x: p.x + cos(rad) * 5.2 * s, y: p.y + sin(rad) * 5.2 * s))
                        path.addLine(to: CGPoint(x: p.x + cos(rad) * 8.2 * s, y: p.y + sin(rad) * 8.2 * s))
                    }
                    .stroke(sun.opacity(pulse ? 0.4 : 0.85),
                            style: StrokeStyle(lineWidth: 0.55 * s, lineCap: .round))
                }

                // Static halo ring
                Circle()
                    .stroke(sun.opacity(0.5), lineWidth: 0.6 * s)
                    .frame(width: 14 * s, height: 14 * s)
                    .position(p)

                // Sun core
                Circle()
                    .fill(sun)
                    .frame(width: 7 * s, height: 7 * s)
                    .position(p)
                    .scaleEffect(pulse ? 1.12 : 1)
            }
        }
        .onAppear {
            withAnimation(.easeInOut(duration: 2.4).repeatForever(autoreverses: true)) {
                pulse = true
            }
        }
        .allowsHitTesting(false)
    }
}

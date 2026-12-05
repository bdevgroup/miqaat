import SwiftUI
import UIKit

/// Support card at the foot of the home screen, mirroring the desktop
/// `SupportDialog`: a one-off donation link and a Zakat / Sadaqa contact. No
/// money moves in the app — the buttons just open PayPal or a pre-addressed
/// mail, exactly like the desktop.
struct SupportCardView: View {
    @EnvironmentObject private var i18n: I18n
    @State private var copied = false

    private let paypalURL = URL(string: "https://paypal.me/bitardev")!
    private let supportEmail = "contact@miqaaat.com"

    private var mailtoURL: URL {
        let subject = "Miqāt — Zakat / Sadaqa inquiry"
            .addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? ""
        return URL(string: "mailto:\(supportEmail)?subject=\(subject)")!
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 6) {
                Image(systemName: "hands.sparkles").font(.system(size: 12))
                Text(i18n.t("support.title").uppercased())
                    .font(.caption2.weight(.medium)).tracking(2)
            }
            .foregroundStyle(Theme.muted)

            Text(i18n.t("support.desc"))
                .font(.footnote).foregroundStyle(Theme.ink.opacity(0.9))
                .fixedSize(horizontal: false, vertical: true)

            // Donate
            VStack(alignment: .leading, spacing: 8) {
                Text(i18n.t("support.donate.title"))
                    .font(.subheadline.weight(.semibold)).foregroundStyle(Theme.ink)
                Text(i18n.t("support.donate.desc"))
                    .font(.caption).foregroundStyle(Theme.muted)
                    .fixedSize(horizontal: false, vertical: true)
                Button { UIApplication.shared.open(paypalURL) } label: {
                    Label(i18n.t("support.donate.cta"), systemImage: "arrow.up.forward.app")
                        .font(.footnote.weight(.semibold))
                        .padding(.horizontal, 14).padding(.vertical, 9)
                        .background(Capsule().fill(Theme.primary.opacity(0.18)))
                        .overlay(Capsule().stroke(Theme.primary.opacity(0.5), lineWidth: 1))
                        .foregroundStyle(Theme.ink)
                }
                .buttonStyle(.plain)
            }

            Divider().overlay(Theme.border)

            // Zakat / Sadaqa contact
            VStack(alignment: .leading, spacing: 8) {
                Text(i18n.t("support.zakat.title"))
                    .font(.subheadline.weight(.semibold)).foregroundStyle(Theme.ink)
                Text(i18n.t("support.zakat.desc"))
                    .font(.caption).foregroundStyle(Theme.muted)
                    .fixedSize(horizontal: false, vertical: true)
                HStack(spacing: 8) {
                    Button { UIApplication.shared.open(mailtoURL) } label: {
                        Label(i18n.t("support.zakat.email_cta"), systemImage: "envelope")
                            .font(.footnote.weight(.semibold))
                            .padding(.horizontal, 14).padding(.vertical, 9)
                            .background(Capsule().fill(Theme.primary.opacity(0.18)))
                            .overlay(Capsule().stroke(Theme.primary.opacity(0.5), lineWidth: 1))
                            .foregroundStyle(Theme.ink)
                    }
                    .buttonStyle(.plain)
                    Button {
                        UIPasteboard.general.string = supportEmail
                        withAnimation { copied = true }
                        DispatchQueue.main.asyncAfter(deadline: .now() + 1.6) {
                            withAnimation { copied = false }
                        }
                    } label: {
                        Label(copied ? i18n.t("support.email_copied") : supportEmail,
                              systemImage: copied ? "checkmark" : "doc.on.doc")
                            .font(.system(size: 12, design: .monospaced))
                            .lineLimit(1)
                            .padding(.horizontal, 12).padding(.vertical, 9)
                            .overlay(Capsule().stroke(Theme.border, lineWidth: 1))
                            .foregroundStyle(Theme.muted)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(18)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Theme.border, lineWidth: 1))
    }
}

#Preview {
    ZStack { Theme.background.ignoresSafeArea(); SupportCardView().padding() }
        .environmentObject(I18n())
        .preferredColorScheme(.dark)
}

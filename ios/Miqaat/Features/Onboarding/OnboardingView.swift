import SwiftUI

/// Holds the onboarding's progress and choices. Owned by `ContentView` as a
/// `@StateObject` so it survives the per-second re-render driven by the shared
/// prayer-times view model — a plain `@State` on the cover's content would be
/// reset by that churn, stranding the user on the first step.
@MainActor
final class OnboardingModel: ObservableObject {
    @Published var step = 0
    @Published var madhab = UserDefaults.standard.integer(forKey: "madhab")
    @Published var locationPicked = false

    let lastStep = 2
}

/// First-launch onboarding: three quick steps — language, madhab and location —
/// so the app opens already set to the user's preference. Shown once (gated by
/// the `onboarding_complete` default in ContentView); everything chosen here is
/// changeable later in Settings.
struct OnboardingView: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @ObservedObject var model: OnboardingModel
    @EnvironmentObject private var i18n: I18n
    let onComplete: () -> Void

    private var step: Int { model.step }
    private var lastStep: Int { model.lastStep }

    var body: some View {
        ZStack {
            Theme.background.ignoresSafeArea()
            VStack(alignment: .leading, spacing: 0) {
                progressDots
                    .padding(.top, 20)

                ScrollView {
                    VStack(alignment: .leading, spacing: 24) {
                        switch step {
                        case 0: languageStep
                        case 1: madhabStep
                        default: locationStep
                        }
                    }
                    .padding(.top, 28)
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                controls
            }
            .padding(24)
        }
    }

    // MARK: Progress

    private var progressDots: some View {
        HStack(spacing: 8) {
            ForEach(0...lastStep, id: \.self) { i in
                Capsule()
                    .fill(i == step ? Theme.primary : Theme.border)
                    .frame(width: i == step ? 24 : 8, height: 8)
                    .animation(.easeOut(duration: 0.2), value: step)
            }
        }
    }

    // MARK: Step 1 — language

    private var languageStep: some View {
        VStack(alignment: .leading, spacing: 24) {
            brandMark
            Text(i18n.t("onboarding.language.title"))
                .font(.headline).foregroundStyle(Theme.ink)
            VStack(spacing: 10) {
                ForEach(AppLang.allCases) { lang in
                    optionRow(
                        title: lang.native,
                        selected: i18n.lang == lang
                    ) { i18n.setLang(lang) }
                }
            }
        }
    }

    /// The branded welcome lockup — a glowing gold app mark, the Miqāt wordmark
    /// (Latin + Arabic) and the tagline, centred so the brand leads the flow.
    private var brandMark: some View {
        VStack(spacing: 16) {
            ZStack {
                RoundedRectangle(cornerRadius: 24, style: .continuous)
                    .fill(LinearGradient(colors: [Theme.goldSoft, Theme.primary],
                                         startPoint: .topLeading, endPoint: .bottomTrailing))
                    .frame(width: 96, height: 96)
                    .shadow(color: Theme.primary.opacity(0.45), radius: 24, x: 0, y: 12)
                Image(systemName: "moon.stars.fill")
                    .font(.system(size: 46, weight: .medium))
                    .foregroundStyle(Theme.background)
            }
            VStack(spacing: 6) {
                Text("Miqāt")
                    .font(.system(size: 46, weight: .bold))
                    .foregroundStyle(Theme.ink)
                    .tracking(0.5)
                Text("ميقات")
                    .font(.system(size: 20, weight: .semibold))
                    .foregroundStyle(Theme.primary)
                Text(i18n.t("onboarding.welcome.subtitle"))
                    .font(.subheadline)
                    .foregroundStyle(Theme.muted)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, 4)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.top, 8)
    }

    // MARK: Step 2 — madhab

    private var madhabStep: some View {
        VStack(alignment: .leading, spacing: 20) {
            stepHeader(title: i18n.t("onboarding.madhab.title"),
                       subtitle: i18n.t("onboarding.madhab.subtitle"),
                       icon: "sun.max.fill")
            VStack(spacing: 10) {
                madhabOption(id: 0, title: i18n.t("madhab.standard"), note: i18n.t("madhab.standard.note"))
                madhabOption(id: 1, title: i18n.t("madhab.hanafi"), note: i18n.t("madhab.hanafi.note"))
            }
        }
    }

    private func madhabOption(id: Int, title: String, note: String) -> some View {
        optionRow(title: title, subtitle: note, selected: model.madhab == id) {
            model.madhab = id
            vm.setMadhab(id)
        }
    }

    // MARK: Step 3 — location

    private var locationStep: some View {
        VStack(alignment: .leading, spacing: 20) {
            stepHeader(title: i18n.t("onboarding.location.title"),
                       subtitle: i18n.t("onboarding.location.subtitle"),
                       icon: "location.fill")
            VStack(spacing: 10) {
                Button {
                    model.locationPicked = true
                    vm.useCurrentLocation()
                } label: {
                    HStack(spacing: 12) {
                        Image(systemName: "location.circle.fill")
                            .font(.system(size: 22)).foregroundStyle(Theme.primary)
                        Text(i18n.t("loc.use_mine"))
                            .font(.subheadline.weight(.semibold)).foregroundStyle(Theme.ink)
                        Spacer()
                        if model.locationPicked {
                            Image(systemName: "checkmark.circle.fill").foregroundStyle(Theme.primary)
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity)
                    .background(RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(model.locationPicked ? Theme.primary.opacity(0.12) : Theme.card))
                    .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .stroke(model.locationPicked ? Theme.primary.opacity(0.5) : Theme.border, lineWidth: 1))
                }
                .buttonStyle(.plain)

                Text(i18n.t("onboarding.location.hint"))
                    .font(.caption).foregroundStyle(Theme.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

    // MARK: Shared pieces

    private func stepHeader(title: String, subtitle: String, icon: String) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Image(systemName: icon)
                .font(.system(size: 30)).foregroundStyle(Theme.primary)
            Text(title)
                .font(.system(size: 26, weight: .bold)).foregroundStyle(Theme.ink)
                .fixedSize(horizontal: false, vertical: true)
            Text(subtitle)
                .font(.subheadline).foregroundStyle(Theme.muted)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private func optionRow(title: String, subtitle: String? = nil, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.subheadline.weight(.semibold)).foregroundStyle(Theme.ink)
                    if let subtitle {
                        Text(subtitle).font(.caption).foregroundStyle(Theme.muted)
                    }
                }
                Spacer(minLength: 8)
                Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                    .font(.system(size: 20))
                    .foregroundStyle(selected ? Theme.primary : Theme.muted)
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(selected ? Theme.primary.opacity(0.12) : Theme.card))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(selected ? Theme.primary.opacity(0.5) : Theme.border, lineWidth: 1))
        }
        .buttonStyle(.plain)
    }

    private var controls: some View {
        VStack(spacing: 10) {
            Button {
                if step < lastStep {
                    withAnimation { model.step += 1 }
                } else {
                    onComplete()
                }
            } label: {
                Text(i18n.t(step < lastStep ? "onboarding.continue" : "onboarding.start"))
                    .font(.headline.weight(.bold))
                    .foregroundStyle(Theme.background)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 17)
                    .background(Capsule().fill(Theme.primary))
            }
            .buttonStyle(.plain)

            if step > 0 {
                Button(i18n.t("onboarding.back")) {
                    withAnimation { model.step -= 1 }
                }
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(Theme.muted)
                .padding(.vertical, 6)
            }
        }
        .padding(.top, 12)
    }
}

#Preview {
    OnboardingView(vm: .preview, model: OnboardingModel(), onComplete: {})
        .environmentObject(I18n())
        .preferredColorScheme(.dark)
}

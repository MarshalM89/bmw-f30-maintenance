package com.carnet.app.data

enum class Severity { KEY, WATCH, ROUTINE }

class Bi(val en: String, val fr: String) {
    fun of(lang: String) = if (lang == "fr") fr else en
}

data class AdviceSection(
    val id: String,
    val severity: Severity,
    val title: Bi,
    val summary: Bi,
    val signs: List<Bi>,
    val actions: List<Bi>,
    val relatedItem: String? = null,
)

object Advice {
    val intro = Bi(
        "Guidance for a high-mileage 2014 BMW 320d (F30, N47 diesel, ZF 8-speed automatic). Intervals in the schedule can be changed to match your workshop's advice.",
        "Conseils pour une BMW 320d 2014 à fort kilométrage (F30, diesel N47, boîte automatique ZF 8 rapports). Les intervalles de l'entretien peuvent être ajustés selon les recommandations de votre atelier."
    )

    val sections = listOf(
        AdviceSection(
            "chain", Severity.KEY,
            Bi("Timing chain (N47)", "Chaîne de distribution (N47)"),
            Bi(
                "The best-known weak point of this engine. The chain is mounted at the gearbox end, so replacing it means removing the engine. Wear of the guides and tensioner is accelerated by long oil intervals, low oil level and frequent short trips.",
                "Le point faible le plus connu de ce moteur. La chaîne est montée côté boîte : la remplacer implique de déposer le moteur. L'usure des guides et du tendeur est accélérée par des vidanges espacées, un niveau d'huile bas et de nombreux trajets courts."
            ),
            listOf(
                Bi("Rattle or metallic ticking at cold start", "Cliquetis ou tic métallique au démarrage à froid"),
                Bi("Whine from the rear of the engine around 2,000 rpm", "Sifflement à l'arrière du moteur vers 2 000 tr/min"),
                Bi("Noise that changes with engine speed, not road speed", "Bruit qui varie avec le régime moteur, pas avec la vitesse"),
            ),
            listOf(
                Bi("Keep oil changes at 10,000 km with LL-04 5W-30", "Garder des vidanges à 10 000 km avec une 5W-30 LL-04"),
                Bi("Keep the oil level near maximum", "Maintenir le niveau d'huile proche du maximum"),
                Bi("Any new noise: get a diagnosis before driving further", "Tout nouveau bruit : faire diagnostiquer avant de rouler davantage"),
                Bi("When quoting, ask for chain, guides, tensioner and sprockets together", "Pour un devis, demander chaîne, guides, tendeur et pignons ensemble"),
            ),
            "timing_chain",
        ),
        AdviceSection(
            "oil", Severity.KEY,
            Bi("Engine oil", "Huile moteur"),
            Bi(
                "The factory long-life interval is too long for an N47 at this mileage. Fresh, correct-spec oil protects the chain, the turbo and the particulate filter.",
                "L'intervalle « longue durée » d'usine est trop long pour un N47 à ce kilométrage. Une huile neuve et conforme protège la chaîne, le turbo et le filtre à particules."
            ),
            listOf(
                Bi("Oil level warning in iDrive", "Alerte de niveau d'huile dans l'iDrive"),
                Bi("Oil consumption above about 1 L per 5,000 km", "Consommation d'huile supérieure à environ 1 L / 5 000 km"),
            ),
            listOf(
                Bi("BMW Longlife-04, 5W-30, about 5.2 L with the filter", "BMW Longlife-04, 5W-30, environ 5,2 L avec le filtre"),
                Bi("Check the level electronically every few fill-ups", "Contrôler le niveau électroniquement tous les quelques pleins"),
                Bi("Log brand and spec in each oil change entry", "Noter la marque et la norme à chaque vidange"),
            ),
            "oil",
        ),
        AdviceSection(
            "egr", Severity.KEY,
            Bi("EGR system and swirl flaps", "Système EGR et volets de turbulence"),
            Bi(
                "Exhaust gas recirculation feeds soot into the intake. Over time the EGR valve sticks, the cooler can leak coolant internally, and the swirl flaps in the intake manifold can break and fall into the cylinders.",
                "La recirculation des gaz d'échappement envoie de la suie dans l'admission. Avec le temps, la vanne EGR se grippe, le refroidisseur peut fuir en interne, et les volets de turbulence du collecteur d'admission peuvent casser et tomber dans les cylindres."
            ),
            listOf(
                Bi("Loss of power or limp mode", "Perte de puissance ou mode dégradé"),
                Bi("Rough idle, hesitation, EGR fault codes", "Ralenti instable, à-coups, codes défaut EGR"),
                Bi("Coolant level dropping with no visible leak", "Niveau de liquide de refroidissement qui baisse sans fuite visible"),
                Bi("White smoke with a sweet smell", "Fumée blanche à odeur sucrée"),
            ),
            listOf(
                Bi("Have the intake and EGR inspected every 40,000 km", "Faire inspecter l'admission et l'EGR tous les 40 000 km"),
                Bi("Discuss a revised intake manifold or swirl-flap blanks with a specialist", "Étudier avec un spécialiste un collecteur révisé ou des obturateurs de volets"),
                Bi("Watch the coolant level monthly", "Surveiller le niveau de liquide de refroidissement chaque mois"),
            ),
            "egr",
        ),
        AdviceSection(
            "dpf", Severity.WATCH,
            Bi("Particulate filter (DPF)", "Filtre à particules (FAP)"),
            Bi(
                "The DPF burns off soot during regeneration, which needs several minutes of steady driving at higher temperature. Mostly short city trips let it clog.",
                "Le FAP brûle la suie pendant la régénération, qui exige plusieurs minutes de conduite soutenue à haute température. Des trajets urbains courts le colmatent."
            ),
            listOf(
                Bi("DPF or engine warning light", "Voyant FAP ou moteur"),
                Bi("Fan running and high idle after switching off", "Ventilateur qui tourne et ralenti élevé après l'arrêt"),
                Bi("Fuel consumption rising without reason", "Consommation qui augmente sans raison"),
            ),
            listOf(
                Bi("A 30–40 minute motorway run every week or two", "Un trajet de 30 à 40 minutes sur autoroute toutes les une à deux semaines"),
                Bi("Avoid switching off mid-regeneration when possible", "Éviter de couper le moteur pendant une régénération si possible"),
                Bi("Only use low-ash LL-04 oil", "Utiliser uniquement une huile LL-04 à faible teneur en cendres"),
            ),
            "dpf",
        ),
        AdviceSection(
            "gearbox", Severity.WATCH,
            Bi("ZF 8-speed automatic", "Boîte automatique ZF 8 rapports"),
            Bi(
                "BMW lists the fluid as lifetime, but ZF recommends a change around 80,000–100,000 km. The plastic pan has the filter built in and is replaced at the same time.",
                "BMW considère l'huile « à vie », mais ZF recommande une vidange vers 80 000 à 100 000 km. Le carter en plastique intègre le filtre et se remplace en même temps."
            ),
            listOf(
                Bi("Harsh or delayed shifts", "Passages de rapports brutaux ou retardés"),
                Bi("Shudder at low speed", "Tremblements à basse vitesse"),
                Bi("Fluid weeping around the pan", "Suintement d'huile autour du carter"),
            ),
            listOf(
                Bi("Use ZF Lifeguard 8 and a genuine pan/filter", "Utiliser du ZF Lifeguard 8 et un carter/filtre d'origine"),
                Bi("Level must be set hot, engine running, by a workshop with diagnostics", "Le niveau se règle à chaud, moteur tournant, par un atelier équipé"),
                Bi("Enter the km of your last service in the schedule", "Saisir le km de la dernière vidange dans l'entretien"),
            ),
            "gearbox",
        ),
        AdviceSection(
            "suspension", Severity.WATCH,
            Bi("Front suspension bushings", "Silentblocs de train avant"),
            Bi(
                "The front tension struts use large hydraulic bushings that wear on the F30.",
                "Les bras de poussée avant utilisent de gros silentblocs hydrauliques qui s'usent sur la F30."
            ),
            listOf(
                Bi("Steering wheel shimmy under braking", "Volant qui tremble au freinage"),
                Bi("Clunk over bumps or speed humps", "Claquement sur les bosses ou dos-d'âne"),
                Bi("Oil leaking from the bushing", "Fuite d'huile au niveau du silentbloc"),
            ),
            listOf(
                Bi("Inspect every 20,000 km", "Contrôler tous les 20 000 km"),
                Bi("Re-align after any suspension work", "Refaire le parallélisme après toute intervention"),
            ),
            "silentblocs",
        ),
        AdviceSection(
            "tyres", Severity.ROUTINE,
            Bi("Run-flat tyres", "Pneus run-flat"),
            Bi(
                "The F30 runs on run-flat tyres (225/50 R17). Prefer BMW star-marked (★) tyres. Rubber ages even with deep tread.",
                "La F30 roule en pneus run-flat (225/50 R17). Privilégier les pneus homologués BMW (★). Le caoutchouc vieillit même avec une bande de roulement profonde."
            ),
            listOf(
                Bi("Cracks on the sidewall", "Craquelures sur le flanc"),
                Bi("Tread below 3 mm, legal minimum 1.6 mm", "Profondeur sous 3 mm, minimum légal 1,6 mm"),
                Bi("Uneven inner-edge wear", "Usure irrégulière sur le bord intérieur"),
            ),
            listOf(
                Bi("DOT code: last four digits are week and year of manufacture", "Code DOT : les quatre derniers chiffres indiquent la semaine et l'année de fabrication"),
                Bi("Replace around 6 years old regardless of tread", "Remplacer vers 6 ans d'âge quelle que soit l'usure"),
                Bi("Reset the tyre pressure monitor in iDrive after inflating", "Réinitialiser la surveillance de pression dans l'iDrive après gonflage"),
            ),
            "rotation",
        ),
        AdviceSection(
            "brakes", Severity.ROUTINE,
            Bi("Brakes", "Freins"),
            Bi(
                "Pads have wear sensors front and rear. Brake fluid absorbs moisture and should be renewed regularly.",
                "Les plaquettes ont des témoins d'usure à l'avant et à l'arrière. Le liquide de frein absorbe l'humidité et doit être renouvelé régulièrement."
            ),
            listOf(
                Bi("Brake pad warning in the dashboard", "Alerte plaquettes au tableau de bord"),
                Bi("Grinding or squealing", "Grincement ou crissement"),
                Bi("Soft pedal", "Pédale molle"),
            ),
            listOf(
                Bi("Replace the wear sensor with the pads", "Remplacer le témoin d'usure avec les plaquettes"),
                Bi("Check disc thickness at each pad change", "Contrôler l'épaisseur des disques à chaque changement de plaquettes"),
            ),
            "front_pads",
        ),
        AdviceSection(
            "cooling", Severity.ROUTINE,
            Bi("Cooling and heat", "Refroidissement et chaleur"),
            Bi(
                "Plastic cooling parts become brittle with age and summer heat. A coolant loss can quickly damage a diesel engine.",
                "Les pièces de refroidissement en plastique deviennent cassantes avec l'âge et la chaleur estivale. Une perte de liquide peut vite endommager un moteur diesel."
            ),
            listOf(
                Bi("Coolant level warning", "Alerte niveau de liquide de refroidissement"),
                Bi("Sweet smell or pink/blue residue around hoses", "Odeur sucrée ou dépôts roses/bleus autour des durites"),
            ),
            listOf(
                Bi("Check the expansion tank level monthly when cold", "Vérifier le vase d'expansion chaque mois, moteur froid"),
                Bi("Use BMW-approved coolant only", "Utiliser uniquement un liquide homologué BMW"),
            ),
            "coolant",
        ),
        AdviceSection(
            "driving", Severity.ROUTINE,
            Bi("Driving habits for a high-mileage diesel", "Habitudes de conduite pour un diesel kilométré"),
            Bi(
                "How the car is driven matters as much as the parts fitted.",
                "La façon de conduire compte autant que les pièces montées."
            ),
            emptyList(),
            listOf(
                Bi("Drive gently until the oil is warm, not just the coolant", "Rouler en douceur jusqu'à ce que l'huile soit chaude, pas seulement l'eau"),
                Bi("After hard driving, idle 30 seconds before switching off", "Après une conduite soutenue, laisser tourner 30 secondes avant de couper"),
                Bi("Avoid lugging the engine at very low rpm under load", "Éviter de forcer le moteur à très bas régime en charge"),
                Bi("Fill up at busy stations for fresher diesel", "Faire le plein dans des stations fréquentées pour un gasoil plus frais"),
                Bi("Replacement battery must be registered to the car", "Une batterie neuve doit être enregistrée dans le véhicule"),
            ),
        ),
    )
}

package com.carnet.app.data

data class CatalogItem(
    val id: String,
    val en: String,
    val fr: String,
    val intervalKm: Int,
    val kind: ItemKind,
    val priority: Boolean,
    val tipEn: String,
    val tipFr: String,
)

object Catalog {
    val items: List<CatalogItem> = listOf(
        CatalogItem(
            "oil", "Engine oil & filter", "Vidange huile + filtre", 10_000, ItemKind.REPLACE, true,
            "Use a BMW Longlife-04 approved 5W-30 (low-ash, safe for the particulate filter). About 5.2 L with the filter. On the N47, short oil intervals and a correct oil level are the best protection for the timing chain. Check the level in iDrive every few fill-ups.",
            "Utiliser une huile 5W-30 homologuée BMW Longlife-04 (faible teneur en cendres, compatible FAP). Environ 5,2 L avec le filtre. Sur le N47, des vidanges rapprochées et un niveau correct protègent au mieux la chaîne de distribution. Vérifier le niveau dans l'iDrive toutes les quelques pleins."
        ),
        CatalogItem(
            "timing_chain", "Timing chain check", "Contrôle chaîne de distribution", 10_000, ItemKind.INSPECT, true,
            "The N47 chain sits at the back of the engine; its guides and tensioner wear. Listen at cold start and around 2,000 rpm for a rattle or whine from the gearbox end of the engine. Any new noise: have it diagnosed before driving further. A failed chain usually destroys the engine.",
            "La chaîne du N47 est à l'arrière du moteur ; ses guides et son tendeur s'usent. Écouter au démarrage à froid et vers 2 000 tr/min un cliquetis ou sifflement côté boîte. Tout nouveau bruit : faire diagnostiquer avant de rouler davantage. Une rupture détruit généralement le moteur."
        ),
        CatalogItem(
            "egr", "EGR valve, cooler & swirl flaps", "Vanne EGR, refroidisseur & volets de turbulence", 40_000, ItemKind.INSPECT, true,
            "Soot builds up in the EGR valve and intake. Signs: loss of power, limp mode, rough idle, EGR fault codes, coolant loss without a visible leak. Swirl flaps can break and enter the engine; many owners fit a revised intake or blanks. Ask a BMW specialist to inspect at this interval.",
            "La suie s'accumule dans la vanne EGR et l'admission. Signes : perte de puissance, mode dégradé, ralenti instable, codes défaut EGR, perte de liquide de refroidissement sans fuite visible. Les volets de turbulence peuvent casser et tomber dans le moteur ; beaucoup montent une admission révisée ou des obturateurs. Faire inspecter par un spécialiste BMW à cet intervalle."
        ),
        CatalogItem(
            "dpf", "Particulate filter (DPF) check", "Contrôle filtre à particules (FAP)", 20_000, ItemKind.INSPECT, false,
            "The DPF cleans itself during regeneration, which needs steady driving. Do a 30–40 minute run at motorway speed regularly. If the fan keeps running and idle is high after parking, a regeneration was interrupted. Have soot load and differential pressure read at this interval.",
            "Le FAP se nettoie par régénération, qui nécessite une conduite soutenue. Faire régulièrement un trajet de 30 à 40 minutes sur autoroute. Si le ventilateur tourne et le ralenti reste élevé après l'arrêt, une régénération a été interrompue. Faire lire la charge en suie et la pression différentielle à cet intervalle."
        ),
        CatalogItem(
            "air_filter", "Air filter", "Filtre à air", 30_000, ItemKind.REPLACE, false,
            "Dusty roads clog it faster. Have it inspected at each oil change and replaced sooner if dirty.",
            "Les routes poussiéreuses l'encrassent plus vite. Le faire contrôler à chaque vidange et le remplacer plus tôt s'il est sale."
        ),
        CatalogItem(
            "fuel_filter", "Fuel filter", "Filtre à gasoil", 40_000, ItemKind.REPLACE, false,
            "Protects the common-rail injectors and high-pressure pump. Diesel quality varies; a regular change is cheap insurance.",
            "Protège les injecteurs common-rail et la pompe haute pression. La qualité du gasoil varie ; un remplacement régulier coûte peu."
        ),
        CatalogItem(
            "cabin_filter", "Cabin filter", "Filtre habitacle", 20_000, ItemKind.REPLACE, false,
            "A clogged filter weakens airflow and A/C performance and can smell musty.",
            "Un filtre encrassé réduit le débit d'air et l'efficacité de la climatisation, et peut sentir le moisi."
        ),
        CatalogItem(
            "gearbox", "ZF 8HP gearbox fluid & pan", "Huile boîte ZF 8HP + carter", 80_000, ItemKind.REPLACE, false,
            "BMW calls it a lifetime fill; ZF recommends a change around 80,000–100,000 km. The pan includes the filter, so it is replaced together with the fluid. Use ZF Lifeguard 8 and have the level set at the correct temperature.",
            "BMW la considère « à vie » ; ZF recommande une vidange vers 80 000 à 100 000 km. Le carter intègre le filtre et se remplace avec l'huile. Utiliser du ZF Lifeguard 8 et faire régler le niveau à la bonne température."
        ),
        CatalogItem(
            "brake_fluid", "Brake fluid", "Liquide de frein", 40_000, ItemKind.REPLACE, false,
            "Brake fluid absorbs moisture over time, which lowers its boiling point. BMW normally renews it every 2 years regardless of distance.",
            "Le liquide de frein absorbe l'humidité avec le temps, ce qui abaisse son point d'ébullition. BMW le renouvelle normalement tous les 2 ans, quel que soit le kilométrage."
        ),
        CatalogItem(
            "front_pads", "Front brake pads", "Plaquettes de frein avant", 40_000, ItemKind.REPLACE, false,
            "Wear sensors trigger a warning in the dashboard. Replace the sensor with the pads and check disc thickness at the same time.",
            "Les témoins d'usure déclenchent une alerte au tableau de bord. Remplacer le témoin avec les plaquettes et contrôler l'épaisseur des disques en même temps."
        ),
        CatalogItem(
            "rear_pads", "Rear brake pads", "Plaquettes de frein arrière", 50_000, ItemKind.REPLACE, false,
            "Rear pads also have a wear sensor. Check the discs for a lip at the edge.",
            "Les plaquettes arrière ont aussi un témoin d'usure. Vérifier si les disques présentent une lèvre sur le bord."
        ),
        CatalogItem(
            "discs", "Brake discs check", "Contrôle disques de frein", 20_000, ItemKind.INSPECT, false,
            "Measure against the minimum thickness stamped on the disc. Vibration under braking can also come from worn front suspension bushings.",
            "Mesurer par rapport à l'épaisseur minimale gravée sur le disque. Des vibrations au freinage peuvent aussi venir des silentblocs avant usés."
        ),
        CatalogItem(
            "silentblocs", "Front tension strut bushings", "Silentblocs bras de poussée avant", 20_000, ItemKind.INSPECT, false,
            "The hydraulic bushings on the front tension struts wear on the F30. Signs: clunk over bumps, steering wheel shimmy when braking, vague steering.",
            "Les silentblocs hydrauliques des bras de poussée avant s'usent sur la F30. Signes : claquement sur les bosses, volant qui tremble au freinage, direction floue."
        ),
        CatalogItem(
            "alignment", "Balancing & alignment", "Équilibrage & parallélisme", 10_000, ItemKind.REPLACE, false,
            "Redo after new tyres, suspension work or a hard pothole impact. Uneven inner-edge wear is a sign alignment is off.",
            "À refaire après des pneus neufs, une intervention sur le train avant ou un choc dans un nid-de-poule. Une usure sur le bord intérieur signale un parallélisme déréglé."
        ),
        CatalogItem(
            "rotation", "Tyre rotation", "Croisement des pneus", 10_000, ItemKind.REPLACE, false,
            "Swapping front and rear evens out wear when all four tyres are the same size.",
            "Permuter avant et arrière équilibre l'usure lorsque les quatre pneus ont la même dimension."
        ),
        CatalogItem(
            "coolant", "Coolant", "Liquide de refroidissement", 80_000, ItemKind.REPLACE, false,
            "Use BMW-approved coolant. Check plastic parts (expansion tank, hoses, radiator end tanks) for cracks; they become brittle with age and heat.",
            "Utiliser un liquide homologué BMW. Vérifier les pièces en plastique (vase d'expansion, durites, boîtes à eau du radiateur) ; elles deviennent cassantes avec l'âge et la chaleur."
        ),
        CatalogItem(
            "belt", "Accessory belt & tensioner", "Courroie d'accessoires & galet", 100_000, ItemKind.REPLACE, false,
            "A squeal at start-up or cracks on the ribs mean it is due. A broken belt can be drawn into the front crank seal.",
            "Un sifflement au démarrage ou des craquelures sur les nervures indiquent qu'elle est à changer. Une courroie cassée peut être aspirée dans le joint spi avant."
        ),
        CatalogItem(
            "glow_plugs", "Glow plugs", "Bougies de préchauffage", 100_000, ItemKind.REPLACE, false,
            "Worn plugs cause hard cold starts and white smoke. Removal can be delicate on high-mileage engines; leave it to a workshop.",
            "Des bougies usées causent des démarrages difficiles à froid et de la fumée blanche. Leur dépose peut être délicate sur un moteur kilométré ; à confier à un atelier."
        ),
        CatalogItem(
            "diff_oil", "Rear differential oil", "Huile de pont arrière", 100_000, ItemKind.REPLACE, false,
            "Listed as lifetime by BMW. Fresh oil at high mileage reduces whine and wear.",
            "Considérée « à vie » par BMW. Une huile neuve à fort kilométrage réduit le sifflement et l'usure."
        ),
        CatalogItem(
            "battery", "Battery check", "Contrôle batterie", 20_000, ItemKind.INSPECT, false,
            "The F30 uses an AGM battery. A replacement must be registered (coded) to the car so the charging adapts.",
            "La F30 utilise une batterie AGM. Une batterie neuve doit être enregistrée (codée) dans le véhicule pour adapter la charge."
        ),
    )

    private val byId = items.associateBy { it.id }

    fun get(id: String): CatalogItem? = byId[id]

    fun name(item: ScheduleItem, lang: String): String =
        item.customName ?: byId[item.id]?.let { if (lang == "fr") it.fr else it.en } ?: item.id

    fun nameById(id: String, data: AppData, lang: String): String =
        data.items.firstOrNull { it.id == id }?.let { name(it, lang) }
            ?: byId[id]?.let { if (lang == "fr") it.fr else it.en } ?: id

    fun tip(id: String, lang: String): String? = byId[id]?.let { if (lang == "fr") it.tipFr else it.tipEn }

    fun defaultItems(): List<ScheduleItem> = items.map {
        ScheduleItem(id = it.id, intervalKm = it.intervalKm, kind = it.kind, priority = it.priority)
    }

    /** Adds any built-in item missing from [list] (e.g. after importing an older backup). */
    fun ensureItems(list: List<ScheduleItem>): List<ScheduleItem> {
        val have = list.map { it.id }.toSet()
        return list + defaultItems().filter { it.id !in have }
    }
}

object Seed {
    /** Ids used by pre-loaded visits in versions up to 1.1; removed on load. */
    const val LEGACY_PREFIX = "seed-"

    fun initial(): AppData = AppData(items = Catalog.defaultItems())
}

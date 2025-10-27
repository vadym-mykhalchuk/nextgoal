package com.example.appmobile.ui

/**
 * Represents a highlighted archeological discovery that can be showcased for a region.
 */
data class RegionDiscovery(
    val location: String,
    val highlight: String,
    val era: String,
    val description: String
)

/**
 * Provides curated discoveries for Ukrainian regions that can be presented in the bottom sheet.
 */
object RegionDiscoveryCatalog {

    private val regionDiscoveries: Map<UkraineRegion, List<RegionDiscovery>> = mapOf(
        UkraineRegion.ZHYTOMYR to listOf(
            RegionDiscovery(
                location = "Городниця, Житомирщина",
                highlight = "38 срібних монет — Городницький скарб",
                era = "X–XI ст.",
                description = "Городницький скарб — колекція зі 32–38 срібних монет часів Київської Русі, яку випадково знайшов рибалка у 2020 році. Сьогодні скарб зберігається в музеї та експонується у Києві."
            )
        ),
        UkraineRegion.DNIPROPETROVSK to listOf(
            RegionDiscovery(
                location = "Товста Могила, Покров",
                highlight = "Пектораль зі скіфського кургану",
                era = "IV ст. до н.е.",
                description = "Золота пектораль із Товстої Могили — один із найзнаменитіших творів скіфського ювелірного мистецтва. Знахідку виявили під час розкопок кургану, нині вона зберігається в музейних колекціях."
            ),
            RegionDiscovery(
                location = "Нікопольський край",
                highlight = "Монети та прикраси торговельного регіону",
                era = "Скіфський — середньовіччя",
                description = "Нікопольський регіон багатий на курганні комплекси: археологи знаходять монети, ювелірні вироби та предмети, що розповідають про торгівлю на берегах Дніпра."
            )
        ),
        UkraineRegion.POLTAVA to listOf(
            RegionDiscovery(
                location = "Лелюхівка",
                highlight = "Монетно-речовий скарб",
                era = "XVII–XVIII ст.",
                description = "Скарб із Лелюхівки — велика добірка монет кінця XVI – початку XVIII століття разом із побутовими речами. Колекцію передано до Національного музею історії України."
            ),
            RegionDiscovery(
                location = "Мала Перещепина",
                highlight = "Перещепинський скарб",
                era = "IV–VIII ст.",
                description = "Перещепинський скарб — один із наймасштабніших комплексів скіфських знахідок: близько 75 кг золотих і срібних предметів, відкритих у 1912 році."
            ),
            RegionDiscovery(
                location = "Полтавські околиці",
                highlight = "Прикраси та арабські дирхеми",
                era = "IV–XIX ст.",
                description = "Полтавщина дивує спектром знахідок: від арабських дирхемів до жіночих прикрас і предметів побуту, які відображають багатовікову історію торгівлі регіону."
            )
        ),
        UkraineRegion.ODESA to listOf(
            RegionDiscovery(
                location = "Білгород-Дністровський",
                highlight = "Античні монети та прикраси",
                era = "Античність",
                description = "Тіра — античний порт на місці сучасного Білгорода-Дністровського. Розкопки тут приносять численні знахідки монет та прикрас, що відображають життя колонії Ольвії."
            )
        ),
        UkraineRegion.ZAPORIZHZHIA to listOf(
            RegionDiscovery(
                location = "Хортиця",
                highlight = "Козацькі реліквії та середньовічні монети",
                era = "IX–XVII ст.",
                description = "На Хортиці знаходили срібні дирхеми й інші монети, а також артефакти запорозького козацтва, які оживляють історію Січі."
            ),
            RegionDiscovery(
                location = "Кам'янка-Дніпровська",
                highlight = "Скіфські поховальні комплекси",
                era = "Скіфський період",
                description = "Кургани поблизу Кам'янки-Дніпровської приховують золоті та бронзові прикраси й елементи поховальних комплексів, що розповідають про духовні практики степових народів."
            )
        ),
        UkraineRegion.KHMELNYTSKYI to listOf(
            RegionDiscovery(
                location = "Кам'янець-Подільський",
                highlight = "Міські гаманці та скарби монет",
                era = "XIII–XVIII ст.",
                description = "У старому місті Кам'янця археологи систематично знаходять монетні гаманці та дрібні скарби, які свідчать про активну торгівлю середньовічного Поділля."
            )
        ),
        UkraineRegion.VOLYN to listOf(
            RegionDiscovery(
                location = "Луцьк",
                highlight = "Гаманці із срібними монетами",
                era = "XIV–XIX ст.",
                description = "У Луцьку знаходять як празькі гроші XIV століття, так і пізніші монетні клада — місто зберігає сліди європейських торговельних шляхів."
            ),
            RegionDiscovery(
                location = "Качин",
                highlight = "Качинський клад прикрас",
                era = "IV–V ст.",
                description = "Качинський клад містив жіночі прикраси та елементи упряжі, що відображають елітарний статус власниць у період пізньої античності."
            )
        ),
        UkraineRegion.RIVNE to listOf(
            RegionDiscovery(
                location = "Острог",
                highlight = "Нумізматичні скарби та прикраси",
                era = "XIV–XVII ст.",
                description = "Острожчина відома середньовічними монетними кладами та ювелірними виробами, які нині прикрашають експозиції регіональних музеїв."
            )
        ),
        UkraineRegion.CHERKASY to listOf(
            RegionDiscovery(
                location = "Чигирин",
                highlight = "Козацький монетний скарб",
                era = "XVII ст.",
                description = "На Чигиринщині виявлено значний скарб монет доби Гетьманщини. Частина знахідки поповнила музеї, присвячені епосі Богдана Хмельницького."
            ),
            RegionDiscovery(
                location = "Сміла",
                highlight = "Локальні козацькі клада",
                era = "XIII–XVII ст.",
                description = "Смілянщина зберігає свідчення козацької історії — випадкові знахідки монет та прикрас продовжують поповнювати колекції краєзнавчих музеїв."
            ),
            RegionDiscovery(
                location = "Умань",
                highlight = "Легенди про приховані скарби",
                era = "Різні періоди",
                description = "Уманщина відома легендами про заховані скарби та реальними знахідками монет і прикрас, що простежують історію ярмаркових традицій краю."
            )
        ),
        UkraineRegion.KHARKIV to listOf(
            RegionDiscovery(
                location = "Ізюм",
                highlight = "Козацькі та торговельні монети",
                era = "XVII–XIX ст.",
                description = "Околиці Ізюма дарують поодинокі знахідки монет, пов'язаних із козацькою історією та торговими шляхами Слобожанщини."
            )
        ),
        UkraineRegion.DONETSK to listOf(
            RegionDiscovery(
                location = "Маріупольське Приазов'я",
                highlight = "Скіфські прикраси та озброєння",
                era = "Скіфський період",
                description = "У приазовських курганах поруч із Маріуполем археологи знаходять прикраси та зброю, що розповідають про культуру скіфів."
            ),
            RegionDiscovery(
                location = "Краматорський регіон",
                highlight = "Курганні комплекси Донеччини",
                era = "Скіфи — середньовіччя",
                description = "Навколо Краматорська розкопують кургани з металевими виробами та прикрасами, які ілюструють неперервність заселення степової зони."
            )
        ),
        UkraineRegion.LUHANSK to listOf(
            RegionDiscovery(
                location = "Старобільськ",
                highlight = "Легенди та знахідки доби Махна",
                era = "XIX–XX ст.",
                description = "Старобільщина поєднує археологічні знахідки скіфської доби з легендами про козацькі та махновські скарби, що хвилюють уяву шукачів пригод."
            )
        ),
        UkraineRegion.KYIV_CITY to listOf(
            RegionDiscovery(
                location = "Київ",
                highlight = "Куфічні монети та давні клада",
                era = "IX–X ст. і пізніше",
                description = "У Києві регулярно знаходять арабські дирхеми, княжі монети та інші скарби, що нагадують про столичну роль міста у міжнародній торгівлі."
            )
        ),
        UkraineRegion.LVIV to listOf(
            RegionDiscovery(
                location = "Львів",
                highlight = "Міські знахідки монет та прикрас",
                era = "XVI–XVIII ст.",
                description = "Під час реставрацій у Львові відкривають клада срібних монет і прикраси, які занурюють у купецьку історію міста."
            )
        ),
        UkraineRegion.IVANO_FRANKIVSK to listOf(
            RegionDiscovery(
                location = "Галич",
                highlight = "Давньоруські прикраси",
                era = "Давня Русь",
                description = "Галицький регіон зберігає безліч прикрас і артефактів доби Давньої Русі, які підтверджують роль міста як торговельного центру."
            )
        ),
        UkraineRegion.TERNOPIL to listOf(
            RegionDiscovery(
                location = "Збараж",
                highlight = "Козацькі та середньовічні артефакти",
                era = "XIII–XVII ст.",
                description = "Околиця Збаража знана монетними кладами та знахідками озброєння, що відображають драматичну історію Поділля."
            )
        ),
        UkraineRegion.SUMY to listOf(
            RegionDiscovery(
                location = "Путивль",
                highlight = "Арабські дирхеми на шляху торгівлі",
                era = "IX–X ст.",
                description = "Знахідки арабських дирхемів у Путивлі свідчать про важливі торговельні контакти Північно-Східної Русі з мусульманським світом."
            )
        ),
        UkraineRegion.KIROVOHRAD to listOf(
            RegionDiscovery(
                location = "Кропивницький регіон",
                highlight = "Від античності до середньовіччя",
                era = "Античність — середньовіччя",
                description = "У Кіровоградській області розкопують різноманітні артефакти — від античних амфор до середньовічних прикрас, що формують панораму історії степів."
            )
        ),
        UkraineRegion.CHERNIVTSI to listOf(
            RegionDiscovery(
                location = "Хотин",
                highlight = "Монети фортеці на Дністрі",
                era = "XIV–XVII ст.",
                description = "Хотинська фортеця та її околиці дарують знахідки монет і предметів торгівлі, які показують стратегічне значення переправи через Дністер."
            )
        ),
        UkraineRegion.CHERNIHIV to listOf(
            RegionDiscovery(
                location = "Батурин",
                highlight = "Скарби гетьманської столиці",
                era = "Початок XVIII ст.",
                description = "Розкопки Батурина відкривають предмети побуту і розкоші доби Гетьманщини, які оточували двір Івана Мазепи."
            )
        ),
        UkraineRegion.MYKOLAIV to listOf(
            RegionDiscovery(
                location = "Ольвія",
                highlight = "Античні артефакти Північного Причорномор'я",
                era = "Античність",
                description = "Антична Ольвія — джерело численних грецьких монет, кераміки та прикрас, що демонструють зв'язки міста з еллінським світом."
            )
        )
    )

    fun getDiscoveries(region: UkraineRegion): List<RegionDiscovery> =
        regionDiscoveries[region].orEmpty()
}

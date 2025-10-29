package com.example.appmobile.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.appmobile.R

/**
 * Represents a highlighted archeological discovery that can be showcased for a region.
 */
data class RegionDiscovery(
    @StringRes val oblastNameRes: Int,
    val highlight: String,
    val era: String,
    val description: String,
    @DrawableRes val imageRes: Int? = null
)

/**
 * Provides curated discoveries for Ukrainian regions that can be presented in the bottom sheet.
 */
object RegionDiscoveryCatalog {

    private val regionDiscoveries: Map<UkraineRegion, List<RegionDiscovery>> = mapOf(
        UkraineRegion.ZHYTOMYR to listOf(
            discovery(
                region = UkraineRegion.ZHYTOMYR,
                highlight = "38 срібних монет — Городницький скарб",
                era = "X–XI ст.",
                description = "У Городниці Житомирської області випадково натрапили на скарб із 32–38 срібних монет часів Київської Русі. Сьогодні він експонується у столичних музеях."
            )
        ),
        UkraineRegion.DNIPROPETROVSK to listOf(
            discovery(
                region = UkraineRegion.DNIPROPETROVSK,
                highlight = "Пектораль зі скіфського кургану",
                era = "IV ст. до н.е.",
                description = "Курган Товста Могила поблизу Покрова подарував світу золотий шедевр скіфського ювелірства — пектораль, що нині зберігається у музейних колекціях."
            ),
            discovery(
                region = UkraineRegion.DNIPROPETROVSK,
                highlight = "Монети та прикраси торговельного регіону",
                era = "Скіфський — середньовіччя",
                description = "Нікопольський край на Дніпрі відомий курганними комплексами, де археологи знаходять монети, прикраси та предмети торгівлі різних епох."
            )
        ),
        UkraineRegion.POLTAVA to listOf(
            discovery(
                region = UkraineRegion.POLTAVA,
                highlight = "Монетно-речовий скарб Лелюхівки",
                era = "XVII–XVIII ст.",
                description = "У селі Лелюхівка Полтавщини відкрили велику колекцію монет кінця XVI – початку XVIII століття разом із побутовими речами, які передали до національних музеїв."
            ),
            RegionDiscovery(
                oblastNameRes = UkraineRegion.POLTAVA.nameRes,
                highlight = "Найбільший скарб України",
                era = "1912 рік, село Мала Перещепина, Полтавщина",
                description = "Перещепинський скарб\n800 золотих і срібних предметів\nзагальною вагою близько 75 кг",
                imageRes = R.drawable.illustration_pereshchepynsky_treasure
            ),
            discovery(
                region = UkraineRegion.POLTAVA,
                highlight = "Прикраси та арабські дирхеми",
                era = "IV–XIX ст.",
                description = "Полтавські околиці дивують спектром знахідок: від арабських дирхемів до жіночих прикрас, що відображають століття торгівлі регіону."
            )
        ),
        UkraineRegion.ODESA to listOf(
            discovery(
                region = UkraineRegion.ODESA,
                highlight = "Античні монети та прикраси",
                era = "Античність",
                description = "Білгород-Дністровський (антична Тіра) на Одещині дарує археологам численні монети й прикраси, які розповідають про життя грецької колонії Ольвії."
            )
        ),
        UkraineRegion.ZAPORIZHZHIA to listOf(
            discovery(
                region = UkraineRegion.ZAPORIZHZHIA,
                highlight = "Козацькі реліквії та середньовічні монети",
                era = "IX–XVII ст.",
                description = "На острові Хортиця та поблизу Кам'янки-Дніпровської археологи знаходять дирхеми, козацьку зброю й прикраси, що оживляють історію Січі."
            )
        ),
        UkraineRegion.KHMELNYTSKYI to listOf(
            discovery(
                region = UkraineRegion.KHMELNYTSKYI,
                highlight = "Міські гаманці та скарби монет",
                era = "XIII–XVIII ст.",
                description = "У Кам'янці-Подільському Поділля археологи систематично знаходять гаманці з дрібними монетами, які свідчать про жваву торгівлю середньовічного міста."
            )
        ),
        UkraineRegion.VOLYN to listOf(
            discovery(
                region = UkraineRegion.VOLYN,
                highlight = "Гаманці із срібними монетами",
                era = "XIV–XIX ст.",
                description = "У Луцьку та його околицях Волині знаходили празькі гроші XIV століття та пізніші монетні клада, що відображають торговельні шляхи регіону."
            ),
            discovery(
                region = UkraineRegion.VOLYN,
                highlight = "Качинський клад прикрас",
                era = "IV–V ст.",
                description = "Село Качин на Волині подарувало скарб жіночих прикрас та елементів упряжі, що відображають статус власниць у пізньоантичний період."
            )
        ),
        UkraineRegion.RIVNE to listOf(
            discovery(
                region = UkraineRegion.RIVNE,
                highlight = "Нумізматичні скарби та прикраси",
                era = "XIV–XVII ст.",
                description = "Острожчина на Рівненщині відома середньовічними монетними кладами та ювелірними виробами, що нині прикрашають експозиції регіональних музеїв."
            )
        ),
        UkraineRegion.CHERKASY to listOf(
            discovery(
                region = UkraineRegion.CHERKASY,
                highlight = "Козацький монетний скарб",
                era = "XVII ст.",
                description = "Чигиринщина на Черкащині зберігає значний скарб монет доби Гетьманщини, частину якого передали до музеїв національної історії."
            ),
            discovery(
                region = UkraineRegion.CHERKASY,
                highlight = "Локальні козацькі клада",
                era = "XIII–XVII ст.",
                description = "Смілянщина та Уманщина відомі легендами й реальними знахідками монет і прикрас, що продовжують поповнювати колекції краєзнавчих музеїв Черкаської області."
            )
        ),
        UkraineRegion.KHARKIV to listOf(
            discovery(
                region = UkraineRegion.KHARKIV,
                highlight = "Козацькі та торговельні монети",
                era = "XVII–XIX ст.",
                description = "Околиці Ізюма на Харківщині дарують поодинокі знахідки монет, пов'язаних із козацькою історією та торговими шляхами Слобожанщини."
            )
        ),
        UkraineRegion.DONETSK to listOf(
            discovery(
                region = UkraineRegion.DONETSK,
                highlight = "Скіфські прикраси та озброєння",
                era = "Скіфський період",
                description = "Приазовські кургани Донеччини, зокрема поблизу Маріуполя та Краматорська, зберігають прикраси й зброю, що розповідають про культуру скіфів."
            )
        ),
        UkraineRegion.LUHANSK to listOf(
            discovery(
                region = UkraineRegion.LUHANSK,
                highlight = "Легенди та знахідки доби Махна",
                era = "XIX–XX ст.",
                description = "Старобільщина на Луганщині поєднує археологічні знахідки скіфської доби з легендами про козацькі та махновські скарби."
            )
        ),
        UkraineRegion.KYIV_CITY to listOf(
            discovery(
                region = UkraineRegion.KYIV_CITY,
                highlight = "Куфічні монети та давні клада",
                era = "IX–X ст. і пізніше",
                description = "У Києві регулярно знаходять арабські дирхеми, княжі монети та інші клада, що нагадують про столичну роль міста у міжнародній торгівлі."
            ),
            RegionDiscovery(
                oblastNameRes = UkraineRegion.KYIV_CITY.nameRes,
                highlight = "Воррен Баффет",
                era = "",
                description = "інвестор, філантроп\nСША\nстатки 150 млрд $",
                imageRes = R.drawable.illustration_warren_buffett
            )
        ),
        UkraineRegion.LVIV to listOf(
            discovery(
                region = UkraineRegion.LVIV,
                highlight = "Міські знахідки монет та прикрас",
                era = "XVI–XVIII ст.",
                description = "Під час реставраційних робіт у Львові на Галичині відкривають клада срібних монет і прикраси, що занурюють у купецьку історію міста."
            ),
            RegionDiscovery(
                oblastNameRes = UkraineRegion.LVIV.nameRes,
                highlight = "Монета Банку Естонії (Eesti Pank)",
                era = "номінал 2 євро, 2022",
                description = "«SLAVA UKRAINI» на знак підтримки України\nтираж 2000000",
                imageRes = R.drawable.illustration_estonia_coin
            )
        ),
        UkraineRegion.IVANO_FRANKIVSK to listOf(
            discovery(
                region = UkraineRegion.IVANO_FRANKIVSK,
                highlight = "Давньоруські прикраси",
                era = "Давня Русь",
                description = "Галицький регіон Прикарпаття зберігає безліч прикрас і артефактів доби Давньої Русі, що підтверджують роль краю як торговельного центру."
            )
        ),
        UkraineRegion.TERNOPIL to listOf(
            discovery(
                region = UkraineRegion.TERNOPIL,
                highlight = "Козацькі та середньовічні артефакти",
                era = "XIII–XVII ст.",
                description = "Околиця Збаража на Тернопільщині знана монетними кладами та знахідками озброєння, що відображають драматичну історію Поділля."
            )
        ),
        UkraineRegion.SUMY to listOf(
            discovery(
                region = UkraineRegion.SUMY,
                highlight = "Арабські дирхеми на шляху торгівлі",
                era = "IX–X ст.",
                description = "Путивльщина на Сумщині зберігає знахідки арабських дирхемів, що свідчать про ранньосередньовічні торговельні контакти Русі з мусульманським світом."
            )
        ),
        UkraineRegion.KIROVOHRAD to listOf(
            discovery(
                region = UkraineRegion.KIROVOHRAD,
                highlight = "Від античності до середньовіччя",
                era = "Античність — середньовіччя",
                description = "Кропивницький регіон на Кіровоградщині відомий артефактами від античних амфор до середньовічних прикрас, що формують панораму історії степів."
            )
        ),
        UkraineRegion.CHERNIVTSI to listOf(
            discovery(
                region = UkraineRegion.CHERNIVTSI,
                highlight = "Монети фортеці на Дністрі",
                era = "XIV–XVII ст.",
                description = "Хотинська фортеця на Чернівеччині дарує знахідки монет і предметів торгівлі, які показують стратегічне значення переправи через Дністер."
            )
        ),
        UkraineRegion.CHERNIHIV to listOf(
            discovery(
                region = UkraineRegion.CHERNIHIV,
                highlight = "Скарби гетьманської столиці",
                era = "Початок XVIII ст.",
                description = "Розкопки Батурина на Чернігівщині відкривають предмети побуту і розкоші доби Гетьманщини, що оточували двір Івана Мазепи."
            )
        ),
        UkraineRegion.MYKOLAIV to listOf(
            discovery(
                region = UkraineRegion.MYKOLAIV,
                highlight = "Античні артефакти Північного Причорномор'я",
                era = "Античність",
                description = "Антична Ольвія на Миколаївщині — джерело грецьких монет, кераміки та прикрас, що демонструють зв'язки міста з еллінським світом."
            )
        )
    )

    private fun discovery(
        region: UkraineRegion,
        highlight: String,
        era: String,
        description: String
    ): RegionDiscovery {
        return RegionDiscovery(
            oblastNameRes = region.nameRes,
            highlight = highlight,
            era = era,
            description = description
        )
    }

    fun getDiscoveries(region: UkraineRegion): List<RegionDiscovery> =
        regionDiscoveries[region].orEmpty()
}
